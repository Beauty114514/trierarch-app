# Trierarch

English | [中文](README.zh-CN.md)

### The all-in-one Linux workstation in your pocket.

Trierarch turns an Android phone or tablet into a local Linux machine. It gives
you a real terminal, X11 and Wayland desktops, and three ways to run a Linux
userspace: PRoot, chroot, and DroidSpaces containers.

No virtual machine. No CPU emulation. No cloud desktop. The Linux environment
runs on the device you are already holding, and Trierarch handles the parts
that normally make that experience painful: display surfaces, input, audio,
GPU paths, and session cleanup.

## Getting started

### Quick setup

If you do not want to assemble the rootfs, Mesa, KWin and profiles yourself,
start from the official prebuilt Arch rootfs:

```sh
trierarch setup
```

It downloads, verifies and deploys the rootfs, then creates both the Hyprland
and Plasma profiles.

- No root: PRoot
- Root required: chroot, DroidSpaces

```sh
trierarch setup --runtime proot
trierarch setup --runtime chroot
trierarch setup --runtime droidspaces
```

### Manual setup

If you want to choose your own distro, rootfs, desktop environment, or build
everything from scratch, start with the deployment tutorial:

1. [Deploy a runtime](docs/en/tutorials/02-deploy.md)
2. [Profile fields](docs/en/tutorials/03-profile-fields.md)
3. [Hardware acceleration](docs/en/tutorials/04-hardware-acceleration.md)
4. [Desktops](docs/en/tutorials/05-desktops.md)
5. [Run and choose a sample](docs/en/tutorials/06-run.md)

Reference: [Documentation index](docs/en/README.md) ·
[Compatibility matrix](docs/en/matrices.md) ·
[中文文档](docs/zh-CN/README.md).

---

## A Trierarch remake

This repository is the **current, rewritten Trierarch**. The earlier Trierarch
version has been rewritten: its old codebase and early optimization notes are
not the current implementation. The Android app, native runtime integration and
session model in this repository, together with the build recipes in
`trierarch-packages`, are the new version. Early workarounds are kept only in the
known-issues notes for older environments.

---

## Why choose Trierarch

Many ways to run Linux on Android stop at a terminal or, at best, X11.
Trierarch's biggest difference is that it also gives you a real Wayland
session: a nested compositor such as KDE Plasma (KWin) or Hyprland, with its
native effects, animations and window management.

That is the capability this project is built around. Shell and X11 are
supported too, but they are not the reason Trierarch exists.

On top of that, Trierarch turns the usual pile of scripts, sockets, environment
variables and half-configured desktops into a managed session:

- start a runtime from a profile;
- attach a terminal, an X11 display, or a Wayland desktop;
- forward touch, keyboard, mouse and IME input;
- route audio through PipeWire;
- stop what was started when the session ends.

It is built for people who want a small, local Linux machine on a device they
already carry — not a remote desktop and not a toy terminal.

## Screenshots

Phone screenshots from the current build, landscape:

![Arch Linux KDE Plasma Wayland desktop on Trierarch](docs/assets/screenshots/arch-droidspace-plasma-wayland-phone.jpg)

| Arch Linux + Hyprland | Kali Linux + Plasma |
| --- | --- |
| ![Arch Linux Hyprland on Trierarch](docs/assets/screenshots/arch-droidspace-hyprland-phone.jpg) | ![Kali Linux Plasma on Trierarch](docs/assets/screenshots/kali-chroot-plasma-wayland-phone.jpg) |

PRoot + Hyprland on a foldable phone:

![Arch Linux Hyprland under PRoot on Trierarch](docs/assets/screenshots/arch-proot-hyprland-foldable-phone.png)

## What you can run

| Runtime | Root | Best for |
| --- | --- | --- |
| **DroidSpaces** | Yes | Containers with their own init/systemd, started and stopped by Trierarch when it owns them |
| **chroot** | Yes | A full rootfs on the device, with a session supervisor that cleans up after the app |
| **PRoot** | No | A Linux userspace without root, kept inside the app's private storage |

