# Java Silver Trainer

Oracle Java Silver（1Z0-830 / 1Z0-829）自主演習 Web アプリ。
一次情報（JLS / Javadoc / Oracle 公式試験ガイド / Oracle 公式サンプル問題）のみを典拠として問題を作成しています。

## 動かし方（開発時）

```bash
./gradlew run
# → http://localhost:8080
```

## 動かし方（配布版）

fat jar を生成：

```bash
./gradlew shadowJar
```

実行：

```bash
java -jar build/libs/java-silver-trainer-0.1.0-all.jar
```

環境変数で挙動を変更できます：

- `SILVER_PORT` — HTTP ポート（既定 8080）
- `SILVER_DATA_DIR` — SQLite ファイル置き場（既定 `./data`）

## 画面

- `/` — ダッシュボード（起動直後の冒頭画面）
- `/start` — 練習を始める（版・方式・章・問題数・時間制限を選択）
- `/exam/{id}/q/{index}` — 出題
- `/exam/{id}/result` — 結果
- `/review` — 間違えた問題の一覧
- `/stats` — 章別正答率と試験履歴

## 対応版

- Java SE 21（1Z0-830）
- Java SE 17（1Z0-829）

## 章

基本構文、データ型、演算子、制御構文、配列、文字列操作、クラス、継承、多相、
例外処理、総称型・コレクション、ラムダ・Stream、record・sealed、
パターン一致、モジュール、その他。

初版は 2 章 5 問程度のサンプルデータのみ収録。問題拡充は別作業。

## 問題を追加・修正する

`CONTRIBUTING.md` を参照してください。

## 利用許諾

MIT License（LICENSE ファイル参照）
