![星钥 Xingyao · Android 离线 TOTP 验证器](docs/media/orbit.png)

<p align="center">
  <strong><a href="https://github.com/wixxm/Xingyao/releases/latest">下载 Android 安装包</a></strong>　·　<a href="Guide.md">使用指南</a>　·　<a href="Checks.md">核验安装包</a>　·　<a href="README.en.md">English</a>
</p>

**星钥** 是一款 Android 离线两步验证器。你可以把 Google 身份验证器中的账号迁到备用机，断网后照常生成动态验证码，再把密钥导出成一份自己保管的加密备份。

无需注册或登录。应用不申请联网权限，也不会自动同步账号。

> **首次安装**　支持 Android 8.0 及以上。在 [Releases](https://github.com/wixxm/Xingyao/releases/latest) 的 **Assets** 中选择以 `.apk` 结尾的文件。升级前先核验备份，保留原应用并直接覆盖安装。

## 从旧手机到新手机

1. **导入**　在旧手机的 Google 身份验证器中选择「转移账号 → 导出账号」。在星钥点「＋ → 扫码导入」，逐张确认。多页可以乱序扫描，相同密钥和参数会自动去重。
2. **核对**　选同一个账号，在两部手机上比对连续两轮验证码。如果不一致，先检查系统时间。留意导入页标注的跳过项。
3. **备份**　点顶栏的备份图标，导出加密文件。重新选择这份文件，输入主密码，点「只核对，不合并」。确认密钥和参数齐全后，把文件和密码分开保管。

**换机时**，在新设备首次打开星钥，选择「从星钥加密备份恢复」。已有保险库也可以[核对并合并账号](Guide.md#restore)。

## 日常使用

<p align="center">
  <img src="docs/media/preview.jpg" width="640" alt="浅色验证码列表与深色添加菜单，使用虚构账号的界面示意">
  <br>
  <sub>浅色首页与深色添加菜单 · 界面示意，全部为虚构数据</sub>
</p>

| 想做什么 | 在星钥中操作 |
| --- | --- |
| 快速找码 | 按服务或账号搜索。6 位、8 位数字分组显示，扇形提示剩余时间。 |
| 添加账号 | 扫描二维码、选择本机图片、手动输入设置密钥，或合并一份备份。 |
| 保护本机 | 默认启用密码和截屏保护，可使用系统生物识别解锁。关闭密码后，能使用已解锁手机的人都能查看验证码。 |
| 检查备份 | 顶栏黄点提示有变更待导出。选择已有文件，可检查备份是否覆盖本机全部密钥及参数。 |

## 兼容范围与安全

- 支持 [RFC 6238](https://www.rfc-editor.org/rfc/rfc6238) 时间型验证码（TOTP），支持 SHA-1、SHA-256、SHA-512。计数型 HOTP、短信、推送确认和通行密钥不在支持范围内。
- 备份采用 [Aegis Vault](https://github.com/beemdevelopment/Aegis/blob/master/docs/vault.md) 加密格式。星钥恢复功能面向自身导出的文件，详见[兼容性说明](Guide.md#compatibility)。
- **迁移二维码含有长期密钥。** 不要把它发到聊天、Issue 或在线识码网站。保留各网站的恢复代码。每次新增或重新绑定账号后，重新导出并核验备份。

本项目未经独立安全审计。请先用低风险账号验证迁移和恢复流程，保留原有登录方式。

[安全与隐私](SECURITY.md) · [更新记录](CHANGELOG.md) · [构建与测试](docs/BUILD.md) · [参与贡献](CONTRIBUTING.md) · [第三方许可](docs/DEPENDENCIES.md)
