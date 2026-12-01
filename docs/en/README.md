# Trierarch Documentation

English | [中文](../zh-CN/README.md)

Start with the tutorial chapters in order. They cover the CLI, runtime deployment,
profile fields, GPU assets, desktops, and finally running a sample.

## Tutorial

1. [Trierarch CLI](tutorials/01-cli.md)
2. [Deploy a runtime](tutorials/02-deploy.md)
3. [Profile fields](tutorials/03-profile-fields.md)
4. [Hardware acceleration assets](tutorials/04-hardware-acceleration.md)
5. [Desktops](tutorials/05-desktops.md)
   - [PRoot](tutorials/05-desktops-proot.md)
     - [KDE Plasma](tutorials/05-desktops-proot-kde.md)
     - [Hyprland](tutorials/05-desktops-proot-hyprland.md)
   - [chroot](tutorials/05-desktops-chroot.md)
   - [DroidSpaces](tutorials/05-desktops-droidspaces.md)
6. [Run and choose a sample](tutorials/06-run.md)

## Optional prebuilt rootfs

- [Prebuilt Arch rootfs](prebuilt-rootfs.md)


## Reference

- [Architecture](architecture.md)
- [Compatibility matrix](matrices.md)
- [Termux terminal reference](upstream/termux-terminal.md)
- [Termux:X11 reference](upstream/termux-x11.md)
- [Build notes](upstream/build.md)

## Known issues

- [Firefox under PRoot](known-issues/proot/firefox.md)
- [KDE Baloo under PRoot](known-issues/proot/baloo-tags.md)
- [PipeWire/RTKit](known-issues/pipewire-rtkit.md)
- [Adreno 740: notification/floating-window corruption](known-issues/adreno-740-ubwc.md)

## Troubleshooting notes

- [Hyprland / Aquamarine black screen](developer-preview/proot/hyprland-aquamarine.md)
