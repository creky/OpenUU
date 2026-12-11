//! Stateful GTK4 keyboard + IME routing state machine (`KeyInputRouter`).
//!
//! Resolves GitHub Issue #49 ("GTK4 IME intercepts physical keyboard input when controlling macOS")
//! without sacrificing local CJK/multilingual IME (`Fcitx5` / `IBus` / Wayland `text-input-v3`),
//! Compose sequences, dead keys, or `Ctrl -> ⌘ Command` shortcut mapping:
//!
//! 1. **Explicit Priority Routing (No `EventControllerKey::set_im_context` black-box hijacking)**:
//!    - When **not** inside an active IME preedit session (`!is_preediting`), shortcuts carrying
//!      `Ctrl` / `Alt` / `Super` (e.g. `Ctrl+C` -> `⌘C`, `Ctrl+Shift+U`) and non-text control /
//!      navigation / function keys (`Enter`, `Tab`, `Backspace`, `Delete`, `Esc`, `Arrows`,
//!      `Home/End/PageUp/PageDown`, `F1..F19`) bypass `GtkIMContext` and send hardware `KeyEvent`s
//!      directly with accurate `is_repeat` tracking.
//!    - Printable keys (`a-z`, `0-9`, `Space`, punctuation, dead keys) pass through
//!      `im_ctx.filter_keypress` and forward **all** non-control commits — including single-character
//!      ASCII commits — via `TextCommitEvent`.
//!    - If an IM context leaves a printable key unconsumed (`filter_keypress == false`), the router
//!      falls back seamlessly to a physical `KeyEvent` (zero dropped keys, zero duplicate commits).
//!    - When **inside** an active IME preedit session (`is_preediting`), keys (`1..9`, `Space`,
//!      `Enter`, `Backspace`, `Esc`, `Arrows`) route to `im_ctx.filter_keypress` first so candidate
//!      selection and Pinyin editing never leak into the remote window.
//! 2. **Re-entrancy Safe by Construction**:
//!    - `GtkIMContext::filter_keypress` synchronously invokes `commit` and `preedit-changed` signals
//!      on the same call stack. `begin_key_press` and `begin_key_release` return value plans so callers
//!      drop any `RefCell` borrow *before* calling `im_ctx.filter_keypress`.
//! 3. **Strict `KeyDown` / `KeyUp` Pairing & Focus Cleanup**:
//!    - `KeyUp` events are sent over the wire **only** for keycodes tracked in `active_keys` from an
//!      accepted physical `KeyDown`, eliminating orphan `KeyUp` events after IME-consumed key presses.
//!    - Pure modifier taps (`Shift`, `Ctrl`, `Alt`, `Super`) still pass through `im_ctx.filter_keypress`
//!      in `SmartIme` mode (preserving `Shift`-tap Chinese/English toggling in `Fcitx5` / `IBus`) while
//!      never emitting standalone modifier keycodes over the wire.
//! 4. **Live `RawHardware` Toggle (`OPENUU_KEYBOARD_MODE=raw` / toolbar button)**:
//!    - Optional pure hardware `evdev -> CGKeyCode` pass-through mode for driving the remote OS's own
//!      IME directly or holding movement keys (`WASD`) in games / 3D apps.

use std::collections::HashMap;

use crate::keycode::{
    build_client_modifiers, is_lock_modifier_evdev, is_modifier_evdev,
    is_non_text_control_cg_keycode, x11_keycode_to_cg_keycode, MOD_ALT, MOD_CMD, MOD_CTRL,
    MOD_SHIFT,
};
use crate::models::KeyboardInputMode;

