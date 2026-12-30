plugins {
    base
    idea
    id("com.azuredoom.hytale-workspace") version "1.+"
}

tasks.withType<Javadoc>().configureEach {
    (options as org.gradle.external.javadoc.StandardJavadocDocletOptions).addStringOption("Xdoclint:-missing", "-quiet")
}

group = project.property("group").toString()

// Integrations join the dev run only on request, so each one can be tried alone or all together:
// -PwithMmoSkillTree, -PwithLivingWorldQuests and -PwithCozyFishingQuests.
val withMmoSkillTree = providers.gradleProperty("withMmoSkillTree").isPresent
val withLivingWorldQuests = providers.gradleProperty("withLivingWorldQuests").isPresent
val withCozyFishingQuests = providers.gradleProperty("withCozyFishingQuests").isPresent

hytaleWorkspace {
    modProjects = listOf(":navigation", ":settings", ":menu", ":notifications", ":quests", ":dialogues", ":mods:openquestsdialogues", ":mods:cinematic", ":mods:neon") +
        listOfNotNull(":mods:mmoskilltree".takeIf { withMmoSkillTree }, ":mods:livingworldevents".takeIf { withLivingWorldQuests },
            ":mods:cozytalesfishing".takeIf { withCozyFishingQuests })
    hostProject = ":quests"

    // Shared
    manifestGroup = property("manifest_group").toString()
    hytaleVersion = property("hytale_version").toString()
    patchline = property("patchline").toString()
}

repositories {
    mavenCentral()
}

