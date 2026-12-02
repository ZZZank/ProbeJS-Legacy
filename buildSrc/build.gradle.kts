plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
    mavenCentral()
}

dependencies {
    // Source: https://mvnrepository.com/artifact/me.modmuss50/mod-publish-plugin
    implementation("me.modmuss50:mod-publish-plugin:2.2.1")

    // Source: https://mvnrepository.com/artifact/com.gradleup.shadow/shadow-gradle-plugin
    implementation("com.gradleup.shadow:shadow-gradle-plugin:9.6.1")
}
