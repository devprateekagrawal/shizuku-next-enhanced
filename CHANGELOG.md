# Changelog

Older versions are described on the [Releases](https://github.com/devprateekagrawal/shizuku-next-enhanced/releases) page.

## 14.1.25

### New: Hiding check

- **Test what an app can read before you open it.** Open Hiding > Hiding check, choose an app and press Test. The
  settings are hidden as they would be when that app opens, each one is read the way any normal app reads it, and
  everything is put back. The app itself is never opened.
- Each of the 7 settings is shown as hidden or visible. For a visible one the page says why and has the button that
  fixes it.
- Results are kept for each app, and marked when you changed something after the test.
- If a test is interrupted, your settings are put back the next time the app starts.

### Small fixes

- The Start icon in the "Shizuku is stopped" banner is easy to see on its button, on every screen.
- The Hiding page and Home say "1 app" and "1 setting" instead of "1 apps" and "1 settings".
- Home in the Apple and Material Expressive designs shows the real number of hidden settings and allowed apps. It always
  said 0.

## 14.1.24

The app's own native code is now written in Rust instead of C++. Nothing is meant to look or work differently: 14.1.21
is the reference, and the old and new code were compared with the same inputs.

### Rewritten in Rust

- **Starter** (`libshizuku.so`), the program that starts the Shizuku server over ADB or root. Its messages, exit codes,
  arguments and log file are the same as before. (14.1.24)
- **Starter helpers**: finding and recognising a running server, switching the mount namespace and cgroup,
  and the SELinux checks. (14.1.23)
- **Wireless pairing** (`libadb.so`): the key exchange and encryption steps behind the pairing code. (14.1.22)

### Still in C++

- The thin layer that connects the pairing code to the app, and BoringSSL, which does the cryptography itself.
- The `rish` terminal, which comes from the Shizuku-API project.

### Not changed

- Hiding, recovery grace, start on boot, the watchdog and every screen. No Kotlin or Java code was touched.

### Tested

- On a OnePlus 13R with Android 17: wireless pairing, starting over ADB, and start on boot before the first unlock.
- Not tested on a phone yet: root start and 32-bit phones.

### For builders

- Building the app now also needs Rust 1.100.1 with the Android targets. See [Build](README.md#build).
