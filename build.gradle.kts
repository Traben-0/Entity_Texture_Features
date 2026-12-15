
//import gg.essential.gradle.multiversion.StripReferencesTransform.Companion.registerStripReferencesAttribute
import gg.essential.gradle.util.*
//import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    // If you're using Kotlin, it needs to be applied before the multi-version plugin
    //kotlin("jvm")

    // Apply the multi-version plugin, this does all the configuration necessary for the preprocessor to
    // work. In particular it also applies `com.replaymod.preprocess`.
    // In addition it primarily also provides a `platform` extension which you can use in this build script
    // to get the version and mod loader of the current project.
    id("gg.essential.multi-version")
    // If you do not care too much about the details, you can just apply essential-gradle-toolkits' defaults for
    // Minecraft, fabric-loader, forge, mappings, etc. versions.
    // You can also overwrite some of these if need be. See the `gg.essential.defaults.loom` README section.
    // Otherwise you'll need to configure those as usual for (architectury) loom.
    id("gg.essential.defaults")

    id("me.modmuss50.mod-publish-plugin") version "2.0.0-beta.1"
}

//tasks.compileKotlin.setJvmDefault("all")
//tasks.withType<KotlinCompile> {
//    kotlinOptions {
//        languageVersion = "1.9"
//        apiVersion = "1.9"
//    }
//}

repositories {
    mavenCentral()
    maven("https://api.modrinth.com/maven")
    maven("https://mvnrepository.com/artifact/com.demonwav.mcdev/annotations")
    maven("https://maven.terraformersmc.com/")
    maven("https://oss.sonatype.org/content/repositories/snapshots/")

    // Entity Data Features API
    mavenLocal()
}

val mcVersion = platform.mcVersion
val modVersion = properties["mod_version"].toString()

base.archivesName.set("entity_texture_features-$modVersion-${project.name}")

val manuallyAccessTransform = mcVersion >= 26_00_00 && platform.isForgeLike
val accessWidener = "entity_texture_features_" + when {
    mcVersion >= 26_04_00 -> 17
    mcVersion >= 26_03_00 -> 16
    mcVersion >= 26_02_00 -> 15
    mcVersion >= 26_01_00 -> 14
    mcVersion >= 1_21_11 -> 13
    mcVersion >= 1_21_09 -> 12
    mcVersion >= 1_21_06 -> 11
    mcVersion >= 1_21_05 -> 10
    mcVersion >= 1_21_04 -> 9
    mcVersion >= 1_21_02 -> 8
    mcVersion >= 1_21_00 -> 7
    mcVersion >= 1_20_06 -> 6
    mcVersion >= 1_20_04 -> 5
    mcVersion >= 1_20_02 -> 4
    mcVersion >= 1_20_01 -> 3
    else -> throw IllegalStateException("Unsupported version: $mcVersion")
} + ".accesswidener"

//val common = registerStripReferencesAttribute("common") {
//    excludes.add("net.minecraft")
//}

