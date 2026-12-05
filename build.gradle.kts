plugins {
    java
    application
    id("com.gradleup.shadow") version "9.6.1"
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

tasks.shadowJar {
    archiveBaseName.set("java-silver-trainer")
    archiveClassifier.set("all")
    mergeServiceFiles()
}