Trierarch is the shell, not the distribution. Bring your own rootfs or
DroidSpaces container, or start from the optional prebuilt Arch rootfs;
Trierarch starts it, displays it, and manages its lifetime.

## Runtime scope and extensibility

Trierarch's session model is not tied to these three runtimes: in principle it
can be adapted to other ways of running Linux on Android.

Trierarch currently maintains **PRoot, chroot and DroidSpaces** because those
are the three the developer uses day to day. That is not a claim that other
runtimes are impossible or unsupported by design.

If you want another runtime added, open an issue and describe your use case.
Adding a new runtime is real design, implementation and testing work, and
development takes time. Please be patient.

## Desktops and graphics

- **Terminal** — a real TTY with touch scrolling, soft keyboard and hardware
  keyboard support.
- **Wayland** — KDE Plasma, Hyprland and other nested compositors through
  Trierarch's Wayland host.
- **X11** — XFCE, KDE and other X11 desktops through Trierarch's built-in X
  server.
- **Graphics paths** — llvmpipe software rendering, VirGL, Venus, or direct
  Qualcomm Adreno, depending on the device and profile.

Graphics acceleration is device- and profile-dependent. llvmpipe is the
compatibility path; VirGL, Venus and Adreno are for devices and desktops where
the matching guest/host stack is available. Trierarch does not promise the same
GPU behavior on every phone.

## Device support and stability

Trierarch is primarily developed and recommended for **Qualcomm Snapdragon
devices**, especially Adreno-based phones and tablets. That is where the
freedreno/Turnip/Adreno graphics stack is tested most and where the most
complete experience is expected.

Other SoCs can run the terminal, PRoot, chroot and DroidSpaces paths, but their
GPU drivers are less complete. Expect more missing graphics features, more
fallbacks to software rendering, and more device-specific problems.

For desktops, **Wayland is Trierarch's main differentiator**: it is what lets
you run Plasma, Hyprland and other nested compositors with their native
effects. It is also the fastest-moving part of the stack; technology that a
stable setup relied on is often removed or changed in newer compositor
versions. **X11 remains the safer fallback** for VirGL-style graphics and
long-lived desktops, but it is not the reason this project exists.

### Rooted and unrooted devices

A **rooted device can use Trierarch more completely**: DroidSpaces and chroot
can give the guest direct Adreno access, so Plasma/Hyprland Wayland effects and
the full GPU desktop path are available.

An **unrooted device is limited to PRoot** for a rootless Linux userspace.
PRoot's Linux environment is not complete: running a full desktop or window
manager has substantial limitations and often needs extra compatibility patches,
and development is still in progress. Some terminal, software Wayland/Sway and
host-side VirGL X11 paths work today. KDE Plasma Wayland on PRoot is supported
with the KWin compatibility and guest GPU components. The exact tested
combinations are listed in the
[compatibility matrix](docs/en/matrices.md); treat the matrix as the source of
truth rather than assuming every desktop works or fails.

### 32-bit (armeabi-v7a) devices

An `armeabi-v7a` build is experimental and software-rendered:

- `trierarch setup` installs the stock Arch Linux ARM armv7 rootfs and creates
  one terminal profile per runtime, with no Plasma or Hyprland profiles. Run
  `pacman-key --init && pacman-key --populate archlinuxarm` before using pacman.
  [This sway profile](docs/profiles/arch-proot-sway-armv7.toml) starts a
  Wayland session
- the X11 and Wayland hosts need Android 8.0 (API 26) or newer;
- no AdrenoTools, Turnip or Zink
- the rootfs is Arch Linux ARM's `latest` tarball pinned by SHA-256. Setup
  fails when upstream replaces it; update Trierarch or use `trierarch import`
- tested on a Galaxy S9 (Android 10).

## Input, audio and storage

- Touch, physical keyboard, mouse and virtual keyboard input;
- rooted builds capture external physical keyboards through a root evdev
  helper, so system-reserved Super/Meta shortcuts reach Wayland;