dependencies {
    // optional Entity Data Features (EDF) connection, pure Java API shared by every MC version and loader,
    // only referenced from traben.entity_texture_features.compat.edf.EDFBridge, EDF is never required at runtime
    compileOnly("traben.entity_data_features:entity_data_features-api:0.1.0")

    // If you are depending on a multi-version library following the same scheme as the Essential libraries (that is
    // e.g. `elementa-1.8.9-forge`), you can `toString` `platform` directly to get the respective artifact id.
//    api("gg.essential:elementa:710")


    // universalcraft neoforge is just forge currently
//    val ucVer =
//        if(platform.isNeoForge) platform.toString().replace("neo","")
//        else platform.toString()
//
//    compileOnly("gg.essential:universalcraft-$ucVer:415"){
//        // Setting the attribute to `true` will cause the transformer to apply to this specific artifact
//        attributes { attribute(common, true) }
//    }
//    compileOnly("gg.essential:elementa:710"){
//        attributes { attribute(common, true) }
//    }
//    compileOnly("gg.essential:vigilance:306"){
//        attributes { attribute(common, true) }
//        exclude(group = "gg.essential", module = "elementa")
//    }
//
//    implementation(include("gg.essential:elementa:710")!!)
//    implementation(include("gg.essential:universalcraft-$ucVer:415")!!)
//    implementation(include("gg.essential:vigilance:306")!!)

    //region MOD DEPENDENCIES

    fun modImpl(modPrefix: String, vararg versions: Pair<Int, String?>): Boolean {
        for ((versionMC, versionMod) in versions) {
            if (platform.mcVersion >= versionMC) {
                return if (versionMod != null) {
                    modImplementation("$modPrefix$versionMod") {
                        exclude("net.fabricmc.fabric-api")
                        isTransitive = true
                    }
                    true
                } else false
            }
        }
        return false
    }

    fun ver(fabric: String?, forge: String?, neoforge: String?): String? = when {
        platform.isFabric -> fabric
        platform.isForge -> forge
        else -> neoforge
    }

    infix fun String.setVar(enabled: Boolean) = preprocess.vars.put(this, if (enabled) 1 else 0)

    "3DSKINLAYERS" setVar modImpl("maven.modrinth:3dskinlayers:",
        26_02_00 to null, // TODO
        26_01_00 to ver("8kxiY3G1", null, null),
        1_21_02 to ver("R1cL8Kvt", "lmgrljtK",  "9V8JcyMQ"),
        1_21_00 to ver("hRPGTUwZ", "Gx8v5lo4",  "vj8UV3SS"),
        1_20_06 to ver("SrazSQ8a", "CKyYI9pm",  "eSgdmwEr"),
        1_20_04 to ver("S8ohsEt5", "P8ppz86H",  "iGfIHEs9"),
        1_20_02 to ver("v304JX3s", "TRLBDG9K",  "Dit2LPbk"),
        1_20_00 to ver("aiPCdDJa", "sG8E1YEw", null),
        )

    "SODIUM" setVar (
            modImpl("maven.modrinth:sodium:",
                26_03_00 to ver("tFcTKXDx", null, "2R9btaY6"),
                26_02_00 to ver("3QgJXuSK", null, "5dWEDeL4"),
                26_01_00 to ver("1rha2U1D", null, "I6y5LD6f"),
                1_21_09 to ver("fVbw1C7i", null,  "dfyNHRhw"),
                1_21_05 to ver("fVbw1C7i", null,  "dfyNHRhw"),
                1_21_04 to ver("c3YkZvne", null,  "XgEfENfn"),
                1_21_03 to ver("rLBgU2jc", null,  "M0CXIL7c"),
                1_21_00 to ver("u1OEbNKx", null,  "Pb3OXVqC"),
                1_20_06 to ver("OwLQelEI", null,  null),
                1_20_04 to ver("4GyXKCLd", null,  null),
                1_20_02 to ver("pmgeU5yX", null,  null),
                1_20_00 to ver("ygf8cVZg", null,  null),
            ) or modImpl("maven.modrinth:embeddium:", // forge sodium port
                1_20_02 to null,
                1_20_00 to ver(null, "UTbfe5d1", null),
            )
        )

    "IRIS" setVar (
            modImpl("maven.modrinth:iris:",
                26_03_00 to ver("vTN4NRGW", null, "Ag5S66CF"),
                26_02_00 to ver("3uIIps8q", null, "1.11.2+26.2-neoforge"),
                26_01_00 to ver("MwcLS51S", null, "YEGDGnJM"),
                //1_21_11 to ver("TSXvi2yD", null,  "t3ruzodq"), //"k9tHcfnb"), //todo why does this break
                1_21_06 to ver("l77DAK6U", null,  "t3ruzodq"), //"xA5cxBvz"), // same here
                1_21_05 to ver("U6evbjd0", null,  "t3ruzodq"), //"KAopiPos"),
                1_21_00 to ver("zsoi0dso", null,  "t3ruzodq"),
                1_20_06 to ver("1bvcmYOc", null,  null),
                1_20_04 to ver("hq98tuSS", null,  null),
                1_20_02 to ver("Cjwm9s3i", null,  null),
                1_20_00 to ver("s5eFLITc", null,  null),
            ) or modImpl("maven.modrinth:oculus:", // forge iris port
                1_20_02 to null,
                1_20_00 to ver(null, "iQ1SwGc3", null),
            )
        )

    "IMMEDIATELYFAST" setVar modImpl("maven.modrinth:immediatelyfast:",
        26_02_00 to null, // TODO
        26_01_00 to ver("lRuSLf0Y", null, "KibcXkbk"),
        1_21_06 to ver("9JPEk4KN", null, "d8kpGqVx"),
        1_21_05 to ver("kcSoZlE9", null, "43iGBJDV"),
        1_21_00 to ver("giRXGeHH", "yPO020MY", "mWsZ4opk"),
        1_20_06 to ver("ISvVqTAo", "w5Vr5Pxu", "J1qWHyyO"),
        1_20_00 to ver("zJD8Yaa3", "ShWk0wN3", "CiZKgtZH"),
        )

    if (platform.isFabric) {
        modImpl("maven.modrinth:modmenu:",
            26_03_00 to "xckkBHD5",
            26_02_00 to "TLnEHUyx",
            26_01_00 to "XIDyVLo7",
            1_21_05 to "R7uVB42W",
            1_21_02 to "PcJvQYqu",
            1_21_00 to "9FL4cmP7",
            1_20_06 to "mtTzRMV2",
            1_20_04 to "sjtVVlsA",
            1_20_02 to "TwfjidT5",
            1_20_00 to "RTFDnTKf",
        )
    }

    //endregion

    if (platform.isNeoForge && mcVersion < 12002) { // NeoForge 20.2.84+ added it themselves
        include("io.github.llamalad7:mixinextras-neoforge:0.4.1:slim")
    }
    if (platform.isForge) {
        compileOnly(annotationProcessor("io.github.llamalad7:mixinextras-common:0.4.1")!!)
        implementation(include("io.github.llamalad7:mixinextras-forge:0.4.1")!!)
    }

    implementation("com.demonwav.mcdev:annotations:2.1.0")

}

