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
