# Prebuilt Arch rootfs

English | [中文](../zh-CN/prebuilt-rootfs.md)

Trierarch does not include a Linux rootfs in the APK. The optional prebuilt
Arch Linux ARM rootfs is a tested starting point for PRoot, chroot and
DroidSpaces, so you do not have to assemble Arch, Mesa, KWin and a desktop stack
from scratch.

The quickest path is `trierarch setup`. Runtime and display settings still
depend on the device, and chroot / DroidSpaces require root.

## What it contains

- Arch Linux ARM;
- Hyprland with the Noctalia rice;
- a basic KDE Plasma / Plasma Mobile setup;
- the PRoot Mesa 26 compatibility stack under `/opt/trierarch`;
- the KWin and Aquamarine compatibility files used by the sample profiles.

The rootfs does not contain `/proc`, `/sys`, `/dev`, `/run`, `/tmp` or `/data`.
Those are runtime paths and are mounted or created by the runtime.

## Download and verify

Download the asset from the [latest release](https://github.com/Beauty114514/trierarch-app/releases/latest):

```text
Trierarch-rootfs-archlinuxarm-aarch64-*.tar.xz
```

Verify it against the release `SHA256SUMS`:

```sh
sha256sum -c SHA256SUMS
```

## PRoot

For the official prebuilt archive, the shortest path is:

```sh
trierarch setup --runtime proot
```

It downloads and verifies the archive, imports it as `trierarch-arch`, and creates the PRoot Hyprland and Plasma profiles.

To import a different archive manually, download it inside the Trierarch shell. Android scoped storage can
prevent the importer from reading `/sdcard/Download` directly.

```sh
cd ~
curl -fL -o trierarch-rootfs.tar.xz "<release asset URL>"
trierarch import ~/trierarch-rootfs.tar.xz --name arch
```

Then use the PRoot sample profiles:

- [Plasma](../profiles/arch-proot-plasma-wayland-adreno.toml)
- [Hyprland](../profiles/arch-proot-hyprland-adreno.toml)

Set `rootfs` in the profile to the path printed by the import command, usually:

```text
/data/user/0/app.trierarch/files/rootfs/arch
```

Keep the Mesa and `TRIERARCH_MESA` paths from the samples. PRoot still needs
that compatibility stack.

## chroot

Extract the archive as root, then fix ownership:

```sh
su
mkdir -p /data/local/nhsystem
tar -xJf Trierarch-rootfs-archlinuxarm-aarch64-*.tar.xz \
  -C /data/local/nhsystem
chown -R 0:0 /data/local/nhsystem/arch
```

Or let setup do it as root:

```sh
trierarch setup --runtime chroot
```

This extracts the same official rootfs under `rootfs/chroot-arch` and creates the chroot profiles. Use the chroot samples:

- [Plasma](../profiles/arch-chroot-plasma-wayland-adreno.toml)
- [Hyprland](../profiles/arch-chroot-hyprland-wayland-adreno.toml)

chroot runs as root. The Hyprland sample includes
`--i-am-really-stupid`, which Hyprland requires in a root session.

## DroidSpaces

Import the `.tar.xz` through the DroidSpaces app, or let setup create a
container from the official archive as root:

```sh
trierarch setup --runtime droidspaces
```

Then use the DroidSpaces samples:

- [Plasma](../profiles/arch-droidspaces-plasma-wayland-adreno.toml)
- [Hyprland](../profiles/arch-droidspaces-hyprland-wayland-adreno.toml)

For DroidSpaces:

- enable **GPU Access** only; do not enable **Hardware Access**;
- use **NAT** networking, not host mode;
- the samples use `user = "beauty"`.

If you use the non-root `beauty` user, make sure the home directory is writable
and the user can open the GPU nodes:

```sh
chown -R 1001:1001 /home/beauty
usermod -aG droidspaces-gpu beauty
```

The rootfs was validated with root; a non-root setup may need these ownership
and group fixes.

## Notes

- The rootfs is optional and is not installed by the APK.
- Back up existing profiles and rootfs data before replacing anything.
- The image contains third-party distribution and desktop packages. Their
  licenses still apply if you redistribute it.