tasks.processResources {
    // Expansions are already set up for `version` (or `file.jarVersion`) and `mcVersionStr`.
    // You do not need to set those up manually.
}

loom {
    // If you need to use a tweaker on legacy (1.12.2 and below) forge:
//    if (platform.isLegacyForge) {
//        launchConfigs.named("client") {
//            arg("--tweakClass", "gg.essential.loader.stage0.EssentialSetupTweaker")
//            // And maybe a core mod?
//            property("fml.coreMods.load", "com.example.asm.CoreMod")
//        }
//    }
//    // Mixin on forge? (for legacy forge you will still need to register a tweaker to set up mixin)


    accessWidenerPath = project.parent!!.file("src/main/resources/$accessWidener")
    if (isForge) {
        forge {
            mixinConfig("entity_texture_features.mixins.json")
            // And maybe an access transformer?
            // Though try to avoid these, cause they are not automatically translated to Fabric's access widener
            //accessTransformer(project.parent!!.file("src/main/resources/entity_texture_features.access"))
            convertAccessWideners = true

        }
    }
//    if (isNeoForge) {
//        neoForge { }
//    }
}

loom.noServerRunConfigs()

if (mcVersion >= 26_04_00) {
    // 26.4-rc-2 ships LWJGL "3.4.3-mojang", which loom 1.15.53 can't parse when checking if LWJGL needs upgrading.
    // LWJGL 3.4.3 needs no upgrade, so skip that processor. Remove once loom handles the version suffix.
    (loom as net.fabricmc.loom.LoomGradleExtension).libraryProcessors.set(
        net.fabricmc.loom.configuration.providers.minecraft.library.LibraryProcessorManager.DEFAULT_LIBRARY_PROCESSORS.map { factory ->
            net.fabricmc.loom.configuration.providers.minecraft.library.LibraryProcessorManager.LibraryProcessorFactory { platform, context ->
                val processor = factory.apply(platform, context)
                if (processor is net.fabricmc.loom.configuration.providers.minecraft.library.processors.LWJGL3UpgradeLibraryProcessor) {
                    object : net.fabricmc.loom.configuration.providers.minecraft.library.LibraryProcessor(platform, context) {
                        override fun getApplicationResult() = ApplicationResult.DONT_APPLY
                    }
                } else processor
            }
        }
    )
}

