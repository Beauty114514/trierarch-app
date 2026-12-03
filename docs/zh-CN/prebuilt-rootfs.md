# 预制 Arch rootfs

[English](../en/prebuilt-rootfs.md) | 中文

Trierarch 的 APK 不内置 Linux rootfs。可选的预制 Arch Linux ARM rootfs 是一份
经过测试的起点，支持 PRoot、chroot 和 DroidSpaces，省去自己准备 Arch、Mesa、
KWin 和桌面环境的过程。

最快的路径是 `trierarch setup`；运行时和显示配置仍要按设备调整，
chroot / DroidSpaces 还需要 root。

## 包含内容

- Arch Linux ARM；
- Hyprland + Noctalia 美化；
- 基础的 KDE Plasma / Plasma Mobile 配置；
- `/opt/trierarch` 下供 PRoot 使用的 Mesa 26 兼容栈；
- 样例 profile 使用的 KWin 和 Aquamarine 兼容文件。

rootfs 不包含 `/proc`、`/sys`、`/dev`、`/run`、`/tmp` 和 `/data`。
这些由运行时挂载或创建。

## 下载和校验

从 [latest release](https://github.com/Beauty114514/trierarch-app/releases/latest)
下载：

```text
Trierarch-rootfs-archlinuxarm-aarch64-*.tar.xz
```

用 release 里的 `SHA256SUMS` 校验：

```sh
sha256sum -c SHA256SUMS
```

## PRoot

使用官方预制归档时，最短的路径是：

```sh
trierarch setup --runtime proot
```

它会下载并校验归档，导入为 `trierarch-arch`，然后创建 PRoot Hyprland 和 Plasma profile。

如果要手动导入其他归档，再在 Trierarch shell 里下载。Android 的 Scoped Storage 可能让 importer 无法直接
读取 `/sdcard/Download`。

```sh
cd ~
curl -fL -o trierarch-rootfs.tar.xz "<release asset URL>"
trierarch import ~/trierarch-rootfs.tar.xz --name arch
```

然后使用 PRoot 样例：

- [Plasma](../profiles/arch-proot-plasma-wayland-adreno.toml)
- [Hyprland](../profiles/arch-proot-hyprland-adreno.toml)

把 profile 里的 `rootfs` 改成导入命令输出的路径，通常是：

```text
/data/user/0/app.trierarch/files/rootfs/arch
```

Mesa 和 `TRIERARCH_MESA` 相关的路径要保留，PRoot 仍然需要这套兼容栈。

## chroot

以 root 解压，然后修正所有权：

```sh
su
mkdir -p /data/local/nhsystem
tar -xJf Trierarch-rootfs-archlinuxarm-aarch64-*.tar.xz \
  -C /data/local/nhsystem
chown -R 0:0 /data/local/nhsystem/arch
```

也可以让 setup 以 root 自动完成：

```sh
trierarch setup --runtime chroot
```

它会把同一份官方 rootfs 解压到 `rootfs/chroot-arch` 并创建 chroot profile。使用 chroot 样例：

- [Plasma](../profiles/arch-chroot-plasma-wayland-adreno.toml)
- [Hyprland](../profiles/arch-chroot-hyprland-wayland-adreno.toml)

chroot 以 root 运行，Hyprland 样例已经带上 `--i-am-really-stupid`。

## DroidSpaces

通过 DroidSpaces App 导入 `.tar.xz`，或者以 root 让 setup 自动创建容器：

```sh
trierarch setup --runtime droidspaces
```

然后使用 DroidSpaces 样例：

- [Plasma](../profiles/arch-droidspaces-plasma-wayland-adreno.toml)
- [Hyprland](../profiles/arch-droidspaces-hyprland-wayland-adreno.toml)

DroidSpaces 下注意：

- 只开启 **GPU Access**，不要开启 **Hardware Access**；
- 网络使用 **NAT**，不要用 host；
- 样例使用 `user = "beauty"`。

如果使用非 root 的 `beauty` 用户，要确保 home 可写，并且该用户能打开 GPU 节点：

```sh
chown -R 1001:1001 /home/beauty
usermod -aG droidspaces-gpu beauty
```

这份 rootfs 是用 root 验证的；非 root 配置可能需要上述所有权和组修正。

## 说明

- rootfs 是可选项，不会随 APK 自动安装。
- 替换前备份现有 profile 和 rootfs 数据。
- 镜像内含第三方发行版和桌面包；重新分发时仍需遵守各自许可证。
