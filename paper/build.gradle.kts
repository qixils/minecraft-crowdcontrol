import io.papermc.hangarpublishplugin.HangarPublishTask
import me.modmuss50.mpp.ReleaseType
import xyz.jpenilla.runpaper.task.RunServer

val minecraftVersion = project.property("minecraftVersion") as String
val paperBuild = project.property("paperBuild") as String

val mcVersionSeries = minecraftVersion.split("-")[0]
val mcVersionSplit = minecraftVersion.split(".")
val versionId = project.version.toString() + "+paper-" + minecraftVersion
description = "Minecraft Crowd Control: Paper"

plugins {
    id("xyz.jpenilla.run-paper") // Adds runServer and runMojangMappedServer tasks for testing
    id("de.eldoria.plugin-yml.bukkit") // Generates plugin.yml
    id("io.papermc.paperweight.userdev")
    id("me.modmuss50.mod-publish-plugin")
    id("io.papermc.hangar-publish-plugin")
    id("com.gradleup.shadow")
}

// Paper started shipping a fork of Configurate that they've been contributing to,
//  which they've marked as exclusive from the original Configurate,
//  and which annoyingly is still being shipped in Adventure's Configurate serializer.
// So we have to mark some resolutions for those issues in favor of the new version.
// Note that core has not changed the packages within its code
//  but the implementations such as configurate-yaml have.
// (This is fine for us, for now, unless they rename core's packages too.)
configurations.configureEach {
    resolutionStrategy.capabilitiesResolution.all {
        if (capability.group == "org.spongepowered" && capability.name.startsWith("configurate-")) {
            candidates
                .firstOrNull { (it.id as? ModuleComponentIdentifier)?.group == "org.geysermc.configurate" }
                ?.let { select(it).because("Paper provides GeyserMC's Configurate fork at runtime") }
        }
    }
}

dependencies {
    implementation(project(":base-common"))
    // configurate-yaml is provided by the Paper dev bundle

    paperweight.paperDevBundle("$minecraftVersion.build.$paperBuild")
//    compileOnly("io.papermc.paper:paper-api:$minecraftVersion.build.+")
}

// plugin.yml generation
bukkit {
    name = "CrowdControl"
    version = versionId
    main = "dev.qixils.crowdcontrol.plugin.paper.PaperLoader"
    apiVersion = mcVersionSeries
    prefix = "CrowdControl"
    authors = listOf("qixils")
    description = "The Ultimate Interactive Experience for Streamers"
    website = "https://github.com/qixils/minecraft-crowdcontrol"
    load = net.minecrell.pluginyml.bukkit.BukkitPluginDescription.PluginLoadOrder.POSTWORLD

    foliaSupported = true

}

// configure runServer task
tasks {
    runServer {
        configure(minecraftVersion)
    }
    runPaper.folia.registerTask {
        configure(minecraftVersion)
    }
    // create extra runServer tasks for later versions of Minecraft
//    for (mcVersion in listOf<String>("1.21.11")) {
//        register("runServer$mcVersion", RunServer::class.java) {
//            configure(mcVersion)
//            dependsOn("shadowJar")
//            pluginJars(shadowJar.get().archiveFile)
//        }
//    }

    shadowJar {
        // set name of output file to CrowdControl-PLATFORM+VERSION.jar
        archiveFileName.set("CrowdControl-Paper+$minecraftVersion-$version.jar")

        dependencies {
            // provided by paper
            exclude(dependency("net.kyori:adventure-text-minimessage:.*"))
            exclude(dependency("net.kyori:adventure-text-serializer-plain:.*"))
            exclude(dependency("org.slf4j:slf4j-api:.*"))
            exclude(dependency("net.kyori:option:.*"))
            exclude(dependency("org.spongepowered:.*:.*"))
            exclude(dependency("io.leangen.geantyref:.*:.*"))
            exclude(dependency("org.yaml:snakeyaml:.*"))
            // annotations are not needed at runtime
            exclude(dependency("org.jetbrains:annotations:.*"))
            exclude(dependency("org.jspecify:jspecify:.*"))
            exclude(dependency("org.checkerframework:checker-qual:.*"))
            exclude(dependency("com.google.code.findbugs:jsr305:.*"))
        }
        exclude("META-INF/maven/**")
    }
}

fun RunServer.configure(mcVersion: String) {
    minecraftVersion(mcVersion)
    runDirectory.set(layout.projectDirectory.dir("run/$mcVersion"))
    group = "run paper"
}

val changelogGenerator = providers.fileContents(parent!!.layout.projectDirectory.file("CHANGELOG.md")).asText.map { it.split(Regex("## [\\d.]+")).getOrNull(1)?.trim() ?: "" }

publishMods {
    val versionFrom = "26.4"
    val versionTo = "26.4"

    // TODO: update `file.set` to match hangar? i guess that's for javadocs? i dont think those are enabled atm anyway
    file.set(tasks.shadowJar.get().archiveFile)
    modLoaders.add("paper")
    modLoaders.add("folia")
    modLoaders.add("purpur")
    type.set(ReleaseType.STABLE)
    changelog.set(changelogGenerator)
    modrinth {
        accessToken.set(providers.environmentVariable("MODRINTH_API_KEY"))
        projectId.set("6XhH9LqD")
        if (versionFrom != versionTo) {
            minecraftVersionRange {
                start.set(versionFrom)
                end.set(versionTo)
            }
        } else {
            minecraftVersions.add(versionFrom)
        }
        version.set(versionId.take(32))
        displayName.set(buildString {
            append("v")
            append(project.version.toString())
            append(" (Paper ")
            append(versionFrom)
            if (versionFrom != versionTo) {
                append("-")
                append(versionTo)
            }
            append(")")
        })
    }
}

val semVerMatcher = Regex("^[0-9.]+")

hangarPublish {
    publications.register("plugin") {

        version.set(providers.provider { (semVerMatcher.find(project.version as String)!!.value + "+" + semVerMatcher.find(minecraftVersion)!!.value).take(15) })
        id.set("CrowdControl")
        channel.set("Release") // or PreRelease
        changelog.set(changelogGenerator)
        apiKey.set(providers.environmentVariable("HANGAR_KEY"))

        // register platforms
        platforms {
            paper {
                jar = tasks.shadowJar.flatMap { it.archiveFile }
                platformVersions = listOf("26.3")
                dependencies {
//                    hangar("TestProject") {
//                        required = false
//                    }
                }
            }
        }
    }
}

plugins.withId("io.papermc.hangar-publish-plugin") {
    tasks.withType<HangarPublishTask>().configureEach {
        // released jars link to the uploaded pack, so it has to be there first
        dependsOn(":base-common:uploadShaderPack")
        // when releasing, wait for everything to build so that a failure stops all platforms alike
        mustRunAfter(rootProject.subprojects.map { "${it.path}:build" })
    }
}