if (platform.isUnobfuscated) {
    tasks.jar {
        if (platform.isForge) {
            // architectury loom only adds this during remapJar, which unobfuscated versions skip
            manifest.attributes("MixinConfigs" to "entity_texture_features.mixins.json")
        }
    }
} else {
    tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar") {
        injectAccessWidener = true
        if (!platform.isFabric) atAccessWideners.add(accessWidener)
    }
}

tasks.processResources {
    inputs.property("project_version", modVersion)
    filesMatching("fabric.mod.json") {
        expand(mapOf(
            "version" to modVersion,
            "access" to accessWidener
        ))
    }
    filesMatching("META-INF/mods.toml") {
        if (platform.isNeoForge || platform.isFabric) {
            exclude()
        } else {
            expand(mapOf("version" to modVersion))
        }
    }
    filesMatching("META-INF/neoforge.mods.toml") {
        if (platform.isFabric || platform.isForge) {
            exclude()
        } else {
            expand(mapOf("version" to modVersion))
            if (platform.isNeoForge && platform.mcVersion < 12005) {
                // NeoForge still uses the old mods.toml name until 1.20.5
                name = "mods.toml"
            }
        }
    }
    filesMatching("entity_texture_features_*.accesswidener") {
        if (this.name != accessWidener || manuallyAccessTransform) this.exclude()
    }
}

tasks.register<Copy>("buildBulkJars") {
    dependsOn(tasks.build)

    from(layout.buildDirectory.dir("libs").get())
    into("${rootDir}\\jars")
    delete(layout.buildDirectory.dir("libs").get())
}

private val versionRangeMap: Map<String, Array<String>> = mapOf(
    "26.1"   to arrayOf("26.1", "26.1.1", "26.1.2"),
    "1.21.9" to arrayOf("1.21.9", "1.21.10"),
    "1.21.6" to arrayOf("1.21.6", "1.21.7", "1.21.8"),
    "1.21.3" to arrayOf("1.21.3", "1.21.2"),
    "1.21"   to arrayOf("1.21", "1.21.1"),
    "1.20.1" to arrayOf("1.20.1", "1.20")
)

private val String.versionRange: Array<String>
    get() = versionRangeMap[this] ?: arrayOf(this)

private fun changelog(): String? {
    val lines = rootProject.rootDir.resolve("CHANGELOG.MD").readText(Charsets.UTF_8).lines()
    val sb = StringBuilder()
    var inside = false

    for (rawLine in lines) {
        val line = rawLine.trim()
        if (line.startsWith("[")) {
            if (line == "[$modVersion]") {
                inside = true
                continue
            } else if (inside) {
                // we've reached the next header after the section we wanted
                break
            } else {
                // if first header wasn't the requested one
                break
            }
        }
        if (inside && line.isNotBlank()) {
            sb.append(line).append("\n")
        }
    }

    if (sb.isEmpty()) null

    return sb.toString()
}

