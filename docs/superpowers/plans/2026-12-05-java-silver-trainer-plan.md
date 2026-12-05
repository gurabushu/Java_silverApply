# Java Silver Trainer Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Java Silver（1Z0-830 / 1Z0-829）自主演習 Web アプリを、ローカルで `./gradlew run` と `java -jar` の両方で動く最小構成で完成させる。

**Architecture:** Javalin（HTTP）+ Thymeleaf（画面）+ SQLite（履歴） + YAML（問題データ）。route / service / store / loader の 4 層構成。採点・時間制限・出題選定・復習マーク判定は service 層に集約し、HTTP も DB も触らせずに単体試験で全網羅する。

**Tech Stack:** Java 21、Gradle 8（Kotlin DSL）、Javalin 6.x、Thymeleaf 3.x、SnakeYAML 2.x、sqlite-jdbc 3.46+、JUnit 5.11+、Shadow（fat jar）。

**Scope:** 本計画は「動くアプリ基盤」までを対象とし、全 16 章 × 10 問程度の本格的な問題拡充は含めない。計画完了時点では 2 章・5 問程度のサンプルデータで end-to-end 動作を検証できる状態を目指す。残りの問題拡充は別計画（コンテンツ作業）として後日立てる。

**Reference:** 設計書 `docs/superpowers/specs/2026-12-05-java-silver-trainer-design.md`

---

## ファイル構成の確認

このプランで作成・修正するファイルの一覧：

```
practice_java/
├── .gitignore                                          # Task 2
├── LICENSE                                              # Task 2
├── README.md                                            # Task 2 (stub) → Task 23 (final)
├── CONTRIBUTING.md                                      # Task 2 (stub) → Task 23 (final)
├── settings.gradle.kts                                  # Task 3
├── build.gradle.kts                                     # Task 3 → Task 23 (shadow)
├── gradle/wrapper/                                      # Task 3
├── gradlew / gradlew.bat                                # Task 3
├── docs/sources.md                                      # Task 1
├── src/main/java/com/okiyama/silver/
│   ├── App.java                                        # Task 3 → updated through Tasks 16-21
│   ├── model/
│   │   ├── ExamVersion.java                            # Task 4
│   │   ├── Chapter.java                                 # Task 4
│   │   ├── ExamMode.java                                # Task 4
│   │   ├── Choice.java                                  # Task 4
│   │   ├── Question.java                                # Task 4
│   │   └── Attempt.java                                 # Task 4
│   ├── loader/QuestionLoader.java                       # Task 5
│   ├── store/
│   │   ├── Database.java                                # Task 6
│   │   ├── HistoryStore.java                            # Task 7
│   │   └── ReviewStore.java                             # Task 8
│   ├── service/
│   │   ├── ScoringService.java                          # Task 9
│   │   ├── ExamSession.java                             # Task 10
│   │   ├── QuestionPicker.java                          # Task 11
│   │   └── ReviewService.java                           # Task 12
│   └── route/
│       ├── DashboardRoutes.java                         # Task 16
│       ├── HomeRoutes.java                              # Task 17
│       ├── ExamRoutes.java                              # Task 18-19
│       ├── ReviewRoutes.java                            # Task 20
│       └── StatsRoutes.java                             # Task 21
├── src/main/resources/
│   ├── db/schema.sql                                    # Task 6
│   ├── questions/
│   │   ├── 01-basic-syntax.yaml                         # Task 13
│   │   └── 03-operators.yaml                            # Task 13
│   ├── templates/
│   │   ├── layout.html                                  # Task 15
│   │   ├── dashboard.html                               # Task 16
│   │   ├── home.html                                    # Task 17
│   │   ├── question.html                                # Task 18
│   │   ├── result.html                                  # Task 19
│   │   ├── review.html                                  # Task 20
│   │   └── stats.html                                   # Task 21
│   └── static/
│       ├── style.css                                    # Task 15
│       └── timer.js                                     # Task 18
└── src/test/java/com/okiyama/silver/
    ├── loader/QuestionLoaderTest.java                   # Task 5
    ├── store/
    │   ├── HistoryStoreTest.java                        # Task 7
    │   └── ReviewStoreTest.java                         # Task 8
    └── service/
        ├── ScoringServiceTest.java                      # Task 9
        ├── ExamSessionTest.java                         # Task 10
        ├── QuestionPickerTest.java                      # Task 11
        └── ReviewServiceTest.java                       # Task 12
```

---

## Task 1: Oracle 公式試験情報の一次確認

試験時間・問題数・合格点を Oracle 公式ページから取得し `docs/sources.md` に記録する。以後のタスクでこの値を参照する。

**Files:**
- Create: `docs/sources.md`

- [ ] **Step 1: Oracle 公式ページを WebFetch で取得**

```
WebFetch:
- https://education.oracle.com/ja/java-se-21-developer-professional/pexam_1Z0-830
- https://education.oracle.com/ja/java-se-17-developer/pexam_1Z0-829
```

いずれのページも Oracle 自身が運用しているため一次情報。

- [ ] **Step 2: 取得した試験時間・問題数・合格点を `docs/sources.md` に記録**

形式：

```markdown
# 一次情報台帳

## 試験パラメータ（Task 1 で確認）

| 版 | 試験番号 | 時間 | 問題数 | 合格点 | 確認元 URL | 確認日 |
|---|---|---|---|---|---|---|
| SE 21 | 1Z0-830 | ??分 | ??問 | ??% | https://... | 2026-12-05 |
| SE 17 | 1Z0-829 | ??分 | ??問 | ??% | https://... | 2026-12-05 |

## 章ごとの一次情報 URL

### 01 基本構文
- JLS §3 Lexical Structure: https://docs.oracle.com/javase/specs/jls/se21/html/jls-3.html
- JLS §15 Expressions: https://docs.oracle.com/javase/specs/jls/se21/html/jls-15.html

（以下、章ごとに追記）
```

`??` は Step 1 で取得した実値で埋める。推測値は書かない。もし Oracle 公式ページで試験時間や合格点が明示されていない場合は、その旨を注記した上で「要再確認」を記す。

- [ ] **Step 3: Commit**

```bash
git add docs/sources.md
git commit -m "docs: record primary exam parameters from Oracle official pages" -- docs/sources.md
```

---

## Task 2: リポジトリ初期ファイル（.gitignore / LICENSE / README stub / CONTRIBUTING stub）

**Files:**
- Create: `.gitignore`
- Create: `LICENSE`
- Create: `README.md`
- Create: `CONTRIBUTING.md`

- [ ] **Step 1: `.gitignore` を作成**

```
# Gradle
.gradle/
build/

# ユーザーごとのデータ
data/
*.db

# IDE
.idea/
*.iml
.vscode/

# OS
.DS_Store
```

- [ ] **Step 2: `LICENSE` を作成（MIT）**

```
MIT License

Copyright (c) 2026 Okiyama (Tobojo Labs)

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

- [ ] **Step 3: `README.md` の最小版を作成**

```markdown
# Java Silver Trainer

Oracle Java Silver（1Z0-830 / 1Z0-829）自主演習 Web アプリ。
一次情報（JLS / Javadoc / Oracle 公式試験ガイド / Oracle 公式サンプル問題）のみを典拠として問題を作成しています。

## 動かし方

```bash
./gradlew run
# → http://localhost:8080
```

## 利用許諾

MIT License（LICENSE ファイル参照）
```

- [ ] **Step 4: `CONTRIBUTING.md` の最小版を作成**

```markdown
# 問題を追加・修正する際の作法

## 一次情報のみを使うこと

このリポジトリは Oracle 公式の以下 4 種のみを典拠とします：

- Java Language Specification (JLS)
- Javadoc（JDK API 仕様）
- Oracle 公式試験ガイドページ
- Oracle 公式サンプル問題

個人ブログ・市販問題集・過去問紹介サイトからの転記や参照は行いません。

## 手順

1. `src/main/resources/questions/XX-章名.yaml` に YAML エントリを追記
2. `sources` に最低 2 つ、全て `docs.oracle.com` 配下の URL を記載
3. `./gradlew test` が通ることを確認
4. 意図が曖昧な場合は PR ではなく issue で先に相談

## 禁止事項

- `data/` 配下の DB ファイルは絶対に commit しないこと
- 問題文に実名・会社名を含めないこと
```

- [ ] **Step 5: Commit**

```bash
git add .gitignore LICENSE README.md CONTRIBUTING.md
git commit -m "chore: add .gitignore, MIT license, and README/CONTRIBUTING stubs" -- .gitignore LICENSE README.md CONTRIBUTING.md
```

---

## Task 3: Gradle 骨格と Hello World

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle/wrapper/gradle-wrapper.properties`
- Create: `gradlew` / `gradlew.bat`（`gradle wrapper` コマンドで生成）
- Create: `src/main/java/com/okiyama/silver/App.java`

- [ ] **Step 1: `settings.gradle.kts` を作成**

```kotlin
rootProject.name = "java-silver-trainer"
```

- [ ] **Step 2: `build.gradle.kts` を作成**

```kotlin
plugins {
    java
    application
}

group = "com.okiyama"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // HTTP + Templating
    implementation("io.javalin:javalin:6.3.0")
    implementation("io.javalin:javalin-rendering:6.3.0")
    implementation("org.thymeleaf:thymeleaf:3.1.3.RELEASE")

    // Data
    implementation("org.yaml:snakeyaml:2.3")
    implementation("org.xerial:sqlite-jdbc:3.46.1.3")

    // Logging
    implementation("org.slf4j:slf4j-simple:2.0.16")

    // Test
    testImplementation(platform("org.junit:junit-bom:5.11.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass.set("com.okiyama.silver.App")
}

tasks.test {
    useJUnitPlatform()
}
```

*注記: 依存バージョンは Task 3 実施時点の最新安定版を Maven Central で確認して置き換えてよい。上記は 2026-12 時点の目安。*

- [ ] **Step 3: Gradle Wrapper を生成**

```bash
cd /Users/apple/Desktop/practice_java
gradle wrapper --gradle-version=8.11
```

ホストに `gradle` コマンドが入っていない場合は、Homebrew で `brew install gradle` するか、既存プロジェクトから `gradlew` 一式をコピーして `gradle-wrapper.properties` の `distributionUrl` を書き換える。

- [ ] **Step 4: `App.java` を作成（Hello World）**

```java
package com.okiyama.silver;

import io.javalin.Javalin;

public class App {
    public static void main(String[] args) {
        int port = Integer.parseInt(
            System.getenv().getOrDefault("SILVER_PORT", "8080")
        );
        Javalin.create()
            .get("/", ctx -> ctx.result("Hello, Java Silver Trainer"))
            .start(port);
    }
}
```

- [ ] **Step 5: 起動と疎通確認**

Terminal 1:
```bash
./gradlew run
```

Terminal 2:
```bash
curl -s http://localhost:8080
# Expected: Hello, Java Silver Trainer
```

Terminal 1 を Ctrl+C で止める。

- [ ] **Step 6: Commit**

```bash
git add settings.gradle.kts build.gradle.kts gradle gradlew gradlew.bat src
git commit -m "feat: scaffold Gradle project with Javalin Hello World" -- settings.gradle.kts build.gradle.kts gradle gradlew gradlew.bat src
```

---

## Task 4: モデルクラス（record / enum）

**Files:**
- Create: `src/main/java/com/okiyama/silver/model/ExamVersion.java`
- Create: `src/main/java/com/okiyama/silver/model/Chapter.java`
- Create: `src/main/java/com/okiyama/silver/model/ExamMode.java`
- Create: `src/main/java/com/okiyama/silver/model/Choice.java`
- Create: `src/main/java/com/okiyama/silver/model/Question.java`
- Create: `src/main/java/com/okiyama/silver/model/Attempt.java`

- [ ] **Step 1: `ExamVersion.java` を作成**

Task 1 で確認した値を `timeLimit` と `questionCount` と `passingPercent` に埋める。以下は構造テンプレートなので、`??` は実測値に差し替える。

```java
package com.okiyama.silver.model;

import java.time.Duration;

public enum ExamVersion {
    SE_21("1Z0-830", Duration.ofMinutes(90), 50, 68),  // Task 1 の確認値に置換
    SE_17("1Z0-829", Duration.ofMinutes(90), 50, 68);  // Task 1 の確認値に置換

    private final String examCode;
    private final Duration officialTimeLimit;
    private final int officialQuestionCount;
    private final int passingPercent;

    ExamVersion(String examCode, Duration officialTimeLimit,
                int officialQuestionCount, int passingPercent) {
        this.examCode = examCode;
        this.officialTimeLimit = officialTimeLimit;
        this.officialQuestionCount = officialQuestionCount;
        this.passingPercent = passingPercent;
    }

    public String examCode() { return examCode; }
    public Duration officialTimeLimit() { return officialTimeLimit; }
    public int officialQuestionCount() { return officialQuestionCount; }
    public int passingPercent() { return passingPercent; }
}
```

- [ ] **Step 2: `Chapter.java` を作成**

```java
package com.okiyama.silver.model;

public enum Chapter {
    BASIC_SYNTAX("basic-syntax", "基本構文"),
    DATA_TYPES("data-types", "データ型・変数"),
    OPERATORS("operators", "演算子"),
    CONTROL_FLOW("control-flow", "制御構文"),
    ARRAYS("arrays", "配列"),
    STRINGS("strings", "文字列操作"),
    CLASSES("classes", "クラス・コンストラクタ"),
    INHERITANCE("inheritance", "継承・抽象クラス・インターフェース"),
    POLYMORPHISM("polymorphism", "多相とキャスト"),
    EXCEPTIONS("exceptions", "例外処理"),
    GENERICS_COLLECTIONS("generics-collections", "総称型・コレクション"),
    LAMBDA_STREAM("lambda-stream", "ラムダ・Stream"),
    RECORDS_SEALED("records-sealed", "record・sealed"),
    PATTERN_MATCHING("pattern-matching", "パターン一致"),
    MODULES("modules", "モジュール"),
    MISC("misc", "その他");

    private final String slug;
    private final String displayName;

    Chapter(String slug, String displayName) {
        this.slug = slug;
        this.displayName = displayName;
    }

    public String slug() { return slug; }
    public String displayName() { return displayName; }

    public static Chapter fromSlug(String slug) {
        for (Chapter c : values()) {
            if (c.slug.equals(slug)) return c;
        }
        throw new IllegalArgumentException("Unknown chapter slug: " + slug);
    }
}
```

- [ ] **Step 3: `ExamMode.java` を作成**

```java
package com.okiyama.silver.model;

public enum ExamMode {
    CHAPTER,  // 章別練習
    MOCK,     // 模試
    REVIEW    // 復習模試
}
```

- [ ] **Step 4: `Choice.java` を作成**

```java
package com.okiyama.silver.model;

public record Choice(String text) {}
```

- [ ] **Step 5: `Question.java` を作成**

