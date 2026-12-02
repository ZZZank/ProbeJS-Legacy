import me.modmuss50.mpp.ReleaseType

plugins {
    id("me.modmuss50.mod-publish-plugin")
}

val mcVersion = propertyString("mc_version")
val modVersion = propertyString("mod_version")

publishMods {
    file.set(tasks.named("remapJar", AbstractArchiveTask::class.java).flatMap { it.archiveFile })

    version.set(modVersion)
    displayName.set("$mcVersion-$modVersion")
    changelog.set(rootProject.providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG.md")).asText)

    type.set(
        when (propertyString("release_type").lowercase()) {
            "release", "stable" -> ReleaseType.STABLE
            "beta" -> ReleaseType.BETA
            "alpha" -> ReleaseType.ALPHA
            else -> error("Unknown release_type: ${propertyString("release_type")}, expected one of: release, beta, alpha")
        }
    )

    modLoaders.add("forge")

    // Same as modpublisher's `debug`: don't upload anything, just copy the artifact locally
    dryRun.set(propertyBool("debug_publish"))

    if (propertyBool("publish_to_curseforge")) {
        curseforge {
            projectId.set(propertyString("curseforge_project_id"))
            accessToken.set(providers.environmentVariable("CURSE_TOKEN"))
            minecraftVersions.add(mcVersion)
            javaVersions.add(JavaVersion.toVersion(propertyString("java_target")))

            // equals modpublisher's `curseEnvironment = "client"`
            client.set(true)
            server.set(false)
        }
    }

    if (propertyBool("publish_to_modrinth")) {
        modrinth {
            projectId.set(propertyString("modrinth_project_id"))
            accessToken.set(providers.environmentVariable("MODRINTH_TOKEN"))
            minecraftVersions.add(mcVersion)
        }
    }
}
