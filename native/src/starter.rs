//! The starter: the program in `libshizuku.so`, which adb, root and the device exploits run to
//! bring the server up. It ends servers that are still there, starts a new one with
//! `app_process` and watches it for its first seconds.
//!
//! The manager reads what this prints and the code it exits with, so both are part of how the
//! two work together. That is also why the text goes out through the C library's own `printf`:
//! what is held back in a buffer, and what comes first when two streams end up in one pipe,
//! stays as the manager knows it.

use core::ffi::{c_char, c_int, c_uint, c_void, CStr};
use core::ptr::{null, null_mut};
use core::sync::atomic::{AtomicPtr, Ordering::Relaxed};

use crate::sys::{access, close, errno, getpid, open, read, write, Text, R_OK};
use crate::{cgroup, proc, selinux};

const EXIT_NO_SELF: c_int = 1;
const EXIT_CLASSPATH: c_int = 3;
const EXIT_FORK: c_int = 4;
const EXIT_APP_PROCESS: c_int = 5;
const EXIT_UID: c_int = 6;
const EXIT_NO_MANAGER: c_int = 7;
const EXIT_BINDER_BLOCKED: c_int = 10;

const ROOT: c_uint = 0;
const SYSTEM: c_uint = 1000;
const SHELL: c_uint = 2000;

const APP_PROCESS: &CStr = c"/system/bin/app_process";
const SERVER_CLASS: &CStr = c"rikka.shizuku.server.ShizukuService";
const UNTRUSTED_APP: &CStr = c"u:r:untrusted_app:s0";

/// How often the server is given to `app_process` before giving up, and how far apart.
const EXEC_ATTEMPTS: c_int = 16;
const EXEC_INTERVAL_US: c_uint = 16_000;

/// How often, and how far apart, the new server is looked at before it is called running.
const WATCH_ATTEMPTS: c_int = 15;
const WATCH_INTERVAL_MS: c_int = 200;

/// The manager's copy of the log is started over once it is larger than this.
const LOG_MAX_SIZE: i64 = 256 * 1024;

const PATH_MAX: usize = 4096;
const PROP_VALUE_MAX: usize = 92;

/// The directory of an APK's libraries for this kind of processor.
#[cfg(target_arch = "aarch64")]
const LIB_DIR: &[u8] = b"/lib/arm64";
#[cfg(target_arch = "arm")]
const LIB_DIR: &[u8] = b"/lib/arm";
#[cfg(target_arch = "x86_64")]
const LIB_DIR: &[u8] = b"/lib/x86_64";
#[cfg(target_arch = "x86")]
const LIB_DIR: &[u8] = b"/lib/x86";

/// Room for a `struct stat`, and where in it the size of the file is.
#[repr(C, align(8))]
struct Stat([u8; 144]);
const STAT_SIZE_AT: usize = if cfg!(target_arch = "x86") { 44 } else { 48 };

const O_RDWR: c_int = 2;
const EPERM: c_int = 1;
const SIGKILL: c_int = 9;
const WNOHANG: c_int = 1;

const LOG_TAG: &CStr = c"ShizukuServiceStarter";
const LOG_DEBUG: c_int = 3;
const LOG_INFO: c_int = 4;
const LOG_ERROR: c_int = 6;

/// A `FILE` of the C library.
type File = c_void;

