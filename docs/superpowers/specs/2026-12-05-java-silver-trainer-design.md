# Java Silver 問題集 Web アプリ 設計書

- **作成日**: 2026-12-05
- **作成者**: 沖山（Tobojo Labs）
- **対象リポジトリ**: https://github.com/gurabushu/Java_silverApply
- **ローカル作業先**: `/Users/apple/Desktop/practice_java`

---

## 概要

Java Silver 資格（Oracle Certified Associate 系）の自主演習用 Web アプリケーションを、Java 単体で動く構成として実装する。ローカル一人用途を主眼とし、将来の社内配布にも転用できる構造にする。

対象試験は **1Z0-830（Java SE 21）** と **1Z0-829（Java SE 17）** の二版併走。問題データは Oracle 一次情報のみを典拠とし、二次情報（市販問題集・個人ブログ・過去問紹介サイト等）の転記・参照は行わない。

### 目的

1. 本番試験時間に沿った模試を自分の都合で回せる環境を手元に持つ
2. 誤答した問題を機械的に追跡し、復習母集団を自動構築する
3. 章別の弱点を可視化し、次に取り組む領域を自分で決めずに済むようにする
4. 将来、同僚にも配布できる形で完成させる

---

## 1. 技術構成と層構造

### 1.1 使う技術

| 役割 | 採用 | 選定理由 |
|---|---|---|
| 言語 | Java 21 | 対象試験の最新版が SE 21。学習対象の言語で学習対象を書く構造 |
| HTTP の土台 | Javalin | main から数十行で起動まで追える軽量枠組み。Silver 範囲の文法で全て理解できる |
| 画面テンプレート | Thymeleaf | HTML をそのまま書ける。Java 変数の埋め込みも素直で学習併走しやすい |
| 保存先 | SQLite（sqlite-jdbc） | 一ファイル完結・サーバー不要、社内配布にそのまま乗る |
| 問題データ | YAML（SnakeYAML） | コードの外に置けて追加容易。版タグ・章タグで絞り込める |
| 組み立て | Gradle（Kotlin DSL） | fat jar 化（Shadow プラグイン）が容易で配布に向く |
| 試験 | JUnit 5 | 標準。問題ファイルの整合検証と中核論理の単体試験 |

### 1.2 層構造

- `route 層` — Javalin ハンドラ。HTTP 受け取りとサービス層呼び出しのみ
- `service 層` — 採点・時間制限・出題選定・復習マーク判定の中核論理。HTTP も DB も直接触らない
- `store 層` — SQLite への読み書き
- `loader 層` — 起動時に YAML を `Question` に変換
- `model` — `Question` `Attempt` `ExamVersion` `Chapter` などの不変記録（record）

service 層を単体試験で全網羅できることを層分けの主眼とする。

### 1.3 要検証事項（実装前に Oracle 公式ページで確定）

以下は記憶ベースで推定値を持っているが、一次情報で裏取りしてから実装に反映する。

- **1Z0-830（SE 21）** の試験時間、問題数、合格点
- **1Z0-829（SE 17）** の試験時間、問題数、合格点
- 両試験の章別出題比重（公開されていれば）
- 「Java Silver」のオラクル日本公式名称が対象試験番号と一致しているか

---

## 2. ディレクトリ構成と問題データ形式

### 2.1 プロジェクト構成

