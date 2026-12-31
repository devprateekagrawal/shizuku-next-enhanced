#ifndef SELINUX_H
#define SELINUX_H

// Written in Rust: native/src/selinux.rs
extern "C" {
void selinux_init();
int selinux_getcon(char **context);
int selinux_check(const char *source, const char *target, const char *tclass, const char *perm,
                  void *audit);
void selinux_freecon(char *context);
}

namespace se {
    inline void init() { selinux_init(); }

    inline int getcon(char **context) { return selinux_getcon(context); }

    inline int selinux_check_access(const char *source, const char *target, const char *tclass,
                                    const char *perm, void *audit) {
        return selinux_check(source, target, tclass, perm, audit);
    }

    inline void freecon(char *context) { selinux_freecon(context); }
}

#endif // SELINUX_H
