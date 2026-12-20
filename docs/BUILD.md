# 构建与测试

[项目首页](../README.md) · [工作流](../.github/workflows/android.yml) · [构建脚本](../build.sh) · [验收记录](../Checks.md)

星钥使用原生 Java 和 Android SDK 命令行工具。目标 API 35，最低 API 26。下面的命令在仓库根目录执行，适用于 Linux x86_64、JDK 17。需要 Bash、Git、curl、Python 3、zip、unzip 和 sha256sum。

## 与 GitHub Actions 一致的构建

```bash
bash scripts/ci.sh
```

脚本下载并校验 Android Platform 35、Build Tools 35.0.1、ZXing、scrypt 和测试所需的 org.json，执行编译、打包、对齐和核心测试。依赖版本、来源与摘要在 [scripts/ci.sh](../scripts/ci.sh) 中。构建机需要联网，应用本身不申请联网权限。

成功后 `build/` 中包含未签名 APK、`SHA256SUMS` 和 `commit.txt`。**未签名包不可直接安装。** 供安装的版本从 [Releases](https://github.com/wixxm/Xingyao/releases/latest) 下载。两个阶段的摘要不同。

## 本地签名构建

如已安装 SDK，并已在仓库外准备个人测试签名，可按下面的方式构建。示例使用与 CI 相同的 JAR 文件，`KEYSTORE` 和 `PASSFILE` 请指向你自己的文件。密码文件只应允许本人读取。

```bash
export BT="$ANDROID_HOME/build-tools/35.0.1"
export PLATFORM="$ANDROID_HOME/platforms/android-35/android.jar"
export DEPS="$(mktemp -d)"
export DEST="$PWD/build"
mkdir -p "$DEST"
curl -fsSL https://repo.maven.apache.org/maven2/com/google/zxing/core/3.5.3/core-3.5.3.jar -o "$DEPS/zxing.jar"
curl -fsSL https://repo.maven.apache.org/maven2/com/lambdaworks/scrypt/1.4.0/scrypt-1.4.0.jar -o "$DEPS/scrypt.jar"
export KEYSTORE="$HOME/.android/xingyao-test.p12"
export PASSFILE="$HOME/.android/xingyao-test.pass"
sh build.sh
```

`build.sh` 在编译前核对 JAR 摘要。只需要未签名 APK 时使用 `sh build.sh --unsigned`。个人签名与正式版不同，请使用单独的测试设备或模拟器，不要卸载存有真实账号的应用来解决签名冲突。

## 测试覆盖

| 测试 | 作用 |
| --- | --- |
| [Check](../test/Check.java) | RFC 6238 标准向量、Base32 往返、二维码解析、加密恢复和错误输入拒绝。 |
| [Upgrade](../test/Upgrade.java) | 合成双页迁移、混合页跳过及模拟设备密钥。CI 传入当次 Check 的样本。验证跨版本兼容时，应单独使用旧版生成的同一合成样本。 |
| [Dense](../test/Dense.java) 和 [Sweep](../test/Sweep.java) | 43 组尺寸、方向、偏移、噪声及反色组合。 |
| [Ui](../test/Ui.java) | 本地 Robolectric 4.14.1 / JUnit 4.13.2 / Android 15，使用 LEGACY 图形与 SQLite 模式。设备密钥由测试密钥替代。此项不在当前 CI 中。 |

## 发布流程

推送 `release/**` 分支会触发工作流。也可在 Actions 选择 **Android APK → Run workflow**。工作流只有仓库读取权限，上传未签名构建产物并保留 7 天。它不会创建正式 Release。

维护者核对构建提交、测试结论及未签名产物摘要后，在本地用原证书签名，执行 `apksigner verify --verbose --print-certs` 并为签名后的 APK 生成 `SHA256SUMS`。发布标签指向构建使用的完整提交。发布后回下载附件，复核摘要与签名。签名材料不能进入源码、Actions 日志或构建产物。
