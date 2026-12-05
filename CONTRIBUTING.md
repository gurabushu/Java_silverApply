# 問題を追加・修正する際の作法

## 一次情報のみを使うこと

このリポジトリは Oracle 公式の以下 4 種のみを典拠とします：

- Java Language Specification (JLS)
- Javadoc（JDK API 仕様）
- Oracle 公式試験ガイドページ
- Oracle 公式サンプル問題

個人ブログ・市販問題集・過去問サイトからの転記や参照は行いません。

## 手順

1. `src/main/resources/questions/XX-章名.yaml` に YAML エントリを追記
2. `sources` に最低 2 つ、全て `docs.oracle.com` 配下の URL を記載
3. `./gradlew test` が通ることを確認
4. 意図が曖昧な場合は PR ではなく issue で先に相談

## 禁止事項

- `data/` 配下の DB ファイルは絶対に commit しないこと
- 問題文に実名・会社名を含めないこと