```java
package com.okiyama.silver.model;

import java.util.List;
import java.util.Set;

public record Question(
    String id,
    Chapter chapter,
    Set<ExamVersion> versions,
    String difficulty,
    QuestionType type,
    String stem,
    String code,              // null 可
    List<Choice> choices,
    List<Integer> answer,     // 0 始まり、不変
    String explanation,
    List<Source> sources
) {
    public enum QuestionType { SINGLE, MULTIPLE }

    public record Source(String label, String url) {}
}
```

- [ ] **Step 6: `Attempt.java` を作成**

```java
package com.okiyama.silver.model;

import java.time.Instant;
import java.util.List;

public record Attempt(
    String questionId,
    List<Integer> selected,   // 選択した index（未回答なら空リスト）
    boolean isCorrect,
    Instant answeredAt
) {}
```

- [ ] **Step 7: ビルド確認**

```bash
./gradlew build -x test
# Expected: BUILD SUCCESSFUL
```

- [ ] **Step 8: Commit**

```bash
git add src/main/java/com/okiyama/silver/model/
git commit -m "feat: add domain model records and enums" -- src/main/java/com/okiyama/silver/model/
```

---

## Task 5: QuestionLoader（YAML 読込と不変条件検査）

TDD で進める。失敗する試験を先に書き、通るまで実装する。

**Files:**
- Create: `src/test/java/com/okiyama/silver/loader/QuestionLoaderTest.java`
- Create: `src/test/resources/questions/valid.yaml`
- Create: `src/test/resources/questions/bad-duplicate-id.yaml`
- Create: `src/test/resources/questions/bad-answer-index.yaml`
- Create: `src/test/resources/questions/bad-non-oracle-url.yaml`
- Create: `src/test/resources/questions/bad-missing-sources.yaml`
- Create: `src/main/java/com/okiyama/silver/loader/QuestionLoader.java`

- [ ] **Step 1: 試験フィクスチャ `valid.yaml` を作成**

```yaml
- id: test-001
  chapter: basic-syntax
  versions: [SE_21, SE_17]
  difficulty: easy
  type: single
  stem: |
    Java の識別子として正しいものを選びなさい。
  choices:
    - text: "1my_var"
    - text: "_myVar"
    - text: "my-var"
    - text: "class"
  answer: [1]
  explanation: |
    識別子は数字で始められず、ハイフンや予約語は使えない。
  sources:
    - label: "JLS §3.8 Identifiers"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-3.html#jls-3.8"
    - label: "JLS §3.9 Keywords"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-3.html#jls-3.9"
- id: test-002
  chapter: operators
  versions: [SE_21]
  difficulty: medium
  type: multiple
  stem: |
    次のうち評価が true となる式を二つ選びなさい。
  choices:
    - text: "1 == 1.0"
    - text: "\"a\" == \"a\""
    - text: "null == null"
    - text: "0 == false"
  answer: [0, 2]
  explanation: |
    数値比較は型変換、null 同士は等価、boolean は数値比較不可。
  sources:
    - label: "JLS §15.21 Equality Operators"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-15.html#jls-15.21"
```

- [ ] **Step 2: 不正データのフィクスチャを 4 つ作成**

`bad-duplicate-id.yaml`:
```yaml
- id: dup-001
  chapter: basic-syntax
  versions: [SE_21]
  type: single
  stem: "A"
  choices: [{text: "x"}, {text: "y"}]
  answer: [0]
  explanation: "e"
  sources:
    - label: "JLS"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-1.html"
- id: dup-001
  chapter: basic-syntax
  versions: [SE_21]
  type: single
  stem: "B"
  choices: [{text: "x"}, {text: "y"}]
  answer: [0]
  explanation: "e"
  sources:
    - label: "JLS"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-1.html"
```

`bad-answer-index.yaml`:
```yaml
- id: bad-idx-001
  chapter: basic-syntax
  versions: [SE_21]
  type: single
  stem: "A"
  choices: [{text: "x"}, {text: "y"}]
  answer: [5]   # 範囲外
  explanation: "e"
  sources:
    - label: "JLS"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-1.html"
```

`bad-non-oracle-url.yaml`:
```yaml
- id: bad-url-001
  chapter: basic-syntax
  versions: [SE_21]
  type: single
  stem: "A"
  choices: [{text: "x"}, {text: "y"}]
  answer: [0]
  explanation: "e"
  sources:
    - label: "Some blog"
      url: "https://qiita.com/example/items/abc"   # docs.oracle.com 外
```

`bad-missing-sources.yaml`:
```yaml
- id: bad-src-001
  chapter: basic-syntax
  versions: [SE_21]
  type: single
  stem: "A"
  choices: [{text: "x"}, {text: "y"}]
  answer: [0]
  explanation: "e"
  sources: []   # 空
```

- [ ] **Step 3: 試験クラス `QuestionLoaderTest.java` を作成**

```java
package com.okiyama.silver.loader;

import com.okiyama.silver.model.Chapter;
import com.okiyama.silver.model.ExamVersion;
import com.okiyama.silver.model.Question;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuestionLoaderTest {

    @Test
    void loadsValidYaml() {
        List<Question> questions = new QuestionLoader()
            .loadFromClasspath("/questions/valid.yaml");

        assertEquals(2, questions.size());

        Question first = questions.get(0);
        assertEquals("test-001", first.id());
        assertEquals(Chapter.BASIC_SYNTAX, first.chapter());
        assertTrue(first.versions().contains(ExamVersion.SE_21));
        assertTrue(first.versions().contains(ExamVersion.SE_17));
        assertEquals(Question.QuestionType.SINGLE, first.type());
        assertEquals(List.of(1), first.answer());
        assertEquals(4, first.choices().size());
        assertEquals(2, first.sources().size());

        Question second = questions.get(1);
        assertEquals(Question.QuestionType.MULTIPLE, second.type());
        assertEquals(List.of(0, 2), second.answer());
    }

    @Test
    void rejectsDuplicateIds() {
        QuestionLoader loader = new QuestionLoader();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            loader.loadFromClasspath("/questions/bad-duplicate-id.yaml"));
        assertTrue(ex.getMessage().contains("dup-001"));
    }

    @Test
    void rejectsAnswerIndexOutOfRange() {
        QuestionLoader loader = new QuestionLoader();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            loader.loadFromClasspath("/questions/bad-answer-index.yaml"));
        assertTrue(ex.getMessage().contains("bad-idx-001"));
    }

    @Test
    void rejectsNonOracleUrls() {
        QuestionLoader loader = new QuestionLoader();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            loader.loadFromClasspath("/questions/bad-non-oracle-url.yaml"));
        assertTrue(ex.getMessage().toLowerCase().contains("docs.oracle.com"));
    }

    @Test
    void rejectsEmptySources() {
        QuestionLoader loader = new QuestionLoader();
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            loader.loadFromClasspath("/questions/bad-missing-sources.yaml"));
        assertTrue(ex.getMessage().toLowerCase().contains("source"));
    }
}
```

- [ ] **Step 4: 試験を実行して失敗を確認**

```bash
./gradlew test
# Expected: COMPILATION FAILURE（QuestionLoader クラスが存在しない）
```

- [ ] **Step 5: `QuestionLoader.java` を実装**

```java
package com.okiyama.silver.loader;

import com.okiyama.silver.model.*;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

public class QuestionLoader {

    private static final String ALLOWED_DOMAIN = "docs.oracle.com";

    public List<Question> loadFromClasspath(String path) {
        try (InputStream is = QuestionLoader.class.getResourceAsStream(path)) {
            if (is == null) {
                throw new IllegalStateException("Resource not found: " + path);
            }
            Yaml yaml = new Yaml();
            List<Map<String, Object>> raw = yaml.load(is);
            List<Question> questions = raw.stream()
                .map(this::toQuestion)
                .toList();
            validateNoDuplicateIds(questions);
            return questions;
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Failed to read " + path, e);
        }
    }

    @SuppressWarnings("unchecked")
    private Question toQuestion(Map<String, Object> m) {
        String id = (String) m.get("id");
        if (id == null || id.isBlank()) {
            throw new IllegalStateException("Question is missing id: " + m);
        }

        Chapter chapter = Chapter.fromSlug((String) m.get("chapter"));

        List<String> versionNames = (List<String>) m.get("versions");
        if (versionNames == null || versionNames.isEmpty()) {
            throw new IllegalStateException(id + ": versions must not be empty");
        }
        Set<ExamVersion> versions = versionNames.stream()
            .map(ExamVersion::valueOf)
            .collect(Collectors.toUnmodifiableSet());

        Question.QuestionType type = Question.QuestionType.valueOf(
            ((String) m.get("type")).toUpperCase(Locale.ROOT));

        List<Map<String, Object>> rawChoices = (List<Map<String, Object>>) m.get("choices");
        List<Choice> choices = rawChoices.stream()
            .map(c -> new Choice((String) c.get("text")))
            .toList();

        List<Integer> answer = (List<Integer>) m.get("answer");
        validateAnswer(id, type, answer, choices.size());

        List<Map<String, Object>> rawSources = (List<Map<String, Object>>) m.get("sources");
        if (rawSources == null || rawSources.isEmpty()) {
            throw new IllegalStateException(id + ": sources must not be empty");
        }
        List<Question.Source> sources = rawSources.stream()
            .map(s -> {
                String label = (String) s.get("label");
                String url = (String) s.get("url");
                validateOracleUrl(id, url);
                return new Question.Source(label, url);
            })
            .toList();

        String difficulty = (String) m.getOrDefault("difficulty", "medium");
        String stem = (String) m.get("stem");
        String code = (String) m.get("code");  // optional
        String explanation = (String) m.get("explanation");

        return new Question(id, chapter, versions, difficulty, type,
                            stem, code, choices, answer, explanation, sources);
    }

    private void validateAnswer(String id, Question.QuestionType type,
                                 List<Integer> answer, int choiceCount) {
        if (answer == null || answer.isEmpty()) {
            throw new IllegalStateException(id + ": answer must not be empty");
        }
        if (type == Question.QuestionType.SINGLE && answer.size() != 1) {
            throw new IllegalStateException(id + ": single-type answer must have exactly 1 index");
        }
        if (type == Question.QuestionType.MULTIPLE && answer.size() < 2) {
            throw new IllegalStateException(id + ": multiple-type answer must have >= 2 indices");
        }
        for (Integer idx : answer) {
            if (idx == null || idx < 0 || idx >= choiceCount) {
                throw new IllegalStateException(
                    id + ": answer index " + idx + " out of range [0, " + choiceCount + ")");
            }
        }
    }

    private void validateOracleUrl(String id, String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalStateException(id + ": source url must not be blank");
        }
        if (!url.startsWith("https://" + ALLOWED_DOMAIN + "/")
            && !url.startsWith("http://" + ALLOWED_DOMAIN + "/")) {
            throw new IllegalStateException(
                id + ": source url must be under " + ALLOWED_DOMAIN + ", got: " + url);
        }
    }

    private void validateNoDuplicateIds(List<Question> questions) {
        Map<String, Long> counts = questions.stream()
            .collect(Collectors.groupingBy(Question::id, Collectors.counting()));
        for (Map.Entry<String, Long> e : counts.entrySet()) {
            if (e.getValue() > 1) {
                throw new IllegalStateException("Duplicate id: " + e.getKey());
            }
        }
    }
}
```

- [ ] **Step 6: 試験を実行して通ることを確認**