idea {
    module {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}

// The server reads its config from OPENQUESTS_CONFIG when set, which is how a dev run points at a
// JDBC config: the plugin data directory is deleted and re-linked on every stageAllModAssets, so
// nothing written there survives. Set openquests.config in gradle.properties rather than on the
// command line: PowerShell splits an argument holding a dot before gradlew.bat sees it.
tasks.matching { it.name == "runAllMods" }.configureEach {
    val configPath = providers.gradleProperty("openquests.config")
    if (configPath.isPresent) {
        (this as JavaExec).environment("OPENQUESTS_CONFIG", file(configPath.get()).absolutePath)
    }
}

// stageAllModAssets wipes the folder OpenSettings saves into: the choices step aside and come back.
// Both spellings, as on Windows the saved "server" folder is the staged "Server" one.
tasks.matching { it.name == "stageAllModAssets" }.configureEach {
    val saved = layout.projectDirectory.dir("run/mods/MartelStudios_OpenSettings").asFile
    val aside = layout.projectDirectory.dir("run/.saved-settings").asFile
    val choices = listOf("server/*.json", "Server/*.json", "players/*.json")
    doFirst { copy { from(saved) { include(choices) }; into(aside) } }
    doLast {
        copy { from(aside); into(saved) }
        // Kept until here, so a staging that fails half way loses nothing
        delete(aside)
    }
}

// The Adventure Quests pack stays out of modProjects: the server loads every manifest on the
// workspace classpath as a Java plugin, and the pack has no Main. AssetModule reads it from run/mods
// through a junction to its sources, so hot reload and the Asset Editor work on the tracked files.
// A name the workspace does not track: its cleanup deletes what it staged, recursively.
// shortcut: Windows only (mklink /J), add a symlink branch if the dev server runs elsewhere.
val linkAdventureQuests by tasks.registering(Exec::class) {
    val link = layout.projectDirectory.dir("run/mods/AdventureQuests").asFile
    val target = project(":mods:adventurequests").file("src/main/resources")
    dependsOn(":mods:adventurequests:updatePluginManifest")
    mustRunAfter("stageAllModAssets")
    // rmdir without /s only drops a junction or an empty folder, never the files behind it
    commandLine("cmd", "/c", "(if exist \"$link\" rmdir \"$link\") && mklink /J \"$link\" \"$target\"")
}

tasks.matching { it.name == "runAllMods" }.configureEach {
    dependsOn(linkAdventureQuests)
}
// The server needs the game's Assets.zip, which CI does not have: run this locally after a codec change and
// commit the result in the private author skill clone. Only our schemas are kept, with the shared definitions they reference.
val assetSchemaDir = layout.projectDirectory.dir("agents/openquests-author/skills/openquests-author/schemas")
val generateAssetSchemas by tasks.registering(JavaExec::class) {
    group = "hytale"
    description = "Writes the JSON schemas of the OpenQuests and OpenDialogues assets."
    // runAllMods replaces its args on exec, so this borrows its setup instead of reusing the task
    val run = tasks.named<com.azuredoom.gradle.hytale.RunAllModsTask>("runAllMods").get()
    dependsOn(run.dependsOn)
    classpath = run.classpath
    mainClass = run.mainClass
    jvmArgs = run.jvmArgs
    workingDir = run.runDirectory.get().asFile
    val raw = layout.buildDirectory.dir("asset-schemas").get().asFile
    argumentProviders.add(CommandLineArgumentProvider {
        listOf("--assets=" + run.fallbackAssetsZip.get().asFile.absolutePath, "--bare", "--disable-sentry", "--generate-asset-schema", raw.absolutePath)
    })
    // The author skill documents the bridge quest types too: a run without them would drop them silently.
    val withBridges = withMmoSkillTree && withLivingWorldQuests
    doFirst {
        if (!withBridges) throw GradleException("Run with -PwithMmoSkillTree -PwithLivingWorldQuests to keep the bridge types.")
        raw.deleteRecursively()
    }
    doLast {
        val slurper = groovy.json.JsonSlurper()
        val source = raw.resolve("Schema")
        @Suppress("UNCHECKED_CAST")
        val definitions = (slurper.parse(source.resolve("common.json")) as Map<String, Any?>)["definitions"] as Map<String, Any?>
        val kept = sortedMapOf<String, Any?>()
        val files = source.listFiles { file -> file.name.startsWith("Open") }!!.map { it.name }.toMutableSet()
        val pending = ArrayDeque(files)
        fun walk(node: Any?) {
            when (node) {
                is Map<*, *> -> node.forEach { (key, value) ->
                    if (key == "\$ref" && value is String) {
                        val file = value.substringBefore("#")
                        val name = value.substringAfter("#/definitions/", "")
                        if (name.isNotEmpty()) {
                            if (kept.put(name, definitions[name]) == null) walk(definitions[name])
                        } else if (file.isNotEmpty() && files.add(file)) pending.add(file)
                    } else walk(value)
                }
                is List<*> -> node.forEach(::walk)
            }
        }
        val target = assetSchemaDir.asFile
        target.deleteRecursively()
        target.mkdirs()
        while (pending.isNotEmpty()) {
            val file = source.resolve(pending.removeFirst())
            walk(slurper.parse(file))
            file.copyTo(target.resolve(file.name))
        }
        target.resolve("common.json").writeText(groovy.json.JsonOutput.prettyPrint(groovy.json.JsonOutput.toJson(mapOf("definitions" to kept))) + "\n")
    }
}

// The author skill lives in a private repo cloned at agents/openquests-author; it carries its own copy of these documents.
val authorDocsDir = layout.projectDirectory.dir("agents/openquests-author/skills/openquests-author/docs")
val authorDocs = mapOf(
    layout.projectDirectory.file("docs/reference.md").asFile to authorDocsDir.file("openquests.md").asFile,
    layout.projectDirectory.file("dialogues/README.md").asFile to authorDocsDir.file("opendialogues.md").asFile,
)

val syncAuthorDocs by tasks.registering(Copy::class) {
    group = "documentation"
    into(authorDocsDir)
    authorDocs.forEach { (source, copy) ->
        from(source) { rename { copy.name } }
    }
}

val checkAuthorDocs by tasks.registering {
    group = "verification"
    mustRunAfter(syncAuthorDocs)
    val docs = authorDocs
    inputs.files(docs.keys, docs.values)
    val marker = layout.buildDirectory.file("checks/author-docs.txt")
    outputs.file(marker)
    doLast {
        docs.forEach { (source, copy) ->
            if (!copy.isFile || !source.readBytes().contentEquals(copy.readBytes())) {
                throw GradleException("${copy.name} is missing or out of date. Run ./gradlew syncAuthorDocs.")
            }
        }
        marker.get().asFile.apply {
            parentFile.mkdirs()
            writeText("Verified\n")
        }
    }
}

// Absent on CI and in public clones, so its checks and zip only run where the private clone exists
val hasAuthorSkill = layout.projectDirectory.dir("agents/openquests-author").asFile.isDirectory
if (hasAuthorSkill) tasks.check { dependsOn(checkAuthorDocs) }

// The skill folder alone, for agents that install a skill from a zip (claude.ai) rather than from the marketplace.
val authorPlugin = layout.projectDirectory.dir("agents/openquests-author")
val zipAuthorSkill by tasks.registering(Zip::class) {
    group = "distribution"
    val version = (groovy.json.JsonSlurper().parse(authorPlugin.file(".claude-plugin/plugin.json").asFile) as Map<*, *>)["version"]
    archiveFileName = "openquests-author-$version.zip"
    destinationDirectory = layout.buildDirectory.dir("distributions")
    from(authorPlugin.dir("skills")) { exclude("**/node_modules/**") }
}

if (hasAuthorSkill) tasks.assemble { dependsOn(zipAuthorSkill) }
