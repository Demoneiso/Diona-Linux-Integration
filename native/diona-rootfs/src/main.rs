use anyhow::{anyhow, bail, Context, Result};
use flate2::read::GzDecoder;
use sha2::{Digest, Sha256};
use std::env;
use std::fs::{self, File, OpenOptions};
use std::io::{BufReader, Read, Write};
use std::os::unix::ffi::OsStrExt;
use std::os::unix::fs::PermissionsExt;
use std::path::{Component, Path, PathBuf};
use tar::{Archive, EntryType};

const STATE_DIR: &str = "/data/adb/diona-linux";
const MAX_COMPRESSED_BYTES: u64 = 1024 * 1024 * 1024;
const MAX_EXPANDED_BYTES: u64 = 3 * 1024 * 1024 * 1024;
const MAX_ENTRIES: usize = 250_000;

struct InstallLock(PathBuf);

impl Drop for InstallLock {
    fn drop(&mut self) {
        let _ = fs::remove_file(&self.0);
    }
}

fn main() {
    if let Err(error) = run() {
        eprintln!("diona-rootfs: {error:#}");
        std::process::exit(1);
    }
}

fn run() -> Result<()> {
    ensure_root()?;
    let args: Vec<String> = env::args().skip(1).collect();
    match args.first().map(String::as_str) {
        Some("install") if args.len() == 3 => install(Path::new(&args[1]), &args[2]),
        Some("status") if args.len() == 1 => status(),
        Some("--help") | Some("-h") | None => {
            println!("Usage:\n  diona-rootfs install <rootfs.tar.gz> <sha256>\n  diona-rootfs status");
            Ok(())
        }
        _ => bail!("invalid arguments; use --help"),
    }
}

fn ensure_root() -> Result<()> {
    if unsafe { libc::geteuid() } != 0 {
        bail!("root is required");
    }
    Ok(())
}

fn state_dir() -> PathBuf {
    PathBuf::from(STATE_DIR)
}

fn acquire_lock(state: &Path) -> Result<InstallLock> {
    let path = state.join(".rootfs-install.lock");
    let mut file = OpenOptions::new()
        .write(true)
        .create_new(true)
        .open(&path)
        .with_context(|| format!("another install may be running (lock: {})", path.display()))?;
    writeln!(file, "pid={}", std::process::id())?;
    file.sync_all()?;
    Ok(InstallLock(path))
}

fn sha256_file(path: &Path) -> Result<String> {
    let file = File::open(path).with_context(|| format!("cannot open {}", path.display()))?;
    let mut reader = BufReader::new(file);
    let mut hasher = Sha256::new();
    let mut buffer = [0u8; 64 * 1024];
    let mut total = 0u64;
    loop {
        let count = reader.read(&mut buffer)?;
        if count == 0 {
            break;
        }
        total = total
            .checked_add(count as u64)
            .ok_or_else(|| anyhow!("archive size overflow"))?;
        if total > MAX_COMPRESSED_BYTES {
            bail!("compressed rootfs archive exceeds 1 GiB limit");
        }
        hasher.update(&buffer[..count]);
    }
    Ok(hex::encode(hasher.finalize()))
}

fn install(archive_path: &Path, expected_sha256: &str) -> Result<()> {
    if expected_sha256.len() != 64 || !expected_sha256.bytes().all(|b| b.is_ascii_hexdigit()) {
        bail!("expected SHA-256 must be 64 hexadecimal characters");
    }
    let actual = sha256_file(archive_path)?;
    if !actual.eq_ignore_ascii_case(expected_sha256) {
        bail!("SHA-256 mismatch: expected {expected_sha256}, got {actual}");
    }

    let state = state_dir();
    fs::create_dir_all(&state)?;
    fs::set_permissions(&state, fs::Permissions::from_mode(0o700))?;
    let _lock = acquire_lock(&state)?;

    recover_interrupted_swap(&state)?;
    let staging = state.join("rootfs.staging");
    if staging.exists() {
        fs::remove_dir_all(&staging).context("cannot remove stale staging rootfs")?;
    }
    fs::create_dir(&staging)?;
    fs::set_permissions(&staging, fs::Permissions::from_mode(0o700))?;

    let extraction = extract_rootfs(archive_path, &staging)
        .and_then(|_| verify_rootfs(&staging));
    if let Err(error) = extraction {
        let _ = fs::remove_dir_all(&staging);
        return Err(error).context("rootfs extraction/verification failed");
    }

    swap_rootfs(&state, &staging)?;
    println!("Installed Debian ARM64 rootfs at {}", state.join("rootfs").display());
    Ok(())
}

fn recover_interrupted_swap(state: &Path) -> Result<()> {
    let current = state.join("rootfs");
    let backup = state.join("rootfs.backup");
    if !current.exists() && backup.exists() {
        fs::rename(&backup, &current).context("cannot restore previous rootfs backup")?;
    } else if current.exists() && backup.exists() {
        fs::remove_dir_all(&backup).context("cannot remove obsolete rootfs backup")?;
    }
    Ok(())
}