extern "C" {
    static stdout: *mut File;
    static stderr: *mut File;

    fn printf(format: *const c_char, ...) -> c_int;
    fn fprintf(file: *mut File, format: *const c_char, ...) -> c_int;
    fn fflush(file: *mut File) -> c_int;
    fn fopen(path: *const c_char, mode: *const c_char) -> *mut File;
    fn fclose(file: *mut File) -> c_int;
    fn fgets(buf: *mut c_char, size: c_int, file: *mut File) -> *mut c_char;
    fn perror(text: *const c_char);
    fn strerror(error: c_int) -> *const c_char;
    fn __android_log_print(level: c_int, tag: *const c_char, format: *const c_char, ...) -> c_int;
    fn __system_property_get(name: *const c_char, value: *mut c_char) -> c_int;

    fn exit(code: c_int) -> !;
    fn getuid() -> c_uint;
    fn atoi(text: *const c_char) -> c_int;
    fn usleep(us: c_uint) -> c_int;
    fn setenv(name: *const c_char, value: *const c_char, overwrite: c_int) -> c_int;
    fn unsetenv(name: *const c_char) -> c_int;

    fn readlink(path: *const c_char, buf: *mut c_char, size: usize) -> isize;
    fn mkdir(path: *const c_char, mode: c_uint) -> c_int;
    fn stat(path: *const c_char, result: *mut Stat) -> c_int;
    fn dirname(path: *const c_char) -> *const c_char;

    fn pipe(ends: *mut c_int) -> c_int;
    fn dup2(from: c_int, to: c_int) -> c_int;
    fn chdir(path: *const c_char) -> c_int;
    fn fork() -> c_int;
    fn setsid() -> c_int;
    fn execvp(file: *const c_char, argv: *const *const c_char) -> c_int;
    fn waitpid(pid: c_int, status: *mut c_int, options: c_int) -> c_int;
    fn kill(pid: c_int, signal: c_int) -> c_int;
}

/// The manager's copy of the log, once there is one.
///
/// A device exploit runs this program from another app and keeps what it prints, so a start that
/// fails there would leave the manager with nothing but a timeout. The copy is a file it can
/// read afterwards. It never replaces the output: starts over adb and root are followed there.
static MANAGER_LOG: AtomicPtr<File> = AtomicPtr::new(null_mut());

/// Prints a line of progress to stdout alone, without making it leave the buffer.
macro_rules! print {
    ($format:literal $(, $arg:expr)*) => {
        printf($format.as_ptr() $(, $arg)*)
    };
}

/// Writes to logcat alone.
macro_rules! logcat {
    ($level:expr, $format:literal $(, $arg:expr)*) => {
        __android_log_print($level, LOG_TAG.as_ptr(), $format.as_ptr() $(, $arg)*)
    };
}

macro_rules! manager_log {
    ($format:literal $(, $arg:expr)*) => {
        let log = MANAGER_LOG.load(Relaxed);
        if !log.is_null() {
            fprintf(log, $format.as_ptr() $(, $arg)*);
            fflush(log);
        }
    };
}

/// Tells stdout, logcat and the manager's copy.
macro_rules! info {
    ($format:literal $(, $arg:expr)*) => {{
        print!($format $(, $arg)*);
        logcat!(LOG_INFO, $format $(, $arg)*);
        fflush(stdout);
        manager_log!($format $(, $arg)*);
    }};
}

/// Tells stderr, logcat and the manager's copy.
macro_rules! problem {
    ($format:literal $(, $arg:expr)*) => {{
        fprintf(stderr, $format.as_ptr() $(, $arg)*);
        logcat!(LOG_ERROR, $format $(, $arg)*);
        manager_log!($format $(, $arg)*);
    }};
}

fn find(text: &[u8], part: &[u8]) -> Option<usize> {
    text.windows(part.len()).position(|at| at == part)
}

/// The system property `name`, or `None` when it is missing or empty.
unsafe fn property(name: &CStr) -> Option<[c_char; PROP_VALUE_MAX + 1]> {
    let mut value = [0; PROP_VALUE_MAX + 1];
    (__system_property_get(name.as_ptr(), value.as_mut_ptr()) > 0).then_some(value)
}

/// The Android version as a number, or -1 when the phone does not say.
unsafe fn api_level() -> c_int {
    match property(c"ro.build.version.sdk") {
        Some(value) => match atoi(value.as_ptr()) {
            level if level > 0 => level,
            _ => -1,
        },
        None => -1,
    }
}

/// The file this program was started from.
unsafe fn own_path(buf: &mut [u8; PATH_MAX]) -> Option<&[u8]> {
    let size = buf.len() - 1;
    let length = readlink(c"/proc/self/exe".as_ptr(), buf.as_mut_ptr().cast(), size);
    usize::try_from(length).ok().and_then(|n| buf.get(..n))
}

