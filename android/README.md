# 想你燈 Android App

把上一層的 `index.html` 包成 Android App，加上手機通知、伺服器位址和記住金鑰。

- 每次改到 `android/` 或 `index.html`，GitHub Actions 會自動打包，並在模擬手機上開一次確認畫面出得來。
- 沒設定伺服器位址時是預覽模式；到「我的 › 伺服器位址」填 `http://電腦IP:8080` 就會連真的後端。
- APK 用測試簽章，每次打包簽章都不同，更新時要先移除舊版再裝。
