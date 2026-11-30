plugins {
    id("com.azuredoom.hytale-tools")
}

group = project.property("group").toString()

// Its own key: the release sets OpenQuests' version with -Pversion, which would override a plain `version` here
version = property("livingworldevents_version").toString()

hytaleTools {
    javaVersion = property("java_version").toString().toInt()
    hytaleVersion = property("hytale_version").toString()
    manifestServerVersion = property("manifestServerVersion").toString()
    manifestGroup = property("manifest_group").toString()
    modId = property("mod_id").toString()
    modDescription = property("mod_description").toString()
    modUrl = property("mod_url").toString()
    mainClass = property("main_class").toString()
    modCredits = property("mod_author").toString()
    manifestDependencies = property("manifest_dependencies").toString()
    manifestOptionalDependencies = property("manifest_opt_dependencies").toString()
    curseforgeId = property("curseforgeID").toString()
    disabledByDefault = property("disabled_by_default").toString().toBoolean()
    includesPack = property("includes_pack").toString().toBoolean()
    patchline = property("patchline").toString()
    injectServerJavadocsIntoSources = property("injectServerJavadocsIntoSources").toString().toBoolean()
    generateAssetsBinary = property("generateAssetsBinary").toString().toBoolean()
}

repositories {
    mavenCentral()
}

val livingWorldEvents = "curse.maven:living-world-events-1761204:${property("lwe_dev_file")}"

dependencies {
    compileOnly(project(":quests:core"))
    compileOnly(project(":quests:extension"))
    compileOnly(project(":dialogues"))
    compileOnly(livingWorldEvents)
    // On the dev server classpath, where the workspace plugin is loaded, rather than in run/mods
    vineImplementation(livingWorldEvents)

    testImplementation(project(":quests:core"))
    testImplementation(project(":quests:extension"))
    testImplementation(project(":dialogues"))
    testImplementation(livingWorldEvents)
    testImplementation(files(configurations.named("vineServerJar")))
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    systemProperty("java.util.logging.manager", "com.hypixel.hytale.logger.backend.HytaleLogManager")
}

tasks.named<Jar>("jar") {
    archiveBaseName.set(project.property("mod_id").toString())
    archiveVersion.set(project.version.toString())
}

// An older run staged the jar in run/mods, where it would load twice beside the classpath copy.
val devModsDirectory = rootProject.layout.projectDirectory.dir("run/mods")

val unstageDevMods by tasks.registering(Delete::class) {
    delete(provider { devModsDirectory.asFile.listFiles { file -> file.name.startsWith("living-world-events-1761204-") }.orEmpty() })
}

rootProject.tasks.matching { it.name == "runAllMods" }.configureEach {
    dependsOn(unstageDevMods)
}
