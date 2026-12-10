fn main() -> Result<(), Box<dyn std::error::Error>> {
    let protoc = protoc_bin_vendored::protoc_bin_path()?;
    std::env::set_var("PROTOC", protoc);

    println!("cargo:rerun-if-changed=../../proto/openuu.proto");
    prost_build::Config::new()
        .compile_protos(&["../../proto/openuu.proto"], &["../../proto"])?;

    embed_windows_version_info();
    Ok(())
}

fn embed_windows_version_info() {
    if std::env::var("CARGO_CFG_TARGET_OS").as_deref() != Ok("windows") {
        return;
    }
    let out_dir = match std::env::var("OUT_DIR") {
        Ok(v) => std::path::PathBuf::from(v),
        Err(_) => return,
    };
    let ver = std::env::var("CARGO_PKG_VERSION").unwrap_or_else(|_| "0.0.0".to_string());
    let parts: Vec<u16> = ver
        .split(['.', '-'])
        .take(3)
        .filter_map(|p| p.parse::<u16>().ok())
        .collect();
    let (maj, min, pat) = (
        parts.first().copied().unwrap_or(0),
        parts.get(1).copied().unwrap_or(0),
        parts.get(2).copied().unwrap_or(0),
    );
    let rc_content = format!(
        r#"1 VERSIONINFO
FILEVERSION {maj},{min},{pat},0
PRODUCTVERSION {maj},{min},{pat},0
FILEFLAGSMASK 0x3fL
FILEFLAGS 0x0L
FILEOS 0x40004L
FILETYPE 0x2L
FILESUBTYPE 0x0L
BEGIN
    BLOCK "StringFileInfo"
    BEGIN
        BLOCK "040904b0"
        BEGIN
            VALUE "CompanyName", "OpenUU\0"
            VALUE "FileDescription", "OpenUU Core Transport Library\0"
            VALUE "FileVersion", "{maj}.{min}.{pat}.0\0"
            VALUE "InternalName", "openuu_core.dll\0"
            VALUE "OriginalFilename", "openuu_core.dll\0"
            VALUE "ProductName", "OpenUU\0"
            VALUE "ProductVersion", "{maj}.{min}.{pat}.0\0"
        END
    END
    BLOCK "VarFileInfo"
    BEGIN
        VALUE "Translation", 0x0409, 1200
    END
END
"#
    );
    let rc_path = out_dir.join("openuu_core.rc");
    let res_path = out_dir.join("openuu_core.res");
    if std::fs::write(&rc_path, rc_content).is_err() {
        return;
    }

    let ok = std::process::Command::new("rc.exe")
        .args(["/nologo", "/fo"])
        .arg(&res_path)
        .arg(&rc_path)
        .status()
        .map(|s| s.success())
        .unwrap_or(false);

    if ok && res_path.exists() {
        println!("cargo:rustc-link-arg-cdylib={}", res_path.display());
    }
}
