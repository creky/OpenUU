import { KeyCode } from '@kit.InputKit';

export const WIRE_MOD_SHIFT: number = 1;
export const WIRE_MOD_CTRL: number = 2;
export const WIRE_MOD_ALT: number = 4;
export const WIRE_MOD_CMD: number = 8;

// macOS CGKeyCode constants used across OpenUU wire protocol
export const CG_KEY_A: number = 0;
export const CG_KEY_S: number = 1;
export const CG_KEY_D: number = 2;
export const CG_KEY_F: number = 3;
export const CG_KEY_H: number = 4;
export const CG_KEY_G: number = 5;
export const CG_KEY_Z: number = 6;
export const CG_KEY_X: number = 7;
export const CG_KEY_C: number = 8;
export const CG_KEY_V: number = 9;
export const CG_KEY_W: number = 13;
export const CG_KEY_RETURN: number = 36;
export const CG_KEY_TAB: number = 48;
export const CG_KEY_SPACE: number = 49;
export const CG_KEY_BACKSPACE: number = 51;
export const CG_KEY_ESCAPE: number = 53;
export const CG_KEY_LEFT: number = 123;
export const CG_KEY_RIGHT: number = 124;
export const CG_KEY_DOWN: number = 125;
export const CG_KEY_UP: number = 126;

const OHOS_TO_CG_MAP: Map<number, number> = buildKeyCodeMap();

