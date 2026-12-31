//! The SELinux calls the starter needs: the phone's own `libselinux.so` when it has one, and
//! otherwise a plain reading of `/proc` that finds nothing to object to.

use core::ffi::{c_char, c_int, c_void};
use core::mem::transmute;
use core::ptr::{null_mut, NonNull};
use core::slice;
use core::sync::atomic::{AtomicBool, AtomicPtr, Ordering::Relaxed};

use crate::sys::{access, close, errno, open, read_retry, set_errno, F_OK, O_CLOEXEC, O_RDONLY};
use crate::{abort, free, malloc};

const RTLD_LAZY: c_int = 1;

type GetCon = unsafe extern "C" fn(*mut *mut c_char) -> c_int;
type CheckAccess = unsafe extern "C" fn(
    *const c_char,
    *const c_char,
    *const c_char,
    *const c_char,
    *mut c_void,
) -> c_int;
type FreeCon = unsafe extern "C" fn(*mut c_char);

extern "C" {
    fn dlopen(name: *const c_char, flags: c_int) -> *mut c_void;
    fn dlsym(handle: *mut c_void, name: *const c_char) -> *mut c_void;
    fn getpagesize() -> c_int;
}

/// Whether the phone's library is in use, and where its functions are.
static LOADED: AtomicBool = AtomicBool::new(false);
static GETCON: AtomicPtr<c_void> = AtomicPtr::new(null_mut());
static CHECK_ACCESS: AtomicPtr<c_void> = AtomicPtr::new(null_mut());
static FREECON: AtomicPtr<c_void> = AtomicPtr::new(null_mut());

/// The library's function, or `None` when there is no library. A library without the function
/// is one nothing can be decided with, and the process stops.
fn from_library(function: &AtomicPtr<c_void>) -> Option<NonNull<c_void>> {
    if !LOADED.load(Relaxed) {
        return None;
    }
    match NonNull::new(function.load(Relaxed)) {
        None => unsafe { abort() },
        found => found,
    }
}

/// Looks for the phone's library. Without it the functions below do what they can themselves.
#[no_mangle]
pub extern "C" fn selinux_init() {
    unsafe {
        if access(c"/system/lib/libselinux.so".as_ptr(), F_OK) != 0
            && access(c"/system/lib64/libselinux.so".as_ptr(), F_OK) != 0
        {
            return;
        }
        let library = dlopen(c"libselinux.so".as_ptr(), RTLD_LAZY);
        if library.is_null() {
            return;
        }
        GETCON.store(dlsym(library, c"getcon".as_ptr()), Relaxed);
        CHECK_ACCESS.store(dlsym(library, c"selinux_check_access".as_ptr()), Relaxed);
        FREECON.store(dlsym(library, c"freecon".as_ptr()), Relaxed);
        LOADED.store(true, Relaxed);
    }
}

/// The context of this process, to be given back to `selinux_freecon`.
///
/// Without the library this answers 0 even when the context could not be read, and leaves
/// `context` as it was.
///
/// # Safety
/// `context` can be written to.
#[no_mangle]
pub unsafe extern "C" fn selinux_getcon(context: *mut *mut c_char) -> c_int {
    if let Some(getcon) = from_library(&GETCON) {
        return transmute::<NonNull<c_void>, GetCon>(getcon)(context);
    }

    let fd = open(c"/proc/self/attr/current".as_ptr(), O_RDONLY | O_CLOEXEC);
    if fd < 0 {
        return fd;
    }
    read_context(fd, context);
    let reason = errno();
    close(fd);
    set_errno(reason);
    0
}

unsafe fn read_context(fd: c_int, context: *mut *mut c_char) {
    let size = usize::try_from(getpagesize()).unwrap_or(0);
    let memory = malloc(size).cast::<u8>();
    if memory.is_null() {
        return;
    }
    memory.write_bytes(0, size);
    // One byte less than there is, so that a zero always ends it.
    let text = slice::from_raw_parts_mut(memory, size.saturating_sub(1));
    match read_retry(fd, text) {
        Some(n) if n > 0 => *context = memory.cast(),
        Some(_) => {
            *context = null_mut();
            free(memory.cast());
        }
        None => free(memory.cast()),
    }
}

/// Whether `source` may do `permission` to `target`: 0 when it may. Without the library there
/// is nobody to ask, and the answer is 0.
///
/// # Safety
/// Everything but `audit` is a C string.
#[no_mangle]
pub unsafe extern "C" fn selinux_check(
    source: *const c_char,
    target: *const c_char,
    class: *const c_char,
    permission: *const c_char,
    audit: *mut c_void,
) -> c_int {
    match from_library(&CHECK_ACCESS) {
        Some(check) => transmute::<NonNull<c_void>, CheckAccess>(check)(
            source, target, class, permission, audit,
        ),
        None => 0,
    }
}

/// Gives back a context from `selinux_getcon`.
///
/// # Safety
/// `context` came from `selinux_getcon` and is not used again.
#[no_mangle]
pub unsafe extern "C" fn selinux_freecon(context: *mut c_char) {
    match from_library(&FREECON) {
        Some(freecon) => transmute::<NonNull<c_void>, FreeCon>(freecon)(context),
        None => free(context.cast()),
    }
}
