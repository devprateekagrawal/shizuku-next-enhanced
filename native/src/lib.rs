//! The parts of the manager's native code that are written in Rust.
//!
//! The starter is a program of its own. The pairing is called from the C++ in
//! `manager/src/main/jni`, which keeps the JNI side.
//!
//! There is no `std`: it would add some 250 KB to a library of 90 KB, for each kind of
//! processor. Memory comes from the C library that the C++ uses too.

#![no_std]

use core::ffi::c_void;
use core::panic::PanicInfo;

// The two libraries CMake asks for: one for `libadb.so`, one for the starter.
#[cfg(feature = "pairing")]
mod pairing;

#[cfg(feature = "starter")]
mod cgroup;
#[cfg(feature = "starter")]
mod proc;
#[cfg(feature = "starter")]
mod selinux;
#[cfg(feature = "starter")]
mod starter;
#[cfg(feature = "starter")]
mod sys;

extern "C" {
    fn malloc(size: usize) -> *mut c_void;
    fn free(ptr: *mut c_void);
    fn abort() -> !;
}

/// Nothing here is meant to panic. If it does, the process stops, as it would for a C++ abort.
#[panic_handler]
fn panic(_: &PanicInfo) -> ! {
    unsafe { abort() }
}

/// The unwind tables of Rust's `core` name this function, which `std` would have brought along.
/// It only runs when a panic unwinds, and a panic never does that here.
#[no_mangle]
extern "C" fn rust_eh_personality() -> ! {
    unsafe { abort() }
}
