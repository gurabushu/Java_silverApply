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
            cfg.staticFiles.add(staticFiles -> {
                staticFiles.directory = "/static";
                staticFiles.hostedPath = "/static";
                staticFiles.location = io.javalin.http.staticfiles.Location.CLASSPATH;
            });
            cfg.fileRenderer(new JavalinThymeleaf(engine));
        });

        new DashboardRoutes(state).register(app);
        new com.okiyama.silver.route.HomeRoutes(state).register(app);
        new com.okiyama.silver.route.ExamRoutes(state).register(app);
        new com.okiyama.silver.route.ReviewRoutes(state).register(app);
        new com.okiyama.silver.route.StatsRoutes(state).register(app);

        app.start(config.port());
    }
}
