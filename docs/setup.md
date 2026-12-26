# 開発環境

## 必要なもの

Docker Engine (または Docker Desktop) と Docker Compose V2 です。JDK、Gradle、Android SDK はイメージに入るので、ホストには入れません。版は `Dockerfile` と `gradle/libs.versions.toml` にあります。

## コマンド

```bash
export UID GID=$(id -g)
docker compose build
docker compose run --rm build      # デバッグ版の APK
docker compose run --rm test       # 単体テスト
docker compose run --rm coverage   # core の行と分岐が 100%
docker compose run --rm format     # 整形の確認 (format-fix で書き換える)
docker compose run --rm analyze    # detekt と Android Lint
docker compose run --rm docs       # Dokka
```

APK は `app/build/outputs/apk/debug/` にできます。`adb install -r app/build/outputs/apk/debug/cafe-notify-*-debug.apk` で実機に入れます。

## 構成

```text
core/   純粋な Kotlin. PortalCheck (店の Wi-Fi かの判定), PortalUrl, LogFile
app/    Android
  MainActivity      画面 (状態, 通知の切り替え, Wi-Fi の登録, 接続画面を開く)
  PortalMonitor     キャプティブポータルの Wi-Fi の見張り
  CheckWorker       店の Wi-Fi かを確かめて通知する
  PortalActivity    公式の接続画面を表示する
  StatusWidget      ホーム画面のウィジェット
```

## 実機での確認

単体テストでは、通知、接続画面の表示、接続の検出を確認できません。実機と店で確かめます。

次の点は未確認です。

- 店で通知が出て、接続画面から接続できるか。
- 利用規約がこのアプリの使い方を認めるか。

## CI とリリース

push のたびに `.github/workflows/build.yml` が上のサービスを実行します。

`v<版>` のタグを push すると `.github/workflows/release.yml` が署名した APK を GitHub Releases に添付します。先に、リポジトリの Secrets に `RELEASE_KEYSTORE_BASE64`、`RELEASE_KEYSTORE_PASSWORD`、`RELEASE_KEY_ALIAS`、`RELEASE_KEY_PASSWORD` を登録します。
