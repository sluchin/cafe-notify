# Cafe Notify

スターバックス (日本) の店の Wi-Fi (`at_STARBUCKS_Wi2`) を見つけたら通知して、公式の接続画面を開く Android アプリです (Kotlin)。

**非公式のアプリです。** スターバックスと、Wi-Fi の事業者 (Wi2) とは関係ありません。

## 動き

1. 店の Wi-Fi につながると、通知します。
2. 通知を押すと、公式の接続画面をアプリの中に表示します。
3. 規約を読んで、画面のボタンを自分で押すと接続します。

アプリは規約への同意を代行しません。ボタンを押さず、何も送らず、ページを書き換えません。店の Wi-Fi かどうかは、確かめの URL のリダイレクト先だけで判断します。

## 使い方

1. APK を作って入れます ([setup.md](docs/setup.md))。Android 10 以上です。
2. アプリを開いて通知を許可します。
3. 「Add the Wi-Fi network」を押して、Android の通知で許可します。
4. 「Allow running in the background」を押して、電池の最適化の対象から外します (機種の省電力機能で見張りが止められ、アプリを開くまで通知が来なくなるのを防ぎます)。
5. 「Notify at Starbucks Wi-Fi」を入れます。
6. 店で通知が出たら、通知を押して、画面の案内に従います。

ホーム画面にウィジェットを置くと、状態の確認と接続画面の表示ができます。端末によっては、ウィジェットがないと再起動のあとに通知がすぐ再開しません。置かないときは、再起動のあとにアプリを一度開きます。

## 設定

`local.properties` (コミットしない) か、Gradle のプロパティ (`-P`) で変えられます。

| 名前 | 既定 | 内容 |
| :--- | :--- | :--- |
| `starbuckswifi.ssid` | `at_STARBUCKS_Wi2` | 登録する Wi-Fi の SSID |
| `starbuckswifi.portalDomains` | `wi2.ne.jp` | 通知の対象にするポータルのドメイン (コンマ区切り) |

## 開発

Android Studio は使いません。ビルド、テスト、整形、静的解析、ドキュメントは Docker の中で実行します ([setup.md](docs/setup.md))。

## 著作権

Copyright (c) 2026 Tetsuya Higashi. All rights reserved.

ソースは参照のために公開しています。ライセンスは付けていないので、利用、改変、再配布には作者の許可が必要です。`docs/coding_style.md` の日本語訳と Gradle ラッパーは、それぞれに書かれたライセンス (Apache License 2.0) に従います。
