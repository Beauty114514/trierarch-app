# 构建

中文 | [English](../../en/upstream/build.md)

开发构建需要：

- JDK 21；
- Android SDK/NDK；
- Rust 和 `cargo-ndk`；
- Meson/Ninja；
- 构建 guest 资源所需的交叉编译器（如 `aarch64-linux-gnu-gcc`）。

构建 APK：

```sh
./gradlew :app:assembleDebug
```

产物：

```
app/build/outputs/apk/debug/app-debug.apk
```

用 `-Ptrierarch.abis` 选择 ABI（默认 `arm64-v8a`；也可用 `armeabi-v7a`，
或用逗号同时指定两者）：

```sh
./gradlew :app:assembleDebug -Ptrierarch.abis=armeabi-v7a
```

加上 `-Ptrierarch.appIdSuffix=.armv7` 可与其他构建并存安装。

每个选中的 ABI 都需要
`trierarch-packages/<pkg>/dist/android/<abi>/` 下的配套包。`proot`、
`x11-host`、`wayland-host` 和 `virgl-host` 用 `scripts/build-android.sh <abi>`
构建，`pipewire-host` 用 `scripts/package-android.sh <abi>`（详见各自 README）。

guest 构建会收到 `TRIERARCH_ARCH=arm64|armhf`。arm64 使用
`CC=aarch64-linux-gnu-gcc`。armhf 使用 clang 和按需下载的 Debian Bookworm
armhf sysroot，需要 `clang` 以及 `ld.lld` 或 Android NDK。可用
`-Ptrierarch.guestCc.<aarch64|armhf>=<command>` 和
`-Ptrierarch.guestSysroot.<aarch64|armhf>=<dir>` 覆盖。

`armeabi-v7a` 的限制：

- 没有 AdrenoTools、Turnip 和 Zink
- PipeWire 和 ANGLE 是按 pool 路径固定的 Termux `arm` 预编译包，Termux 删除
  这些文件后构建会失败
- PipeWire 包还需要带 `armv7-linux-androideabi` target 的 cargo、libclang，以及
  patchelf 或 pip

构建脚本会同时编译：

- Rust PTY/native 库；
- PRoot 运行库；
- X11/Termux:X11；
- VirGL/Venus 组件；
- Wayland IME bridge；
- chroot session supervisor；
- DroidSpaces owner supervisor；
- PipeWire 运行时。

---