publishMods {
//    dryRun.set(mcVersion > 26_03_00)

    val changes = changelog()
    if (changes == null) {
        println("No changelog entry found at top, assuming development build")
        return@publishMods
    }

    // https://modmuss50.github.io/mod-publish-plugin/
    file.set(
        (if (platform.isUnobfuscated) tasks.jar
        else tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar"))
            .get().archiveFile
    )
    changelog.set(changes)
    type.set(STABLE)
    val ver = "$modVersion-${platform.loaderStr}-${platform.mcVersionStr}"
    version.set(ver)
    when {
        platform.isFabric -> {
            modLoaders.add("fabric")
            modLoaders.add("quilt")
        }
        platform.isForge -> {
            modLoaders.add("forge")
        }
        platform.isNeoForge -> {
            modLoaders.add("neoforge")
        }
        else -> {
            throw UnsupportedOperationException()
        }
    }

    displayName.set(ver)

    curseforge {
        projectId.set("568563")
        accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
        minecraftVersions.addAll(*platform.mcVersionStr.versionRange)
        clientRequired.set(true)
    }
    modrinth {
        projectId.set("BVzZfTc1")
        accessToken.set(providers.environmentVariable("MODRINTH_TOKEN"))
        minecraftVersions.addAll(*platform.mcVersionStr.versionRange)
    }
}

//region 26.1+ NEO/FORGE ACCESS TRANSFORMER GENERATION

val generateAt by tasks.registering {
    val inputAw = rootDir.resolve("src/main/resources/$accessWidener")
    val outputDir = layout.buildDirectory.dir("generated/at")
    val outFile = outputDir.get().file("META-INF/accesstransformer.cfg").asFile
    outFile.delete() // Old file breaks build otherwise

    inputs.file(inputAw)
    outputs.dir(outputDir)

    if (manuallyAccessTransform) doLast {
        val lines = inputAw.absoluteFile.readLines()
        val entries = parseAw(lines)
        val atLines = awToAt(entries)

        outFile.parentFile.mkdirs()
        outFile.writeText(atLines.joinToString("\n"))
    }
}

sourceSets {
    if (manuallyAccessTransform) named("main") {
        resources.srcDir(generateAt)
    }
}

data class AwEntry(
    val type: Type,
    val owner: String,
    val name: String?,
    val desc: String?,
    val access: Access
) {
    enum class Type { CLASS, METHOD, FIELD }
    enum class Access { ACCESSIBLE, EXTENDABLE, MUTABLE }
}

fun parseAw(lines: List<String>): List<AwEntry> {
    return lines
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("accessWidener") }
        .map { line ->
            val parts = line.split(" ")
            val access = when (parts[0]) {
                "accessible" -> AwEntry.Access.ACCESSIBLE
                "extendable" -> AwEntry.Access.EXTENDABLE
                "mutable" -> AwEntry.Access.MUTABLE
                else -> error("Unknown access: ${parts[0]}")
            }

            when (parts[1]) {
                "class" -> AwEntry(
                    AwEntry.Type.CLASS,
                    parts[2],
                    null,
                    null,
                    access
                )
                "method" -> AwEntry(
                    AwEntry.Type.METHOD,
                    parts[2],
                    parts[3],
                    parts[4],
                    access
                )
                "field" -> AwEntry(
                    AwEntry.Type.FIELD,
                    parts[2],
                    parts[3],
                    parts[4],
                    access
                )
                else -> error("Unknown type: ${parts[1]}")
            }
        }
}

fun awToAt(entries: List<AwEntry>): List<String> {
    return entries.mapNotNull { e ->
        val owner = e.owner.replace('/', '.')

        val prefix = when (e.access) {
            AwEntry.Access.ACCESSIBLE -> "public"
            AwEntry.Access.EXTENDABLE -> "public-f"
            AwEntry.Access.MUTABLE -> "public-f"
        }

        when (e.type) {
            AwEntry.Type.CLASS -> "$prefix $owner"
            AwEntry.Type.METHOD -> "$prefix $owner ${e.name}${e.desc}"
            AwEntry.Type.FIELD -> "$prefix $owner ${e.name}"
        }
    }
}
//endregion

//region UNIT TESTS

/// Tests initially generated by Claude Opus 5.5, because who wants to do that manually

// The tests in src/unitTest are version independent, so the `unitTest` source set only exists for the main version
// (1.21.9-fabric, see versions/mainProject), whose sources need no preprocessing. Other versions never see the tests.
// They are not part of `build`/`check`, run them with: ./gradlew :1.21.9-fabric:unitTest
// The test environment stands in for Fabric Loader's directories, see ETFTestEnvironment
if (platform.isFabric && platform.mcVersion == 1_21_09) {
    val main = sourceSets.main.get()
    val unitTest = sourceSets.create("unitTest")
    unitTest.java.setSrcDirs(listOf(rootDir.resolve("src/unitTest/java")))
    unitTest.resources.setSrcDirs(listOf(rootDir.resolve("src/unitTest/resources")))
    // Loom puts Minecraft and the remapped mods on main's classpaths, so reuse those
    unitTest.compileClasspath += main.output + main.compileClasspath
    unitTest.runtimeClasspath += main.output + main.runtimeClasspath

    dependencies {
        "unitTestImplementation"(platform("org.junit:junit-bom:5.11.4"))
        "unitTestImplementation"("org.junit.jupiter:junit-jupiter")
        "unitTestRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.register<Test>("unitTest") {
        description = "Runs the version independent unit tests."
        group = "verification"
        testClassesDirs = unitTest.output.classesDirs
        classpath = unitTest.runtimeClasspath
        useJUnitPlatform()
    }
}
//endregion
