import gg.essential.gradle.util.*
import traben.modgradle.*

plugins {
    // Everything that this mod's build shares with my other mods: the preprocessor, Loom, access wideners, resources, unit
    // tests and publishing
    id("traben.mod")
}

repositories {
    mavenCentral()
    modrinth()
    maven("https://maven.terraformersmc.com/")

    // Entity Data Features API
    mavenLocal()
}

dependencies {
    // optional Entity Data Features (EDF) connection, pure Java API shared by every MC version and loader,
    // only referenced from traben.entity_texture_features.compat.edf.EDFBridge, EDF is never required at runtime
    compileOnly("traben.entity_data_features:entity_data_features-api:0.1.0")

    //region MOD DEPENDENCIES

    setVar("3DSKINLAYERS", modCompile("maven.modrinth:3dskinlayers:",
        26_02_00 to null, // TODO
        26_01_00 to ver("8kxiY3G1", null, null),
        1_21_02 to ver("R1cL8Kvt", "lmgrljtK",  "9V8JcyMQ"),
        1_21_00 to ver("hRPGTUwZ", "Gx8v5lo4",  "vj8UV3SS"),
        1_20_06 to ver("SrazSQ8a", "CKyYI9pm",  "eSgdmwEr"),
        1_20_04 to ver("S8ohsEt5", "P8ppz86H",  "iGfIHEs9"),
        1_20_02 to ver("v304JX3s", "TRLBDG9K",  "Dit2LPbk"),
        1_20_00 to ver("aiPCdDJa", "sG8E1YEw", null),
        ))

    setVar("SODIUM", modCompile("maven.modrinth:sodium:",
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
            ) or modCompile("maven.modrinth:embeddium:", // forge sodium port
                1_20_02 to null,
                1_20_00 to ver(null, "UTbfe5d1", null),
            ))

    setVar("IRIS", modCompile("maven.modrinth:iris:",
                26_03_00 to ver("vTN4NRGW", null, "Ag5S66CF"),
                26_02_00 to ver("3uIIps8q", null, "1.11.2+26.2-neoforge"),
                26_01_00 to ver("MwcLS51S", null, "YEGDGnJM"),
                1_21_11 to ver("TSXvi2yD", null,  "k9tHcfnb"),
                1_21_06 to ver("l77DAK6U", null,  "t3ruzodq"), //"xA5cxBvz"), // same here
                1_21_05 to ver("U6evbjd0", null,  "t3ruzodq"), //"KAopiPos"),
                1_21_00 to ver("zsoi0dso", null,  "t3ruzodq"),
                1_20_06 to ver("1bvcmYOc", null,  null),
                1_20_04 to ver("hq98tuSS", null,  null),
                1_20_02 to ver("Cjwm9s3i", null,  null),
                1_20_00 to ver("s5eFLITc", null,  null),
            ) or modCompile("maven.modrinth:oculus:", // forge iris port
                1_20_02 to null,
                1_20_00 to ver(null, "iQ1SwGc3", null),
            ))

    setVar("IMMEDIATELYFAST", modCompile("maven.modrinth:immediatelyfast:",
        26_02_00 to null, // TODO
        26_01_00 to ver("lRuSLf0Y", null, "KibcXkbk"),
        1_21_06 to ver("9JPEk4KN", null, "d8kpGqVx"),
        1_21_05 to ver("kcSoZlE9", null, "43iGBJDV"),
        1_21_00 to ver("giRXGeHH", "yPO020MY", "mWsZ4opk"),
        1_20_06 to ver("ISvVqTAo", "w5Vr5Pxu", "J1qWHyyO"),
        1_20_00 to ver("zJD8Yaa3", "ShWk0wN3", "CiZKgtZH"),
        ))

    if (platform.isFabric) {
        modCompile("maven.modrinth:modmenu:",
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

    mixinExtras()

    implementation("com.demonwav.mcdev:annotations:2.1.0")

}

loom.noServerRunConfigs()
