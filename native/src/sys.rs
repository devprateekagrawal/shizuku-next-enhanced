//! The C library calls the helpers share, and small buffers to build paths in.

use core::ffi::{c_char, c_int, c_void};

pub const O_RDONLY: c_int = 0;
pub const O_WRONLY: c_int = 1;
pub const O_APPEND: c_int = 0o2000;
pub const O_CLOEXEC: c_int = 0o2000000;
pub const F_OK: c_int = 0;
pub const R_OK: c_int = 4;
pub const EINTR: c_int = 4;

extern "C" {
    pub fn access(path: *const c_char, mode: c_int) -> c_int;
    pub fn open(path: *const c_char, flags: c_int, ...) -> c_int;
    pub fn close(fd: c_int) -> c_int;
    pub fn getpid() -> c_int;
    pub fn read(fd: c_int, buf: *mut c_void, count: usize) -> isize;
    pub fn write(fd: c_int, buf: *const c_void, count: usize) -> isize;
    #[cfg_attr(target_os = "android", link_name = "__errno")]
    #[cfg_attr(not(target_os = "android"), link_name = "__errno_location")]
    fn errno_ptr() -> *mut c_int;
}

pub fn errno() -> c_int {
    unsafe { *errno_ptr() }
}

pub fn set_errno(value: c_int) {
    unsafe { *errno_ptr() = value }
}

/// One `read`. `None` is an error, and the reason is in `errno`.
pub fn read_once(fd: c_int, buf: &mut [u8]) -> Option<usize> {
    usize::try_from(unsafe { read(fd, buf.as_mut_ptr().cast(), buf.len()) }).ok()
}

/// One `read`, made again for as long as a signal interrupts it.
pub fn read_retry(fd: c_int, buf: &mut [u8]) -> Option<usize> {
    loop {
        let n = read_once(fd, buf);
        if n.is_some() || errno() != EINTR {
            return n;
        }
    }
}

/// One `write`, and whether it took everything.
pub fn write_all_at_once(fd: c_int, bytes: &[u8]) -> bool {
    let n = unsafe { write(fd, bytes.as_ptr().cast(), bytes.len()) };
    usize::try_from(n) == Ok(bytes.len())
}

/// Text of at most `N - 1` bytes, always followed by a zero. What does not fit is cut off, as
/// `snprintf` does.
pub struct Text<const N: usize> {
    bytes: [u8; N],
    len: usize,
}

impl<const N: usize> Text<N> {
    pub fn new() -> Self {
        Text {
            bytes: [0; N],
            len: 0,
        }
    }

    pub fn push(mut self, text: &[u8]) -> Self {
        // The last byte is never written, so it stays the zero that ends the text.
        let room = self.bytes[..N - 1].iter_mut().skip(self.len);
        let mut added = 0;
        for (to, from) in room.zip(text) {
            *to = *from;
            added += 1;
        }
        self.len += added;
        self
    }

    pub fn push_int(self, value: c_int) -> Self {
        let mut digits = [0u8; 11];
        let mut start = digits.len();
        let mut rest = value.unsigned_abs();
        for (at, digit) in digits.iter_mut().enumerate().rev() {
            *digit = b'0' + (rest % 10) as u8;
            start = at;
            rest /= 10;
            if rest == 0 {
                break;
            }
        }
        let sign: &[u8] = if value < 0 { b"-" } else { b"" };
        self.push(sign).push(digits.get(start..).unwrap_or(&[]))
    }

    pub fn as_bytes(&self) -> &[u8] {
        self.bytes.get(..self.len).unwrap_or(&[])
    }

    pub fn as_ptr(&self) -> *const c_char {
        self.bytes.as_ptr().cast()
    }
}