```
practice_java/
├── .git/
├── .gitignore
├── README.md
├── LICENSE                             # MIT
├── CONTRIBUTING.md                     # 問題追加の作法（一次情報必須の明文化）
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/wrapper/
├── gradlew
├── gradlew.bat
├── docs/
│   ├── sources.md                      # 一次情報 URL 台帳
│   └── superpowers/specs/              # 設計書など
├── src/
│   ├── main/
│   │   ├── java/com/okiyama/silver/
│   │   │   ├── App.java                # main：Javalin 起動
│   │   │   ├── config/AppConfig.java
│   │   │   ├── route/
│   │   │   │   ├── DashboardRoutes.java
│   │   │   │   ├── HomeRoutes.java     # 設定画面 /start
│   │   │   │   ├── ExamRoutes.java
│   │   │   │   ├── ReviewRoutes.java
│   │   │   │   └── StatsRoutes.java
│   │   │   ├── service/
│   │   │   │   ├── ExamSession.java
│   │   │   │   ├── ScoringService.java
│   │   │   │   ├── QuestionPicker.java
│   │   │   │   └── ReviewService.java
│   │   │   ├── store/
│   │   │   │   ├── Database.java
│   │   │   │   ├── HistoryStore.java
│   │   │   │   └── ReviewStore.java
│   │   │   ├── loader/
│   │   │   │   └── QuestionLoader.java
│   │   │   └── model/
│   │   │       ├── Question.java
│   │   │       ├── Choice.java
│   │   │       ├── Attempt.java
│   │   │       ├── ExamVersion.java
│   │   │       └── Chapter.java
│   │   └── resources/
│   │       ├── questions/              # 問題 YAML（章ごと）
│   │       ├── templates/              # Thymeleaf
│   │       │   ├── layout.html
│   │       │   ├── dashboard.html
│   │       │   ├── home.html
│   │       │   ├── question.html
│   │       │   ├── result.html
│   │       │   ├── review.html
│   │       │   └── stats.html
│   │       ├── static/
│   │       │   ├── style.css
│   │       │   └── timer.js
│   │       └── db/schema.sql
│   └── test/java/com/okiyama/silver/
│       ├── loader/QuestionLoaderTest.java
│       ├── service/ScoringServiceTest.java
│       ├── service/ExamSessionTest.java
│       ├── service/QuestionPickerTest.java
│       └── service/ReviewServiceTest.java
└── data/                               # .gitignore 対象
    └── history.db                      # 初回起動時に生成
```

### 2.2 問題 YAML のスキーマ

```yaml
- id: syntax-001                        # 全体で一意
  chapter: basic-syntax                 # 章タグ
  versions: [SE_21, SE_17]              # どの版で出るか
  difficulty: easy                      # easy / medium / hard
  type: single                          # single / multiple
  stem: |
    次の文のうち、Java の識別子として正しいものを選びなさい。
  code: |                               # 任意
    // コード断片
  choices:
    - text: "1my_var"
    - text: "_myVar"
    - text: "my-var"
    - text: "class"
  answer: [1]                           # 0 始まりの index 配列
  explanation: |
    識別子は数字で始められず、ハイフンや予約語は使えない。
    `_myVar` のみ、アンダースコアで始まる有効な識別子である。
  sources:                              # 必須。一次情報のみ
    - label: "JLS §3.8 Identifiers"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-3.html#jls-3.8"
    - label: "JLS §3.9 Keywords"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-3.html#jls-3.9"
```

### 2.3 QuestionLoader の不変条件検査

起動時に次を検査し、違反があれば起動を中止する。

- `id` が全体で一意
- `answer` の index がすべて `choices` の範囲内
- `type: single` のとき `answer.length == 1`
- `type: multiple` のとき `answer.length >= 2`
- `versions` が空でなく、要素は `SE_21` または `SE_17` のみ
- `sources` が空でない
- **`sources[*].url` が `docs.oracle.com` ドメイン配下**（二次情報混入の機械的ガード）

### 2.4 章の分割（初版）

```
01-basic-syntax         # 基本構文
02-data-types           # データ型・変数
03-operators            # 演算子
04-control-flow         # 制御構文（switch 式含む）
05-arrays               # 配列
06-strings              # 文字列操作
07-classes              # クラス・コンストラクタ
08-inheritance          # 継承・抽象クラス・インターフェース
09-polymorphism         # 多相とキャスト
10-exceptions           # 例外処理
11-generics-collections # 総称型・コレクション
12-lambda-stream        # ラムダ・Stream
13-records-sealed       # record・sealed（SE 17 以降）
14-pattern-matching     # パターン一致
15-modules              # モジュール
16-misc                 # text block、var 推論など
```

章の最終確定は、Oracle 公式試験ガイドの出題範囲表を確認した上で行う。各章 10 問前後で立ち上げ、使いながら補強する。

