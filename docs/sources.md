# 一次情報台帳

このファイルは Java Silver trainer プロジェクトが典拠とする一次情報の URL と、そこから抽出した事実値を集約する台帳です。設計方針として「Oracle 公式ドメイン（`docs.oracle.com` / `education.oracle.com` / `mylearn.oracle.com` / `blogs.oracle.com` / `learn.oracle.com` 等 oracle.com 配下）以外は典拠として採用しない」を機械的に強制します。市販問題集・個人ブログ・過去問サイトは本プロジェクトでは一切参照しません。

## 試験パラメータ（Task 1 で確認）

| 版 | 試験番号 | 時間 | 問題数 | 合格点 | 形式 | 確認元 URL | 確認日 |
|---|---|---|---|---|---|---|---|
| Java SE 21 | 1Z0-830 | 120 分 | 50 問 | 68% | 多肢選択 | https://mylearn.oracle.com/ou/exam/java-se-21-developer-professional-1z0-830/105037/139080/220555 | 2026-12-05 |
| Java SE 17 | 1Z0-829 | 90 分 | 50 問 | 68% | 多肢選択 | https://mylearn.oracle.com/ou/exam/java-se-17-developer-1z0-829/105037/110649/170355 | 2026-12-05 |

### 補足（取得経緯）

- 2026-12-05 時点で `education.oracle.com/ja/...` の日本語ページおよび `education.oracle.com/product/pexam_1Z0-830` は WebFetch がタイムアウトして本文を取得できませんでした。
- 代替として Oracle 公式ドメイン配下の次のソースを突き合わせて値を確定しました。
  - `mylearn.oracle.com` の各試験詳細ページ（1Z0-830 / 1Z0-829）
  - `education.oracle.com/product/pexam_1Z0-829`（検索経由で引用された本文）
  - `blogs.oracle.com/oracleuniversity` の 1Z0-830 発表記事
- 1Z0-830 のみ試験時間が 120 分で、1Z0-829 は 90 分である点に相違があります（他 2 項目は一致）。
- 1Z0-829 は Oracle 公式告知により 2027-02-28 に退役予定である旨 `mylearn.oracle.com` の試験詳細ページに明記があります（本プロジェクトは原則として SE 21 版の 1Z0-830 を主ターゲットとし、SE 17 版は参考として保持）。

### 参考（補助的な Oracle 公式ソース）

- 1Z0-830 発表記事: https://blogs.oracle.com/oracleuniversity/announcing-oracle-certified-professional-java-se-21-developer-exam-and-java-se-21-programming-complete-course
- 1Z0-829 試験ページ（英語）: https://education.oracle.com/product/pexam_1Z0-829
- Oracle 認定プログラム共通規約: https://education.oracle.com/certification-program-guidelines

## 章ごとの一次情報 URL

後続タスクでここに章ごとの一次典拠を積み上げます。現段階では第 1 章「基本構文」のみ記載します。

### 01 基本構文

- JLS §3 Lexical Structure: https://docs.oracle.com/javase/specs/jls/se21/html/jls-3.html
- JLS §15 Expressions: https://docs.oracle.com/javase/specs/jls/se21/html/jls-15.html
