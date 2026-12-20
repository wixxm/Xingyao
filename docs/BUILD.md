# 构建与测试

[项目首页](../README.md) · [工作流](../.github/workflows/android.yml) · [构建脚本](../scripts/build.sh) · [验收记录](../Checks.md)

星钥使用原生 Java 和 Android SDK 命令行工具。目标 API 35，最低 API 26。下面的命令在包含完整 Git 历史与标签的仓库根目录执行，适用于 Linux x86_64、JDK 17。需要 Bash、Git、curl、Python 3、zip、unzip 和 sha256sum。

## 与 GitHub Actions 一致的构建

```bash
bash scripts/ci.sh
```

脚本下载并校验 Android Platform 35、Build Tools 35.0.1、ZXing、scrypt 和测试所需的 org.json，执行编译、打包、对齐和核心测试。依赖版本、来源与摘要在 [scripts/ci.sh](../scripts/ci.sh) 中。构建机需要联网，应用本身不申请联网权限。

成功后 `build/` 中包含未签名 APK、`SHA256SUMS`、`commit.txt`、版本文件及 `notes.md`。**未签名包不可直接安装。** 供安装的版本从 [Releases](https://github.com/wixxm/Xingyao/releases/latest) 下载。两个阶段的摘要不同。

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
sh scripts/build.sh
```

`scripts/build.sh` 在编译前核对 JAR 摘要。只需要未签名 APK 时使用 `sh scripts/build.sh --unsigned`。个人签名与正式版不同，请使用单独的测试设备或模拟器，不要卸载存有真实账号的应用来解决签名冲突。

## 测试覆盖

| 测试 | 作用 |
| --- | --- |
| [Check](../app/src/test/java/cn/wikjx/xingyao/Check.java) | RFC 6238 标准向量、Base32 往返、二维码解析、加密恢复和错误输入拒绝。 |
| [Upgrade](../app/src/test/java/cn/wikjx/xingyao/Upgrade.java) | 合成双页迁移、混合页跳过及模拟设备密钥。CI 传入当次 Check 的样本。验证跨版本兼容时，应单独使用旧版生成的同一合成样本。 |
| [Dense](../app/src/test/java/cn/wikjx/xingyao/Dense.java) 和 [Sweep](../app/src/test/java/cn/wikjx/xingyao/Sweep.java) | 43 组尺寸、方向、偏移、噪声及反色组合。 |
| [Ui](../app/src/test/java/cn/wikjx/xingyao/Ui.java) | 本地 Robolectric 4.14.1 / JUnit 4.13.2 / Android 15，使用 LEGACY 图形与 SQLite 模式。设备密钥由测试密钥替代。此项不在当前 CI 中。 |

## 从 main 自动发布

日常更新只需把应用改动推到 `main`，合并 PR 也会触发。无需发布分支、手工标签或维护设置页版本字符串。

| 事件 | 结果 |
| --- | --- |
| 向 `main` 提交 PR | 编译、核心测试、临时证书签名和验签。跳过正式签名与发布。 |
| `main` 上的 `app/src/main/**` 发生变化 | 自动编译、测试、原证书签名和验签，创建正式 Release，附带 APK、`SHA256SUMS`，回下载复核。 |
| 只改说明、测试或脚本 | 推送到 `main` 时不创建新版本。需要发版时可手动运行 Android 工作流并选择 `main`。 |
| 重跑已打标签的提交 | 保留原标签及已发布的安装包。 |

### 更新内容

优先在 [CHANGELOG.md](../CHANGELOG.md) 顶部新增一个版本段落。工作流将匹配版本的正文同步写入 Actions 摘要和 Release，不附加历史版本、分支名或提交哈希。例如下一个小版本可以这样写。

```markdown
## 1.5.0

- 优化按服务名搜索的体验。
- 改善小屏幕的验证码显示。
```

若未新增版本段落，取当前提交能追溯到的最高正式标签自动递增末位，按时间倒序列出上版以来应用目录下的非合并提交标题并去重。请用适合公开的文字写提交标题。要跳到更高的大版本或小版本，只需在日志顶部指定更高的三段数字版本。

### 版本和产物

- [release.py](../scripts/release.py) 兼容历史 `v1.4.0` 标签。新 Git 标签如 `星钥-1.4.1`，页面标题为 `星钥 1.4.1`。Git 标签不能使用空格。
- 以历史 `v1.4.0` 的 `versionCode=5` 为起点，按 Git 第一父链距离递增，允许跳号。构建时通过 `aapt2` 注入版本名和版本号，设置页显示实际安装包版本。请勿重写已发布的主线历史。源码压缩包缺少 Git 历史，正式构建请完整克隆仓库。
- 版本处理测试可运行 `python3 -B scripts/test_release.py`。在本地运行 `python3 scripts/release.py` 可预览摘要，不会创建标签或发布。
- 正式签名步骤只读取仓库 Actions Secrets `XINGYAO_KEYSTORE_B64`（原 PKCS12 的 Base64）和 `XINGYAO_STORE_PASSWORD`。签名任务不检出代码，签名库仅临时还原，生成 APK 后比对固定证书指纹。只有发布任务取得 `contents: write`。不要在脚本、日志、构建产物或 PR 中写入签名材料。审查所有工作流变更，严格控制仓库写权限。
- Actions 中未签名产物保留 3 天，正式构建的签名归档保留 7 天。用户应从 [Releases](https://github.com/wixxm/Xingyao/releases/latest) 获取正式附件。任何历史标签冲突均不强制覆盖。