/// The manager's package name, out of a path inside its own directory. That directory is
/// `/data/app/<package>-<hash>`, and since Android 11 `/data/app/~~<token>/<package>-<hash>`. A
/// package name has no dash in it, so the first one is where it ends.
fn package_in(path: &[u8]) -> Option<&[u8]> {
    const APPS: &[u8] = b"/data/app/";

    let mut rest = path.get(find(path, APPS)? + APPS.len()..)?;
    if rest.starts_with(b"~~") {
        rest = rest.get(find(rest, b"/")? + 1..)?;
    }
    rest.split(|b| *b == b'/' || *b == b'-')
        .next()
        .filter(|name| !name.is_empty())
}

/// Opens the manager's copy of the log at `path`. It is added to, because an exploit runs this
/// program several times for one start and the first run is the one that says what went wrong.
unsafe fn open_log(path: *const c_char) -> bool {
    let mut info = Stat([0; 144]);
    let too_large = stat(path, &mut info) == 0 && {
        let size = info.0.as_ptr().add(STAT_SIZE_AT).cast::<i64>();
        size.read_unaligned() > LOG_MAX_SIZE
    };
    let mode = if too_large { c"w" } else { c"a" };
    let log = fopen(path, mode.as_ptr());
    MANAGER_LOG.store(log, Relaxed);
    !log.is_null()
}

/// Finds a place for the manager's copy of the log and opens it there.
///
/// The app's own files come first. Another app, which is where an exploit starts this from, is
/// usually kept out of them, and its media directory is there to be reached from outside.
/// Without either, logcat still has everything.
unsafe fn open_manager_log(own_path: &[u8]) {
    let Some(package) = package_in(own_path) else {
        return;
    };

    // The app makes these when it first needs them, which may not have happened yet.
    let dir = Text::<PATH_MAX>::new()
        .push(b"/storage/emulated/0/Android/data/")
        .push(package);
    mkdir(dir.as_ptr(), 0o775);
    let dir = dir.push(b"/files");
    mkdir(dir.as_ptr(), 0o775);
    let media = Text::<PATH_MAX>::new()
        .push(b"/storage/emulated/0/Android/media/")
        .push(package);
    mkdir(media.as_ptr(), 0o775);

    for place in [&dir, &media] {
        let path = Text::<PATH_MAX>::new()
            .push(place.as_bytes())
            .push(b"/starter.log");
        if open_log(path.as_ptr()) {
            info!(c"info: ---- start ----\n");
            info!(c"info: starter log is %s\n", path.as_ptr());
            return;
        }
    }
    problem!(
        c"warn: no writable place for the starter's log in %s\n",
        dir.as_ptr()
    );
}

/// Says which control groups this process is in. Before and after the move, because that a move
/// was refused does not tell where the process stayed.
unsafe fn log_cgroups(when: &CStr) {
    let file = fopen(c"/proc/self/cgroup".as_ptr(), c"r".as_ptr());
    if file.is_null() {
        info!(
            c"info: cgroup %s: can't read /proc/self/cgroup (%d: %s)\n",
            when.as_ptr(),
            errno(),
            strerror(errno())
        );
        return;
    }

    let mut line = [0u8; 256];
    while !fgets(line.as_mut_ptr().cast(), 256, file).is_null() {
        // Without the end of the line, which is the last thing before the zero.
        if let Some(end) = line
            .iter()
            .position(|b| *b == 0)
            .and_then(|n| n.checked_sub(1))
        {
            if line[end] == b'\n' {
                line[end] = 0;
            }
        }
        info!(
            c"info: cgroup %s: %s\n",
            when.as_ptr(),
            line.as_ptr().cast::<c_char>()
        );
    }
    fclose(file);
}