fn swap_rootfs(state: &Path, staging: &Path) -> Result<()> {
    let current = state.join("rootfs");
    let backup = state.join("rootfs.backup");
    let had_current = current.exists();

    if backup.exists() {
        fs::remove_dir_all(&backup).context("cannot clear previous rootfs backup")?;
    }
    if had_current {
        fs::rename(&current, &backup).context("cannot move current rootfs to backup")?;
    }
    if let Err(error) = fs::rename(staging, &current) {
        if had_current {
            let _ = fs::rename(&backup, &current);
        }
        return Err(error).context("cannot activate new rootfs");
    }
    File::open(state)?.sync_all()?;
    if had_current {
        fs::remove_dir_all(&backup).context("new rootfs active, but old backup could not be removed")?;
    }
    Ok(())
}

fn extract_rootfs(archive_path: &Path, destination: &Path) -> Result<()> {
    let file = File::open(archive_path)?;
    let decoder = GzDecoder::new(BufReader::new(file));
    let mut archive = Archive::new(decoder);
    archive.set_preserve_permissions(true);
    archive.set_preserve_ownerships(false);
    archive.set_unpack_xattrs(false);
    archive.set_overwrite(false);

    let mut total_size = 0u64;
    let mut entry_count = 0usize;
    let entries = archive.entries().context("invalid tar stream")?;
    for entry_result in entries {
        let mut entry = entry_result.context("invalid tar entry")?;
        entry_count += 1;
        if entry_count > MAX_ENTRIES {
            bail!("rootfs archive contains too many entries");
        }

        let path = entry.path().context("invalid archive path")?.into_owned();
        validate_archive_path(&path)?;
        let size = entry.size();
        total_size = total_size
            .checked_add(size)
            .ok_or_else(|| anyhow!("expanded archive size overflow"))?;
        if total_size > MAX_EXPANDED_BYTES {
            bail!("expanded rootfs exceeds 3 GiB limit");
        }

        let kind: EntryType = entry.header().entry_type();
        let supported = kind.is_file()
            || kind.is_dir()
            || kind.is_symlink()
            || kind.is_hard_link()
            || kind.is_contiguous()
            || kind.is_gnu_longname()
            || kind.is_gnu_longlink()
            || kind.is_pax_local_extensions()
            || kind.is_pax_global_extensions();
        if !supported {
            bail!("unsupported tar entry type {:?} at {}", kind, path.display());
        }

        let unpacked = entry
            .unpack_in(destination)
            .with_context(|| format!("cannot extract {}", path.display()))?;
        if !unpacked {
            bail!("archive entry escapes destination: {}", path.display());
        }
    }
    fs::set_permissions(destination, fs::Permissions::from_mode(0o755))?;
    Ok(())
}

fn validate_archive_path(path: &Path) -> Result<()> {
    if path.as_os_str().as_bytes().contains(&0) {
        bail!("NUL byte in archive path");
    }
    if path.is_absolute() {
        bail!("absolute archive path rejected: {}", path.display());
    }
    if path.as_os_str().is_empty() {
        bail!("empty archive path");
    }
    for component in path.components() {
        match component {
            Component::Normal(_) | Component::CurDir => {}
            Component::ParentDir | Component::RootDir | Component::Prefix(_) => {
                bail!("unsafe archive path rejected: {}", path.display())
            }
        }
    }
    Ok(())
}

fn verify_rootfs(root: &Path) -> Result<()> {
    let os_release = fs::read_to_string(root.join("etc/os-release"))
        .context("rootfs has no /etc/os-release")?;
    if !os_release.lines().any(|line| line == "ID=debian" || line == "ID=\"debian\"") {
        bail!("rootfs is not identified as Debian");
    }
    if !root.join("usr/bin/apt-get").exists() {
        bail!("rootfs is missing /usr/bin/apt-get");
    }
    if !root.join("usr/bin/dpkg").exists() {
        bail!("rootfs is missing /usr/bin/dpkg");
    }
    if !root.join("bin/sh").exists() && !root.join("usr/bin/sh").exists() {
        bail!("rootfs is missing a shell");
    }
    if !is_aarch64_elf(&root.join("usr/bin/dpkg"))? {
        bail!("dpkg binary is not a 64-bit little-endian AArch64 ELF");
    }
    Ok(())
}

fn is_aarch64_elf(path: &Path) -> Result<bool> {
    let mut file = File::open(path).with_context(|| format!("cannot read {}", path.display()))?;
    let mut header = [0u8; 20];
    file.read_exact(&mut header)?;
    Ok(&header[0..4] == b"\x7fELF"
        && header[4] == 2
        && header[5] == 1
        && u16::from_le_bytes([header[18], header[19]]) == 183)
}

