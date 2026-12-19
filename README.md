# 星钥 · Xingyao 1.4.0

Android 离线 TOTP 验证器。支持 Google 身份验证器多页迁移、原始 otpauth 二维码、本机图片识别、手动添加和 Aegis 格式加密备份。没有网络权限。支持 Android 8.0 及以上。

[使用与升级指南](Guide.md) · [验证记录](Checks.md)

## 1.4.0 更新

- 首页改用带细分隔线的紧凑列表。服务名与账号放在同一个标签，支持两行显示。亮色与深色主题分别使用深蓝和浅蓝数字，扇形显示剩余时间。
- 固定顶栏和搜索框，星轨图标缩至 25dp。搜索直接筛选已有行，返回时恢复位置，锁定时清理筛选状态。
- 加入按钮按压、页面进退、菜单展开与收起、新验证码轻移等动效。先切换数字再播放过渡。页面销毁与锁定无需等待动画。
- 无新增权限，保险库格式、TOTP 计算和备份密码保持不变。

## 1.3.0 更新

- 设置增加“使用密码”开关。默认开启，切换前用主密码验证当前保险库。免密模式以独立的 AndroidKeyStore AES-GCM 密钥保护本机的主密钥副本，启用前先尝试解密。重新开启时移除免密副本与设备密钥。导出备份的格式和主密码均不改变。
- 免密时打开应用即可查看验证码，任何能使用已解锁手机的人均可查看。指纹验证与手动锁定暂停，关闭免密后恢复。设备密钥失效时回到主密码解锁。
- 顶栏增加备份图标及待备份圆点。首页移除标题和账号数，紧凑化密码输入区，应用图标改用与启动页一致的星轨图案。

## 1.2.0 更新

- 对高密度屏幕二维码增加定位方块、计时线和不同采样比例的识别回退，读码后仍需确认保存。
- 在“＋”菜单里选择本机图片，使用系统文件选择器。只读取所选图片，处理后清理像素缓冲区。
- 设置中加入“禁止截屏”开关，默认开启，同时作用于主页面与相机。关闭后系统截屏、录屏和屏幕共享可能包含敏感内容。

仅作个人辅助备份，未经独立安全审计。请保留原验证器和恢复代码。请勿把真实迁移码、保险库、签名文件或私密截图放入仓库或 Issue。

指纹解锁只在用户主动开启且密码保护启用时生效。AndroidKeyStore 内的指纹专用 AES-GCM 密钥需要每次使用时重新验证，Android 9 及以上走 BiometricPrompt、Android 8 走 FingerprintManager。设备仅额外保存被此密钥加密的主密钥，不持久化指纹或明文主密码。启用后系统允许的强生物特征均可能用于解锁。可迁移的文件继续使用原密码槽。

## 构建

需要 Linux x86_64、JDK 17、Android SDK Platform 35 和 Build Tools 35.0.1、ripgrep、zip 和 unzip。在仓库目录的上一级执行下列命令，假设仓库目录名为 Xingyao。签名文件和依赖放在源码目录外。本包不含作者签名材料。请自行提供独立的签名密钥库和仅对本人可读的密码文件，勿提交到仓库。

```sh
curl -fsSLo zxing.jar https://repo.maven.apache.org/maven2/com/google/zxing/core/3.5.3/core-3.5.3.jar
curl -fsSLo scrypt.jar https://repo.maven.apache.org/maven2/com/lambdaworks/scrypt/1.4.0/scrypt-1.4.0.jar
export BT="$ANDROID_HOME/build-tools/35.0.1"
export PLATFORM="$ANDROID_HOME/platforms/android-35/android.jar"
export KEYSTORE="$PWD/signing/app.p12"
export PASSFILE="$PWD/signing/pass"
sh Xingyao/build.sh
```

脚本核对依赖 SHA-256，用 aapt2、javac、D8、zipalign 和 apksigner 生成 `Xingyao-1.4.0.apk`。签名不同的包不能直接覆盖安装。任何换包操作前请先验证加密备份。无网络权限，无远程服务。扫码使用 ZXing Core 3.5.3，密码派生使用 Will Glozer 的 com.lambdaworks scrypt 1.4.0 的纯 Java 入口，APK 不含 native 库。许可见 `assets/`。

## 运行核心测试

在上级目录执行以下命令，使用公开模拟数据，生成 `sample.json`，不要拿它存放真实密钥。

```sh
curl -fsSLo json.jar https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar
mkdir -p testout
CP=json.jar:zxing.jar:scrypt.jar:testout
javac -encoding UTF-8 -cp "$CP" -d testout Xingyao/src/cn/wikjx/xingyao/Token.java Xingyao/src/cn/wikjx/xingyao/Vault.java Xingyao/test/Check.java
java -Xmx384m -cp "$CP" cn.wikjx.xingyao.Check
```

测试覆盖 RFC 6238 附录 B 的 18 组向量、1024 种密钥长度的 Base32 往返、ZXing 合成单码与 Google 多项迁移码、HOTP 拒绝、备份解密、错误密码及密文修改拒绝。桌面测试使用 org.json，安卓运行时使用系统的 org.json。

新增测试在上文核心测试之后运行。Upgrade 的参数应为 Check 创建的模拟样本，可用 1.0.0 版本创建的同一测试样本核对升级兼容性。模拟密钥测试无法替代硬件验证。

```sh
javac -encoding UTF-8 -cp "$CP" -d testout Xingyao/src/cn/wikjx/xingyao/FrameDecoder.java Xingyao/src/cn/wikjx/xingyao/DenseGrid.java Xingyao/src/cn/wikjx/xingyao/ScreenGrid.java Xingyao/test/Dense.java Xingyao/test/Upgrade.java Xingyao/test/Sweep.java
java -Xmx384m -cp "$CP" cn.wikjx.xingyao.Upgrade sample.json
java -Xmx384m -cp "$CP" cn.wikjx.xingyao.Dense
java -Xmx384m -cp "$CP" cn.wikjx.xingyao.Sweep
```

## 文件格式与约束

本机将加密保险库存放在 `getNoBackupFilesDir()`，使用 AtomicFile 写入。导出使用相同的密码槽，随机 12 字节 nonce 重新加密数据。scrypt 参数 N=32768、r=8、p=1，随机盐 32 字节，AES-256-GCM 包装随机主密钥，主密钥加密账号。外层为 [Aegis Vault v1](https://github.com/beemdevelopment/Aegis/blob/master/docs/vault.md)，内层为 v3。仅支持单密码槽的星钥 TOTP 备份。使用 [Aegis 官方解密脚本](https://github.com/beemdevelopment/Aegis/blob/master/docs/decrypt.py) 交叉检查了模拟文件。真实数据不应上传到在线解密服务。

导出备份与本机密码相同。没有自动同步，没有内置找回密码或变更主密码功能。设备时间须准确。界面在 Android 设备上的真实性能取决于配置和厂商相机、文件选择器。请先用低风险账号检查导入、刷新和恢复。