/// Moves this process out of the control groups of the app it was started from, so that the
/// server is not ended together with that app.
///
/// Every hierarchy is tried, whatever the others answered: they are separate, and the one that
/// matters when a package is stopped need not be the first that lets this process in. The
/// `uid_0` groups are where root's processes are, and only a system server has a reason to go
/// there.
unsafe fn leave_app_cgroups(system: bool) {
    let pid = getpid();
    let mut moved: c_int = 0;
    let mut enter = |group: &CStr| {
        if cgroup::enter(group, pid) {
            moved += 1;
            info!(
                c"info: switch cgroup, moved this process into %s\n",
                group.as_ptr()
            );
        } else {
            info!(
                c"info: switch cgroup, could not move this process into %s\n",
                group.as_ptr()
            );
        }
    };

    enter(c"/acct");
    enter(c"/sys/fs/cgroup");
    enter(c"/dev/cg2_bpf");
    if system {
        enter(c"/acct/uid_0");
        enter(c"/sys/fs/cgroup/uid_0");
    }
    let per_app_memory = property(c"ro.config.per_app_memcg").is_some_and(|value| {
        !CStr::from_ptr(value.as_ptr())
            .to_bytes()
            .starts_with(b"false")
    });
    if per_app_memory {
        enter(c"/dev/memcg/apps");
        if system {
            enter(c"/dev/memcg/apps/uid_0");
        }
    }

    if moved == 0 {
        problem!(c"warn: can't switch cgroup: every path refused\n");
    } else {
        info!(
            c"info: switch cgroup, moved this process in %d hierarchies\n",
            moved
        );
    }
}

/// Whether apps may do `permission` to a binder of `context`. A refusal is printed, and a debug
/// build prints the other answer too.
unsafe fn apps_may(permission: &CStr, context: *const c_char) -> bool {
    let class = c"binder";
    let answer = selinux::check_access(
        UNTRUSTED_APP.as_ptr(),
        context,
        class.as_ptr(),
        permission.as_ptr(),
        null_mut(),
    );
    if answer != 0 || cfg!(feature = "debug") {
        print!(
            c"info: selinux_check_access %s %s %s %s: %d\n",
            UNTRUSTED_APP.as_ptr(),
            context,
            class.as_ptr(),
            permission.as_ptr(),
            answer
        );
        fflush(stdout);
    }
    answer == 0
}

/// Stops here when the root this runs with is one that apps cannot reach through binder: the
/// server would run and nobody could talk to it.
unsafe fn require_reachable_root() {
    let mut context = null_mut();
    if selinux::getcon(&mut context) != 0 {
        return;
    }
    // Both are asked, so that both refusals are printed.
    let call = apps_may(c"call", context);
    let transfer = apps_may(c"transfer", context);
    if !(call && transfer) {
        problem!(
            c"fatal: the su you are using does not allow app (u:r:untrusted_app:s0) to connect to su (%s) with binder.\n",
            context
        );
        exit(EXIT_BINDER_BLOCKED);
    }
    selinux::freecon(context);
}

/// Ends every server that is still running.
unsafe fn kill_old_servers() {
    print!(c"info: checking for existing server processes...\n");
    fflush(stdout);

    let mut killed: c_int = 0;
    proc::foreach_proc(|pid| {
        if !proc::is_shizuku_server(pid) {
            return;
        }
        print!(c"info: found active server process %d\n", pid);
        if kill(pid, SIGKILL) == 0 {
            print!(c"info: killed process %d\n", pid);
            killed += 1;
        } else if errno() == EPERM {
            // Another user's server, usually root's. It may be on its way out, and if it is in
            // the way the new one says so, which is more than giving up here would.
            problem!(
                c"warn: can't kill %d (owned by another uid), starting anyway\n",
                pid
            );
        } else {
            print!(c"warn: failed to kill %d\n", pid);
        }
    });

    if killed == 0 {
        print!(c"info: no existing server process running\n");
    } else {
        print!(
            c"info: cleanly terminated %d existing process(es)\n",
            killed
        );
        // Until their sockets and binders are gone too.
        usleep(100_000);
    }
    fflush(stdout);
}