fn status() -> Result<()> {
    let root = state_dir().join("rootfs");
    if !root.join("etc/os-release").exists() {
        println!("rootfs=missing");
        return Ok(());
    }
    let os_release = fs::read_to_string(root.join("etc/os-release"))?;
    let pretty = os_release
        .lines()
        .find(|line| line.starts_with("PRETTY_NAME="))
        .unwrap_or("PRETTY_NAME=Debian");
    println!("rootfs=installed");
    println!("{pretty}");
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    use flate2::write::GzEncoder;
    use flate2::Compression;
    use std::io::{self, Read, Write};
    use std::os::unix::fs::PermissionsExt;
    use std::time::{SystemTime, UNIX_EPOCH};
    use tar::{Builder, Header};

    fn test_dir() -> PathBuf {
        let stamp = SystemTime::now().duration_since(UNIX_EPOCH).unwrap().as_nanos();
        let path = env::temp_dir().join(format!("diona-rootfs-test-{}-{stamp}", std::process::id()));
        fs::create_dir(&path).unwrap();
        path
    }

    fn append_file(builder: &mut Builder<GzEncoder<Vec<u8>>>, path: &str, data: &[u8], mode: u32) {
        let mut header = Header::new_gnu();
        header.set_size(data.len() as u64);
        header.set_mode(mode);
        header.set_cksum();
        builder.append_data(&mut header, path, data).unwrap();
    }

    fn append_symlink(builder: &mut Builder<GzEncoder<Vec<u8>>>, path: &str, target: &str) {
        let mut header = Header::new_gnu();
        header.set_entry_type(EntryType::Symlink);
        header.set_link_name(target).unwrap();
        header.set_size(0);
        header.set_mode(0o777);
        header.set_cksum();
        builder.append_data(&mut header, path, io::empty()).unwrap();
    }

    fn finish_archive(builder: Builder<GzEncoder<Vec<u8>>>) -> Vec<u8> {
        builder.into_inner().unwrap().finish().unwrap()
    }

    fn patch_first_path(compressed: Vec<u8>, new_path: &[u8]) -> Vec<u8> {
        let mut raw = Vec::new();
        GzDecoder::new(compressed.as_slice()).read_to_end(&mut raw).unwrap();
        raw[..100].fill(0);
        raw[..new_path.len()].copy_from_slice(new_path);
        raw[148..156].fill(b' ');
        let checksum: u64 = raw[..512]
            .iter()
            .enumerate()
            .map(|(index, byte)| if (148..156).contains(&index) { 32 } else { *byte as u64 })
            .sum();
        let field = format!("{:06o}\0 ", checksum);
        raw[148..156].copy_from_slice(field.as_bytes());
        let mut encoder = GzEncoder::new(Vec::new(), Compression::default());
        encoder.write_all(&raw).unwrap();
        encoder.finish().unwrap()
    }

    fn aarch64_elf() -> Vec<u8> {
        let mut bytes = vec![0u8; 64];
        bytes[0..4].copy_from_slice(b"\x7fELF");
        bytes[4] = 2;
        bytes[5] = 1;
        bytes[18..20].copy_from_slice(&183u16.to_le_bytes());
        bytes
    }

    #[test]
    fn accepts_normal_relative_paths() {
        assert!(validate_archive_path(Path::new("./usr/bin/dpkg")).is_ok());
        assert!(validate_archive_path(Path::new("etc/os-release")).is_ok());
        assert!(validate_archive_path(Path::new(".")).is_ok());
    }

    #[test]
    fn rejects_absolute_and_parent_paths() {
        assert!(validate_archive_path(Path::new("/etc/passwd")).is_err());
        assert!(validate_archive_path(Path::new("../outside")).is_err());
        assert!(validate_archive_path(Path::new("usr/../../outside")).is_err());
    }

    #[test]
    fn extracts_and_verifies_a_minimal_arm64_debian_rootfs() {
        let dir = test_dir();
        let archive_path = dir.join("rootfs.tar.gz");
        let staging = dir.join("staging");
        fs::create_dir(&staging).unwrap();

        let mut builder = Builder::new(GzEncoder::new(Vec::new(), Compression::default()));
        append_file(&mut builder, "./etc/os-release", b"ID=debian\nPRETTY_NAME=Debian test\n", 0o644);
        append_file(&mut builder, "./usr/bin/apt-get", b"apt-get", 0o755);
        append_file(&mut builder, "./usr/bin/dpkg", &aarch64_elf(), 0o755);
        append_file(&mut builder, "./usr/bin/bash", b"bash", 0o755);
        append_symlink(&mut builder, "./bin/sh", "../usr/bin/bash");
        fs::write(&archive_path, finish_archive(builder)).unwrap();

        extract_rootfs(&archive_path, &staging).unwrap();
        verify_rootfs(&staging).unwrap();
        assert_eq!(fs::metadata(&staging).unwrap().permissions().mode() & 0o777, 0o755);

        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn rejects_parent_traversal_during_extraction() {
        let dir = test_dir();
        let archive_path = dir.join("evil.tar.gz");
        let staging = dir.join("staging");
        fs::create_dir(&staging).unwrap();

        let mut builder = Builder::new(GzEncoder::new(Vec::new(), Compression::default()));
        append_file(&mut builder, "./safe-file", b"must not be written", 0o644);
        let malicious = patch_first_path(finish_archive(builder), b"../escaped-file");
        fs::write(&archive_path, malicious).unwrap();

        assert!(extract_rootfs(&archive_path, &staging).is_err());
        assert!(!dir.join("escaped-file").exists());
        fs::remove_dir_all(dir).unwrap();
    }
}
