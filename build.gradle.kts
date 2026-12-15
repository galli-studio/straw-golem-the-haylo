plugins {
    id("net.fabricmc.fabric-loom") version "1.19-SNAPSHOT"
}

val modVersion = property("mod_version") as String
val mcVersion = property("minecraft_version") as String
val loaderVersion = property("loader_version") as String
val fabricApiVersion = property("fabric_api_version") as String
val mcDependency = property("minecraft_dependency") as String

base {
    archivesName.set(rootProject.name)
}

version = "$modVersion+$mcVersion"
group = property("group") as String

repositories {
}

loom {
    splitEnvironmentSourceSets()

    mods {
        create("strawgolem_haylo") {
            sourceSet(sourceSets["main"])
            sourceSet(sourceSets["client"])
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$mcVersion")
    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")
}

tasks.processResources {
    val props = mapOf(
        "version" to project.version.toString(),
        "minecraft_dependency" to mcDependency
    )
    inputs.properties(props)
    inputs.property("minecraft_version", mcVersion)
    filesMatching("fabric.mod.json") {
        expand(props)
    }
    // Minecraft 26.1 and 26.2 use singular "recipe" in minecraft:recipe_unlocked conditions;
    // Minecraft 26.3+ uses plural "recipes".
    if (mcVersion == "26.1" || mcVersion == "26.2") {
        filesMatching("data/strawgolem_haylo/advancement/recipes/**/*.json") {
            filter { line ->
                line.replace("\"recipes\": \"strawgolem_haylo:", "\"recipe\": \"strawgolem_haylo:")
            }
        }
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
    val projectName = rootProject.name
    inputs.property("projectName", projectName)

    from(rootProject.file("LICENSE")) {
        rename { "${it}_$projectName" }
    }
    from(rootProject.file("CREDITS.md")) {
        rename { "${it}_$projectName" }
    }
}

val copyJarToRootLibs = tasks.register<Copy>("copyJarToRootLibs") {
    from(tasks.jar)
    into(rootProject.layout.buildDirectory.dir("libs"))
}

tasks.build {
    finalizedBy(copyJarToRootLibs)
}
