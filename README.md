# minamo

スクリーンショットから「欲しいもの」を整理し、見直す時期を知らせる Android アプリです。
サーバー・ログイン・課金・広告はなく、データは端末の中に保存します。

## 開発

必要なもの：Android Studio、Android SDK 37。API キーは不要です。

`debug.keystore` がない場合は、プロジェクト直下に作ります。

```bash
keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias androiddebugkey -dname "CN=Android Debug" -keyalg RSA -validity 10000
```

テストと Lint（`app/build/screenshots` に主要画面の画像も出力されます）：

```bash
./gradlew testDebugUnitTest lintRelease
```

公開用ファイル（AAB）の作成は [docs/release/checklist.md](docs/release/checklist.md) を参照してください。

## 構成（`app/src/main/java/com/minamowish`）

| 場所 | 役割 |
|---|---|
| `app/` | アプリの入口と全体の組み立て（`MainActivity`、`MinamoApp`、`AppContainer`） |
| `frontend/` | 画面（`screens/`）、部品（`components/`）、色・文字（`theme/`）、画面遷移と `MinamoViewModel` |
| `backend/` | 機能（文字の読み取り、ジャンル分類、通知の計算とアラーム、外部からの Intent の検証、定期清掃） |
| `db/` | 保存（Room、DataStore、画像ファイル）と、その窓口になる Repository |
| `schema/` | 共通スキーマ。`Wish`（欲しいもの）と `AppSettings`（設定）の唯一の定義 |

`frontend` / `backend` / `db` は、データの形をそれぞれで定義せず、必ず `schema/` のものを使います。DB の `wishes` テーブルも `schema/Wish.kt` から作られます。`schema/` を変えると全員に影響するので、変更は先に相談し、小さく分けて取り込みます。

## 変更するときの注意

- `schema/Wish.kt` の項目を変えたら `AppDatabase` の `version` を上げ、`MIGRATIONS` とテストを追加する。`app/schemas/` もコミットする。
- 通知時刻の判断は `ReminderSchedulerLogic.nextAlarmAt` に集約している。別の場所で計算しない。
- `MainActivity` は他のアプリから呼び出せる。受け取る値は必ず `parseIncomingRequest` を通す。
- 通信や外部 SDK を追加したら、アプリ内のプライバシーポリシー（`strings.xml`）、`docs/release/` の文書、Play Console の申告も更新する。
- `*.jks` / `*.keystore` / パスワードはコミットしない。
