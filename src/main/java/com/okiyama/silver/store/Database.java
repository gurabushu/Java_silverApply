package com.okiyama.silver.store;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.nio.file.Path;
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
