#ifndef MISC_H
#define MISC_H

#include <sys/types.h>

// Written in Rust: native/src/proc.rs
extern "C" {
int switch_mnt_ns(int pid);
int is_shizuku_server(int pid, const char *target_name);

using foreach_proc_function = void(pid_t);
void foreach_proc(foreach_proc_function *func);
}

#endif // MISC_H
