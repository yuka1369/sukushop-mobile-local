# Google Play 公開チェックリスト

## 公開前に決めること（公開後は変えられない・変えにくい）

- [x] **アプリ ID**：`com.minamowish.app`（2026-12-28 決定）。初回アップロード後は変更できない。AI Studio が付けた旧 ID `com.aistudio.minamowish.qrvktp` とは別のアプリとして扱われる。
- [ ] **署名鍵**：アップロード鍵を作り、鍵とパスワードを別々に安全な場所へ保管する。Git には入れない。
- [ ] **対応 OS**：設計書は Android 12 以上、実装は Android 7 以上。どちらにするか決める。

## 実機での確認（この環境では未実施）

- [ ] スクショの文字読み取り。**難読化したリリース版**で確認する
- [ ] 初回登録で通知の許可が表示され、時刻に通知が届く。3つのボタンも動く
- [ ] 電源を切っている間に予定を過ぎた通知が、再起動後に届く
- [ ] SNS や写真アプリから1枚・複数枚を共有して登録できる
- [ ] 通知アイコンと、テーマアイコン（Android 13 以上）の見た目
- [ ] TalkBack と、文字サイズ最大での操作

## 公開用ファイルの作成

鍵の作成（パスワードは対話で入力）：

```bash
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

`KEYSTORE_PATH`、`STORE_PASSWORD`、`KEY_PASSWORD` を環境変数に設定してから：

```bash
./gradlew bundleRelease
```

出力先は `app/build/outputs/bundle/release/app-release.aab`。更新のたびに `versionCode` を1つ増やす。

## Play Console の申告

- [ ] プライバシーポリシー：[site/index.html](../../site/index.html) を、誰でも開ける URL で公開して登録する。Play Console で開発者名と連絡先メールを設定し、掲載ページに表示されることを確認する
- [ ] データセーフティ（下の回答案）
- [ ] コンテンツのレーティング、対象年齢、広告なし、ログイン不要の申告
- [ ] 掲載文、アイコン（512×512）、フィーチャーグラフィック（1024×500）、スクリーンショット
- [ ] テスト：2023年11月13日より後に作った個人アカウントは、12人以上が14日間続けて参加するクローズドテストが必要
- [ ] 同梱フォント（Zen Maru Gothic、Overpass）は OFL。アプリ内などにライセンス表記を用意する

### データセーフティの回答案

ML Kit の公式開示をもとにした案。提出前に、使用バージョンの開示内容と見比べること。

| 質問 | 回答案 |
|---|---|
| データを収集・共有するか | 収集する（ML Kit が Google に送信） |
| アプリのアクティビティ／アプリの情報とパフォーマンス | 診断情報、その他のパフォーマンスデータ |
| デバイスまたはその他の ID | はい（インストールごとの識別子） |
| 写真、購入に関する情報、メッセージ | 収集しない（端末内だけで処理） |
| 目的 | 分析、アプリの機能 |
| 転送時の暗号化 | はい |
| 利用者が止められるか | いいえ（文字読み取りに必須） |

## 参考

- [対象 API レベル](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en)（公式、2026-12-28 確認）
- [個人アカウントのテスト要件](https://support.google.com/googleplay/android-developer/answer/14151465)（公式、2026-12-28 確認）
- [データセーフティ](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)（公式、2026-12-28 確認）
- [ML Kit のデータ開示](https://developers.google.com/ml-kit/android-data-disclosure)（公式、2026-12-28 確認）