```bash
./gradlew test
# Expected: BUILD SUCCESSFUL, 5 tests passed
```

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/okiyama/silver/loader src/test
git commit -m "feat: add QuestionLoader with primary-source invariant checks" -- src/main/java/com/okiyama/silver/loader src/test
```

---

## Task 6: SQLite Database とスキーマ

**Files:**
- Create: `src/main/resources/db/schema.sql`
- Create: `src/main/java/com/okiyama/silver/store/Database.java`

- [ ] **Step 1: `schema.sql` を作成**

```sql
CREATE TABLE IF NOT EXISTS user_settings (
    id              INTEGER PRIMARY KEY CHECK (id = 1),
    exam_date       TEXT,
    default_version TEXT NOT NULL DEFAULT 'SE_21',
    updated_at      TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS exam_sessions (
    id              TEXT PRIMARY KEY,
    version         TEXT NOT NULL,
    mode            TEXT NOT NULL,
    chapters        TEXT,
    time_limit_sec  INTEGER,
    started_at      TEXT NOT NULL,
    finished_at     TEXT,
    total_questions INTEGER NOT NULL,
    correct_count   INTEGER
);

CREATE TABLE IF NOT EXISTS session_questions (
    session_id      TEXT NOT NULL,
    position        INTEGER NOT NULL,
    question_id     TEXT NOT NULL,
    PRIMARY KEY (session_id, position),
    FOREIGN KEY (session_id) REFERENCES exam_sessions(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS attempts (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    session_id      TEXT NOT NULL,
    question_id     TEXT NOT NULL,
    selected        TEXT NOT NULL,
    is_correct      INTEGER NOT NULL,
    answered_at     TEXT NOT NULL,
    FOREIGN KEY (session_id) REFERENCES exam_sessions(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_attempts_question ON attempts(question_id);
CREATE INDEX IF NOT EXISTS idx_attempts_session  ON attempts(session_id);

CREATE TABLE IF NOT EXISTS review_marks (
    question_id         TEXT PRIMARY KEY,
    wrong_count         INTEGER NOT NULL DEFAULT 1,
    last_wrong_at       TEXT NOT NULL,
    first_marked_at     TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS question_meta (
    question_id     TEXT PRIMARY KEY,
    chapter         TEXT NOT NULL,
    versions        TEXT NOT NULL,
    loaded_at       TEXT NOT NULL
);
```

- [ ] **Step 2: `Database.java` を作成**

```java
package com.okiyama.silver.store;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

public class Database {
    private final String jdbcUrl;

    public Database(Path dbFile) {
        try {
            Files.createDirectories(dbFile.getParent());
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot create data dir: " + dbFile.getParent(), e);
        }
        this.jdbcUrl = "jdbc:sqlite:" + dbFile.toAbsolutePath();
    }

    public Connection connect() throws SQLException {
        Connection c = DriverManager.getConnection(jdbcUrl);
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
        }
        return c;
    }

    public void initSchema() {
        String schema = readSchemaSql();
        try (Connection c = connect(); Statement s = c.createStatement()) {
            for (String stmt : schema.split(";")) {
                String trimmed = stmt.trim();
                if (!trimmed.isEmpty()) s.execute(trimmed);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to init schema", e);
        }
    }

    private String readSchemaSql() {
        try (InputStream is = Database.class.getResourceAsStream("/db/schema.sql")) {
            if (is == null) throw new IllegalStateException("schema.sql not found on classpath");
            return new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))
                .lines().collect(Collectors.joining("\n"));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Failed to read schema.sql", e);
        }
    }
}
```

- [ ] **Step 3: ビルド確認**

```bash
./gradlew build -x test
# Expected: BUILD SUCCESSFUL
```

- [ ] **Step 4: Commit**

```bash
git add src/main/resources/db src/main/java/com/okiyama/silver/store/Database.java
git commit -m "feat: add SQLite schema and Database connection manager" -- src/main/resources/db src/main/java/com/okiyama/silver/store/Database.java
```

---

## Task 7: HistoryStore（試験セッションと解答履歴）

**Files:**
- Create: `src/test/java/com/okiyama/silver/store/HistoryStoreTest.java`
- Create: `src/main/java/com/okiyama/silver/store/HistoryStore.java`

- [ ] **Step 1: 試験クラスを作成**

```java
package com.okiyama.silver.store;

import com.okiyama.silver.model.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HistoryStoreTest {

    @TempDir Path tmp;
    HistoryStore store;
    Database db;

    @BeforeEach
    void setup() {
        db = new Database(tmp.resolve("test.db"));
        db.initSchema();
        store = new HistoryStore(db);
    }

    @Test
    void createsAndRetrievesSession() {
        String id = store.createSession(ExamVersion.SE_21, ExamMode.MOCK,
            List.of(), 5400, 50, Instant.parse("2026-12-05T10:00:00Z"));
        assertNotNull(id);

        HistoryStore.SessionRow row = store.findSession(id).orElseThrow();
        assertEquals(ExamVersion.SE_21, row.version());
        assertEquals(ExamMode.MOCK, row.mode());
        assertEquals(50, row.totalQuestions());
        assertNull(row.finishedAt());
    }

    @Test
    void savesAttemptAndFlagsSessionDone() {
        String id = store.createSession(ExamVersion.SE_21, ExamMode.CHAPTER,
            List.of(Chapter.BASIC_SYNTAX), null, 2, Instant.parse("2026-12-05T10:00:00Z"));
        store.saveSessionQuestions(id, List.of("q1", "q2"));

        store.saveAttempt(id, new Attempt("q1", List.of(0), true, Instant.now()));
        store.saveAttempt(id, new Attempt("q2", List.of(1), false, Instant.now()));
        store.finishSession(id, Instant.parse("2026-12-05T10:30:00Z"), 1);

        HistoryStore.SessionRow row = store.findSession(id).orElseThrow();
        assertEquals(1, row.correctCount());
        assertNotNull(row.finishedAt());

        List<Attempt> attempts = store.attemptsFor(id);
        assertEquals(2, attempts.size());
    }

    @Test
    void returnsRecentFinishedSessions() {
        for (int i = 0; i < 3; i++) {
            String id = store.createSession(ExamVersion.SE_21, ExamMode.MOCK,
                List.of(), null, 50, Instant.parse("2026-12-05T10:00:00Z").plusSeconds(i));
            store.finishSession(id, Instant.parse("2026-12-05T11:00:00Z").plusSeconds(i), 40);
        }
        List<HistoryStore.SessionRow> recent = store.recentFinishedSessions(10);
        assertEquals(3, recent.size());
    }
}
```

- [ ] **Step 2: 試験を実行して失敗を確認**

```bash
./gradlew test --tests "com.okiyama.silver.store.HistoryStoreTest"
# Expected: COMPILATION FAILURE
```

- [ ] **Step 3: `HistoryStore.java` を実装**

```java
package com.okiyama.silver.store;

import com.okiyama.silver.model.*;

import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class HistoryStore {
    private final Database db;

    public HistoryStore(Database db) {
        this.db = db;
    }

    public record SessionRow(
        String id,
        ExamVersion version,
        ExamMode mode,
        List<Chapter> chapters,
        Integer timeLimitSec,
        Instant startedAt,
        Instant finishedAt,
        int totalQuestions,
        Integer correctCount
    ) {}

    public String createSession(ExamVersion version, ExamMode mode,
                                 List<Chapter> chapters, Integer timeLimitSec,
                                 int totalQuestions, Instant startedAt) {
        String id = UUID.randomUUID().toString();
        String chapCsv = chapters.stream().map(Chapter::slug).collect(Collectors.joining(","));
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "INSERT INTO exam_sessions(id, version, mode, chapters, time_limit_sec, started_at, total_questions) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, id);
            ps.setString(2, version.name());
            ps.setString(3, mode.name());
            ps.setString(4, chapCsv);
            if (timeLimitSec == null) ps.setNull(5, Types.INTEGER); else ps.setInt(5, timeLimitSec);
            ps.setString(6, startedAt.toString());
            ps.setInt(7, totalQuestions);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("createSession failed", e);
        }
        return id;
    }

    public void saveSessionQuestions(String sessionId, List<String> questionIds) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "INSERT INTO session_questions(session_id, position, question_id) VALUES (?, ?, ?)")) {
            for (int i = 0; i < questionIds.size(); i++) {
                ps.setString(1, sessionId);
                ps.setInt(2, i);
                ps.setString(3, questionIds.get(i));
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new IllegalStateException("saveSessionQuestions failed", e);
        }
    }

    public List<String> questionOrderFor(String sessionId) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "SELECT question_id FROM session_questions WHERE session_id = ? ORDER BY position")) {
            ps.setString(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                List<String> ids = new ArrayList<>();
                while (rs.next()) ids.add(rs.getString(1));
                return ids;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("questionOrderFor failed", e);
        }
    }

    public void saveAttempt(String sessionId, Attempt attempt) {
        String selectedCsv = attempt.selected().stream()
            .map(String::valueOf).collect(Collectors.joining(","));
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "INSERT INTO attempts(session_id, question_id, selected, is_correct, answered_at) VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, sessionId);
            ps.setString(2, attempt.questionId());
            ps.setString(3, selectedCsv);
            ps.setInt(4, attempt.isCorrect() ? 1 : 0);
            ps.setString(5, attempt.answeredAt().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("saveAttempt failed", e);
        }
    }

    public void finishSession(String sessionId, Instant finishedAt, int correctCount) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "UPDATE exam_sessions SET finished_at = ?, correct_count = ? WHERE id = ?")) {
            ps.setString(1, finishedAt.toString());
            ps.setInt(2, correctCount);
            ps.setString(3, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("finishSession failed", e);
        }
    }

    public Optional<SessionRow> findSession(String id) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM exam_sessions WHERE id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(toSessionRow(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("findSession failed", e);
        }
    }

    public List<SessionRow> recentFinishedSessions(int limit) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM exam_sessions WHERE finished_at IS NOT NULL ORDER BY finished_at DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<SessionRow> rows = new ArrayList<>();
                while (rs.next()) rows.add(toSessionRow(rs));
                return rows;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("recentFinishedSessions failed", e);
        }
    }

    public List<Attempt> attemptsFor(String sessionId) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "SELECT question_id, selected, is_correct, answered_at FROM attempts WHERE session_id = ? ORDER BY id")) {
            ps.setString(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Attempt> list = new ArrayList<>();
                while (rs.next()) {
                    String qid = rs.getString(1);
                    String selected = rs.getString(2);
                    List<Integer> sel = selected.isEmpty() ? List.of()
                        : Arrays.stream(selected.split(",")).map(Integer::parseInt).toList();
                    boolean correct = rs.getInt(3) == 1;
                    Instant at = Instant.parse(rs.getString(4));
                    list.add(new Attempt(qid, sel, correct, at));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("attemptsFor failed", e);
        }
    }

    private SessionRow toSessionRow(ResultSet rs) throws SQLException {
        String chapCsv = rs.getString("chapters");
        List<Chapter> chapters = (chapCsv == null || chapCsv.isEmpty()) ? List.of()
            : Arrays.stream(chapCsv.split(",")).map(Chapter::fromSlug).toList();
        Integer timeLimit = rs.getObject("time_limit_sec") == null ? null : rs.getInt("time_limit_sec");
        String finishedStr = rs.getString("finished_at");
        Integer correctCount = rs.getObject("correct_count") == null ? null : rs.getInt("correct_count");
        return new SessionRow(
            rs.getString("id"),
            ExamVersion.valueOf(rs.getString("version")),
            ExamMode.valueOf(rs.getString("mode")),
            chapters,
            timeLimit,
            Instant.parse(rs.getString("started_at")),
            finishedStr == null ? null : Instant.parse(finishedStr),
            rs.getInt("total_questions"),
            correctCount
        );
    }
}
```

- [ ] **Step 4: 試験を実行して通ることを確認**

```bash
./gradlew test --tests "com.okiyama.silver.store.HistoryStoreTest"
# Expected: BUILD SUCCESSFUL, 3 tests passed
```

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/okiyama/silver/store/HistoryStore.java src/test/java/com/okiyama/silver/store/HistoryStoreTest.java
git commit -m "feat: add HistoryStore for session and attempt persistence" -- src/main/java/com/okiyama/silver/store/HistoryStore.java src/test/java/com/okiyama/silver/store/HistoryStoreTest.java
```

---

## Task 8: ReviewStore（復習マーク UPSERT）

**Files:**
- Create: `src/test/java/com/okiyama/silver/store/ReviewStoreTest.java`
- Create: `src/main/java/com/okiyama/silver/store/ReviewStore.java`

- [ ] **Step 1: 試験クラスを作成**

```java
package com.okiyama.silver.store;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReviewStoreTest {

    @TempDir Path tmp;
    ReviewStore store;

    @BeforeEach
    void setup() {
        Database db = new Database(tmp.resolve("rev.db"));
        db.initSchema();
        store = new ReviewStore(db);
    }

    @Test
    void firstUpsertInserts() {
        Instant t = Instant.parse("2026-12-05T10:00:00Z");
        store.upsert("q1", t);
        ReviewStore.Mark m = store.findByQuestionId("q1").orElseThrow();
        assertEquals(1, m.wrongCount());
        assertEquals(t, m.lastWrongAt());
        assertEquals(t, m.firstMarkedAt());
    }

    @Test
    void repeatedUpsertIncrementsWrongCount() {
        Instant t1 = Instant.parse("2026-12-05T10:00:00Z");
        Instant t2 = Instant.parse("2026-12-10T10:00:00Z");
        store.upsert("q1", t1);
        store.upsert("q1", t2);

        ReviewStore.Mark m = store.findByQuestionId("q1").orElseThrow();
        assertEquals(2, m.wrongCount());
        assertEquals(t2, m.lastWrongAt());
        assertEquals(t1, m.firstMarkedAt());  // 初回は不変
    }

    @Test
    void listReturnsAll() {
        Instant t = Instant.parse("2026-12-05T10:00:00Z");
        store.upsert("q1", t);
        store.upsert("q2", t);
        List<ReviewStore.Mark> list = store.listAll();
        assertEquals(2, list.size());
    }

    @Test
    void unmarkDeletes() {
        store.upsert("q1", Instant.now());
        store.unmark("q1");
        assertTrue(store.findByQuestionId("q1").isEmpty());
    }

    @Test
    void countsCorrectly() {
        store.upsert("q1", Instant.now());
        store.upsert("q2", Instant.now());
        store.upsert("q1", Instant.now());  // 重複は件数には含まない
        assertEquals(2, store.count());
    }
}
```

- [ ] **Step 2: 試験を実行して失敗を確認**

```bash
./gradlew test --tests "com.okiyama.silver.store.ReviewStoreTest"
# Expected: COMPILATION FAILURE
```

- [ ] **Step 3: `ReviewStore.java` を実装**

```java
package com.okiyama.silver.store;

import java.sql.*;
import java.time.Instant;
import java.util.*;

public class ReviewStore {
    private final Database db;

    public ReviewStore(Database db) {
        this.db = db;
    }

    public record Mark(String questionId, int wrongCount,
                        Instant lastWrongAt, Instant firstMarkedAt) {}

    public void upsert(String questionId, Instant now) {
        String sql =
            "INSERT INTO review_marks(question_id, wrong_count, last_wrong_at, first_marked_at) " +
            "VALUES (?, 1, ?, ?) " +
            "ON CONFLICT(question_id) DO UPDATE SET " +
            "  wrong_count = wrong_count + 1, " +
            "  last_wrong_at = excluded.last_wrong_at";
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, questionId);
            ps.setString(2, now.toString());
            ps.setString(3, now.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("upsert failed", e);
        }
    }

    public void unmark(String questionId) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM review_marks WHERE question_id = ?")) {
            ps.setString(1, questionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("unmark failed", e);
        }
    }

    public Optional<Mark> findByQuestionId(String questionId) {
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(
                "SELECT question_id, wrong_count, last_wrong_at, first_marked_at FROM review_marks WHERE question_id = ?")) {
            ps.setString(1, questionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(rowToMark(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("findByQuestionId failed", e);
        }
    }

    public List<Mark> listAll() {
        try (Connection c = db.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(
                "SELECT question_id, wrong_count, last_wrong_at, first_marked_at FROM review_marks ORDER BY last_wrong_at DESC")) {
            List<Mark> list = new ArrayList<>();
            while (rs.next()) list.add(rowToMark(rs));
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("listAll failed", e);
        }
    }

    public int count() {
        try (Connection c = db.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM review_marks")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("count failed", e);
        }
    }

    private Mark rowToMark(ResultSet rs) throws SQLException {
        return new Mark(
            rs.getString(1),
            rs.getInt(2),
            Instant.parse(rs.getString(3)),
            Instant.parse(rs.getString(4))
        );
    }
}
```

- [ ] **Step 4: 試験を実行して通ることを確認**

```bash
./gradlew test --tests "com.okiyama.silver.store.ReviewStoreTest"
# Expected: BUILD SUCCESSFUL, 5 tests passed
```

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/okiyama/silver/store/ReviewStore.java src/test/java/com/okiyama/silver/store/ReviewStoreTest.java
git commit -m "feat: add ReviewStore with UPSERT on wrong answers" -- src/main/java/com/okiyama/silver/store/ReviewStore.java src/test/java/com/okiyama/silver/store/ReviewStoreTest.java
```

---

## Task 9: ScoringService（採点）

**Files:**
- Create: `src/test/java/com/okiyama/silver/service/ScoringServiceTest.java`
- Create: `src/main/java/com/okiyama/silver/service/ScoringService.java`

- [ ] **Step 1: 試験クラスを作成**

```java
package com.okiyama.silver.service;

