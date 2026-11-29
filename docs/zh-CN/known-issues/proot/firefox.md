# Firefox 在 PRoot 中崩溃或异常

[English](../../../en/known-issues/proot/firefox.md) | 中文

## 现象

Firefox 启动即退出、内容进程异常，或音频/网络行为不稳定。

## 原因

Firefox 的内容、GMP 和 socket 沙箱依赖 Linux 命名空间、`/proc` 行为和权限检查，
PRoot 的用户态视图无法完整复现这些条件。PRoot 还可能让 Firefox 误判设备离线。

## 修复：把下面整块复制到 PRoot shell

```bash
PROFILE=$(find "$HOME/.mozilla/firefox" -maxdepth 1 -type d -name '*.default*' | head -n 1)
test -n "$PROFILE"
cat >> "$PROFILE/user.js" <<'EOF'
pref("network.manage-offline-status", false);
pref("browser.offline", false);
pref("security.sandbox.content.level", 0);
pref("media.cubeb.sandbox", false);
pref("security.sandbox.socket.process.level", 0);
pref("browser.shell.checkDefaultBrowser", false);
pref("datareporting.policy.dataSubmissionEnabled", false);
pref("browser.aboutwelcome.enabled", false);
pref("browser.startup.homepage", "about:blank");
pref("layout.css.devPixelsPerPx", "1.25");
EOF
```

执行后重启 Firefox。

## 系统级替代方案

如果希望 rootfs 内所有 Firefox profile 都生效：

```bash
mkdir -p /usr/lib/firefox/defaults/pref
cat > /usr/lib/firefox/defaults/pref/trierarch-firefox.js <<'EOF'
pref("network.manage-offline-status", false);
pref("browser.offline", false);
pref("security.sandbox.content.level", 0);
pref("media.cubeb.sandbox", false);
pref("security.sandbox.socket.process.level", 0);
pref("browser.shell.checkDefaultBrowser", false);
pref("datareporting.policy.dataSubmissionEnabled", false);
pref("browser.aboutwelcome.enabled", false);
pref("browser.startup.homepage", "about:blank");
pref("layout.css.devPixelsPerPx", "1.25");
EOF
```

Firefox ESR 使用 `/usr/lib/firefox-esr/defaults/pref/`。

如果沙箱配置仍不生效，启动 Firefox 时加：

```bash
export MOZ_DISABLE_CONTENT_SANDBOX=1
export MOZ_DISABLE_GMP_SANDBOX=1
export MOZ_DISABLE_RDD_SANDBOX=1
export MOZ_DISABLE_SOCKET_PROCESS_SANDBOX=1
export MOZ_DISABLE_UTILITY_SANDBOX=1
export MOZ_SHM_NO_SEALS=1
```

不要强制设置 `MOZ_ENABLE_WAYLAND`，除非你明确在测试对应路径。保持未设置，让
Firefox 自己选择；强制 `0` 会破坏原生 Wayland，强制 `1` 会破坏只能走 XWayland
的环境。

## Trierarch 当前 PRoot profile

当前 Arch PRoot Hyprland profile 使用系统级 pref：

```text
/usr/lib/firefox/defaults/pref/trierarch-firefox.js
```

会话启动时同时导出上面的六个沙箱变量。profile 不设置
`MOZ_ENABLE_WAYLAND`，由 Firefox 自己选择协议。

## 说明

`layout.css.devPixelsPerPx` 只控制 Firefox 自己的界面缩放，不改变整个桌面缩放。
按屏幕情况调整 `1.25`。

## 警告

关闭 Firefox 沙箱会削弱隔离。只建议在本地、可信的 PRoot 会话中使用；不要在
没有额外隔离的情况下用同一配置浏览不可信内容。
