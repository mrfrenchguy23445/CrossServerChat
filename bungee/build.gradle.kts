plugins {
    java
}

val adventureVersion = "4.17.0"

// BungeeCord ships no Adventure on its classpath, so we bundle it directly into
// the plugin jar (no relocation is needed - there is nothing to conflict with).
val shade = configurations.create("shade") {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    implementation(project(":common"))

    compileOnly("net.md-5:bungeecord-api:1.21-R0.4")

    compileOnly("com.google.code.gson:gson:2.10.1")
    compileOnly("org.yaml:snakeyaml:2.2")

    // Adventure is needed to *compile* the Bungee sources (the shared module
    // exposes Component-based interfaces) and is then shaded into the jar
    // because BungeeCord ships no Adventure at runtime.
    compileOnly("net.kyori:adventure-api:$adventureVersion")
    compileOnly("net.kyori:adventure-text-minimessage:$adventureVersion")
    compileOnly("net.kyori:adventure-text-serializer-legacy:$adventureVersion")
    compileOnly("net.kyori:adventure-text-serializer-plain:$adventureVersion")

    // Pulled in transitively as well; listed explicitly so the intent is clear.
    add("shade", "net.kyori:adventure-api:$adventureVersion")
    add("shade", "net.kyori:adventure-text-minimessage:$adventureVersion")
    add("shade", "net.kyori:adventure-text-serializer-legacy:$adventureVersion")
    add("shade", "net.kyori:adventure-text-serializer-plain:$adventureVersion")
}

// Bundle the shared `common` classes (and its resources) + Adventure into the jar.
tasks.jar {
    archiveBaseName.set("CrossServerChat-Bungee")
    from(project(":common").sourceSets["main"].output)
    from(shade.map { if (it.isDirectory) it else zipTree(it) })
    duplicatesStrategy = org.gradle.api.file.DuplicatesStrategy.EXCLUDE
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/MANIFEST.MF", "module-info.class")
}