### 2.5 .gitignore

```
.gradle/
build/
data/
*.db
.idea/
*.iml
.vscode/
.DS_Store
```

---

## 3. 画面構成と画面遷移

### 3.1 画面一覧と URL

```
GET  /                              ダッシュボード（起動直後の冒頭画面）
GET  /start                         設定画面
POST /exam/start                    試験開始→出題画面へリダイレクト
GET  /exam/{sessionId}/q/{index}    出題画面
POST /exam/{sessionId}/q/{index}    回答送信・次問へ
POST /exam/{sessionId}/finish       強制終了（時間切れ・中断・全問完了）
GET  /exam/{sessionId}/result       結果画面
GET  /review                        復習一覧
POST /review/{questionId}/unmark    復習マーク解除
POST /review/start-exam             復習模試開始
GET  /stats                         統計画面
```

常設サイドメニュー：`ダッシュボード` ／ `章別練習` ／ `復習一覧` ／ `統計`

### 3.2 ダッシュボード `GET /`

起動直後に見える冒頭画面。「今の到達度」と「次に何をやるか」を 10 秒で判断できるようにする。

掲載区画（上から）：

1. **受験予定日までの残り日数**（任意登録、未登録時は非表示）
2. **達成度サマリー** — 累計正答率、直近 10 回正答率、合格点との差
3. **今注力すべき章** — 章別正答率の下位 3 つ。クリックでその章だけで章別練習を開始
4. **復習マーク現状** — `復習マーク 24 問（うち新規 6 問）`、クリックで復習一覧へ
5. **直近の試験履歴** — 最新 3 件
6. **即起動ボタン群** — `模試を開始` ／ `章別練習を開始` ／ `復習模試を開始`

### 3.3 設定画面 `GET /start`

次にどの試験を始めるかを一画面で決める。

- 版選択：`SE 21` / `SE 17`
- 方式選択：`章別練習` / `模試` / `復習模試`
- 章選択（章別練習時のみ）
- 問題数（章別練習時のみ、既定 10）
- 時間制限 ON/OFF

### 3.4 出題画面 `GET /exam/{sessionId}/q/{index}`

- 上部：`12 / 50 問目`、残り時間（時間制限 ON のとき）、中断ボタン
- 問題本文＋コード断片（等幅、シンタックス色付け）
- 選択肢：single はラジオ、multiple はチェックボックス
- 下部：`前の問題へ` ／ `次へ（回答保存）` ／ 最終問題なら `送信して採点`

本番試験と同じく問題間を双方向に移動可能にする。見直しフラグ機能は初版に入れない（YAGNI）。

### 3.5 結果画面 `GET /exam/{sessionId}/result`

- スコア（正答数 / 全問数、合格点との比較）
- 問題一覧（正誤・自分の選択・正答・解説・一次情報リンク）
- 誤答は自動的に復習マークへ UPSERT
- 動線：`もう一度（同条件）` ／ `復習一覧へ` ／ `設定へ`

### 3.6 復習一覧画面 `GET /review`

- テーブル列：`問題 ID` ／ `章` ／ `版` ／ `通算誤答回数` ／ `最後に間違えた日時` ／ 操作
- 操作：`問題を見る` ／ `マーク解除`
- 上部に `復習模試を開始` ボタン

### 3.7 統計画面 `GET /stats`

- 版別・章別の正答率（初版は表、グラフは後回し）
- 累計受験回数、累計解答数、累計正答数
- 直近 10 回の試験結果

---

## 4. 保存先スキーマ（SQLite）

### 4.1 設計方針

問題そのものは YAML が正。SQLite には `question_id` のみ保持し、問題本文は DB に複製しない。これにより YAML 修正が即反映される。

### 4.2 テーブル定義

