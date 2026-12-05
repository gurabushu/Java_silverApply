# 問題を追加・修正する際の作法

## 一次情報のみを使うこと

このリポジトリは Oracle 公式の以下 4 種のみを典拠とします：

- Java Language Specification (JLS)
- Javadoc（JDK API 仕様）
- Oracle 公式試験ガイドページ
- Oracle 公式サンプル問題

個人ブログ・市販問題集・過去問紹介サイトからの転記や参照は行いません。
この制約は `QuestionLoader` の不変条件検査で機械的に強制されています（sources の URL は
必ず `https://docs.oracle.com/` 配下でなければ起動時に失敗します）。

## 問題を追加する手順

1. `src/main/resources/questions/XX-章名.yaml` に YAML エントリを追記
2. `sources` に最低 2 つ、全て `https://docs.oracle.com/` 配下の URL を記載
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
