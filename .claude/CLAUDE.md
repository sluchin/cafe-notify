# プロジェクト設定

Kotlin で作る Android アプリ。スターバックス (日本) の店の Wi-Fi を見つけたら通知して、公式の接続画面を開く。非公式。

## 守ること

- **アプリは規約に同意しない。** ボタンの自動の操作、フォームやログインの要求の送信、ページの書き換え、JavaScript の挿入をしない (利用規約が、接続の手続きの回避を禁じている)。
- ポータルの URL のパスとクエリと、ページの本文は、ログに書かない (ホストだけ)。
- 署名の鍵 (`*.jks`、`*.keystore`) をコミットしない。

## 開発

- Android Studio は使わない。`export UID GID=$(id -g)` のあと `docker compose run --rm <サービス>` で実行する。
- 順序: format-fix、format、analyze、test、coverage (`core` は 100%)、build、docs。警告はゼロ。
- コメントと KDoc は日本語で、句読点は「, 」と「.」。Markdown は「、」「。」。
- コミットメッセージは英語の Conventional Commits。`Co-Authored-By` と Claude の帰属行は入れない。
- 依頼されない限り、commit と push をしない。
- `PendingIntent` の `registerNetworkCallback` は 1 度の登録につき 1 度しか呼ばれないので、`RearmWorker` が登録し直す。