```sql
-- 1. 利用者設定（単一行）
CREATE TABLE user_settings (
    id              INTEGER PRIMARY KEY CHECK (id = 1),
    exam_date       TEXT,
    default_version TEXT NOT NULL DEFAULT 'SE_21',
    updated_at      TEXT NOT NULL
);

-- 2. 試験セッション
CREATE TABLE exam_sessions (
    id              TEXT PRIMARY KEY,         -- UUID
    version         TEXT NOT NULL,            -- SE_21 or SE_17
    mode            TEXT NOT NULL,            -- CHAPTER / MOCK / REVIEW
    chapters        TEXT,                     -- CSV（章別練習時）
    time_limit_sec  INTEGER,                  -- NULL なら制限 OFF
    started_at      TEXT NOT NULL,
    finished_at     TEXT,
    total_questions INTEGER NOT NULL,
    correct_count   INTEGER
);

-- 3. 出題順
CREATE TABLE session_questions (
    session_id      TEXT NOT NULL,
    position        INTEGER NOT NULL,
    question_id     TEXT NOT NULL,
    PRIMARY KEY (session_id, position),
    FOREIGN KEY (session_id) REFERENCES exam_sessions(id) ON DELETE CASCADE
);

-- 4. 解答履歴
CREATE TABLE attempts (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    session_id      TEXT NOT NULL,
    question_id     TEXT NOT NULL,
    selected        TEXT NOT NULL,            -- 選択 index の CSV
    is_correct      INTEGER NOT NULL,
    answered_at     TEXT NOT NULL,
    FOREIGN KEY (session_id) REFERENCES exam_sessions(id) ON DELETE CASCADE
);

CREATE INDEX idx_attempts_question ON attempts(question_id);
CREATE INDEX idx_attempts_session  ON attempts(session_id);

-- 5. 復習マーク
CREATE TABLE review_marks (
    question_id         TEXT PRIMARY KEY,
    wrong_count         INTEGER NOT NULL DEFAULT 1,
    last_wrong_at       TEXT NOT NULL,
    first_marked_at     TEXT NOT NULL
);

-- 6. 問題メタ（YAML 整合確認用）
CREATE TABLE question_meta (
    question_id     TEXT PRIMARY KEY,
    chapter         TEXT NOT NULL,
    versions        TEXT NOT NULL,            -- CSV
    loaded_at       TEXT NOT NULL
);
```

### 4.3 起動時シーケンス

1. `data/history.db` が無ければ `schema.sql` を適用して生成
2. YAML を全ロードし、不変条件検査。違反があれば起動中止
3. `question_meta` を TRUNCATE＋INSERT で再構築
4. HTTP サーバー起動

---

## 5. 中核論理

### 5.1 採点（ScoringService）

```java
public record ScoreResult(int correct, int total, double percent, boolean passed) {}

public ScoreResult score(List<Question> questions, List<int[]> selections, int passingPercent);
```

- 部分点は無し。「二つ選べ」で片方だけは誤答
- 未回答は誤答扱い
- 合格点は `ExamVersion` の定数として版ごとに持つ（Oracle 公式確定後に埋める）

### 5.2 時間制限（ExamSession）

```java
public record ExamSession(String id, Instant startedAt, Duration timeLimit) {
    public boolean isExpired(Instant now);
    public Duration remaining(Instant now);   // 時間制限 OFF 時は null
}
```

- 画面側 `timer.js` が表示更新 + 0 到達で `POST /exam/{id}/finish` 自動送信
- server 側も全 POST の冒頭で `isExpired(now)` を検査、超過は結果画面へ強制転送
- 時刻の基準は server 側の時計のみ

### 5.3 制限時間の自動計算

| 方式 | 制限時間 |
|---|---|
| 模試 | 版の公式規定時間 |
| 章別練習 | `公式規定時間 × 問題数 / 公式問題数` |
| 復習模試 | 既定 OFF。ON を選んだ場合は章別練習と同じ比例計算 |

### 5.4 出題選定（QuestionPicker）

- **模試**：版一致の全問題を母集団、公式問題数を引く、並び替え
- **章別練習**：版と章が両方一致、指定問題数を引く、並び替え
- **復習模試**：`review_marks` ∩ 版一致、`wrong_count` 多い順で優先、並び替え
- 選択肢の並び替えは in-memory 保持（再起動で消えてよい）

### 5.5 復習マーク判定（ReviewService）