/// Turns this process into the server. Comes back only when that failed.
unsafe fn exec_server(apk: *const c_char) {
    if setenv(c"CLASSPATH".as_ptr(), apk, 1) != 0 {
        logcat!(LOG_ERROR, c"can't set CLASSPATH\n");
        exit(EXIT_CLASSPATH);
    }
    // Whoever started this may have its own libraries put into every program it runs, and those
    // break app_process before the runtime is up. LD_LIBRARY_PATH stays: the runtime needs what
    // is in it, and Android 17 aborts when it is replaced.
    unsetenv(c"LD_PRELOAD".as_ptr());

    // Not null: the file could be read, so its path is not too long.
    let apk_dir = CStr::from_ptr(dirname(apk)).to_bytes();
    let class_path = Text::<PATH_MAX>::new()
        .push(b"-Djava.class.path=")
        .push(CStr::from_ptr(apk).to_bytes());
    // The directory is cut to what fits in a path before the option is put in front of it.
    let library_dir = Text::<PATH_MAX>::new().push(apk_dir).push(LIB_DIR);
    let library_path = Text::<PATH_MAX>::new()
        .push(b"-Dshizuku.library.path=")
        .push(library_dir.as_bytes());

    let mut argv: [*const c_char; 14] = [null(); 14];
    let mut args = argv.iter_mut();
    let mut arg = |text: *const c_char| {
        if let Some(place) = args.next() {
            *place = text;
        }
    };
    arg(APP_PROCESS.as_ptr());
    arg(class_path.as_ptr());
    arg(library_path.as_ptr());
    // Android keeps its hidden APIs from a process that is not debuggable, and the server is
    // made of calls to them. A debuggable process would run interpreted, so the compiled code is
    // asked for as well.
    arg(c"-Xcompiler-option".as_ptr());
    arg(c"--debuggable".as_ptr());
    arg(c"-Xcompiler-option".as_ptr());
    arg(c"--compiler-filter=speed".as_ptr());
    // Being debuggable also brings a debugger port, whose library Android 17 cannot load for
    // this process. Android 9 is the first to know the option that turns it off.
    if api_level() >= 28 {
        arg(c"-XjdwpProvider:none".as_ptr());
    }
    arg(c"/system/bin".as_ptr());
    arg(c"--nice-name=shizuku_server".as_ptr());
    arg(SERVER_CLASS.as_ptr());
    if cfg!(feature = "debug") {
        arg(c"--debug".as_ptr());
    }

    logcat!(LOG_DEBUG, c"exec app_process");
    // The last place is never filled, so the list ends with a null.
    execvp(APP_PROCESS.as_ptr(), argv.as_ptr());
    problem!(
        c"warn: can't exec %s (%d: %s)\n",
        APP_PROCESS.as_ptr(),
        errno(),
        strerror(errno())
    );
}

/// What the forked process does: it lets go of everything it was started with and becomes the
/// server.
unsafe fn server_process(apk: *const c_char, ready: [c_int; 2]) -> ! {
    logcat!(LOG_DEBUG, c"child");
    close(ready[0]);
    setsid();
    chdir(c"/".as_ptr());
    let nowhere = open(c"/dev/null".as_ptr(), O_RDWR);
    if nowhere != -1 {
        for stream in 0..=2 {
            dup2(nowhere, stream);
        }
        if nowhere > 2 {
            close(nowhere);
        }
    }

    write(ready[1], [1u8].as_ptr().cast(), 1);
    close(ready[1]);

    // In the place an exploit leaves this process in, the first try can fail and the next work.
    for _ in 0..EXEC_ATTEMPTS {
        exec_server(apk);
        usleep(EXEC_INTERVAL_US);
    }
    problem!(
        c"fatal: can't start the server after %d attempts\n",
        EXEC_ATTEMPTS
    );
    exit(EXIT_APP_PROCESS)
}

