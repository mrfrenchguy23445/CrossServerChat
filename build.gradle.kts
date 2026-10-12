plugins {
    java
}

allprojects {
    group = findProperty("group")?.toString() ?: "dev.crossserverchat"
    version = findProperty("version")?.toString() ?: "1.0.0"
}

// The root project is an aggregator only. Without this it would emit an empty,
// misleading `CrossServerChat-1.0.0.jar` that is easily mistaken for a plugin jar.
// Real plugins are produced by :bungee and :velocity.
tasks.jar {
    enabled = false
}

// Collect the finished platform jars into ./dist so the installable artifacts are
// obvious and no one grabs a stray intermediate jar by mistake.
tasks.register<Copy>("dist") {
    group = "build"
    description = "Copies the Bungee and Velocity plugin jars into ./dist."
    dependsOn(":bungee:jar", ":velocity:jar")
    from(project(":bungee").layout.buildDirectory.dir("libs"))
    from(project(":velocity").layout.buildDirectory.dir("libs"))
    into(layout.projectDirectory.dir("dist"))
}

tasks.named("build") {
    dependsOn("dist")
}

subprojects {
    apply(plugin = "java")

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(17)
    }

    tasks.withType<ProcessResources>().configureEach {
        filteringCharset = "UTF-8"
        val props = mapOf(
            "version" to project.version.toString(),
            "description" to "Cross-server chat sync with channels, filters, mutes and Discord.",
        )
        inputs.properties(props)
        filesMatching("bungee.yml") {
            expand(props)
        }
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