```java
public void applyExamResult(List<Attempt> attempts);
```

- 試験完了時に誤答分を一括 UPSERT
- `wrong_count++`、`last_wrong_at = now`、`first_marked_at` は初回のみ記録
- 正解してもマークは自動解除しない。解除は利用者が復習一覧で手動 UNMARK

### 5.6 試験容易性

service 層のクラスは全て以下を満たす：

- HTTP も SQLite も触らない（入出力は引数と戻り値のみ）
- 乱数は `Random` の依存注入
- 時刻は `Instant` の依存注入

採点 25 ケース、時間切れ 10 ケース、復習マーク UPSERT 5 ケース、出題選定 10 ケース程度を単体試験で網羅する。

---

## 6. GitHub への押し出しと配布

### 6.1 初回 commit

```
.gitignore / LICENSE / README.md / CONTRIBUTING.md
settings.gradle.kts / build.gradle.kts / gradle wrapper 一式
docs/sources.md / docs/superpowers/specs/（本設計書を含む）
src/main/java/com/okiyama/silver/App.java  # Hello World だけの骨格
```

`./gradlew run` で「Hello」を返す HTTP サーバーが起動する最小状態。

### 6.2 利用許諾

**MIT ライセンス**。理由：再利用性、社内配布版の拡張自由度、依存ライブラリの許諾との整合。

### 6.3 README.md の章立て

1. これは何か
2. 動かし方（`./gradlew run`）
3. 配布版（`./gradlew shadowJar` + `java -jar`）
4. 出題範囲（対応版と章一覧）
5. 問題を足す・直すには（CONTRIBUTING.md へ）
6. 一次情報のみ使用の宣言
7. 利用許諾

### 6.4 CONTRIBUTING.md の要点

- 新規問題は `src/main/resources/questions/XX-章名.yaml` に追記
- `sources` は必ず二つ以上、全て `docs.oracle.com` 配下
- 個人ブログ・市販問題集・過去問サイトからの転記は不可
- 追加のたびに `./gradlew test` が通ることを確認
- 疑問は PR ではなく issue で先に相談

### 6.5 branch 戦略

一人開発。`main` を常に動く状態に保ち、機能・問題追加のたびに `feature/xxx` を切って merge。実装は一塊ずつ別 commit にして push する（累積ではなく分割）。

### 6.6 CI

初版では GitHub Actions を入れない。手元で `./gradlew test` と `./gradlew run` を通してから push する運用。

将来、社内配布版を本格化させる段階で、tag 契機で fat jar をリリース添付する軽量 Action のみ検討。

### 6.7 配布版向けの仕込み（初版から入れる）

1. `./gradlew shadowJar` で fat jar 一つに完結
2. データ保存先を環境変数 `SILVER_DATA_DIR` で切り替え可能
3. ポートを環境変数 `SILVER_PORT` で切り替え可能（既定 8080）

### 6.8 個人情報漏洩予防

- `.gitignore` の `data/` と `*.db` 二重指定
- CONTRIBUTING.md で「`data/` 配下は絶対に commit しない」と明記
- 問題 YAML に実名・会社名が混入しないよう README に注意書き

---

## 対象外（YAGNI）

初版では以下を入れない。必要になった時点で追加する。

- 中断と再開機能（試験を始めたら完走か破棄のみ）
- 見直しフラグ機能（本番試験相当）
- 複数利用者認証（ローカル一人用途）
- 統計のグラフ描画（テーブル表示のみ）
- GitHub Actions による CI
- git pre-commit hooks（運用規約で代替）
- 試験正答位置記憶を防ぐための選択肢順の DB 保存

---

## 要検証事項サマリー

実装着手前に Oracle 公式ページから確定が必要なもの：

1. 1Z0-830（SE 21）の試験時間、問題数、合格点
2. 1Z0-829（SE 17）の試験時間、問題数、合格点
3. 両試験の章別出題比重（公開されていれば）
4. 「Java Silver」のオラクル日本公式名称が対象試験番号と一致しているか

これらは実装計画の最初のタスクとして一次情報を確認する。
