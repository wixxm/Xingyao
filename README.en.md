# Xingyao · 星钥

**An offline TOTP authenticator for Android 8.0 and later.** Move accounts from Google Authenticator to a spare phone, generate codes offline, and keep an encrypted backup you can check before you need it.

[Download APK](https://github.com/wixxm/Xingyao/releases/latest) · [Verify a release](Checks.md) · [中文](README.md)

Xingyao requires no sign-in and requests no internet permission. There is no automatic sync. The app UI and detailed guides are in Simplified Chinese.

## Move your accounts

1. Under **Assets** in the latest release, choose the `.apk` file. Keep the old app installed. Set an independent master password and store it separately from your backup. There is no password reset service.
2. On your old phone, select **Transfer accounts → Export accounts** in Google Authenticator. On the new phone, tap **＋ → 扫码导入**. Confirm each page and review any skipped items. Try smaller batches for dense codes.
3. Compare codes on both devices over two time periods. Tap the backup icon and choose **导出加密备份**. Save the file somewhere independent of your phone.
4. Use **验证备份或合并账号** to open the file with your password. Check coverage and tap **只核对，不合并** to leave your local accounts unchanged. On a fresh install, choose **从星钥加密备份恢复** to restore.

<p align="center"><img src="docs/media/preview.jpg" width="560" alt="Light and dark UI mockups with fictitious accounts"></p>

## What it supports

- Six- and eight-digit [TOTP](https://www.rfc-editor.org/rfc/rfc6238) with SHA-1, SHA-256 or SHA-512. Standard authenticator QR codes, multi-page Google migration codes, local images and manual setup are supported. HOTP, passkeys, SMS and push approvals are outside the app's scope.
- Searchable codes with a time indicator, light and dark themes, optional biometric unlock and screenshot protection. Disabling the app password lets anyone with access to your unlocked device see the codes.
- Encrypted [Aegis Vault](https://github.com/beemdevelopment/Aegis/blob/master/docs/vault.md) format. Restore is designed for files exported by Xingyao. Compatibility with other apps' exports varies. Choosing cloud storage in the system file picker may sync the file via that provider.

**Keep your recovery codes.** Export a new backup after changing accounts. Migration QR codes contain long-lived secrets. Never post them in issues or upload them to a QR decoder. The app has not undergone an independent security audit. Test recovery with a low-risk account before relying on it.

[Security](SECURITY.md) · [Build](docs/BUILD.md) · [Release history](CHANGELOG.md) · [Third-party notices](docs/DEPENDENCIES.md)