import com.okiyama.silver.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ScoringServiceTest {

    private final ScoringService scoring = new ScoringService();

    private Question single(String id, List<Integer> answer) {
        return new Question(id, Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21),
            "easy", Question.QuestionType.SINGLE,
            "stem", null,
            List.of(new Choice("a"), new Choice("b"), new Choice("c")),
            answer, "ex", List.of(new Question.Source("JLS", "https://docs.oracle.com/x")));
    }

    private Question multi(String id, List<Integer> answer) {
        return new Question(id, Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21),
            "easy", Question.QuestionType.MULTIPLE,
            "stem", null,
            List.of(new Choice("a"), new Choice("b"), new Choice("c"), new Choice("d")),
            answer, "ex", List.of(new Question.Source("JLS", "https://docs.oracle.com/x")));
    }

    @Test
    void singleCorrect() {
        assertTrue(scoring.isCorrect(single("q1", List.of(1)), List.of(1)));
    }

    @Test
    void singleWrong() {
        assertFalse(scoring.isCorrect(single("q1", List.of(1)), List.of(0)));
    }

    @Test
    void multipleAllCorrect() {
        assertTrue(scoring.isCorrect(multi("q1", List.of(0, 2)), List.of(0, 2)));
    }

    @Test
    void multipleOrderIgnored() {
        assertTrue(scoring.isCorrect(multi("q1", List.of(0, 2)), List.of(2, 0)));
    }

    @Test
    void multiplePartialIsWrong() {
        assertFalse(scoring.isCorrect(multi("q1", List.of(0, 2)), List.of(0)));
    }

    @Test
    void multipleExtraIsWrong() {
        assertFalse(scoring.isCorrect(multi("q1", List.of(0, 2)), List.of(0, 1, 2)));
    }

    @Test
    void unansweredIsWrong() {
        assertFalse(scoring.isCorrect(single("q1", List.of(1)), List.of()));
    }

    @Test
    void scoresBatch() {
        List<Question> qs = List.of(
            single("q1", List.of(0)),
            single("q2", List.of(1)),
            multi("q3", List.of(0, 1))
        );
        List<List<Integer>> selections = List.of(
            List.of(0),       // 正
            List.of(2),       // 誤
            List.of(0, 1)     // 正
        );
        ScoringService.ScoreResult result = scoring.score(qs, selections, 68);
        assertEquals(2, result.correct());
        assertEquals(3, result.total());
        assertEquals(66.666, result.percent(), 0.01);
        assertFalse(result.passed());    // 66.6 < 68
    }

    @Test
    void passedAtOrAboveThreshold() {
        List<Question> qs = List.of(single("q1", List.of(0)));
        ScoringService.ScoreResult result = scoring.score(qs, List.of(List.of(0)), 68);
        assertEquals(100.0, result.percent(), 0.01);
        assertTrue(result.passed());
    }
}
```

- [ ] **Step 2: 試験を実行して失敗を確認**

```bash
./gradlew test --tests "com.okiyama.silver.service.ScoringServiceTest"
# Expected: COMPILATION FAILURE
```

- [ ] **Step 3: `ScoringService.java` を実装**

```java
package com.okiyama.silver.service;

import com.okiyama.silver.model.Question;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ScoringService {

    public record ScoreResult(int correct, int total, double percent, boolean passed) {}

    public boolean isCorrect(Question q, List<Integer> selected) {
        if (selected == null || selected.isEmpty()) return false;
        Set<Integer> answerSet = new HashSet<>(q.answer());
        Set<Integer> selectedSet = new HashSet<>(selected);
        return answerSet.equals(selectedSet);
    }

    public ScoreResult score(List<Question> questions, List<List<Integer>> selections, int passingPercent) {
        if (questions.size() != selections.size()) {
            throw new IllegalArgumentException("questions and selections must have same size");
        }
        int correct = 0;
        for (int i = 0; i < questions.size(); i++) {
            if (isCorrect(questions.get(i), selections.get(i))) correct++;
        }
        double percent = questions.isEmpty() ? 0.0 : 100.0 * correct / questions.size();
        boolean passed = percent >= passingPercent;
        return new ScoreResult(correct, questions.size(), percent, passed);
    }
}
```

- [ ] **Step 4: 試験を実行して通ることを確認**

```bash
./gradlew test --tests "com.okiyama.silver.service.ScoringServiceTest"
# Expected: 9 tests passed
```

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/okiyama/silver/service/ScoringService.java src/test/java/com/okiyama/silver/service/ScoringServiceTest.java
git commit -m "feat: add ScoringService with all-or-nothing scoring" -- src/main/java/com/okiyama/silver/service/ScoringService.java src/test/java/com/okiyama/silver/service/ScoringServiceTest.java
```

---

## Task 10: ExamSession（時間制限判定）

**Files:**
- Create: `src/test/java/com/okiyama/silver/service/ExamSessionTest.java`
- Create: `src/main/java/com/okiyama/silver/service/ExamSession.java`

- [ ] **Step 1: 試験クラスを作成**

```java
package com.okiyama.silver.service;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ExamSessionTest {

    private static final Instant START = Instant.parse("2026-12-05T10:00:00Z");

    @Test
    void noLimitNeverExpires() {
        ExamSession s = new ExamSession("s1", START, null);
        assertFalse(s.isExpired(START.plus(Duration.ofDays(1))));
        assertNull(s.remaining(START.plus(Duration.ofMinutes(10))));
    }

    @Test
    void notExpiredWithinWindow() {
        ExamSession s = new ExamSession("s1", START, Duration.ofMinutes(90));
        assertFalse(s.isExpired(START.plus(Duration.ofMinutes(89))));
    }

    @Test
    void expiredAtOrAfterLimit() {
        ExamSession s = new ExamSession("s1", START, Duration.ofMinutes(90));
        assertTrue(s.isExpired(START.plus(Duration.ofMinutes(90)).plusSeconds(1)));
    }

    @Test
    void remainingCountsDown() {
        ExamSession s = new ExamSession("s1", START, Duration.ofMinutes(90));
        assertEquals(Duration.ofMinutes(60), s.remaining(START.plus(Duration.ofMinutes(30))));
    }

    @Test
    void remainingIsZeroWhenExpired() {
        ExamSession s = new ExamSession("s1", START, Duration.ofMinutes(90));
        assertEquals(Duration.ZERO, s.remaining(START.plus(Duration.ofMinutes(100))));
    }
}
```

- [ ] **Step 2: 試験を実行して失敗を確認**

```bash
./gradlew test --tests "com.okiyama.silver.service.ExamSessionTest"
# Expected: COMPILATION FAILURE
```

- [ ] **Step 3: `ExamSession.java` を実装**

```java
package com.okiyama.silver.service;

import java.time.Duration;
import java.time.Instant;

public record ExamSession(String id, Instant startedAt, Duration timeLimit) {

    public boolean isExpired(Instant now) {
        if (timeLimit == null) return false;
        return now.isAfter(startedAt.plus(timeLimit));
    }

    public Duration remaining(Instant now) {
        if (timeLimit == null) return null;
        Duration left = Duration.between(now, startedAt.plus(timeLimit));
        return left.isNegative() ? Duration.ZERO : left;
    }
}
```

- [ ] **Step 4: 試験を実行して通ることを確認**

```bash
./gradlew test --tests "com.okiyama.silver.service.ExamSessionTest"
# Expected: 5 tests passed
```

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/okiyama/silver/service/ExamSession.java src/test/java/com/okiyama/silver/service/ExamSessionTest.java
git commit -m "feat: add ExamSession with server-side time expiry" -- src/main/java/com/okiyama/silver/service/ExamSession.java src/test/java/com/okiyama/silver/service/ExamSessionTest.java
```

---

## Task 11: QuestionPicker（出題選定と並び替え）

**Files:**
- Create: `src/test/java/com/okiyama/silver/service/QuestionPickerTest.java`
- Create: `src/main/java/com/okiyama/silver/service/QuestionPicker.java`

- [ ] **Step 1: 試験クラスを作成**

```java
package com.okiyama.silver.service;

import com.okiyama.silver.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class QuestionPickerTest {

    private Question q(String id, Chapter chapter, Set<ExamVersion> versions) {
        return new Question(id, chapter, versions, "easy",
            Question.QuestionType.SINGLE, "stem", null,
            List.of(new Choice("a"), new Choice("b")),
            List.of(0), "ex",
            List.of(new Question.Source("JLS", "https://docs.oracle.com/x")));
    }

    @Test
    void mockPicksAcrossAllChaptersFilteredByVersion() {
        List<Question> pool = List.of(
            q("a", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21)),
            q("b", Chapter.OPERATORS, Set.of(ExamVersion.SE_21, ExamVersion.SE_17)),
            q("c", Chapter.OPERATORS, Set.of(ExamVersion.SE_17))   // SE_21 では対象外
        );
        List<Question> picked = new QuestionPicker(new Random(1))
            .pickMock(pool, ExamVersion.SE_21, 10);
        assertEquals(2, picked.size());
        assertFalse(picked.stream().anyMatch(x -> x.id().equals("c")));
    }

    @Test
    void chapterPicksOnlyMatchingChapters() {
        List<Question> pool = List.of(
            q("a", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21)),
            q("b", Chapter.OPERATORS, Set.of(ExamVersion.SE_21)),
            q("c", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21))
        );
        List<Question> picked = new QuestionPicker(new Random(1))
            .pickChapter(pool, ExamVersion.SE_21,
                Set.of(Chapter.BASIC_SYNTAX), 10);
        assertEquals(2, picked.size());
        assertTrue(picked.stream().allMatch(x -> x.chapter() == Chapter.BASIC_SYNTAX));
    }

    @Test
    void chapterRespectsRequestedCount() {
        List<Question> pool = List.of(
            q("a", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21)),
            q("b", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21)),
            q("c", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21))
        );
        List<Question> picked = new QuestionPicker(new Random(1))
            .pickChapter(pool, ExamVersion.SE_21,
                Set.of(Chapter.BASIC_SYNTAX), 2);
        assertEquals(2, picked.size());
    }

    @Test
    void reviewPicksOnlyFromMarkedIds() {
        List<Question> pool = List.of(
            q("a", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21)),
            q("b", Chapter.OPERATORS, Set.of(ExamVersion.SE_21))
        );
        List<Question> picked = new QuestionPicker(new Random(1))
            .pickReview(pool, ExamVersion.SE_21, Set.of("a"), 10);
        assertEquals(1, picked.size());
        assertEquals("a", picked.get(0).id());
    }

    @Test
    void shuffledChoicesProduceReindex() {
        Question original = q("a", Chapter.BASIC_SYNTAX, Set.of(ExamVersion.SE_21));
        QuestionPicker.Shuffled sh = new QuestionPicker(new Random(1)).shuffleChoices(original);
        // 選択肢数は保存される
        assertEquals(original.choices().size(), sh.displayed().choices().size());
        // 元の正答 index を displayed 側の index に変換できる逆引きが成り立つ
        for (int origIdx : original.answer()) {
            int displayedIdx = sh.originalToDisplayed().get(origIdx);
            assertEquals(original.choices().get(origIdx).text(),
                         sh.displayed().choices().get(displayedIdx).text());
        }
    }
}
```

- [ ] **Step 2: 試験を実行して失敗を確認**

```bash
./gradlew test --tests "com.okiyama.silver.service.QuestionPickerTest"
# Expected: COMPILATION FAILURE
```

- [ ] **Step 3: `QuestionPicker.java` を実装**

```java
package com.okiyama.silver.service;

import com.okiyama.silver.model.*;

import java.util.*;
import java.util.stream.Collectors;

public class QuestionPicker {

    private final Random random;

    public QuestionPicker(Random random) {
        this.random = random;
    }

    public record Shuffled(Question displayed, Map<Integer, Integer> originalToDisplayed) {}

    public List<Question> pickMock(List<Question> pool, ExamVersion version, int count) {
        List<Question> filtered = pool.stream()
            .filter(q -> q.versions().contains(version))
            .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(filtered, random);
        return filtered.stream().limit(count).toList();
    }

    public List<Question> pickChapter(List<Question> pool, ExamVersion version,
                                       Set<Chapter> chapters, int count) {
        List<Question> filtered = pool.stream()
            .filter(q -> q.versions().contains(version))
            .filter(q -> chapters.contains(q.chapter()))
            .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(filtered, random);
        return filtered.stream().limit(count).toList();
    }

    public List<Question> pickReview(List<Question> pool, ExamVersion version,
                                      Set<String> markedIds, int count) {
        List<Question> filtered = pool.stream()
            .filter(q -> q.versions().contains(version))
            .filter(q -> markedIds.contains(q.id()))
            .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(filtered, random);
        return filtered.stream().limit(count).toList();
    }

    public Shuffled shuffleChoices(Question q) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < q.choices().size(); i++) indices.add(i);
        Collections.shuffle(indices, random);

        List<Choice> newChoices = indices.stream()
            .map(i -> q.choices().get(i)).toList();

        Map<Integer, Integer> origToDisp = new HashMap<>();
        for (int displayedIdx = 0; displayedIdx < indices.size(); displayedIdx++) {
            origToDisp.put(indices.get(displayedIdx), displayedIdx);
        }

        List<Integer> newAnswer = q.answer().stream()
            .map(origToDisp::get).toList();

        Question displayed = new Question(
            q.id(), q.chapter(), q.versions(), q.difficulty(), q.type(),
            q.stem(), q.code(), newChoices, newAnswer, q.explanation(), q.sources()
        );
        return new Shuffled(displayed, origToDisp);
    }
}
```

- [ ] **Step 4: 試験を実行して通ることを確認**

```bash
./gradlew test --tests "com.okiyama.silver.service.QuestionPickerTest"
# Expected: 5 tests passed
```

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/okiyama/silver/service/QuestionPicker.java src/test/java/com/okiyama/silver/service/QuestionPickerTest.java
git commit -m "feat: add QuestionPicker with per-mode selection and choice shuffle" -- src/main/java/com/okiyama/silver/service/QuestionPicker.java src/test/java/com/okiyama/silver/service/QuestionPickerTest.java
```

---

## Task 12: ReviewService（試験完了時の復習マーク一括適用）

**Files:**
- Create: `src/test/java/com/okiyama/silver/service/ReviewServiceTest.java`
- Create: `src/main/java/com/okiyama/silver/service/ReviewService.java`

- [ ] **Step 1: 試験クラスを作成**

```java
package com.okiyama.silver.service;

import com.okiyama.silver.model.Attempt;
import com.okiyama.silver.store.Database;
import com.okiyama.silver.store.ReviewStore;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReviewServiceTest {

    @TempDir Path tmp;
    ReviewStore store;
    ReviewService service;

    @BeforeEach
    void setup() {
        Database db = new Database(tmp.resolve("rev.db"));
        db.initSchema();
        store = new ReviewStore(db);
        service = new ReviewService(store);
    }

    @Test
    void marksAllWrongAttempts() {
        Instant now = Instant.parse("2026-12-05T10:00:00Z");
        List<Attempt> attempts = List.of(
            new Attempt("q1", List.of(0), false, now),
            new Attempt("q2", List.of(1), true, now),
            new Attempt("q3", List.of(), false, now)
        );
        service.applyExamResult(attempts);

        assertTrue(store.findByQuestionId("q1").isPresent());
        assertTrue(store.findByQuestionId("q2").isEmpty());
        assertTrue(store.findByQuestionId("q3").isPresent());
    }

    @Test
    void incrementsExistingMarkWrongCount() {
        Instant t1 = Instant.parse("2026-12-05T10:00:00Z");
        Instant t2 = Instant.parse("2026-12-10T10:00:00Z");
        service.applyExamResult(List.of(new Attempt("q1", List.of(0), false, t1)));
        service.applyExamResult(List.of(new Attempt("q1", List.of(0), false, t2)));

        ReviewStore.Mark m = store.findByQuestionId("q1").orElseThrow();
        assertEquals(2, m.wrongCount());
    }
}
```

- [ ] **Step 2: 試験を実行して失敗を確認**

```bash
./gradlew test --tests "com.okiyama.silver.service.ReviewServiceTest"
# Expected: COMPILATION FAILURE
```

- [ ] **Step 3: `ReviewService.java` を実装**

