plugins {
    java
}

allprojects {
    group = findProperty("group")?.toString() ?: "dev.crossserverchat"
    version = findProperty("version")?.toString() ?: "1.0.0"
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
