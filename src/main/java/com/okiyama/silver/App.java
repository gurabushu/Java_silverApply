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
