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