- an IME bridge for desktop sessions;
- PipeWire audio for PRoot, chroot and DroidSpaces sessions;
- app-private storage for profiles and rootfs images;
- Android's document provider for moving files in and out.

## Sessions that clean up after themselves

Leaving a Linux desktop running in the background is useful. Leaving an
orphaned container behind is not.

- **PRoot** processes live with the app/PTY and end with the session.
- **chroot** sessions are watched by an owner supervisor and end when the app
  disappears.
- **DroidSpaces** containers that Trierarch started are stopped when the app
  exits or is force-stopped.

Containers that were already running before Trierarch are left alone. Trierarch
only cleans up what it started.

## Related repositories

Trierarch is split into two repositories:

- [trierarch-app](https://github.com/Beauty114514/trierarch-app) — the Android app, CLI, profiles, and documentation (this repository).
- [trierarch-packages](https://github.com/Beauty114514/trierarch-packages) — the native side: the Wayland/X11 hosts, PRoot/chroot/DroidSpaces helpers, PipeWire/VirGL/AdrenoTools integration, Mesa/KWin/aquamarine/IME build recipes and compatibility shims, the session supervisor, input/GPU probes, and the sources used to produce release assets. Regular users only need the APK and release assets; this repository is for building, auditing, or contributing to the native components.

## Project status

Trierarch is an **early-stage project**. The terminal, PRoot, chroot and core
desktop paths are usable, but Trierarch is not a finished product.

Some parts can be genuinely frustrating right now: GPU behavior and nested
Wayland vary by device and distribution, audio and input can have
device-specific quirks, and some graphics paths are still experimental. Expect
rough edges, incomplete features and occasional breakage.

The developers are actively working on these problems. Fixes, compatibility
work and cleanup are ongoing, and the project will keep changing as that work
lands. If something does not work on your device, it is not being ignored — it
is part of the work still in progress.

## Built on other projects

Trierarch is the shell, not the whole stack. It uses, builds on, or
redistributes components, binaries and data from other projects. Copyright and
license notices remain with their upstream authors; none of the following is
claimed as Trierarch's own work.

| Component | Upstream / pinned revision | What Trierarch uses | License |
| --- | --- | --- | --- |
| **Termux terminal** | [termux/termux-app](https://github.com/termux/termux-app), commit `3df69d1da197dd9bd71a3bafd902dffd720576b4` | `com.termux.terminal`, `com.termux.view` | Termux repo is GPL-3.0; `terminal-emulator`/`terminal-view` are Apache-2.0 per Termux's notices |
| **Termux:X11 / Lorie** | [termux/termux-x11](https://github.com/termux/termux-x11), commit `9471ad977d21b7c7bec45117008f74f330d45983` | `libXlorie.so` and XKB runtime asset | GPL-3.0-or-later |
| **PRoot** | [termux/proot](https://github.com/termux/proot), commit `a89b3732ec6ae1db674510f0843b2f3db54d0a2f` | `proot` and `loader` Android binaries | GPL-2.0-only |
| **virglrenderer** | [virgl/virglrenderer](https://gitlab.freedesktop.org/virgl/virglrenderer), `1.3.0` | Android vtest/Venus host server | MIT |
| **Mesa 27 root / lfdevs Freedreno** | Mesa upstream; [lfdevs Mesa fork](https://github.com/lfdevs/mesa-for-android-container) tag `mesa-27.0.0-devel-20261025-r1`; [lfdevs packaging](https://github.com/lfdevs/archlinuxarm-PKGBUILDs) commit `8a29bd2e...` | Root/chroot/DroidSpaces Adreno paths; Trierarch `mesa-adreno` recipe | Mesa per-file licenses (MIT / BSD-3-Clause / SGI-B-2.0); Trierarch patches/recipes GPL-3.0 unless a file says otherwise |
| **Mesa 26 PRoot (noroot)** | [Droid-Deck/DroidDeck](https://github.com/Droid-Deck/DroidDeck), Mesa `26.0.8-1ubuntu0.3+droiddeck1` | PRoot `mesa-26.0-noroot.tar.zst`; Zink/Turnip guest stack | Mesa per-file licenses; retain DroidDeck packaging notices |
| **ANGLE** | [google/angle](https://chromium.googlesource.com/angle/angle), Termux package `2.1.24923-f09a19ce-2` | Vulkan/GL backends used by the VirGL host | BSD-3-Clause |
| **libepoxy** | [anholt/libepoxy](https://github.com/anholt/libepoxy), `1.5.10` | EGL/GL function dispatch | MIT |
| **PipeWire** | [pipewire/pipewire](https://gitlab.freedesktop.org/pipewire/pipewire), `1.4.9-1` | Android audio server | MIT |
| **WirePlumber** | [pipewire/wireplumber](https://gitlab.freedesktop.org/pipewire/wireplumber), `0.5.13` | Session/policy manager | MIT |
| **Local Desktop AAudio sink** | [localdesktop](https://github.com/localdesktop/localdesktop.github.io/tree/0543368d3262e098b92ff0305e149ff0d1fce3e1), commit `0543368d...` | AAudio-backed `Audio/Sink` | GPL-3.0 |
| **Wayland / wayland-protocols** | [wayland](https://gitlab.freedesktop.org/wayland/wayland) | Host compositor and protocols | MIT |
| **libffi** | [libffi/libffi](https://github.com/libffi/libffi) | Wayland server support | MIT |
| **X.Org XKB data** | XKeyboardConfig | XKB rules bundled for Lorie | X11-style |
| **DroidSpaces** | [Droidspaces-OSS](https://github.com/ravindu644/Droidspaces-OSS) | Optional external container runtime | GPL-3.0 |
| **AndroidX / Kotlin** | Android Open Source Project / JetBrains | App UI and Kotlin runtime | Apache-2.0 |

Additional notes:

- PRoot's build also uses **talloc** (LGPL-3.0-or-later) and
  **libandroid-shmem** (BSD-3-Clause); see `trierarch-packages/proot/UPSTREAM.md`
  in the packages repository.
- The root Mesa asset is a derivative chain (Mesa → lfdevs fork → lfdevs
  packaging → Trierarch `mesa-adreno`), not a single MIT component. The Arch
  recipe pins the ifdevs packaging commit by default; see
  `trierarch-packages/mesa-adreno/UPSTREAM.md` and record the exact revision for
  each release.
- The PRoot no-root Mesa asset (`mesa-26.0-noroot.tar.zst`) is imported from
  DroidDeck (`26.0.8-1ubuntu0.3+droiddeck1`), not built from Trierarch's
  `mesa-adreno` recipe.
- The guest environments themselves — KDE Plasma/KWin, Hyprland/aquamarine,
  XFCE and the Linux distributions — are external projects supplied by the
  user's rootfs or container. Trierarch supports them but does not bundle them.
- Exact pins, patch series and provenance notes live in the package
  `UPSTREAM.md` files and in
  [Termux terminal tracking](docs/en/upstream/termux-terminal.md) and
  [Termux:X11 tracking](docs/en/upstream/termux-x11.md).
- Some of these components are copyleft. If you redistribute binaries, keep
  their copyright/license notices and comply with their licenses; Trierarch
  does not relicense them.

## License

Trierarch is released under the **GNU General Public License, version 3**.
The full text is in [LICENSE](LICENSE).

Upstream components keep their own licenses; see
[Built on other projects](#built-on-other-projects) and the exact pins in the
package `UPSTREAM.md` files. Trierarch does not relicense them. In particular:

- Termux's `terminal-emulator` and `terminal-view` modules retain their
  Apache-2.0 exception;
- Termux:X11 / Lorie and the Local Desktop AAudio sink are GPL-3.0;
- PRoot is GPL-2.0-only and is distributed as a separate executable, not linked
  into the Trierarch app.

The formal component-by-component attribution, pinned revisions and source
locations are in [THIRD_PARTY.md](THIRD_PARTY.md). The short redistribution
notice is [NOTICE](NOTICE).