function buildKeyCodeMap(): Map<number, number> {
  const m = new Map<number, number>();
  // Digits 0..9
  m.set(KeyCode.KEYCODE_0, 29);
  m.set(KeyCode.KEYCODE_1, 18);
  m.set(KeyCode.KEYCODE_2, 19);
  m.set(KeyCode.KEYCODE_3, 20);
  m.set(KeyCode.KEYCODE_4, 21);
  m.set(KeyCode.KEYCODE_5, 23);
  m.set(KeyCode.KEYCODE_6, 22);
  m.set(KeyCode.KEYCODE_7, 26);
  m.set(KeyCode.KEYCODE_8, 28);
  m.set(KeyCode.KEYCODE_9, 25);

  // Letters A..Z
  m.set(KeyCode.KEYCODE_A, 0);
  m.set(KeyCode.KEYCODE_B, 11);
  m.set(KeyCode.KEYCODE_C, 8);
  m.set(KeyCode.KEYCODE_D, 2);
  m.set(KeyCode.KEYCODE_E, 14);
  m.set(KeyCode.KEYCODE_F, 3);
  m.set(KeyCode.KEYCODE_G, 5);
  m.set(KeyCode.KEYCODE_H, 4);
  m.set(KeyCode.KEYCODE_I, 34);
  m.set(KeyCode.KEYCODE_J, 38);
  m.set(KeyCode.KEYCODE_K, 40);
  m.set(KeyCode.KEYCODE_L, 37);
  m.set(KeyCode.KEYCODE_M, 46);
  m.set(KeyCode.KEYCODE_N, 45);
  m.set(KeyCode.KEYCODE_O, 31);
  m.set(KeyCode.KEYCODE_P, 35);
  m.set(KeyCode.KEYCODE_Q, 12);
  m.set(KeyCode.KEYCODE_R, 15);
  m.set(KeyCode.KEYCODE_S, 1);
  m.set(KeyCode.KEYCODE_T, 17);
  m.set(KeyCode.KEYCODE_U, 32);
  m.set(KeyCode.KEYCODE_V, 9);
  m.set(KeyCode.KEYCODE_W, 13);
  m.set(KeyCode.KEYCODE_X, 7);
  m.set(KeyCode.KEYCODE_Y, 16);
  m.set(KeyCode.KEYCODE_Z, 6);

  // Editing, punctuation & navigation
  m.set(KeyCode.KEYCODE_ESCAPE, 53);
  m.set(KeyCode.KEYCODE_TAB, 48);
  m.set(KeyCode.KEYCODE_SPACE, 49);
  m.set(KeyCode.KEYCODE_ENTER, 36);
  m.set(KeyCode.KEYCODE_DEL, 51);
  m.set(KeyCode.KEYCODE_FORWARD_DEL, 117);
  m.set(KeyCode.KEYCODE_GRAVE, 50);
  m.set(KeyCode.KEYCODE_MINUS, 27);
  m.set(KeyCode.KEYCODE_EQUALS, 24);
  m.set(KeyCode.KEYCODE_LEFT_BRACKET, 33);
  m.set(KeyCode.KEYCODE_RIGHT_BRACKET, 30);
  m.set(KeyCode.KEYCODE_BACKSLASH, 42);
  m.set(KeyCode.KEYCODE_SEMICOLON, 41);
  m.set(KeyCode.KEYCODE_APOSTROPHE, 39);
  m.set(KeyCode.KEYCODE_COMMA, 43);
  m.set(KeyCode.KEYCODE_PERIOD, 47);
  m.set(KeyCode.KEYCODE_SLASH, 44);
  m.set(KeyCode.KEYCODE_CAPS_LOCK, 57);

  m.set(KeyCode.KEYCODE_DPAD_UP, 126);
  m.set(KeyCode.KEYCODE_DPAD_DOWN, 125);
  m.set(KeyCode.KEYCODE_DPAD_LEFT, 123);
  m.set(KeyCode.KEYCODE_DPAD_RIGHT, 124);
  m.set(KeyCode.KEYCODE_PAGE_UP, 116);
  m.set(KeyCode.KEYCODE_PAGE_DOWN, 121);
  m.set(KeyCode.KEYCODE_MOVE_HOME, 115);
  m.set(KeyCode.KEYCODE_MOVE_END, 119);

  // Modifiers
  m.set(KeyCode.KEYCODE_SHIFT_LEFT, 56);
  m.set(KeyCode.KEYCODE_SHIFT_RIGHT, 60);
  m.set(KeyCode.KEYCODE_CTRL_LEFT, 59);
  m.set(KeyCode.KEYCODE_CTRL_RIGHT, 62);
  m.set(KeyCode.KEYCODE_ALT_LEFT, 58);
  m.set(KeyCode.KEYCODE_ALT_RIGHT, 61);
  m.set(KeyCode.KEYCODE_META_LEFT, 55);
  m.set(KeyCode.KEYCODE_META_RIGHT, 54);

  // Function keys F1..F12
  m.set(KeyCode.KEYCODE_F1, 122);
  m.set(KeyCode.KEYCODE_F2, 120);
  m.set(KeyCode.KEYCODE_F3, 99);
  m.set(KeyCode.KEYCODE_F4, 118);
  m.set(KeyCode.KEYCODE_F5, 96);
  m.set(KeyCode.KEYCODE_F6, 97);
  m.set(KeyCode.KEYCODE_F7, 98);
  m.set(KeyCode.KEYCODE_F8, 100);
  m.set(KeyCode.KEYCODE_F9, 101);
  m.set(KeyCode.KEYCODE_F10, 109);
  m.set(KeyCode.KEYCODE_F11, 103);
  m.set(KeyCode.KEYCODE_F12, 111);

  // Numeric keypad
  m.set(KeyCode.KEYCODE_NUM_LOCK, 71);
  m.set(KeyCode.KEYCODE_NUMPAD_0, 82);
  m.set(KeyCode.KEYCODE_NUMPAD_1, 83);
  m.set(KeyCode.KEYCODE_NUMPAD_2, 84);
  m.set(KeyCode.KEYCODE_NUMPAD_3, 85);
  m.set(KeyCode.KEYCODE_NUMPAD_4, 86);
  m.set(KeyCode.KEYCODE_NUMPAD_5, 87);
  m.set(KeyCode.KEYCODE_NUMPAD_6, 88);
  m.set(KeyCode.KEYCODE_NUMPAD_7, 89);
  m.set(KeyCode.KEYCODE_NUMPAD_8, 91);
  m.set(KeyCode.KEYCODE_NUMPAD_9, 92);
  m.set(KeyCode.KEYCODE_NUMPAD_DIVIDE, 75);
  m.set(KeyCode.KEYCODE_NUMPAD_MULTIPLY, 67);
  m.set(KeyCode.KEYCODE_NUMPAD_SUBTRACT, 78);
  m.set(KeyCode.KEYCODE_NUMPAD_ADD, 69);
  m.set(KeyCode.KEYCODE_NUMPAD_DOT, 65);
  m.set(KeyCode.KEYCODE_NUMPAD_ENTER, 76);
  m.set(KeyCode.KEYCODE_NUMPAD_EQUALS, 81);
  return m;
}

export function ohosKeyCodeToCg(ohosCode: number): number {
  const mapped = OHOS_TO_CG_MAP.get(ohosCode);
  return mapped !== undefined ? mapped : -1;
}

export function buildWireModifiers(
  shift: boolean,
  ctrl: boolean,
  alt: boolean,
  meta: boolean,
  peerIsMac: boolean,
  mapCtrlToMacCmd: boolean
): number {
  let mask: number = 0;
  if (shift) mask |= WIRE_MOD_SHIFT;
  if (alt) mask |= WIRE_MOD_ALT;
  if (peerIsMac && mapCtrlToMacCmd) {
    if (ctrl) mask |= WIRE_MOD_CMD;
    if (meta) mask |= WIRE_MOD_CTRL;
  } else {
    if (ctrl) mask |= WIRE_MOD_CTRL;
    if (meta) mask |= WIRE_MOD_CMD;
  }
  return mask;
}
