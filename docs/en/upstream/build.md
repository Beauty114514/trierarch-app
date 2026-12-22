# Building

English | [中文](../../zh-CN/upstream/build.md)

Development requirements:

- JDK 21;
- Android SDK/NDK;
- Rust with `cargo-ndk`;
- Meson/Ninja;
- guest cross compilers used by the asset tasks (for example
  `aarch64-linux-gnu-gcc`).

Build the APK:

```sh
./gradlew :app:assembleDebug
```

Output:

```
app/build/outputs/apk/debug/app-debug.apk
```

Select ABIs with `-Ptrierarch.abis` (default `arm64-v8a`; `armeabi-v7a`, or
both comma-separated):

```sh
./gradlew :app:assembleDebug -Ptrierarch.abis=armeabi-v7a
```

Add `-Ptrierarch.appIdSuffix=.armv7` to install beside another build.

Each selected ABI needs the companion packages under
`trierarch-packages/<pkg>/dist/android/<abi>/`. Build `proot`, `x11-host`,
`wayland-host` and `virgl-host` with `scripts/build-android.sh <abi>`, and
`pipewire-host` with `scripts/package-android.sh <abi>` (see each README).

Guest builds get `TRIERARCH_ARCH=arm64|armhf`. arm64 uses
`CC=aarch64-linux-gnu-gcc`. armhf uses clang with a Debian Bookworm armhf
sysroot fetched on demand, and needs `clang` and `ld.lld` or an Android NDK.
Override with `-Ptrierarch.guestCc.<aarch64|armhf>=<command>` and
`-Ptrierarch.guestSysroot.<aarch64|armhf>=<dir>`.

`armeabi-v7a` limitations:

- no AdrenoTools, Turnip or Zink
- PipeWire and ANGLE are prebuilt Termux `arm` packages pinned by pool path;
  the build breaks when Termux removes them
- the PipeWire bundle also needs cargo with the `armv7-linux-androideabi`
  target, libclang, and patchelf or pip

The build also compiles:

- the Rust PTY/native library;
- the PRoot runtime;
- X11/Termux:X11;
- VirGL/Venus components;
- the Wayland IME bridge;
- the chroot session supervisor;
- the DroidSpaces owner supervisor;
- the PipeWire runtime.

---
