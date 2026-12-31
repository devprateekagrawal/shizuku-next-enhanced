#ifndef CGROUP_H
#define CGROUP_H

// Written in Rust: native/src/cgroup.rs
extern "C" bool cgroup_switch(const char *cgroup, int pid);

namespace cgroup {
    inline bool switch_cgroup(const char *cgroup, int pid) { return cgroup_switch(cgroup, pid); }
}

#endif // CGROUP_H
