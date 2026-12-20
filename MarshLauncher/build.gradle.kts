plugins {
    application
    java
}
group = "xyz.etworks"
version = "0.1.16"
repositories { mavenCentral() }
dependencies { implementation("com.formdev:flatlaf:3.5.4") }
// Any JDK 21-25 builds it, nothing to download: the classes target Java 21 so they run on 21 and newer
tasks.withType<JavaCompile>().configureEach { options.release.set(21); options.encoding = "UTF-8" }
application { mainClass.set("xyz.etworks.marshlauncher.MarshLauncherApp") }

// v0.1.11: what packaging/ bundles next to the game (the launcher is the packaged app's entry point)
tasks.register<Sync>("stageLauncher") {
    dependsOn(tasks.jar)
    into(layout.buildDirectory.dir("package/launcher"))
    from(tasks.jar) { rename { "marshlauncher.jar" } }
    from(configurations.runtimeClasspath)
}