const WIRE_MOD_MASK: u32 = MOD_SHIFT | MOD_CTRL | MOD_ALT | MOD_CMD;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct LocalModifierState {
    pub shift: bool,
    pub ctrl: bool,
    pub alt: bool,
    pub super_meta: bool,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct KeyWireEvent {
    pub window_id: u32,
    pub cg_keycode: u32,
    pub is_down: bool,
    pub is_repeat: bool,
    pub modifiers: u32,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct FallbackKeyCandidate {
    pub window_id: u32,
    pub cg_keycode: u32,
    pub modifiers: u32,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum KeyPressPlan {
    /// Ignore completely (e.g. standalone modifier in `RawHardware` mode, or `CapsLock` in `SmartIme`).
    Ignore,
    /// Bypass `GtkIMContext` and transmit physical `KeyEvent`(s) immediately.
    SendPhysical(Vec<KeyWireEvent>),
    /// Invoke `im_ctx.filter_keypress` (after dropping borrow on `KeyInputRouter`).
    /// If `filter_keypress` returns `false` and `fallback_candidate` is `Some(c)`,
    /// call `complete_unconsumed_ime_press(x11_keycode, c)` to track and transmit the physical fallback.
    FilterViaIme {
        fallback_candidate: Option<FallbackKeyCandidate>,
    },
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum KeyReleasePlan {
    /// Do not transmit anything and do not invoke `GtkIMContext`.
    Ignore,
    /// Transmit the paired `is_down = false` event for a tracked physical key press.
    SendPhysical(KeyWireEvent),
    /// Key was not tracked as a physical remote press; pass `KeyRelease` to `im_ctx.filter_keypress`
    /// without transmitting any orphan remote `KeyUp`.
    FilterViaIme,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
struct TrackedKey {
    window_id: u32,
    cg_keycode: u32,
    modifiers: u32,
}

pub struct KeyInputRouter {
    mode: KeyboardInputMode,
    is_preediting: bool,
    /// Maps X11 hardware keycode (`evdev + 8`) -> active remote physical press metadata.
    active_keys: HashMap<u32, TrackedKey>,
}

impl KeyInputRouter {
    pub fn new(mode: KeyboardInputMode) -> Self {
        Self {
            mode,
            is_preediting: false,
            active_keys: HashMap::new(),
        }
    }

    pub fn mode(&self) -> KeyboardInputMode {
        self.mode
    }

    pub fn is_preediting(&self) -> bool {
        self.is_preediting
    }

    pub fn active_key_count(&self) -> usize {
        self.active_keys.len()
    }

    /// Switches between `SmartIme` and `RawHardware`, resetting preedit state and returning
    /// release events for any currently held physical keys.
    pub fn set_mode(&mut self, mode: KeyboardInputMode) -> Vec<KeyWireEvent> {
        self.mode = mode;
        self.is_preediting = false;
        self.drain_active_keys()
    }

    /// Updates local IME preedit state from `connect_preedit_start` / `connect_preedit_changed` / `connect_preedit_end`.
    pub fn set_preediting(&mut self, active: bool) {
        if self.mode == KeyboardInputMode::RawHardware {
            self.is_preediting = false;
        } else {
            self.is_preediting = active;
        }
    }

    /// Sanitizes text emitted by `GtkIMContext::connect_commit`.
    /// Preserves single-character printable ASCII (fixing #49), multi-character strings, dead keys,
    /// emoji, and CJK text, while stripping C0/C1 control characters (`\r`, `\n`, `\t`, `\x08`, `\x7f`)
    /// that are dispatched as hardware `CGKeyCode`s.
    pub fn sanitize_ime_commit(&self, raw_text: &str) -> Option<String> {
        if self.mode == KeyboardInputMode::RawHardware || raw_text.is_empty() {
            return None;
        }
        let clean: String = raw_text.chars().filter(|ch| !ch.is_control()).collect();
        if clean.is_empty() {
            None
        } else {
            Some(clean)
        }
    }

    /// Phase 1 of `key-pressed`: decides whether to ignore, send physical `KeyEvent`(s) immediately,
    /// or delegate to `im_ctx.filter_keypress` (with optional physical fallback if unconsumed).
    pub fn begin_key_press(
        &mut self,
        window_id: u32,
        x11_keycode: u32,
        local_mods: LocalModifierState,
        map_ctrl_to_mac_cmd: bool,
    ) -> KeyPressPlan {
        if window_id == 0 {
            return KeyPressPlan::Ignore;
        }
        let evdev = x11_keycode.saturating_sub(8) as u16;
        let is_pure_mod = is_modifier_evdev(evdev);

        if self.mode == KeyboardInputMode::RawHardware {
            if is_pure_mod {
                return KeyPressPlan::Ignore;
            }
            let Some(cg) = x11_keycode_to_cg_keycode(x11_keycode) else {
                return KeyPressPlan::Ignore;
            };
            let final_mods = Self::compute_wire_mods(local_mods, map_ctrl_to_mac_cmd);
            return KeyPressPlan::SendPhysical(self.track_and_build_press(
                x11_keycode,
                window_id,
                cg,
                final_mods,
            ));
        }

        // SmartIme mode:
        // 1. Let pure modifier presses (`Shift`, `Ctrl`, `Alt`, `Super`) notify `GtkIMContext`
        //    (e.g. `Shift`-tap Chinese/English toggle in Fcitx5/IBus) without ever sending standalone
        //    modifier keycodes to the remote host.
        if is_pure_mod {
            return KeyPressPlan::FilterViaIme {
                fallback_candidate: None,
            };
        }

        // 2. Local `CapsLock` is already reflected in XKB/GDK character case for `SmartIme` commits;
        //    avoid sending standalone `CGKeyCode 57` which can unexpectedly toggle remote macOS IME.
        if is_lock_modifier_evdev(evdev) {
            return KeyPressPlan::Ignore;
        }

        let final_mods = Self::compute_wire_mods(local_mods, map_ctrl_to_mac_cmd);
        let has_shortcut_mod = (final_mods & (MOD_CMD | MOD_CTRL | MOD_ALT)) != 0;
        let cg_opt = x11_keycode_to_cg_keycode(x11_keycode);

        // 3. While actively composing IME preedit text, give `GtkIMContext` priority for candidate
        //    selection (`1..9`, `Space`), Pinyin editing (`Backspace`, `Arrows`), confirm (`Enter`),
        //    and cancel (`Esc`). Only retain a fallback candidate for modifier shortcuts (`Ctrl+C`, etc.).
        if self.is_preediting {
            let fallback_candidate = if has_shortcut_mod {
                cg_opt.map(|cg_keycode| FallbackKeyCandidate {
                    window_id,
                    cg_keycode,
                    modifiers: final_mods,
                })
            } else {
                None
            };
            return KeyPressPlan::FilterViaIme { fallback_candidate };
        }

        // 4. Outside preedit: shortcuts (`Ctrl/Alt/Super + Key`) and non-text control / navigation /
        //    function keys (`Enter`, `Tab`, `Backspace`, `Delete`, `Esc`, `Arrows`, `F1..F19`)
        //    bypass `GtkIMContext` completely so GTK never hijacks `Ctrl+Shift+U` or degrades `Enter`/`Tab`.
        if let Some(cg) = cg_opt {
            if has_shortcut_mod || is_non_text_control_cg_keycode(cg) {
                return KeyPressPlan::SendPhysical(self.track_and_build_press(
                    x11_keycode,
                    window_id,
                    cg,
                    final_mods,
                ));
            }
        }

        // 5. Printable / ordinary character key press: route through `GtkIMContext::filter_keypress`,
        //    retaining hardware fallback if the active IM context does not consume the event.
        let fallback_candidate = cg_opt.map(|cg_keycode| FallbackKeyCandidate {
            window_id,
            cg_keycode,
            modifiers: final_mods,
        });
        KeyPressPlan::FilterViaIme { fallback_candidate }
    }

    /// Phase 2 of `key-pressed`: called only when `KeyPressPlan::FilterViaIme` ran
    /// `im_ctx.filter_keypress`, it returned `false` (unconsumed), and `fallback_candidate` was `Some`.
    pub fn complete_unconsumed_ime_press(
        &mut self,
        x11_keycode: u32,
        candidate: FallbackKeyCandidate,
    ) -> Vec<KeyWireEvent> {
        self.track_and_build_press(
            x11_keycode,
            candidate.window_id,
            candidate.cg_keycode,
            candidate.modifiers,
        )
    }

    /// Handles `key-released`: emits a remote `is_down = false` **only** if `x11_keycode` was
    /// tracked as an active physical remote press, preventing orphan `KeyUp` events.
    pub fn begin_key_release(&mut self, x11_keycode: u32) -> KeyReleasePlan {
        if let Some(tracked) = self.active_keys.remove(&x11_keycode) {
            return KeyReleasePlan::SendPhysical(KeyWireEvent {
                window_id: tracked.window_id,
                cg_keycode: tracked.cg_keycode,
                is_down: false,
                is_repeat: false,
                modifiers: tracked.modifiers,
            });
        }
        if self.mode == KeyboardInputMode::SmartIme {
            KeyReleasePlan::FilterViaIme
        } else {
            KeyReleasePlan::Ignore
        }
    }

    /// Clears preedit state and releases all held physical keys when the canvas loses focus or closes.
    pub fn on_focus_lost(&mut self) -> Vec<KeyWireEvent> {
        self.is_preediting = false;
        self.drain_active_keys()
    }

    fn drain_active_keys(&mut self) -> Vec<KeyWireEvent> {
        let mut keys: Vec<(u32, TrackedKey)> = self.active_keys.drain().collect();
        keys.sort_unstable_by_key(|(kc, _)| *kc);
        keys.into_iter()
            .map(|(_, t)| KeyWireEvent {
                window_id: t.window_id,
                cg_keycode: t.cg_keycode,
                is_down: false,
                is_repeat: false,
                modifiers: t.modifiers,
            })
            .collect()
    }

    fn track_and_build_press(
        &mut self,
        x11_keycode: u32,
        window_id: u32,
        cg_keycode: u32,
        modifiers: u32,
    ) -> Vec<KeyWireEvent> {
        let mut out = Vec::with_capacity(2);
        if let Some(prev) = self.active_keys.get(&x11_keycode).copied() {
            if prev.window_id == window_id
                && prev.cg_keycode == cg_keycode
                && prev.modifiers == modifiers
            {
                // OS auto-repeat tick while key remains held with identical modifiers
                out.push(KeyWireEvent {
                    window_id,
                    cg_keycode,
                    is_down: true,
                    is_repeat: true,
                    modifiers,
                });
                return out;
            }
            // Modifier mask or target window changed mid-hold: release previous chord cleanly first
            out.push(KeyWireEvent {
                window_id: prev.window_id,
                cg_keycode: prev.cg_keycode,
                is_down: false,
                is_repeat: false,
                modifiers: prev.modifiers,
            });
        }
        self.active_keys.insert(
            x11_keycode,
            TrackedKey {
                window_id,
                cg_keycode,
                modifiers,
            },
        );
        out.push(KeyWireEvent {
            window_id,
            cg_keycode,
            is_down: true,
            is_repeat: false,
            modifiers,
        });
        out
    }

    fn compute_wire_mods(local: LocalModifierState, map_ctrl_to_mac_cmd: bool) -> u32 {
        build_client_modifiers(
            local.shift,
            local.ctrl,
            local.alt,
            local.super_meta,
            map_ctrl_to_mac_cmd,
        ) & WIRE_MOD_MASK
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const WIN_ID: u32 = 1001;
    // X11 keycodes = evdev + 8
    const X11_A: u32 = 30 + 8;
    const X11_C: u32 = 46 + 8;
    const X11_U: u32 = 22 + 8;
    const X11_W: u32 = 17 + 8;
    const X11_1: u32 = 2 + 8;
    const X11_ENTER: u32 = 28 + 8;
    const X11_BACKSPACE: u32 = 14 + 8;
    const X11_ESC: u32 = 1 + 8;
    const X11_LEFT: u32 = 105 + 8;
    const X11_SPACE: u32 = 57 + 8;
    const X11_LSHIFT: u32 = 42 + 8;
    const X11_LCTRL: u32 = 29 + 8;
    const X11_CAPSLOCK: u32 = 58 + 8;

    fn no_mods() -> LocalModifierState {
        LocalModifierState {
            shift: false,
            ctrl: false,
            alt: false,
            super_meta: false,
        }
    }

    #[test]
    fn issue_49_single_ascii_consumed_by_gtk_im_commits_once_without_orphan_keyup() {
        let mut router = KeyInputRouter::new(KeyboardInputMode::SmartIme);

        // 1. User presses physical 'a' on KDE Wayland / X11
        let plan = router.begin_key_press(WIN_ID, X11_A, no_mods(), true);
        assert!(
            matches!(plan, KeyPressPlan::FilterViaIme { fallback_candidate: Some(_) }),
            "printable key must route through FilterViaIme with physical fallback"
        );

        // 2. GTK4 IMContext consumes KeyPress ('filter_keypress' == true) and emits 'commit("a")'
        let committed = router.sanitize_ime_commit("a");
        assert_eq!(committed.as_deref(), Some("a"), "single-char ASCII commit must NOT be dropped");
        assert_eq!(router.active_key_count(), 0, "IME-consumed key must not be tracked as held physical key");

        // 3. User releases physical 'a' -> GtkIMContextSimple returns false, router must NOT emit orphan KeyUp
        let rel = router.begin_key_release(X11_A);
        assert_eq!(rel, KeyReleasePlan::FilterViaIme);
    }

    #[test]
    fn unconsumed_printable_key_falls_back_to_physical_key_and_pairs_release() {
        let mut router = KeyInputRouter::new(KeyboardInputMode::SmartIme);

        let plan = router.begin_key_press(WIN_ID, X11_A, no_mods(), true);
        let KeyPressPlan::FilterViaIme {
            fallback_candidate: Some(cand),
        } = plan
        else {
            panic!("expected FilterViaIme with fallback candidate");
        };

        // Simulate minimal IM context returning false (unconsumed)
        let down_evts = router.complete_unconsumed_ime_press(X11_A, cand);
        assert_eq!(
            down_evts,
            vec![KeyWireEvent {
                window_id: WIN_ID,
                cg_keycode: 0, // kVK_ANSI_A
                is_down: true,
                is_repeat: false,
                modifiers: 0,
            }]
        );
        assert_eq!(router.active_key_count(), 1);

        let rel = router.begin_key_release(X11_A);
        assert_eq!(
            rel,
            KeyReleasePlan::SendPhysical(KeyWireEvent {
                window_id: WIN_ID,
                cg_keycode: 0,
                is_down: false,
                is_repeat: false,
                modifiers: 0,
            })
        );
        assert_eq!(router.active_key_count(), 0);
    }

    #[test]
    fn ctrl_shortcuts_and_ctrl_shift_u_bypass_im_and_replay_down_modifiers_on_release() {
        let mut router = KeyInputRouter::new(KeyboardInputMode::SmartIme);

        // Ctrl+C when controlling macOS -> MOD_CMD + CGKeyCode 8 (C), bypassing IMContext
        let ctrl_mod = LocalModifierState {
            ctrl: true,
            ..no_mods()
        };
        let plan = router.begin_key_press(WIN_ID, X11_C, ctrl_mod, true);
        assert_eq!(
            plan,
            KeyPressPlan::SendPhysical(vec![KeyWireEvent {
                window_id: WIN_ID,
                cg_keycode: 8,
                is_down: true,
                is_repeat: false,
                modifiers: MOD_CMD,
            }])
        );

        // Even if user lifts Ctrl BEFORE lifting C, KeyRelease(C) replays MOD_CMD cleanly
        let rel_ctrl = router.begin_key_release(X11_LCTRL);
        assert_eq!(rel_ctrl, KeyReleasePlan::FilterViaIme);
        let rel_c = router.begin_key_release(X11_C);
        assert_eq!(
            rel_c,
            KeyReleasePlan::SendPhysical(KeyWireEvent {
                window_id: WIN_ID,
                cg_keycode: 8,
                is_down: false,
                is_repeat: false,
                modifiers: MOD_CMD,
            })
        );

        // Ctrl+Shift+U bypasses GtkIMContextSimple's hardcoded Unicode hex mode!
        let ctrl_shift = LocalModifierState {
            ctrl: true,
            shift: true,
            ..no_mods()
        };
        let plan_u = router.begin_key_press(WIN_ID, X11_U, ctrl_shift, true);
        assert_eq!(
            plan_u,
            KeyPressPlan::SendPhysical(vec![KeyWireEvent {
                window_id: WIN_ID,
                cg_keycode: 32, // kVK_ANSI_U
                is_down: true,
                is_repeat: false,
                modifiers: MOD_CMD | MOD_SHIFT,
            }])
        );
    }

    #[test]
    fn control_and_navigation_keys_bypass_im_outside_preedit_with_auto_repeat() {
        let mut router = KeyInputRouter::new(KeyboardInputMode::SmartIme);

        for (x11_kc, expected_cg) in [
            (X11_ENTER, 36),
            (X11_BACKSPACE, 51),
            (X11_ESC, 53),
            (X11_LEFT, 123),
        ] {
            let p1 = router.begin_key_press(WIN_ID, x11_kc, no_mods(), true);
            assert_eq!(
                p1,
                KeyPressPlan::SendPhysical(vec![KeyWireEvent {
                    window_id: WIN_ID,
                    cg_keycode: expected_cg,
                    is_down: true,
                    is_repeat: false,
                    modifiers: 0,
                }])
            );
            // Second press while held -> is_repeat: true
            let p2 = router.begin_key_press(WIN_ID, x11_kc, no_mods(), true);
            assert_eq!(
                p2,
                KeyPressPlan::SendPhysical(vec![KeyWireEvent {
                    window_id: WIN_ID,
                    cg_keycode: expected_cg,
                    is_down: true,
                    is_repeat: true,
                    modifiers: 0,
                }])
            );
            let rel = router.begin_key_release(x11_kc);
            assert_eq!(
                rel,
                KeyReleasePlan::SendPhysical(KeyWireEvent {
                    window_id: WIN_ID,
                    cg_keycode: expected_cg,
                    is_down: false,
                    is_repeat: false,
                    modifiers: 0,
                })
            );
        }
    }

    #[test]
    fn cjk_preedit_intercepts_backspace_enter_digits_space_without_leaking_to_remote() {
        let mut router = KeyInputRouter::new(KeyboardInputMode::SmartIme);

        // Start Chinese Pinyin preedit ("nihao")
        router.set_preediting(true);
        assert!(router.is_preediting());

        // While preediting, Backspace / Enter / Esc / '1' / Space all go to IM with NO remote fallback leak
        for kc in [X11_BACKSPACE, X11_ENTER, X11_ESC, X11_1, X11_SPACE] {
            let plan = router.begin_key_press(WIN_ID, kc, no_mods(), true);
            assert_eq!(
                plan,
                KeyPressPlan::FilterViaIme {
                    fallback_candidate: None
                },
                "keycode {kc} during preedit must not leak physical fallback to remote"
            );
        }

        // Candidate committed -> "你好", preedit ends
        assert_eq!(router.sanitize_ime_commit("你好").as_deref(), Some("你好"));
        router.set_preediting(false);

        // Next Enter outside preedit goes straight to remote as CGKeyCode 36
        assert_eq!(
            router.begin_key_press(WIN_ID, X11_ENTER, no_mods(), true),
            KeyPressPlan::SendPhysical(vec![KeyWireEvent {
                window_id: WIN_ID,
                cg_keycode: 36,
                is_down: true,
                is_repeat: false,
                modifiers: 0,
            }])
        );
    }

    #[test]
    fn pure_shift_tap_notifies_im_without_wire_spam_and_capslock_is_ignored_in_smart_ime() {
        let mut router = KeyInputRouter::new(KeyboardInputMode::SmartIme);

        assert_eq!(
            router.begin_key_press(WIN_ID, X11_LSHIFT, no_mods(), true),
            KeyPressPlan::FilterViaIme {
                fallback_candidate: None
            }
        );
        assert_eq!(router.begin_key_release(X11_LSHIFT), KeyReleasePlan::FilterViaIme);
        assert_eq!(
            router.begin_key_press(WIN_ID, X11_CAPSLOCK, no_mods(), true),
            KeyPressPlan::Ignore
        );
    }

    #[test]
    fn sanitize_ime_commit_strips_control_chars_but_keeps_ascii_space_cjk_and_emoji() {
        let router = KeyInputRouter::new(KeyboardInputMode::SmartIme);
        assert_eq!(router.sanitize_ime_commit("\r\n\t\x08\x7f"), None);
        assert_eq!(router.sanitize_ime_commit(" "), Some(" ".to_string()));
        assert_eq!(router.sanitize_ime_commit("A"), Some("A".to_string()));
        assert_eq!(router.sanitize_ime_commit("é€"), Some("é€".to_string()));
        assert_eq!(router.sanitize_ime_commit("你好👨‍💻"), Some("你好👨‍💻".to_string()));
    }

    #[test]
    fn raw_hardware_mode_forwards_wasd_hold_and_ignores_ime_commits() {
        let mut router = KeyInputRouter::new(KeyboardInputMode::RawHardware);

        assert_eq!(router.sanitize_ime_commit("a"), None);
        assert_eq!(router.begin_key_press(WIN_ID, X11_LSHIFT, no_mods(), true), KeyPressPlan::Ignore);

        let p1 = router.begin_key_press(WIN_ID, X11_W, no_mods(), true);
        assert_eq!(
            p1,
            KeyPressPlan::SendPhysical(vec![KeyWireEvent {
                window_id: WIN_ID,
                cg_keycode: 13, // kVK_ANSI_W
                is_down: true,
                is_repeat: false,
                modifiers: 0,
            }])
        );
        let p2 = router.begin_key_press(WIN_ID, X11_W, no_mods(), true);
        assert_eq!(
            p2,
            KeyPressPlan::SendPhysical(vec![KeyWireEvent {
                window_id: WIN_ID,
                cg_keycode: 13,
                is_down: true,
                is_repeat: true,
                modifiers: 0,
            }])
        );

        // Switching mode mid-hold releases held 'W' immediately
        let released = router.set_mode(KeyboardInputMode::SmartIme);
        assert_eq!(
            released,
            vec![KeyWireEvent {
                window_id: WIN_ID,
                cg_keycode: 13,
                is_down: false,
                is_repeat: false,
                modifiers: 0,
            }]
        );
        assert_eq!(router.active_key_count(), 0);
    }

    #[test]
    fn focus_loss_resets_stuck_preedit_and_releases_all_held_keys() {
        let mut router = KeyInputRouter::new(KeyboardInputMode::SmartIme);
        let _ = router.begin_key_press(WIN_ID, X11_LEFT, no_mods(), true);
        router.set_preediting(true);

        let drained = router.on_focus_lost();
        assert!(!router.is_preediting());
        assert_eq!(router.active_key_count(), 0);
        assert_eq!(
            drained,
            vec![KeyWireEvent {
                window_id: WIN_ID,
                cg_keycode: 123,
                is_down: false,
                is_repeat: false,
                modifiers: 0,
            }]
        );
    }
}