/// Watches the new server through its first seconds and says how it went. The manager waits a
/// minute for the server to report to it; what is said here tells one that never came up from
/// one that runs and stays silent.
unsafe fn watch_server(pid: c_int) {
    let mut status: c_int = 0;
    let mut waited_ms: c_int = 0;
    let mut ended = false;
    for _ in 0..WATCH_ATTEMPTS {
        ended = waitpid(pid, &mut status, WNOHANG) == pid;
        if ended {
            break;
        }
        usleep(WATCH_INTERVAL_MS as c_uint * 1000);
        waited_ms += WATCH_INTERVAL_MS;
    }

    if !ended {
        info!(
            c"info: the server is still running %d ms after it was started\n",
            waited_ms
        );
        return;
    }
    // The low seven bits are the signal that ended it, or 0 when it left by itself.
    match status & 0x7f {
        0 => problem!(
            c"warn: the server exited with %d, %d ms after it started\n",
            (status >> 8) & 0xff,
            waited_ms
        ),
        signal => problem!(
            c"warn: the server was killed by signal %d, %d ms after it started\n",
            signal,
            waited_ms
        ),
    }
}

/// Starts the server from the manager's APK and ends this program.
unsafe fn start_server(apk: *const c_char) -> ! {
    // Through this the new process says that it has left the caller's session and streams.
    let mut ready: [c_int; 2] = [0; 2];
    if pipe(ready.as_mut_ptr()) < 0 {
        problem!(c"fatal: can't create pipe\n");
        exit(EXIT_FORK);
    }

    let pid = fork();
    if pid == -1 {
        problem!(c"fatal: can't fork\n");
        exit(EXIT_FORK);
    }
    if pid == 0 {
        server_process(apk, ready);
    }

    close(ready[1]);
    read(ready[0], [0u8].as_mut_ptr().cast(), 1);
    close(ready[0]);
    info!(c"info: shizuku_server pid is %d\n", pid);
    watch_server(pid);
    info!(c"info: shizuku_starter exit with 0\n");
    exit(0)
}

/// # Safety
/// Called by the C library with the arguments of the program.
#[no_mangle]
pub unsafe extern "C" fn main(argc: c_int, argv: *const *const c_char) -> c_int {
    let mut apk = c"".as_ptr();
    for i in 0..usize::try_from(argc).unwrap_or(0) {
        let arg = CStr::from_ptr(*argv.add(i)).to_bytes_with_nul();
        if let Some(path) = arg.strip_prefix(b"--apk=") {
            apk = path.as_ptr().cast();
        }
    }

    let mut own = [0u8; PATH_MAX];
    // First of all, so that whatever goes wrong below is in the manager's copy.
    if let Some(path) = own_path(&mut own) {
        open_manager_log(path);
    }

    let uid = getuid();
    if !matches!(uid, ROOT | SYSTEM | SHELL) {
        problem!(
            c"fatal: run Shizuku from non root/system/adb user (uid=%d).\n",
            uid
        );
        exit(EXIT_UID);
    }

    selinux::init();

    // A server of root or of the system has to outlive the app it came from, and to see what the
    // system itself sees.
    if uid == ROOT || uid == SYSTEM {
        log_cgroups(c"before switch");
        leave_app_cgroups(uid == SYSTEM);
        log_cgroups(c"after switch");
        if api_level() >= 29 {
            print!(c"info: switching mount namespace to init...\n");
            proc::switch_mnt_ns(1);
        }
    }
    if uid == ROOT {
        require_reachable_root();
    }

    info!(c"info: starter begin\n");
    kill_old_servers();

    if access(apk, R_OK) == 0 {
        print!(c"info: use apk path from argv\n");
        fflush(stdout);
    }

    // Not told where the APK is: it is next to the directory this program is in.
    let beside: Text<{ PATH_MAX + 16 }>;
    if *apk == 0 {
        let Some(path) = own_path(&mut own) else {
            perror(c"readlink".as_ptr());
            return EXIT_NO_SELF;
        };
        let Some(app_dir) = find(path, b"/lib/").and_then(|at| path.get(..at)) else {
            problem!(c"fatal: can't get path of manager\n");
            exit(EXIT_NO_MANAGER);
        };
        beside = Text::new().push(app_dir).push(b"/base.apk");
        apk = beside.as_ptr();
    }

    info!(c"info: apk path is %s\n", apk);
    if access(apk, R_OK) != 0 {
        problem!(c"fatal: can't access manager %s\n", apk);
        exit(EXIT_NO_MANAGER);
    }

    info!(c"info: starting server...\n");
    logcat!(LOG_DEBUG, c"start_server");
    start_server(apk)
}
