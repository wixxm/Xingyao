# 第三方组件与协议

[项目首页](../README.md) · [构建与测试](BUILD.md)

## 随 APK 分发的依赖

| 组件 | 版本 | 用途 | 随附许可 |
| --- | --- | --- | --- |
| [ZXing Core](https://github.com/zxing/zxing) | 3.5.3 | 离线读取二维码 | [Apache 2.0 及附加声明](../app/src/main/assets/ZXing-LICENSE.txt) |
| [Will Glozer · scrypt](https://github.com/wg/scrypt) | 1.4.0 | 主密码密钥派生，使用纯 Java 实现 | [Apache 2.0](../app/src/main/assets/scrypt-LICENSE.txt) |
| [Simple Icons](https://simpleicons.org/) | 13.21.0 | 内置 43 个服务图标，转换为 Android 矢量资源 | [CC0 1.0](../app/src/main/assets/Simple-Icons-LICENSE.txt) 与[商标及图标声明](../app/src/main/assets/Simple-Icons-DISCLAIMER.txt) |

图标取自 [npm 发布包](https://www.npmjs.com/package/simple-icons/v/13.21.0)，仅用于在本机辨识服务。各品牌的商标及图标权利归相应权利人所有。

其余组件的下载地址和 SHA-256 固定在 [CI 脚本](../scripts/ci.sh)。Android SDK、JDK、桌面测试用的 org.json 以及本地界面测试用的 JUnit 和 Robolectric 不随 APK 分发。

## 互操作参考

- [RFC 6238](https://www.rfc-editor.org/rfc/rfc6238) 定义基于时间的一次性密码。核心测试使用附录 B 的公开向量。
- [Google Authenticator Key URI Format](https://github.com/google/google-authenticator/wiki/Key-Uri-Format) 说明标准单项设置二维码。
- [Aegis Vault 文件格式](https://github.com/beemdevelopment/Aegis/blob/master/docs/vault.md) 和[参考解密脚本](https://github.com/beemdevelopment/Aegis/blob/master/docs/decrypt.py) 用于备份互操作验证。

星钥是独立项目。产品名称用于说明兼容性，不表示获得相关厂商认可。上述第三方许可仅适用于对应组件。星钥自身尚未选定项目级开源许可证。