```java
package com.okiyama.silver.service;

import com.okiyama.silver.model.Attempt;
import com.okiyama.silver.store.ReviewStore;

import java.util.List;

public class ReviewService {
    private final ReviewStore store;

    public ReviewService(ReviewStore store) {
        this.store = store;
    }

    public void applyExamResult(List<Attempt> attempts) {
        for (Attempt a : attempts) {
            if (!a.isCorrect()) {
                store.upsert(a.questionId(), a.answeredAt());
            }
        }
    }
}
```

- [ ] **Step 4: 試験を実行して通ることを確認**

```bash
./gradlew test --tests "com.okiyama.silver.service.ReviewServiceTest"
# Expected: 2 tests passed
```

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/okiyama/silver/service/ReviewService.java src/test/java/com/okiyama/silver/service/ReviewServiceTest.java
git commit -m "feat: add ReviewService that upserts marks for wrong attempts" -- src/main/java/com/okiyama/silver/service/ReviewService.java src/test/java/com/okiyama/silver/service/ReviewServiceTest.java
```

---

## Task 13: サンプル問題 YAML（2 章・5 問）

このタスクでは end-to-end 動作検証用の最小データを用意する。問題は JLS / Javadoc を参照して Task 1 で記録した URL を sources に入れる。

**Files:**
- Create: `src/main/resources/questions/01-basic-syntax.yaml`
- Create: `src/main/resources/questions/03-operators.yaml`

- [ ] **Step 1: `01-basic-syntax.yaml` を 3 問作成**

```yaml
- id: syntax-001
  chapter: basic-syntax
  versions: [SE_21, SE_17]
  difficulty: easy
  type: single
  stem: |
    Java の識別子として正しいものを選びなさい。
  choices:
    - text: "1myVar"
    - text: "_myVar"
    - text: "my-var"
    - text: "class"
  answer: [1]
  explanation: |
    識別子は数字で始めることはできず、ハイフンも使用不可。
    class は予約語なので識別子にできない。アンダースコアで始まる _myVar は有効。
  sources:
    - label: "JLS §3.8 Identifiers"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-3.html#jls-3.8"
    - label: "JLS §3.9 Keywords"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-3.html#jls-3.9"

- id: syntax-002
  chapter: basic-syntax
  versions: [SE_21, SE_17]
  difficulty: easy
  type: single
  stem: |
    次のコードをコンパイルしたとき、どの結果になるか選びなさい。
  code: |
    public class Test {
        public static void main(String[] args) {
            System.out.println("Hello");
        }
    }
  choices:
    - text: "コンパイルエラー（public class の前に import が必要）"
    - text: "コンパイルエラー（main の返り値型が void ではない）"
    - text: "正常にコンパイル・実行され Hello を出力"
    - text: "実行時エラー"
  answer: [2]
  explanation: |
    import 文は省略可能。java.lang は暗黙 import されるので System が使える。
    main メソッドの正式な署名は public static void main(String[] args) で、この例に一致する。
  sources:
    - label: "JLS §12.1.4 Invoke Test.main"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-12.html#jls-12.1.4"
    - label: "JLS §7.5.5 Automatic Imports"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-7.html#jls-7.5.5"

- id: syntax-003
  chapter: basic-syntax
  versions: [SE_21]
  difficulty: medium
  type: single
  stem: |
    SE 21 で導入された機能として正しいものを選びなさい。
  choices:
    - text: "ラムダ式"
    - text: "シールクラス（sealed classes）"
    - text: "シーケンス付きコレクション（Sequenced Collections）"
    - text: "ジェネリクス"
  answer: [2]
  explanation: |
    シーケンス付きコレクションは JEP 431 として Java 21 で導入された。
    ラムダ式は 8、シールクラスは 17、ジェネリクスは 5 で導入済。
  sources:
    - label: "JEP 431: Sequenced Collections"
      url: "https://docs.oracle.com/en/java/javase/21/core/sequenced-collections.html"
    - label: "Java SE 21 Core Libraries"
      url: "https://docs.oracle.com/en/java/javase/21/docs/api/index.html"
```

- [ ] **Step 2: `03-operators.yaml` を 2 問作成**

```yaml
- id: op-001
  chapter: operators
  versions: [SE_21, SE_17]
  difficulty: easy
  type: single
  stem: |
    次のコードの実行結果として正しいものを選びなさい。
  code: |
    int i = 10;
    System.out.println(i++);
    System.out.println(i);
  choices:
    - text: "10 と 10"
    - text: "10 と 11"
    - text: "11 と 11"
    - text: "11 と 12"
  answer: [1]
  explanation: |
    後置インクリメントは式の評価後に +1 する。
    println(i++) はまず i(=10) を出力し、その後 i が 11 になる。
  sources:
    - label: "JLS §15.14.2 Postfix Increment Operator"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-15.html#jls-15.14.2"

- id: op-002
  chapter: operators
  versions: [SE_21, SE_17]
  difficulty: medium
  type: multiple
  stem: |
    次のうち、評価結果が true となる式を二つ選びなさい。
  choices:
    - text: "1 == 1.0"
    - text: "Integer.valueOf(1) == Integer.valueOf(1)"
    - text: "null == null"
    - text: "0 == false"
  answer: [0, 2]
  explanation: |
    1 == 1.0 は二項数値昇格により double 比較となり true。
    null == null は常に true。
    Integer.valueOf は -128〜127 の範囲で同一参照を返すが、これは参照比較で言語保証ではなく実装挙動なので
    「正しい」と断言できず、試験では定数ラッパーの参照比較は頼らない。boolean と数値の比較はコンパイルエラー。
  sources:
    - label: "JLS §15.21 Equality Operators"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-15.html#jls-15.21"
    - label: "JLS §5.6 Numeric Contexts"
      url: "https://docs.oracle.com/javase/specs/jls/se21/html/jls-5.html#jls-5.6"
```

- [ ] **Step 3: 読込できることを確認する簡易起動試験**

`App.java` を一時的に書き換えて、起動時に questions ディレクトリを読み込み件数をログ出力させる。

```java
package com.okiyama.silver;

import com.okiyama.silver.loader.QuestionLoader;
import com.okiyama.silver.model.Question;
import io.javalin.Javalin;

import java.util.ArrayList;
import java.util.List;

public class App {
    public static void main(String[] args) {
        List<Question> all = new ArrayList<>();
        QuestionLoader loader = new QuestionLoader();
        all.addAll(loader.loadFromClasspath("/questions/01-basic-syntax.yaml"));
        all.addAll(loader.loadFromClasspath("/questions/03-operators.yaml"));
        System.out.println("Loaded " + all.size() + " questions");

        int port = Integer.parseInt(System.getenv().getOrDefault("SILVER_PORT", "8080"));
        Javalin.create()
            .get("/", ctx -> ctx.result("Loaded " + all.size() + " questions"))
            .start(port);
    }
}
```

- [ ] **Step 4: 起動と確認**

Terminal 1:
```bash
./gradlew run
# Expected stdout: Loaded 5 questions
```

Terminal 2:
```bash
curl -s http://localhost:8080
# Expected: Loaded 5 questions
```

Ctrl+C で停止。

- [ ] **Step 5: Commit**

```bash
git add src/main/resources/questions src/main/java/com/okiyama/silver/App.java
git commit -m "feat: add 5 sample questions across 2 chapters" -- src/main/resources/questions src/main/java/com/okiyama/silver/App.java
```

---

## Task 14: AppConfig と AppState（起動配線の基盤）

この後のタスクで route ハンドラが store と service を使うため、起動時に単一の `AppState` を組み立てて渡す配線を用意する。

**Files:**
- Create: `src/main/java/com/okiyama/silver/config/AppConfig.java`
- Create: `src/main/java/com/okiyama/silver/config/AppState.java`
- Modify: `src/main/java/com/okiyama/silver/App.java`

- [ ] **Step 1: `AppConfig.java` を作成**

```java
package com.okiyama.silver.config;

import java.nio.file.Path;
import java.nio.file.Paths;

public record AppConfig(int port, Path dataDir) {
    public static AppConfig fromEnv() {
        int port = Integer.parseInt(System.getenv().getOrDefault("SILVER_PORT", "8080"));
        Path dataDir = Paths.get(System.getenv().getOrDefault("SILVER_DATA_DIR", "data"));
        return new AppConfig(port, dataDir);
    }

    public Path dbFile() {
        return dataDir.resolve("history.db");
    }
}
```

- [ ] **Step 2: `AppState.java` を作成**

```java
package com.okiyama.silver.config;

import com.okiyama.silver.loader.QuestionLoader;
import com.okiyama.silver.model.Question;
import com.okiyama.silver.service.*;
import com.okiyama.silver.store.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class AppState {
    public final AppConfig config;
    public final Database database;
    public final HistoryStore history;
    public final ReviewStore review;
    public final ScoringService scoring;
    public final ReviewService reviewService;
    public final QuestionPicker picker;
    public final List<Question> allQuestions;

    public AppState(AppConfig config) {
        this.config = config;
        this.database = new Database(config.dbFile());
        this.database.initSchema();
        this.history = new HistoryStore(database);
        this.review = new ReviewStore(database);
        this.scoring = new ScoringService();
        this.reviewService = new ReviewService(review);
        this.picker = new QuestionPicker(new Random());
        this.allQuestions = loadAllQuestions();
    }

    private static List<Question> loadAllQuestions() {
        QuestionLoader loader = new QuestionLoader();
        List<Question> list = new ArrayList<>();
        // 問題ファイルは Task 13 で用意した 2 枚、以後増やすたびに追加する
        list.addAll(loader.loadFromClasspath("/questions/01-basic-syntax.yaml"));
        list.addAll(loader.loadFromClasspath("/questions/03-operators.yaml"));
        return list;
    }
}
```

- [ ] **Step 3: `App.java` を更新**

```java
package com.okiyama.silver;

import com.okiyama.silver.config.AppConfig;
import com.okiyama.silver.config.AppState;
import io.javalin.Javalin;

public class App {
    public static void main(String[] args) {
        AppConfig config = AppConfig.fromEnv();
        AppState state = new AppState(config);
        System.out.println("Loaded " + state.allQuestions.size() + " questions");

        Javalin.create()
            .get("/", ctx -> ctx.result("ready: " + state.allQuestions.size() + " questions"))
            .start(config.port());
    }
}
```

- [ ] **Step 4: 起動確認**

```bash
./gradlew run
# Expected: Loaded 5 questions
# Then: curl -s http://localhost:8080 → ready: 5 questions
```

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/okiyama/silver/config src/main/java/com/okiyama/silver/App.java
git commit -m "feat: add AppConfig and AppState for dependency wiring" -- src/main/java/com/okiyama/silver/config src/main/java/com/okiyama/silver/App.java
```

---

## Task 15: Thymeleaf レイアウトと共通 CSS

**Files:**
- Create: `src/main/resources/templates/layout.html`
- Create: `src/main/resources/static/style.css`
- Modify: `build.gradle.kts`（Thymeleaf renderer を Javalin に登録する依存の確認）

- [ ] **Step 1: `layout.html` を作成**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <title th:text="${title} ?: 'Java Silver Trainer'">Java Silver Trainer</title>
    <link rel="stylesheet" href="/static/style.css">
</head>
<body>
<header>
    <h1><a href="/">Java Silver Trainer</a></h1>
    <nav>
        <a href="/">ダッシュボード</a>
        <a href="/start">練習を始める</a>
        <a href="/review">復習一覧</a>
        <a href="/stats">統計</a>
    </nav>
</header>
<main>
    <div th:replace="${content}">コンテンツ</div>
</main>
<footer>
    <small>一次情報のみを典拠とする自主演習アプリ</small>
