//! What the starter asks of `/proc`: which processes there are, which of them is a Shizuku
//! server, and the mount namespace of one of them.

use core::ffi::{c_char, c_int, c_void, CStr};

use crate::sys::{access, close, getpid, open, read_once, read_retry, Text, O_RDONLY, R_OK};

const DT_DIR: u8 = 4;

/// The names a server can go by; the second is the first with its last letter cut off.
const SERVER_NAMES: [&[u8]; 2] = [b"shizuku_server", b"shizuku_serve"];
const SERVER_CLASS: &[u8] = b"rikka.shizuku.server.ShizukuService";
const SERVER_NAME: &[u8] = b"shizuku_server";

/// `struct dirent64`, the same on every ABI.
#[repr(C)]
struct Dirent {
    ino: u64,
    off: i64,
    reclen: u16,
    kind: u8,
    name: [c_char; 256],
}

extern "C" {
    fn opendir(path: *const c_char) -> *mut c_void;
    fn readdir64(dir: *mut c_void) -> *mut Dirent;
    fn closedir(dir: *mut c_void) -> c_int;
    fn setns(fd: c_int, kind: c_int) -> c_int;
}

/// Opens `/proc/<pid>/<file>` and hands it to `body`; `None` when it cannot be opened.
fn with_proc_file<T>(pid: c_int, file: &[u8], body: impl FnOnce(c_int) -> T) -> Option<T> {
    let path = Text::<64>::new()
        .push(b"/proc/")
        .push_int(pid)
        .push(b"/")
        .push(file);
    let fd = unsafe { open(path.as_ptr(), O_RDONLY) };
    if fd == -1 {
        return None;
    }
    let result = body(fd);
    unsafe { close(fd) };
    Some(result)
}

/// The bytes up to the first zero, which is where a C string ends.
fn until_zero(bytes: &[u8]) -> &[u8] {
    bytes.split(|b| *b == 0).next().unwrap_or(&[])
}

/// Removes what C's `isspace` calls white space from both ends.
fn trim(mut text: &[u8]) -> &[u8] {
    let is_space = |b: &u8| matches!(*b, b' ' | b'\t'..=b'\r');
    while let [first, rest @ ..] = text {
        if !is_space(first) {
            break;
        }
        text = rest;
    }
    while let [rest @ .., last] = text {
        if !is_space(last) {
            break;
        }
        text = rest;
    }
    text
}

fn contains(text: &[u8], part: &[u8]) -> bool {
    part.is_empty() || text.windows(part.len()).any(|at| at == part)
}

/// The name between the first `(` and the last `)` of `/proc/<pid>/stat`.
fn name_in_stat(stat: &[u8]) -> Option<&[u8]> {
    let open = stat.iter().position(|b| *b == b'(')?;
    let close = stat.iter().rposition(|b| *b == b')')?;
    stat.get(open + 1..close)
}

/// Whether process `pid` is a running Shizuku server, however it was started, so that a stale
/// one can be cleaned up. Three places are asked, because any of them can be unreadable or
/// say something else.
///
/// # Safety
/// `target_name` is null or a C string.
#[no_mangle]
pub unsafe extern "C" fn is_shizuku_server(pid: c_int, target_name: *const c_char) -> c_int {
    if pid <= 1 || pid == getpid() {
        return 0;
    }

    let target = (!target_name.is_null()).then(|| CStr::from_ptr(target_name).to_bytes());
    let is_server_name = |name: &[u8]| SERVER_NAMES.contains(&name) || target == Some(name);
    let mut buf = [0u8; 4095];

    // The kernel's name for the process.
    let found = with_proc_file(pid, b"comm", |fd| match read_retry(fd, &mut buf) {
        Some(n) if n > 0 => is_server_name(trim(until_zero(&buf[..n]))),
        _ => false,
    });
    if found == Some(true) {
        return 1;
    }

    // The command line, all of its arguments in one go. They are separated by zeros, which are
    // read as spaces.
    let found = with_proc_file(pid, b"cmdline", |fd| match read_once(fd, &mut buf) {
        Some(n) if n > 0 => {
            let line = &mut buf[..n];
            line.iter_mut().filter(|b| **b == 0).for_each(|b| *b = b' ');
            contains(line, SERVER_CLASS)
                || contains(line, SERVER_NAME)
                || target.is_some_and(|name| contains(line, name))
        }
        _ => false,
    });
    if found == Some(true) {
        return 1;
    }

    // The name again, as the process table has it.
    let found = with_proc_file(pid, b"stat", |fd| match read_retry(fd, &mut buf) {
        Some(n) if n > 0 => name_in_stat(until_zero(&buf[..n])).is_some_and(is_server_name),
        _ => false,
    });
    c_int::from(found == Some(true))
}

/// Calls `func` with the id of every process in `/proc`.
#[no_mangle]
pub extern "C" fn foreach_proc(func: extern "C" fn(c_int)) {
    unsafe {
        let dir = opendir(c"/proc".as_ptr());
        if dir.is_null() {
            return;
        }
        while let Some(entry) = readdir64(dir).as_ref() {
            if entry.kind != DT_DIR {
                continue;
            }
            let name = CStr::from_ptr(entry.name.as_ptr()).to_bytes();
            if !name.iter().all(u8::is_ascii_digit) {
                continue;
            }
            func(name.iter().fold(0, |pid: c_int, digit| {
                pid.wrapping_mul(10).wrapping_add(c_int::from(digit - b'0'))
            }));
        }
        closedir(dir);
    }
}

/// Moves this process into the mount namespace of process `pid`: 0, or -1 when it cannot.
#[no_mangle]
pub extern "C" fn switch_mnt_ns(pid: c_int) -> c_int {
    let path = Text::<32>::new()
        .push(b"/proc/")
        .push_int(pid)
        .push(b"/ns/mnt");
    unsafe {
        if access(path.as_ptr(), R_OK) == -1 {
            return -1;
        }
        let fd = open(path.as_ptr(), O_RDONLY);
        if fd < 0 {
            return -1;
        }
        let result = setns(fd, 0);
        close(fd);
        result
    }
}
