# 安全与隐私

[返回星钥](README.md) · [备份与恢复](Guide.md#restore) · [安装包校验](Checks.md)

## 反馈安全问题

请先看仓库 [Security](https://github.com/wixxm/Xingyao/security) 页面是否提供 **Report a vulnerability**。如有，请用该入口私下报告。若入口不可用，请通过已有的私密渠道联系维护者，或在 Issue 里只请求建立私密联系方式，不要贴出漏洞细节或敏感材料。

请提供版本号、Android 版本、触发条件，以及使用虚构数据的最小复现步骤。**请勿附上真实二维码、设置密钥、备份文件、账号列表、主密码、恢复码或含这些信息的日志。**

If the repository offers **Report a vulnerability**, use it to report privately. Otherwise request a private contact channel without disclosing sensitive details. Use synthetic data only.

## 数据保存在什么地方

| 数据 | 处理方式 |
| --- | --- |
| 账号与密钥 | 在应用专用的 `getNoBackupFilesDir()` 内保存加密保险库。关闭应用的系统自动备份。卸载或清除数据会丢失本机副本。 |
| 相机与图片 | 扫码时调用相机。选图时读取系统选择器提供的单张图片，在内存中处理。原图仍由原存储位置管理。 |
| 导出文件 | 由你在系统文件选择器里指定位置。星钥没有联网权限，但选择云盘时，云盘应用可能自行同步文件。 |
| 偏好设置 | 主题、截屏偏好和最近导出时间保存在本机。指纹与免密功能分别使用独立的设备密钥。 |

## 主密码与设备解锁

- 主密码通过 scrypt（N=32768、r=8、p=1，32 字节随机盐）派生密钥。保险库使用 AES-256-GCM 包装主密钥并加密账号数据。备份采用 Aegis 外层 v1、内层 v3。实现见 [Vault.java](app/src/main/java/cn/wikjx/xingyao/Vault.java)。
- [指纹解锁](app/src/main/java/cn/wikjx/xingyao/Quick.java) 要求系统逐次认证，设备可以允许其他强生物特征。系统已登记的其他人也可能通过。星钥不持有指纹模板。
- [免密进入](app/src/main/java/cn/wikjx/xingyao/DeviceAccess.java) 默认关闭。启用后由 Android Keystore 中无需逐次验证的密钥解开本机副本，持有已解锁设备的人可以看到验证码。改回密码保护会移除免密副本及其设备密钥。两种方式均不替代备份密码。
- 默认禁止截屏。关闭保护可能让录屏或屏幕共享包含敏感信息。截屏保护无法阻挡另一台相机、恶意输入法或被控制的系统。

## 密钥可能已经泄露时

先确认有其他登录方式，再到受影响的网站逐个重新绑定验证器，确认旧密钥失效。重新生成恢复代码并更新备份。仅删除图片、换主密码或再次导出旧密钥，无法撤销已经泄露的密钥。

## 已知边界

星钥尚未经过独立安全审计。测试覆盖、模拟环境和未验证项目见[验证记录](Checks.md)。文件可解密且包含所有本机账号，并不能证明每个网站仍接受对应的密钥。请保留独立恢复方式。
