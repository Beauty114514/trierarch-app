# Trierarch 文档

[English](../en/README.md) | 中文

按顺序阅读教程章节：CLI、运行环境部署、profile 字段、GPU 资产、桌面，最后运行样例。

## 教程

1. [Trierarch CLI](tutorials/01-cli.md)
2. [部署运行环境](tutorials/02-deploy.md)
3. [Profile 字段](tutorials/03-profile-fields.md)
4. [硬件加速资产](tutorials/04-hardware-acceleration.md)
5. [桌面](tutorials/05-desktops.md)
   - [PRoot](tutorials/05-desktops-proot.md)
     - [KDE Plasma](tutorials/05-desktops-proot-kde.md)
     - [Hyprland](tutorials/05-desktops-proot-hyprland.md)
   - [chroot](tutorials/05-desktops-chroot.md)
   - [DroidSpaces](tutorials/05-desktops-droidspaces.md)
6. [运行和选择样例](tutorials/06-run.md)

## 可选预制 rootfs

- [预制 Arch rootfs](prebuilt-rootfs.md)


## 参考

- [架构](architecture.md)
- [兼容性矩阵](matrices.md)
- [Termux terminal 参考](upstream/termux-terminal.md)
- [Termux:X11 参考](upstream/termux-x11.md)
- [构建说明](upstream/build.md)

## 已知问题

- [PRoot 下的 Firefox](known-issues/proot/firefox.md)
- [PRoot 下的 KDE Baloo](known-issues/proot/baloo-tags.md)
- [PipeWire/RTKit](known-issues/pipewire-rtkit.md)
- [Adreno 740：通知栏/悬浮窗花屏](known-issues/adreno-740-ubwc.md)

## 故障排查记录

- [Hyprland / Aquamarine 黑屏](developer-preview/proot/hyprland-aquamarine.md)
