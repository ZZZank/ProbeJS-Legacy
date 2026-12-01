plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
    mavenCentral()
    maven { url = uri("https://maven.firstdark.dev/releases") }
}

dependencies {
    implementation("com.hypherionmc.modutils:modpublisher:2.2.4")

    // Source: https://mvnrepository.com/artifact/com.gradleup.shadow/shadow-gradle-plugin
    implementation("com.gradleup.shadow:shadow-gradle-plugin:9.6.1")
}
