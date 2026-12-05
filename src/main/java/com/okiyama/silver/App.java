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
