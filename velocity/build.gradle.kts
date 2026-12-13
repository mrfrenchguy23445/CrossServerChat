plugins {
    java
}

val adventureVersion = "4.17.0"

dependencies {
    implementation(project(":common"))

    compileOnly("com.velocitypowered:velocity-api:3.4.0")
    annotationProcessor("com.velocitypowered:velocity-api:3.4.0")

    compileOnly("net.kyori:adventure-api:$adventureVersion")
    compileOnly("net.kyori:adventure-text-minimessage:$adventureVersion")
    compileOnly("net.kyori:adventure-text-serializer-legacy:$adventureVersion")
    compileOnly("net.kyori:adventure-text-serializer-plain:$adventureVersion")
    compileOnly("com.google.code.gson:gson:2.15.0")
    compileOnly("org.yaml:snakeyaml:2.2")
}

// Bundle the shared, dependency-free `common` classes into the plugin jar.
tasks.jar {
    archiveBaseName.set("CrossServerChat-Velocity")
    from(project(":common").sourceSets["main"].output)
}