</footer>
</body>
</html>
```

- [ ] **Step 2: `style.css` を作成**

```css
* { box-sizing: border-box; }
body {
    font-family: -apple-system, "Hiragino Sans", "Noto Sans JP", sans-serif;
    margin: 0;
    color: #222;
    background: #f8f8f6;
}
header {
    background: #2a4d3a;
    color: #fff;
    padding: 1rem 2rem;
}
header h1 a { color: #fff; text-decoration: none; }
header nav { margin-top: 0.5rem; }
header nav a {
    color: #d8e8d8;
    margin-right: 1.5rem;
    text-decoration: none;
}
header nav a:hover { color: #fff; text-decoration: underline; }
main {
    max-width: 960px;
    margin: 2rem auto;
    padding: 0 1rem;
}
footer {
    text-align: center;
    padding: 2rem;
    color: #888;
}
.card {
    background: #fff;
    border-radius: 6px;
    padding: 1.5rem;
    margin-bottom: 1rem;
    box-shadow: 0 1px 3px rgba(0,0,0,0.08);
}
.code {
    font-family: "SF Mono", Menlo, Consolas, monospace;
    background: #f4f4f1;
    padding: 1rem;
    border-radius: 4px;
    white-space: pre;
    overflow-x: auto;
}
.btn {
    display: inline-block;
    background: #2a4d3a;
    color: #fff;
    padding: 0.5rem 1rem;
    border-radius: 4px;
    text-decoration: none;
    border: none;
    cursor: pointer;
}
.btn:hover { background: #3a6d4d; }
.timer { font-size: 1.2rem; font-weight: bold; color: #c33; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 0.5rem; text-align: left; border-bottom: 1px solid #ddd; }
```

- [ ] **Step 3: Commit**

```bash
git add src/main/resources/templates/layout.html src/main/resources/static/style.css
git commit -m "feat: add Thymeleaf base layout and base stylesheet" -- src/main/resources/templates/layout.html src/main/resources/static/style.css
```

---

## Task 16: ダッシュボード画面

**Files:**
- Modify: `src/main/java/com/okiyama/silver/store/HistoryStore.java`（章別正答率ヘルパ）
- Create: `src/main/java/com/okiyama/silver/route/DashboardRoutes.java`
- Create: `src/main/resources/templates/dashboard.html`
- Modify: `src/main/java/com/okiyama/silver/App.java`

Javalin に Thymeleaf renderer を仕込む工程と、ダッシュボードで使う集計ヘルパをここで入れる。

- [ ] **Step 1: `HistoryStore.java` に集計ヘルパを追加**

```java
public record ChapterStats(String chapterSlug, String chapterDisplayName,
                            int total, int correct, double percent) {}

public List<ChapterStats> chapterStats(List<com.okiyama.silver.model.Question> allQuestions) {
    Map<String, String> qidToSlug = new HashMap<>();
    Map<String, String> slugToName = new HashMap<>();
    for (com.okiyama.silver.model.Question q : allQuestions) {
        qidToSlug.put(q.id(), q.chapter().slug());
        slugToName.put(q.chapter().slug(), q.chapter().displayName());
    }

    Map<String, int[]> counts = new HashMap<>();
    String sql = "SELECT question_id, is_correct FROM attempts";
    try (Connection c = db.connect();
         Statement s = c.createStatement();
         ResultSet rs = s.executeQuery(sql)) {
        while (rs.next()) {
            String qid = rs.getString(1);
            String slug = qidToSlug.get(qid);
            if (slug == null) continue;
            counts.computeIfAbsent(slug, k -> new int[]{0, 0});
            counts.get(slug)[0]++;
            if (rs.getInt(2) == 1) counts.get(slug)[1]++;
        }
    } catch (SQLException e) {
        throw new IllegalStateException("chapterStats failed", e);
    }

    List<ChapterStats> list = new ArrayList<>();
    for (Map.Entry<String, int[]> e : counts.entrySet()) {
        int t = e.getValue()[0];
        int ck = e.getValue()[1];
        double p = t == 0 ? 0.0 : 100.0 * ck / t;
        list.add(new ChapterStats(e.getKey(), slugToName.getOrDefault(e.getKey(), e.getKey()), t, ck, p));
    }
    list.sort((a, b) -> Double.compare(a.percent, b.percent));  // 低い順
    return list;
}

public int totalAttempts() {
    try (Connection c = db.connect();
         Statement s = c.createStatement();
         ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM attempts")) {
        return rs.next() ? rs.getInt(1) : 0;
    } catch (SQLException e) {
        throw new IllegalStateException("totalAttempts failed", e);
    }
}

public int totalCorrect() {
    try (Connection c = db.connect();
         Statement s = c.createStatement();
         ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM attempts WHERE is_correct = 1")) {
        return rs.next() ? rs.getInt(1) : 0;
    } catch (SQLException e) {
        throw new IllegalStateException("totalCorrect failed", e);
    }
}
```

- [ ] **Step 2: Thymeleaf renderer 設定を `App.java` に加える**

```java
package com.okiyama.silver;

import com.okiyama.silver.config.AppConfig;
import com.okiyama.silver.config.AppState;
import com.okiyama.silver.route.DashboardRoutes;
import io.javalin.Javalin;
import io.javalin.rendering.template.JavalinThymeleaf;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

public class App {
    public static void main(String[] args) {
        AppConfig config = AppConfig.fromEnv();
        AppState state = new AppState(config);
        System.out.println("Loaded " + state.allQuestions.size() + " questions");

        TemplateEngine engine = new TemplateEngine();
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("/templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode("HTML");
        resolver.setCharacterEncoding("UTF-8");
        engine.setTemplateResolver(resolver);

        Javalin app = Javalin.create(cfg -> {
            cfg.staticFiles.add("/static", io.javalin.http.staticfiles.Location.CLASSPATH);
            cfg.fileRenderer(new JavalinThymeleaf(engine));
        });

        new DashboardRoutes(state).register(app);

        app.start(config.port());
    }
}
```

- [ ] **Step 3: `DashboardRoutes.java` を作成**

```java
package com.okiyama.silver.route;

import com.okiyama.silver.config.AppState;
import com.okiyama.silver.model.Chapter;
import com.okiyama.silver.model.ExamVersion;
import com.okiyama.silver.store.HistoryStore;
import com.okiyama.silver.store.ReviewStore;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.*;

public class DashboardRoutes {
    private final AppState state;

    public DashboardRoutes(AppState state) {
        this.state = state;
    }

    public void register(Javalin app) {
        app.get("/", this::renderDashboard);
    }

    private void renderDashboard(Context ctx) {
        int totalAttempts = state.history.totalAttempts();
        int totalCorrect = state.history.totalCorrect();
        double overallPercent = totalAttempts == 0 ? 0.0
            : 100.0 * totalCorrect / totalAttempts;

        List<HistoryStore.ChapterStats> allChapterStats = state.history.chapterStats(state.allQuestions);
        List<HistoryStore.ChapterStats> weakChapters = allChapterStats.stream()
            .limit(3).toList();   // 低い順の上位 3

        List<HistoryStore.SessionRow> recent = state.history.recentFinishedSessions(3);
        int reviewCount = state.review.count();

        Map<String, Object> model = new HashMap<>();
        model.put("title", "ダッシュボード");
        model.put("questionCount", state.allQuestions.size());
        model.put("reviewCount", reviewCount);
        model.put("totalAttempts", totalAttempts);
        model.put("overallPercent", overallPercent);
        model.put("weakChapters", weakChapters);
        model.put("recentSessions", recent);
        model.put("passingPercent", ExamVersion.SE_21.passingPercent());

        ctx.render("dashboard.html", model);
    }
}
```

- [ ] **Step 4: `dashboard.html` を作成**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <title th:text="${title}">ダッシュボード</title>
    <link rel="stylesheet" href="/static/style.css">
</head>
<body>
<header>
    <h1><a href="/">Java Silver Trainer</a></h1>
    <nav>
        <a href="/">ダッシュボード</a>
        <a href="/start">練習を始める</a>
        <a href="/review">復習一覧</a>
        <a href="/stats">統計</a>
    </nav>
</header>
<main>
    <div class="card">
        <h2>現在の状況</h2>
        <p>収録問題数：<strong th:text="${questionCount}">0</strong> 問</p>
        <p>復習マーク対象：<strong th:text="${reviewCount}">0</strong> 問</p>
        <p>
            累計正答率：
            <strong th:text="${#numbers.formatDecimal(overallPercent, 1, 1)} + ' %'">0.0 %</strong>
            （<span th:text="${totalAttempts}">0</span> 問解答）
            ／ 合格点：<span th:text="${passingPercent}">68</span> %
        </p>
    </div>

    <div class="card">
        <h2>今注力すべき章</h2>
        <table th:if="${#lists.size(weakChapters)} > 0">
            <thead><tr><th>章</th><th>正答率</th><th>解答数</th></tr></thead>
            <tbody>
                <tr th:each="c : ${weakChapters}">
                    <td th:text="${c.chapterDisplayName}">章</td>
                    <td th:text="${#numbers.formatDecimal(c.percent, 1, 1)} + ' %'">0.0 %</td>
                    <td th:text="${c.total}">0</td>
                </tr>
            </tbody>
        </table>
        <p th:unless="${#lists.size(weakChapters)} > 0">まだ章別の統計がありません。試験を一度完了させると表示されます。</p>
    </div>

    <div class="card">
        <h2>直近の試験履歴</h2>
        <table th:if="${#lists.size(recentSessions)} > 0">
            <thead><tr><th>日付</th><th>方式</th><th>版</th><th>結果</th></tr></thead>
            <tbody>
            <tr th:each="s : ${recentSessions}">
                <td th:text="${s.finishedAt}">-</td>
                <td th:text="${s.mode}">-</td>
                <td th:text="${s.version.examCode}">-</td>
                <td>
                    <span th:text="${s.correctCount}">0</span>
                    /
                    <span th:text="${s.totalQuestions}">0</span>
                </td>
            </tr>
            </tbody>
        </table>
        <p th:unless="${#lists.size(recentSessions)} > 0">まだ試験履歴がありません。</p>
    </div>

    <div class="card">
        <h2>すぐ始める</h2>
        <p>
            <a class="btn" href="/start">練習を始める</a>
        </p>
    </div>
</main>
<footer><small>一次情報のみを典拠とする自主演習アプリ</small></footer>
</body>
</html>
```

- [ ] **Step 5: 起動して画面確認**

```bash
./gradlew run
# Browser で http://localhost:8080 → ダッシュボードが表示されるはず
```

確認点：
- 「収録問題数：5 問」が見えること
- 「復習マーク対象：0 問」が見えること
- 「累計正答率」が「0.0 % （0 問解答）」であること
- 「今注力すべき章」が「まだ章別の統計がありません」であること
- 「直近の試験履歴」が「まだ試験履歴がありません」であること

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/okiyama/silver/store/HistoryStore.java src/main/java/com/okiyama/silver/App.java src/main/java/com/okiyama/silver/route/DashboardRoutes.java src/main/resources/templates/dashboard.html
git commit -m "feat: add dashboard page at / with weak-chapter widget" -- src/main/java/com/okiyama/silver/store/HistoryStore.java src/main/java/com/okiyama/silver/App.java src/main/java/com/okiyama/silver/route/DashboardRoutes.java src/main/resources/templates/dashboard.html
```

---

## Task 17: 設定画面（`/start`）と試験開始処理

**Files:**
- Create: `src/main/java/com/okiyama/silver/route/HomeRoutes.java`
- Create: `src/main/resources/templates/home.html`
- Modify: `src/main/java/com/okiyama/silver/App.java`

- [ ] **Step 1: `HomeRoutes.java` を作成**

```java
package com.okiyama.silver.route;

import com.okiyama.silver.config.AppState;
import com.okiyama.silver.model.*;
import com.okiyama.silver.service.QuestionPicker;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

public class HomeRoutes {
    private final AppState state;

    public HomeRoutes(AppState state) {
        this.state = state;
    }

    public void register(Javalin app) {
        app.get("/start", this::renderForm);
        app.post("/exam/start", this::startExam);
    }

    private void renderForm(Context ctx) {
        Map<String, Object> model = new HashMap<>();
        model.put("title", "練習を始める");
        model.put("chapters", Chapter.values());
        model.put("versions", ExamVersion.values());
        ctx.render("home.html", model);
    }

    private void startExam(Context ctx) {
        ExamVersion version = ExamVersion.valueOf(ctx.formParam("version"));
        ExamMode mode = ExamMode.valueOf(ctx.formParam("mode"));
        boolean timeLimited = "on".equals(ctx.formParam("time_limit"));
        int count = Integer.parseInt(Objects.requireNonNullElse(ctx.formParam("count"), "10"));

        Set<Chapter> chapters = Optional.ofNullable(ctx.formParams("chapters")).orElse(List.of())
            .stream().map(Chapter::valueOf).collect(java.util.stream.Collectors.toSet());

        List<Question> picked;
        Duration limit;
        switch (mode) {
            case MOCK -> {
                picked = state.picker.pickMock(state.allQuestions, version,
                    version.officialQuestionCount());
                limit = timeLimited ? version.officialTimeLimit() : null;
            }
            case CHAPTER -> {
                picked = state.picker.pickChapter(state.allQuestions, version, chapters, count);
                limit = timeLimited
                    ? Duration.ofSeconds(version.officialTimeLimit().toSeconds() * picked.size()
                        / version.officialQuestionCount())
                    : null;
            }
            case REVIEW -> {
                Set<String> markedIds = state.review.listAll().stream()
                    .map(m -> m.questionId()).collect(java.util.stream.Collectors.toSet());
                picked = state.picker.pickReview(state.allQuestions, version, markedIds, count);
                limit = null;
            }
            default -> throw new IllegalStateException("Unknown mode");
        }

        if (picked.isEmpty()) {
            ctx.status(400).result("対象問題がありません。別の条件で試してください。");
            return;
        }

        Integer limitSec = limit == null ? null : (int) limit.toSeconds();
        String sessionId = state.history.createSession(version, mode,
            new ArrayList<>(chapters), limitSec, picked.size(), Instant.now());
        state.history.saveSessionQuestions(sessionId,
            picked.stream().map(Question::id).toList());

        ctx.redirect("/exam/" + sessionId + "/q/0");
    }
}
```

- [ ] **Step 2: `home.html` を作成**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <title th:text="${title}">練習を始める</title>
    <link rel="stylesheet" href="/static/style.css">
</head>
<body>
<header>
    <h1><a href="/">Java Silver Trainer</a></h1>
    <nav>
        <a href="/">ダッシュボード</a>
        <a href="/start">練習を始める</a>
        <a href="/review">復習一覧</a>
        <a href="/stats">統計</a>
    </nav>
</header>
<main>
    <div class="card">
        <h2>試験条件を選ぶ</h2>
        <form method="post" action="/exam/start">
            <p>
                <strong>版</strong><br>
                <label th:each="v : ${versions}">
                    <input type="radio" name="version" th:value="${v.name()}" th:checked="${v.name() == 'SE_21'}">
                    <span th:text="${v.examCode}">1Z0-xxx</span>
                </label>
            </p>
            <p>
                <strong>方式</strong><br>
                <label>
                    <input type="radio" name="mode" value="CHAPTER" checked>
                    章別練習
                </label>
                <label>
                    <input type="radio" name="mode" value="MOCK">
                    模試（公式問題数・時間）
                </label>
                <label>
                    <input type="radio" name="mode" value="REVIEW">
                    復習模試（間違えた問題のみ）
                </label>
            </p>
            <p>
                <strong>章</strong>（章別練習時のみ使用）<br>
                <label th:each="c : ${chapters}" style="display: inline-block; margin-right: 1rem;">
                    <input type="checkbox" name="chapters" th:value="${c.name()}">
                    <span th:text="${c.displayName}">章名</span>
                </label>
            </p>
            <p>
                <strong>問題数</strong>（章別練習・復習模試で使用）<br>
                <input type="number" name="count" value="10" min="1" max="100">
            </p>
            <p>
                <label>
                    <input type="checkbox" name="time_limit" checked>
                    時間制限を有効にする
                </label>
            </p>
            <p>
                <button class="btn" type="submit">開始</button>
            </p>
        </form>
    </div>
</main>
<footer><small>一次情報のみを典拠とする自主演習アプリ</small></footer>
</body>
</html>
```

- [ ] **Step 3: `App.java` に route 登録を追加**

変更箇所：`DashboardRoutes` の登録に続けて `HomeRoutes` を登録。

```java
new DashboardRoutes(state).register(app);
new com.okiyama.silver.route.HomeRoutes(state).register(app);
```

- [ ] **Step 4: 起動して確認**

```bash
./gradlew run
```

ブラウザで `/start` を開き、章別練習・BASIC_SYNTAX のみ・問題数 3 で開始すると `/exam/{uuid}/q/0` へリダイレクトされるはず（まだ出題画面は無いので 404 で OK、ここでは session 生成までを検証）。

SQLite を手元で確認：
```bash
sqlite3 data/history.db "SELECT * FROM exam_sessions;"
```

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/okiyama/silver/route/HomeRoutes.java src/main/resources/templates/home.html src/main/java/com/okiyama/silver/App.java
git commit -m "feat: add /start settings page and exam-start handler" -- src/main/java/com/okiyama/silver/route/HomeRoutes.java src/main/resources/templates/home.html src/main/java/com/okiyama/silver/App.java
```

---

## Task 18: 出題画面と回答送信

**Files:**
- Create: `src/main/java/com/okiyama/silver/route/ExamRoutes.java`
- Create: `src/main/resources/templates/question.html`
- Create: `src/main/resources/static/timer.js`
- Modify: `src/main/java/com/okiyama/silver/App.java`

ここでは出題表示（GET）と回答保存（POST）までを扱う。試験終了・結果画面は Task 19 で足す。選択肢の並び替えは session 内で一度決めて in-memory で保持する（設計書 5.4）。

- [ ] **Step 1: `ExamRoutes.java` を作成**

```java
package com.okiyama.silver.route;

import com.okiyama.silver.config.AppState;
import com.okiyama.silver.model.*;
import com.okiyama.silver.service.ExamSession;
import com.okiyama.silver.service.QuestionPicker;
import com.okiyama.silver.store.HistoryStore;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class ExamRoutes {
    private final AppState state;
    // session_id → position → Shuffled 結果（選択肢の順と逆引き）
    private final Map<String, Map<Integer, QuestionPicker.Shuffled>> shuffleCache = new HashMap<>();

    public ExamRoutes(AppState state) {
        this.state = state;
    }

    public void register(Javalin app) {
        app.get("/exam/{id}/q/{index}", this::renderQuestion);
        app.post("/exam/{id}/q/{index}", this::submitAnswer);
    }

    private void renderQuestion(Context ctx) {
        String sessionId = ctx.pathParam("id");
        int index = Integer.parseInt(ctx.pathParam("index"));

        HistoryStore.SessionRow row = state.history.findSession(sessionId)
            .orElseThrow(() -> new RuntimeException("session not found"));

        ExamSession session = toSession(row);
        if (session.isExpired(Instant.now())) {
            ctx.redirect("/exam/" + sessionId + "/finish");
            return;
        }

        List<String> questionIds = state.history.questionOrderFor(sessionId);
        if (index < 0 || index >= questionIds.size()) {
            ctx.status(404).result("no such question index");
            return;
        }
        String qid = questionIds.get(index);
        Question original = state.allQuestions.stream()
            .filter(q -> q.id().equals(qid)).findFirst().orElseThrow();

        QuestionPicker.Shuffled shuffled = shuffleCache
            .computeIfAbsent(sessionId, k -> new HashMap<>())
            .computeIfAbsent(index, k -> state.picker.shuffleChoices(original));

        Duration remaining = session.remaining(Instant.now());

        Map<String, Object> model = new HashMap<>();
        model.put("title", (index + 1) + " 問目");
        model.put("sessionId", sessionId);
        model.put("index", index);
        model.put("totalQuestions", questionIds.size());
        model.put("question", shuffled.displayed());
        model.put("remainingSec", remaining == null ? null : remaining.toSeconds());

        ctx.render("question.html", model);
    }

    private void submitAnswer(Context ctx) {
        String sessionId = ctx.pathParam("id");
        int index = Integer.parseInt(ctx.pathParam("index"));

        HistoryStore.SessionRow row = state.history.findSession(sessionId)
            .orElseThrow(() -> new RuntimeException("session not found"));
        ExamSession session = toSession(row);
        if (session.isExpired(Instant.now())) {
            ctx.redirect("/exam/" + sessionId + "/finish");
            return;
        }

        List<String> questionIds = state.history.questionOrderFor(sessionId);
        String qid = questionIds.get(index);
        Question original = state.allQuestions.stream()
            .filter(q -> q.id().equals(qid)).findFirst().orElseThrow();

        QuestionPicker.Shuffled shuffled = shuffleCache
            .getOrDefault(sessionId, Map.of()).get(index);
        if (shuffled == null) {
            ctx.status(400).result("shuffle state missing; please go back to question");
            return;
        }

        List<String> selectedDisplayed = Optional.ofNullable(ctx.formParams("selected")).orElse(List.of());
        List<Integer> selectedDisplayedInts = selectedDisplayed.stream()
            .map(Integer::parseInt).toList();

        // 表示 index → 元 index に戻してから採点する
        Map<Integer, Integer> origToDisp = shuffled.originalToDisplayed();
        Map<Integer, Integer> dispToOrig = origToDisp.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey));
        List<Integer> selectedOriginal = selectedDisplayedInts.stream()
            .map(dispToOrig::get).sorted().toList();

        boolean correct = state.scoring.isCorrect(original, selectedOriginal);
        state.history.saveAttempt(sessionId,
            new Attempt(qid, selectedOriginal, correct, Instant.now()));

        int next = index + 1;
        if (next >= questionIds.size()) {
            ctx.redirect("/exam/" + sessionId + "/finish");
        } else {
            ctx.redirect("/exam/" + sessionId + "/q/" + next);
        }
    }

    private ExamSession toSession(HistoryStore.SessionRow row) {
        Duration limit = row.timeLimitSec() == null ? null : Duration.ofSeconds(row.timeLimitSec());
        return new ExamSession(row.id(), row.startedAt(), limit);
    }
}
```

- [ ] **Step 2: `question.html` を作成**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <title th:text="${title}">問題</title>
    <link rel="stylesheet" href="/static/style.css">
</head>
<body>
<header>
    <h1><a href="/">Java Silver Trainer</a></h1>
</header>
<main>
    <div class="card">
        <p>
            <span th:text="${index + 1}">1</span>
            /
            <span th:text="${totalQuestions}">10</span>
            問目
            <span th:if="${remainingSec != null}" style="float: right;">
                残り：<span class="timer" id="timer"
                              th:attr="data-remaining=${remainingSec},data-sessionid=${sessionId}">--:--</span>
            </span>
        </p>
        <p th:text="${question.stem}" style="white-space: pre-wrap;"></p>
        <pre th:if="${question.code != null}" class="code" th:text="${question.code}"></pre>

        <form th:action="@{'/exam/' + ${sessionId} + '/q/' + ${index}}" method="post">
            <ul style="list-style: none; padding: 0;">
                <li th:each="choice, iter : ${question.choices}">
                    <label>
                        <input th:if="${question.type.name() == 'SINGLE'}"
                               type="radio" name="selected" th:value="${iter.index}">
                        <input th:if="${question.type.name() == 'MULTIPLE'}"
                               type="checkbox" name="selected" th:value="${iter.index}">
                        <span th:text="${choice.text}">選択肢</span>
                    </label>
                </li>
            </ul>
            <p>
                <a th:if="${index > 0}"
                   th:href="@{'/exam/' + ${sessionId} + '/q/' + ${index - 1}}"
                   class="btn">前の問題へ</a>
                <button class="btn" type="submit"
                        th:text="${index + 1 == totalQuestions ? '送信して採点' : '次へ'}">次へ</button>
            </p>
        </form>
    </div>
</main>
<footer><small>一次情報のみを典拠とする自主演習アプリ</small></footer>
<script src="/static/timer.js"></script>
</body>
</html>
```

- [ ] **Step 3: `timer.js` を作成**

```javascript
(function () {
    const el = document.getElementById('timer');
    if (!el) return;

    let remaining = parseInt(el.dataset.remaining, 10);
    const sessionId = el.dataset.sessionid;

    function render() {
        if (remaining < 0) remaining = 0;
        const m = Math.floor(remaining / 60).toString().padStart(2, '0');
        const s = (remaining % 60).toString().padStart(2, '0');
        el.textContent = m + ':' + s;
    }

    render();

    const tick = setInterval(function () {
        remaining -= 1;
        render();
        if (remaining <= 0) {
            clearInterval(tick);
            fetch('/exam/' + sessionId + '/finish', { method: 'POST' })
                .then(function () {
                    window.location.href = '/exam/' + sessionId + '/result';
                });
        }
    }, 1000);
})();
```

- [ ] **Step 4: `App.java` に route 登録を追加**

```java
new com.okiyama.silver.route.ExamRoutes(state).register(app);
```

- [ ] **Step 5: 起動して出題画面を確認**

```bash
./gradlew run
```

ブラウザで `/start` → 章別練習・BASIC_SYNTAX・問題数 3・時間制限 ON で開始 → 問題画面が開くこと、選択肢が並び替えで異なる順序で表示されること、「次へ」で第 2 問・第 3 問と進むこと（第 3 問の「送信して採点」は Task 19 で動くようになるのでここでは 404 になってよい）。

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/okiyama/silver/route/ExamRoutes.java src/main/resources/templates/question.html src/main/resources/static/timer.js src/main/java/com/okiyama/silver/App.java
git commit -m "feat: add exam question page with answer submission and timer" -- src/main/java/com/okiyama/silver/route/ExamRoutes.java src/main/resources/templates/question.html src/main/resources/static/timer.js src/main/java/com/okiyama/silver/App.java
```

---

## Task 19: 試験終了処理と結果画面

**Files:**
- Modify: `src/main/java/com/okiyama/silver/route/ExamRoutes.java`
- Create: `src/main/resources/templates/result.html`

- [ ] **Step 1: `ExamRoutes.java` に `/finish` と `/result` を追加**

`register` メソッドに追加：

```java
app.post("/exam/{id}/finish", this::finishExam);
app.get("/exam/{id}/finish", this::finishExam);   // タイマー失敗時の保険で GET も受ける
app.get("/exam/{id}/result", this::showResult);
```

メソッドを追加：

```java
private void finishExam(Context ctx) {
    String sessionId = ctx.pathParam("id");
    HistoryStore.SessionRow row = state.history.findSession(sessionId)
        .orElseThrow(() -> new RuntimeException("session not found"));

    if (row.finishedAt() != null) {
        ctx.redirect("/exam/" + sessionId + "/result");
        return;
    }

    List<Attempt> attempts = state.history.attemptsFor(sessionId);
    int correctCount = (int) attempts.stream().filter(Attempt::isCorrect).count();
    state.history.finishSession(sessionId, Instant.now(), correctCount);

    state.reviewService.applyExamResult(attempts);

    shuffleCache.remove(sessionId);

    ctx.redirect("/exam/" + sessionId + "/result");
}

private void showResult(Context ctx) {
    String sessionId = ctx.pathParam("id");
    HistoryStore.SessionRow row = state.history.findSession(sessionId)
        .orElseThrow(() -> new RuntimeException("session not found"));

    List<String> order = state.history.questionOrderFor(sessionId);
    List<Attempt> attempts = state.history.attemptsFor(sessionId);
    Map<String, Attempt> byQid = attempts.stream()
        .collect(Collectors.toMap(Attempt::questionId, a -> a, (a, b) -> b));

    List<Map<String, Object>> rows = new ArrayList<>();
    for (String qid : order) {
        Question q = state.allQuestions.stream()
            .filter(x -> x.id().equals(qid)).findFirst().orElseThrow();
        Attempt a = byQid.get(qid);
        Map<String, Object> r = new HashMap<>();
        r.put("question", q);
        r.put("attempt", a);
        r.put("answered", a != null);
        r.put("correct", a != null && a.isCorrect());
        rows.add(r);
    }

    int total = row.totalQuestions();
    int correct = row.correctCount() == null ? 0 : row.correctCount();
    double percent = total == 0 ? 0.0 : 100.0 * correct / total;
    boolean passed = percent >= row.version().passingPercent();

    Map<String, Object> model = new HashMap<>();
    model.put("title", "結果");
    model.put("sessionId", sessionId);
    model.put("total", total);
    model.put("correct", correct);
    model.put("percent", percent);
    model.put("passed", passed);
    model.put("passingPercent", row.version().passingPercent());
    model.put("rows", rows);

    ctx.render("result.html", model);
}
```

- [ ] **Step 2: `result.html` を作成**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <title th:text="${title}">結果</title>
    <link rel="stylesheet" href="/static/style.css">
</head>
<body>
<header>
    <h1><a href="/">Java Silver Trainer</a></h1>
    <nav>
        <a href="/">ダッシュボード</a>
        <a href="/start">練習を始める</a>
        <a href="/review">復習一覧</a>
        <a href="/stats">統計</a>
    </nav>
</header>
<main>
    <div class="card">
        <h2>結果</h2>
        <p>
            <strong th:text="${correct} + ' / ' + ${total}">0 / 0</strong>
            （<span th:text="${#numbers.formatDecimal(percent, 1, 1)}">0.0</span> %）
        </p>
        <p>
            合格点：<span th:text="${passingPercent}">68</span> %
            ／
            <strong th:if="${passed}" style="color: #2a4d3a;">合格相当</strong>
            <strong th:unless="${passed}" style="color: #c33;">合格点未満</strong>
        </p>
    </div>

    <div class="card">
        <h2>各問題の結果</h2>
        <div th:each="r, iter : ${rows}" style="margin-bottom: 2rem;">
            <h3>
                <span th:text="${iter.index + 1}">1</span> 問目
                <span th:if="${r.correct}" style="color: #2a4d3a;">✓</span>
                <span th:unless="${r.correct}" style="color: #c33;">✗</span>
            </h3>
            <p th:text="${r.question.stem}" style="white-space: pre-wrap;"></p>
            <pre th:if="${r.question.code != null}" class="code" th:text="${r.question.code}"></pre>
            <p><strong>解説</strong>：<span th:text="${r.question.explanation}" style="white-space: pre-wrap;"></span></p>
            <p>
                <strong>一次情報</strong>：
                <span th:each="s, i : ${r.question.sources}">
                    <a th:href="${s.url}" th:text="${s.label}" target="_blank">JLS</a>
                    <span th:unless="${i.last}"> / </span>
                </span>
            </p>
        </div>
    </div>

    <p>
        <a class="btn" href="/">ダッシュボードへ</a>
        <a class="btn" href="/review">復習一覧へ</a>
        <a class="btn" href="/start">もう一度</a>
    </p>
</main>
<footer><small>一次情報のみを典拠とする自主演習アプリ</small></footer>
</body>
</html>
```

- [ ] **Step 3: 起動して結果画面を確認**

```bash
./gradlew run
```

ブラウザで `/start` → 章別練習・BASIC_SYNTAX・問題数 2 で開始 → 回答 2 問 → 結果画面が表示されること。確認点：

- 得点が正しく出る
- 合格点との比較が出る
- 各問題に解説と `docs.oracle.com` へのリンクが出る
- 誤答した問題について、SQLite で `review_marks` に行が入っている

```bash
sqlite3 data/history.db "SELECT * FROM review_marks;"
```

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/okiyama/silver/route/ExamRoutes.java src/main/resources/templates/result.html
git commit -m "feat: add exam finish and result page with review-mark auto-registration" -- src/main/java/com/okiyama/silver/route/ExamRoutes.java src/main/resources/templates/result.html
```

---

## Task 20: 復習一覧画面

**Files:**
- Create: `src/main/java/com/okiyama/silver/route/ReviewRoutes.java`
- Create: `src/main/resources/templates/review.html`
- Modify: `src/main/java/com/okiyama/silver/App.java`

- [ ] **Step 1: `ReviewRoutes.java` を作成**

```java
package com.okiyama.silver.route;

import com.okiyama.silver.config.AppState;
import com.okiyama.silver.model.Question;
import com.okiyama.silver.store.ReviewStore;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.*;
import java.util.stream.Collectors;

public class ReviewRoutes {
    private final AppState state;

    public ReviewRoutes(AppState state) {
        this.state = state;
    }

    public void register(Javalin app) {
        app.get("/review", this::renderList);
        app.post("/review/{qid}/unmark", this::unmark);
    }

    private void renderList(Context ctx) {
        List<ReviewStore.Mark> marks = state.review.listAll();
        Map<String, Question> qById = state.allQuestions.stream()
            .collect(Collectors.toMap(Question::id, q -> q));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ReviewStore.Mark m : marks) {
            Question q = qById.get(m.questionId());
            Map<String, Object> r = new HashMap<>();
            r.put("mark", m);
            r.put("question", q);
            r.put("exists", q != null);   // YAML から削除された問題は exists=false
            rows.add(r);
        }

        Map<String, Object> model = new HashMap<>();
        model.put("title", "復習一覧");
        model.put("rows", rows);
        ctx.render("review.html", model);
    }

    private void unmark(Context ctx) {
        state.review.unmark(ctx.pathParam("qid"));
        ctx.redirect("/review");
    }
}
```

- [ ] **Step 2: `review.html` を作成**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <title th:text="${title}">復習一覧</title>
    <link rel="stylesheet" href="/static/style.css">
</head>
<body>
<header>
    <h1><a href="/">Java Silver Trainer</a></h1>
    <nav>
        <a href="/">ダッシュボード</a>
        <a href="/start">練習を始める</a>
        <a href="/review">復習一覧</a>
        <a href="/stats">統計</a>
    </nav>
</header>
<main>
    <div class="card">
        <h2>間違えた問題の一覧</h2>
        <table th:if="${#lists.size(rows)} > 0">
            <thead>
                <tr>
                    <th>問題 ID</th>
                    <th>章</th>
                    <th>誤答回数</th>
                    <th>最後に間違えた日時</th>
                    <th>操作</th>
                </tr>
            </thead>
            <tbody>
                <tr th:each="r : ${rows}">
                    <td th:text="${r.mark.questionId}">q1</td>
                    <td>
                        <span th:if="${r.exists}" th:text="${r.question.chapter.displayName}">章</span>
                        <span th:unless="${r.exists}" style="color: #888;">(YAML から削除済)</span>
                    </td>
                    <td th:text="${r.mark.wrongCount}">1</td>
                    <td th:text="${r.mark.lastWrongAt}">-</td>
                    <td>
                        <form th:action="@{'/review/' + ${r.mark.questionId} + '/unmark'}" method="post" style="display: inline;">
                            <button class="btn" type="submit">解除</button>
                        </form>
                    </td>
                </tr>
            </tbody>
        </table>
        <p th:unless="${#lists.size(rows)} > 0">復習マーク対象の問題はありません。</p>
    </div>
</main>
<footer><small>一次情報のみを典拠とする自主演習アプリ</small></footer>
</body>
</html>
```

- [ ] **Step 3: `App.java` に route 登録を追加**

```java
new com.okiyama.silver.route.ReviewRoutes(state).register(app);
```

- [ ] **Step 4: 起動して確認**

Task 19 で誤答登録済の状態で `/review` にアクセス → 一覧表示される。「解除」ボタンでマークが消える。

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/okiyama/silver/route/ReviewRoutes.java src/main/resources/templates/review.html src/main/java/com/okiyama/silver/App.java
git commit -m "feat: add review list page with unmark action" -- src/main/java/com/okiyama/silver/route/ReviewRoutes.java src/main/resources/templates/review.html src/main/java/com/okiyama/silver/App.java
```

---

## Task 21: 統計画面

**Files:**
- Create: `src/main/java/com/okiyama/silver/route/StatsRoutes.java`
- Create: `src/main/resources/templates/stats.html`
- Modify: `src/main/java/com/okiyama/silver/App.java`

初版は章別正答率とサマリーを表で表示。グラフは YAGNI として入れない。`HistoryStore` の集計ヘルパ（`chapterStats`、`totalAttempts`、`totalCorrect`）は Task 16 で既に追加済みなので、ここでは route と template のみ作成する。

- [ ] **Step 1: `StatsRoutes.java` を作成**

```java
package com.okiyama.silver.route;

import com.okiyama.silver.config.AppState;
import com.okiyama.silver.store.HistoryStore;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.*;

public class StatsRoutes {
    private final AppState state;

    public StatsRoutes(AppState state) {
        this.state = state;
    }

    public void register(Javalin app) {
        app.get("/stats", this::render);
    }

    private void render(Context ctx) {
        int total = state.history.totalAttempts();
        int correct = state.history.totalCorrect();
        double percent = total == 0 ? 0.0 : 100.0 * correct / total;
        List<HistoryStore.ChapterStats> byChapter = state.history.chapterStats(state.allQuestions);
        List<HistoryStore.SessionRow> recent = state.history.recentFinishedSessions(10);

        Map<String, Object> model = new HashMap<>();
        model.put("title", "統計");
        model.put("total", total);
        model.put("correct", correct);
        model.put("percent", percent);
        model.put("byChapter", byChapter);
        model.put("recent", recent);
        ctx.render("stats.html", model);
    }
}
```

- [ ] **Step 2: `stats.html` を作成**

```html
<!DOCTYPE html>
<html lang="ja" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <title th:text="${title}">統計</title>
    <link rel="stylesheet" href="/static/style.css">
</head>
<body>
<header>
    <h1><a href="/">Java Silver Trainer</a></h1>
    <nav>
        <a href="/">ダッシュボード</a>
        <a href="/start">練習を始める</a>
        <a href="/review">復習一覧</a>
        <a href="/stats">統計</a>
    </nav>
</header>
<main>
    <div class="card">
        <h2>累計</h2>
        <p>
            総解答数：<strong th:text="${total}">0</strong>
            ／ 正答数：<strong th:text="${correct}">0</strong>
            ／ 正答率：<strong th:text="${#numbers.formatDecimal(percent, 1, 1)} + ' %'">0.0 %</strong>
        </p>
    </div>

    <div class="card">
        <h2>章別正答率（低い順）</h2>
        <table th:if="${#lists.size(byChapter)} > 0">
            <thead><tr><th>章</th><th>解答数</th><th>正答数</th><th>正答率</th></tr></thead>
            <tbody>
                <tr th:each="c : ${byChapter}">
                    <td th:text="${c.chapterSlug}">章</td>
                    <td th:text="${c.total}">0</td>
                    <td th:text="${c.correct}">0</td>
                    <td th:text="${#numbers.formatDecimal(c.percent, 1, 1)} + ' %'">0.0 %</td>
                </tr>
            </tbody>
        </table>
        <p th:unless="${#lists.size(byChapter)} > 0">まだ解答記録がありません。</p>
    </div>

    <div class="card">
        <h2>直近 10 回の試験</h2>
        <table th:if="${#lists.size(recent)} > 0">
            <thead><tr><th>日時</th><th>方式</th><th>版</th><th>結果</th></tr></thead>
            <tbody>
                <tr th:each="s : ${recent}">
                    <td th:text="${s.finishedAt}">-</td>
                    <td th:text="${s.mode}">-</td>
                    <td th:text="${s.version.examCode}">-</td>
                    <td>
                        <span th:text="${s.correctCount}">0</span>
                        /
                        <span th:text="${s.totalQuestions}">0</span>
                    </td>
                </tr>
            </tbody>
        </table>
        <p th:unless="${#lists.size(recent)} > 0">まだ試験履歴がありません。</p>
    </div>
</main>
<footer><small>一次情報のみを典拠とする自主演習アプリ</small></footer>
</body>
</html>
```

- [ ] **Step 3: `App.java` に route 登録を追加**

```java
new com.okiyama.silver.route.StatsRoutes(state).register(app);
```

- [ ] **Step 4: 起動して全画面を疎通**

```bash
./gradlew run
```

ブラウザで以下を順に確認：

1. `/` ダッシュボード表示
2. `/start` フォーム表示
3. 章別練習で 2 問出題 → 結果画面
4. `/review` 誤答が表示される
5. `/stats` 累計と章別が表示される

- [ ] **Step 5: 試験全部が通ることを再確認**

```bash
./gradlew test
# Expected: BUILD SUCCESSFUL
```

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/okiyama/silver/route/StatsRoutes.java src/main/resources/templates/stats.html src/main/java/com/okiyama/silver/App.java
git commit -m "feat: add stats page with per-chapter accuracy" -- src/main/java/com/okiyama/silver/route/StatsRoutes.java src/main/resources/templates/stats.html src/main/java/com/okiyama/silver/App.java
```

---

## Task 22: End-to-end の手動疎通記録

全画面がつながったことを手順書として記録し、再現可能にする。

**Files:**
- Create: `docs/e2e-smoke.md`

- [ ] **Step 1: `docs/e2e-smoke.md` を作成**

```markdown
# End-to-End Smoke Test（手動）

このアプリが完成状態にあるかを確認する最短経路。

## 準備
1. `data/` を一度削除する（まっさらな状態にする）
2. `./gradlew run` で起動
3. ブラウザで http://localhost:8080 を開く

## 確認手順

### 1. ダッシュボード
- [ ] ページタイトルが「ダッシュボード」
- [ ] 「収録問題数：5 問」が表示される
- [ ] 「復習マーク対象：0 問」
- [ ] 「直近の試験履歴」が「まだ試験履歴がありません」

### 2. 試験開始
- [ ] `/start` を開く
- [ ] 版 SE_21、方式「章別練習」、章「基本構文」、問題数 3、時間制限 ON で開始
- [ ] `/exam/{uuid}/q/0` へ遷移

### 3. 出題画面
- [ ] 「1 / 3 問目」が表示される
- [ ] 残り時間が `mm:ss` 表示で減っていく
- [ ] 選択肢の順序が元 YAML と異なる場合がある
- [ ] 1 問目を解いて「次へ」で 2 問目へ

### 4. 結果画面
- [ ] 3 問を解き終えると結果画面へ
- [ ] 正答数が正しい
- [ ] 各問題に解説と `docs.oracle.com` へのリンクが表示される

### 5. 復習一覧
- [ ] `/review` に誤答した問題が並ぶ
- [ ] 誤答回数が 1
- [ ] 「解除」ボタンで消える

### 6. 統計
- [ ] `/stats` に章別正答率が表示される
- [ ] 直近試験履歴が 1 件入っている

### 7. 時間切れ挙動
- [ ] 設定画面で時間制限 ON で開始し、ブラウザを放置
- [ ] 制限時間を超えると自動的に結果画面へ遷移する

### 8. 時間制限 OFF
- [ ] 設定画面で時間制限 OFF で開始
- [ ] 残り時間表示が非表示になる
- [ ] 長時間放置しても結果画面へ飛ばない
```

- [ ] **Step 2: 手順書に沿って実行し、全チェックを埋める**

実行してすべてのチェックボックスを `[x]` に塗る。失敗がある場合はこのタスクを前のタスクに差し戻す。

- [ ] **Step 3: Commit**

```bash
git add docs/e2e-smoke.md
git commit -m "docs: add end-to-end smoke test procedure and record pass" -- docs/e2e-smoke.md
```

---

## Task 23: 配布準備（fat jar と README 完成）

**Files:**
- Modify: `build.gradle.kts`（Shadow プラグイン追加）
- Modify: `README.md`
- Modify: `CONTRIBUTING.md`

- [ ] **Step 1: `build.gradle.kts` に Shadow プラグインを追加**

`plugins` ブロックを更新：

```kotlin
plugins {
    java
    application
    id("com.gradleup.shadow") version "8.3.5"
}
```

ファイル末尾に追加：

```kotlin
tasks.shadowJar {
    archiveBaseName.set("java-silver-trainer")
    archiveClassifier.set("all")
    mergeServiceFiles()
}
```

- [ ] **Step 2: fat jar を生成して動作確認**

```bash
./gradlew shadowJar
ls build/libs/
# Expected: java-silver-trainer-0.1.0-all.jar
```

```bash
rm -rf data
java -jar build/libs/java-silver-trainer-0.1.0-all.jar
# Expected: Loaded 5 questions, HTTP server starts on 8080
```

ブラウザで http://localhost:8080 を開き、動作することを確認。Ctrl+C で停止。

- [ ] **Step 3: 環境変数での起動確認**

```bash
SILVER_PORT=9090 SILVER_DATA_DIR=/tmp/silver java -jar build/libs/java-silver-trainer-0.1.0-all.jar
# Expected: 9090 で起動、/tmp/silver/history.db が生成される
```

- [ ] **Step 4: `README.md` を完成形に書き直す**

```markdown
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

- `/` — ダッシュボード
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
```

- [ ] **Step 5: `CONTRIBUTING.md` を仕上げる**

```markdown
# 問題を追加・修正する際の作法

## 一次情報のみを使うこと

このリポジトリは Oracle 公式の以下 4 種のみを典拠とします：

- Java Language Specification (JLS)
- Javadoc（JDK API 仕様）
- Oracle 公式試験ガイドページ
- Oracle 公式サンプル問題

個人ブログ・市販問題集・過去問紹介サイトからの転記や参照は行いません。
この制約は `QuestionLoader` の不変条件検査で機械的に強制されています（sources の URL は
必ず `docs.oracle.com` 配下でなければ起動時に失敗します）。

## 問題を追加する手順

1. `src/main/resources/questions/XX-章名.yaml` に YAML エントリを追記
2. `sources` に最低 2 つ、全て `docs.oracle.com` 配下の URL を記載
3. 新しい問題ファイルを作った場合は `AppState.loadAllQuestions` の読み込みリストにも追加
4. `./gradlew test` が通ることを確認
5. `./gradlew run` して起動時に問題数が増えていることを確認
6. 実装単位ごとに commit + push（複数問題をまとめない）
7. 意図が曖昧な場合は PR ではなく issue で先に相談

## YAML スキーマ

```yaml
- id: syntax-001                        # 全体で一意
  chapter: basic-syntax                 # Chapter 列挙型の slug
  versions: [SE_21, SE_17]              # 対応版
  difficulty: easy                      # easy / medium / hard
  type: single                          # single / multiple
  stem: |
    問題文
  code: |                               # 任意
    // コード断片
  choices:
    - text: "選択肢 1"
    - text: "選択肢 2"
  answer: [0]                           # 0 始まりの正解 index
  explanation: |
    解説
  sources:
    - label: "JLS §x.x"
      url: "https://docs.oracle.com/..."
```

## 禁止事項

- `data/` 配下の DB ファイルは絶対に commit しないこと（.gitignore で守られているが念押し）
- 問題文に実名・会社名を含めないこと
- 一度に大量の問題をまとめて追加しない（レビューしやすさのため小刻みに）
- 試験時間・合格点を Oracle 公式ページを再確認せずに書き換えない
```

- [ ] **Step 6: Commit**

```bash
git add build.gradle.kts README.md CONTRIBUTING.md
git commit -m "chore: add shadowJar for fat jar distribution and finalize README/CONTRIBUTING" -- build.gradle.kts README.md CONTRIBUTING.md
```

- [ ] **Step 7: GitHub への push 準備確認**

```bash
git log --oneline
# Expected: Task 1〜23 に対応する commit が並んでいる
git remote -v
# Expected: origin -> https://github.com/gurabushu/Java_silverApply.git
```

push する前に user 確認を求める。push は `git push -u origin main` を提案し、GO を待つ。

---

## 完了時の状態

- `./gradlew test` が全試験 pass
- `./gradlew run` でダッシュボード表示
- `./gradlew shadowJar` で fat jar 生成
- 2 章 5 問のサンプル問題で end-to-end 動作確認済
- `docs/sources.md` に Oracle 公式の試験パラメータが記録済
- GitHub に push 可能な状態

## 完了後のフォロータスク（本計画対象外）

- 全 16 章 × 10 問前後の問題拡充（content 作業、別計画）
- 章別出題比重の調整（Oracle 公式ガイドの比重が取れた場合）
- 統計のグラフ描画
- 中断再開機能
- 複数利用者対応

これらは本アプリが動く状態になってから、必要になった時点で別計画を立てる。
