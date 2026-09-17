import me.modmuss50.mpp.PublishModTask
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider

plugins {
    id("me.modmuss50.mod-publish-plugin")
}

val projectProviders = providers

fun env(name: String, default: String): String = projectProviders.environmentVariable(name)
    .orElse(default)
    .get()

fun envFlag(name: String, default: Boolean): Boolean = env(name, default.toString()).toBoolean()

fun <T> envChoice(name: String, default: String, options: Map<String, T>): T {
    val value = env(name, default)
    return options[value] ?: error("Unknown $name: $value")
}

class LoaderArtifact(
    val id: String,
    val displayName: String,
    val jar: Provider<RegularFile>,
    val modLoaderIds: List<String>,
)

fun loaderJar(path: String): Provider<RegularFile> = project(path).tasks.named<Jar>("jar").flatMap { it.archiveFile }

gradle.projectsEvaluated {
    // https://github.com/modmuss50/mod-publish-plugin
    publishMods {
        //dryRun = true

        changelog = env("CHANGELOG_TEXT", "").ifEmpty {
            projectProviders.fileContents(layout.projectDirectory.file("changelog.md")).asText.get()
        }

        type = when (env("VERSION_TYPE", "release")) {
            "alpha" -> ALPHA
            "beta" -> BETA
            else -> STABLE
        }
        val includeSnapshot = envFlag("INCLUDE_SNAPSHOTS", false)
        val publishEnabled = envFlag("PUBLISH_ENABLED", true)

        val (modrinthEnabled, curseforgeEnabled) = envChoice("PUBLISH_PLATFORM", "all", mapOf(
            "all" to (true to true),
            "modrinth" to (true to false),
            "curseforge" to (false to true),
            "github" to (false to false),
        ))

        val loaderIds = envChoice("LOADER", "all", mapOf(
            "all" to listOf("fabric", "neoforge"),
            "fabric" to listOf("fabric"),
            "neoforge" to listOf("neoforge"),
        ))

        if (!publishEnabled) {
            println("Publishing is disabled. Set PUBLISH_ENABLED=true to enable.")
            return@publishMods
        }

        val cfOptions = curseforgeOptions {
            accessToken = projectProviders.environmentVariable("CURSEFORGE_TOKEN")
            projectId = "1466540"
            minecraftVersionRange {
                start = BuildConfig.MINECRAFT_VERSION_MIN
                end = BuildConfig.MINECRAFT_PUBLISH_END
            }
            client = true
            javaVersions.add(JavaVersion.toVersion(BuildConfig.JAVA_VERSION))
        }

        val mrOptions = modrinthOptions {
            accessToken = projectProviders.environmentVariable("MODRINTH_TOKEN")
            projectId = "p1nSK3e3"
            minecraftVersionRange {
                start = BuildConfig.MINECRAFT_VERSION_MIN
                end = BuildConfig.MINECRAFT_PUBLISH_END
                includeSnapshots = includeSnapshot
            }
        }

        val loaders = listOf(
            LoaderArtifact("fabric", "Fabric", loaderJar(":fabric"), listOf("fabric", "quilt")),
            LoaderArtifact("neoforge", "NeoForge", loaderJar(":neoforge"), listOf("neoforge")),
        ).filter { it.id in loaderIds }

        val minecraftVersion = BuildConfig.MINECRAFT_VERSION.substringBefore('-')

        for (loader in loaders) {
            val platformSuffix = loader.id.replaceFirstChar(Char::uppercaseChar)
            val artifactVersion = "mc${minecraftVersion}-${BuildConfig.MOD_VERSION}-${loader.id}"
            val artifactDisplayName = "Koreanify ${BuildConfig.MOD_VERSION} for ${loader.displayName} ${BuildConfig.MINECRAFT_VERSION}"

            if (curseforgeEnabled) {
                curseforge("curseforge${platformSuffix}") {
                    from(cfOptions)
                    file = loader.jar
                    modLoaders.addAll(loader.modLoaderIds)
                    version = artifactVersion
                    displayName = artifactDisplayName
                }
            }

            if (modrinthEnabled) {
                modrinth("modrinth${platformSuffix}") {
                    from(mrOptions)
                    file = loader.jar
                    modLoaders.addAll(loader.modLoaderIds)
                    version = artifactVersion
                    displayName = artifactDisplayName
                }
            }
        }

        // GitHub Release
        github {
            val releaseVersion = "${BuildConfig.MOD_VERSION}+mc${BuildConfig.MINECRAFT_VERSION}"

            accessToken = projectProviders.environmentVariable("GITHUB_TOKEN")
            repository = "erudites-dev/koreanify"
            commitish = projectProviders.environmentVariable("GITHUB_SHA").orElse("main")
            tagName = releaseVersion
            version = releaseVersion
            displayName = "Koreanify ${BuildConfig.MOD_VERSION} for Minecraft ${BuildConfig.MINECRAFT_VERSION}"

            loaders.firstOrNull()?.let { file = it.jar }
            loaders.drop(1).forEach { additionalFiles.from(it.jar) }
        }
    }

    val publishTasks = tasks.withType<PublishModTask>()
    fun publishTasksMatching(predicate: (String) -> Boolean) = publishTasks.matching { predicate(it.platform.name) }

    publishTasksMatching { it.contains("neoforge", ignoreCase = true) }.configureEach {
        mustRunAfter(publishTasksMatching { it.contains("fabric", ignoreCase = true) })
    }
    publishTasksMatching { it == "github" }.configureEach {
        mustRunAfter(publishTasksMatching { it != "github" })
    }
}