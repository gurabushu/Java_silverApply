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
