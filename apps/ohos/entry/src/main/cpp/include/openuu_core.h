#ifndef OPENUU_CORE_H
#define OPENUU_CORE_H

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct OpenUURuntime OpenUURuntime;

typedef void (*OpenUUControlCallback)(void *user_ctx, const char *event_json);

typedef void (*OpenUUVideoCallback)(
    void *user_ctx,
    uint8_t codec,
    uint8_t flags,
    uint32_t window_id,
    uint64_t timestamp_us,
    uint16_t width,
    uint16_t height,
    const uint8_t *data,
    size_t data_len
);

typedef void (*OpenUUStatusCallback)(void *user_ctx, const char *status);

typedef void (*OpenUUAudioCallback)(
    void *user_ctx,
    uint8_t codec,
    uint8_t flags,
    uint8_t channels,
    uint32_t sample_rate,
    uint64_t timestamp_us,
    const uint8_t *data,
    size_t data_len
);

int32_t openuu_set_app_dirs(const char *config_dir, const char *cache_dir);

OpenUURuntime *openuu_runtime_create(const char *device_name);

OpenUURuntime *openuu_runtime_create_with_dir(const char *device_name, const char *config_dir);

void openuu_runtime_destroy(OpenUURuntime *rt);

int32_t openuu_start_discovery(OpenUURuntime *rt);

char *openuu_list_peers_json(OpenUURuntime *rt);

int32_t openuu_connect_smart(
    OpenUURuntime *rt,
    const char *target,
    uint16_t default_port,
    const char *pin,
    OpenUUControlCallback on_control,
    OpenUUVideoCallback on_video,
    OpenUUStatusCallback on_status,
    void *user_ctx
);

void openuu_notify_network_change(OpenUURuntime *rt);

char *openuu_get_identity_json(OpenUURuntime *rt);

int32_t openuu_set_wan_config_json(OpenUURuntime *rt, const char *wan_json);

int32_t openuu_remove_trusted_peer(OpenUURuntime *rt, const char *device_id);

char *openuu_generate_access_code(bool strong_alphanumeric);

int32_t openuu_probe_devices_online(
    OpenUURuntime *rt,
    const char *queries_json,
    OpenUUStatusCallback on_result,
    void *user_ctx
);

void openuu_disconnect(OpenUURuntime *rt);

int32_t openuu_diagnose_active_session(
    OpenUURuntime *rt,
    OpenUUStatusCallback on_progress,
    OpenUUStatusCallback on_result,
    void *user_ctx
);

int32_t openuu_diagnose_target(
    OpenUURuntime *rt,
    const char *target,
    uint16_t default_port,
    const char *pin,
    OpenUUStatusCallback on_progress,
    OpenUUStatusCallback on_result,
    void *user_ctx
);

void openuu_cancel_diagnosis(OpenUURuntime *rt);

int32_t openuu_set_audio_callback(
    OpenUURuntime *rt,
    OpenUUAudioCallback on_audio,
    void *user_ctx
);

int32_t openuu_send_audio_control(
    OpenUURuntime *rt,
    bool enabled,
    bool mute_host
);

int32_t openuu_send_stream_quality(
    OpenUURuntime *rt,
    uint32_t quality_mode,
    uint32_t max_long_edge,
    uint32_t max_fps,
    uint32_t max_bitrate_kbps,
    bool prefer_hevc,
    bool hevc_unsupported
);

int32_t openuu_send_mouse_event(
    OpenUURuntime *rt,
    uint32_t window_id,
    float x,
    float y,
    uint8_t event_type,
    uint32_t button,
    uint32_t click_count,
    uint32_t modifiers
);

int32_t openuu_send_scroll_event(
    OpenUURuntime *rt,
    uint32_t window_id,
    float x,
    float y,
    float delta_x,
    float delta_y,
    bool is_continuous,
    uint32_t modifiers
);

int32_t openuu_send_scroll_event_phased(
    OpenUURuntime *rt,
    uint32_t window_id,
    float x,
    float y,
    float delta_x,
    float delta_y,
    bool is_continuous,
    uint32_t modifiers,
    uint32_t scroll_phase,
    uint32_t momentum_phase
);

int32_t openuu_send_key_event(
    OpenUURuntime *rt,
    uint32_t window_id,
    uint32_t key_code,
    bool is_down,
    bool is_repeat,
    uint32_t modifiers
);

int32_t openuu_send_text_commit(
    OpenUURuntime *rt,
    uint32_t window_id,
    const char *utf8_text
);

int32_t openuu_request_keyframe(OpenUURuntime *rt, uint32_t window_id);

int32_t openuu_send_resize_window(
    OpenUURuntime *rt,
    uint32_t window_id,
    float width,
    float height
);

int32_t openuu_send_clipboard_text(
    OpenUURuntime *rt,
    const char *content_hash,
    const char *utf8_text
);

int32_t openuu_send_clipboard_image(
    OpenUURuntime *rt,
    const char *content_hash,
    const char *mime_type,
    const uint8_t *image_data,
    size_t image_len
);

int32_t openuu_send_file_blob(
    OpenUURuntime *rt,
    uint32_t window_id,
    float x,
    float y,
    const char *blob_id,
    const char *filename,
    const char *local_path
);

int32_t openuu_cancel_file_blob(const char *blob_id);

int32_t openuu_request_app_list(OpenUURuntime *rt);

int32_t openuu_request_app_list_ex(OpenUURuntime *rt, bool include_installed);

int32_t openuu_send_mobile_viewport(
    OpenUURuntime *rt,
    bool enabled,
    float canvas_width_pt,
    float canvas_height_pt,
    float device_pixel_ratio,
    uint32_t preferred_base_width,
    const char *device_kind,
    uint32_t target_window_id,
    int32_t font_zoom_delta,
    bool has_default_zoom_override,
    int32_t default_zoom_steps,
    uint32_t height_overflow_policy,
    bool defer_restore_until_disconnect,
    bool has_disconnect_grace_override,
    uint32_t disconnect_grace_secs,
    bool force_restore_all
);

int32_t openuu_send_app_action(
    OpenUURuntime *rt,
    int32_t action,
    const char *bundle_id,
    uint32_t pid,
    uint32_t window_id
);

int32_t openuu_start_remote_session(
    OpenUURuntime *rt,
    const char *bundle_id,
    uint32_t window_id
);

int32_t openuu_stop_remote_session(
    OpenUURuntime *rt,
    uint32_t window_id
);

int32_t openuu_send_host_screen_power_req(
    OpenUURuntime *rt,
    bool screen_off
);

char *openuu_get_core_version(void);

int32_t openuu_check_update_channel(
    OpenUURuntime *rt,
    const char *current_version,
    const char *platform,
    const char *arch,
    const char *channel,
    OpenUUStatusCallback on_result,
    void *user_ctx
);

void openuu_free_string(char *ptr);

#ifdef __cplusplus
}
#endif

#endif // OPENUU_CORE_H
