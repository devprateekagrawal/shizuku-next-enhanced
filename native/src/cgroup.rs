//! Moving a process into a control group.

use core::ffi::{c_char, c_int, CStr};

use crate::sys::{
    access, close, open, write_all_at_once, Text, F_OK, O_APPEND, O_CLOEXEC, O_WRONLY,
};

/// Writes `pid` into the process list of the control group at `cgroup`, and says whether the
/// kernel took it.
///
/// # Safety
/// `cgroup` is a C string.
#[no_mangle]
pub unsafe extern "C" fn cgroup_switch(cgroup: *const c_char, pid: c_int) -> bool {
    let list = Text::<1024>::new()
        .push(CStr::from_ptr(cgroup).to_bytes())
        .push(b"/cgroup.procs");
    if access(list.as_ptr(), F_OK) != 0 {
        return false;
    }
    let fd = open(list.as_ptr(), O_WRONLY | O_APPEND | O_CLOEXEC);
    if fd == -1 {
        return false;
    }
    let taken = write_all_at_once(fd, Text::<16>::new().push_int(pid).push(b"\n").as_bytes());
    close(fd);
    taken
}
