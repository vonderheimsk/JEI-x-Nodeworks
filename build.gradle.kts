plugins {
    id("java")
    id("net.neoforged.moddev") version "2.0.141"
}

fun prop(name: String): String = providers.gradleProperty(name).get()

val modId = prop("mod_id")
val mcVersion = prop("minecraft_version")

group = prop("mod_group_id")
version = prop("mod_version")

base {
    archivesName = modId
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.encoding = "UTF-8"
}

repositories {
    maven {
        name = "Jared (JEI)"
        url = uri("https://maven.blamejared.com/")
        content { includeGroup("mezz.jei") }
    }
    maven {
        name = "Modrinth (Nodeworks)"
        url = uri("https://api.modrinth.com/maven")
        content { includeGroup("maven.modrinth") }
    }
    maven {
        name = "KotlinForForge"
        url = uri("https://thedarkcolour.github.io/KotlinForForge/")
        content { includeGroup("thedarkcolour") }
    }
    mavenCentral()
}

neoForge {
    version = prop("neoforge_version")

    runs {
        register("client") {
            client()
        }
    }

    mods {
        register(modId) {
            sourceSet(sourceSets.main.get())
        }
    }
}

dependencies {
    compileOnly("mezz.jei:jei-$mcVersion-common-api:${prop("jei_version")}")
    compileOnly("mezz.jei:jei-$mcVersion-neoforge-api:${prop("jei_version")}")
    runtimeOnly("mezz.jei:jei-$mcVersion-neoforge:${prop("jei_version")}")

    compileOnly("maven.modrinth:nodeworks:${prop("nodeworks_version")}")
    runtimeOnly("maven.modrinth:nodeworks:${prop("nodeworks_version")}")

    runtimeOnly("thedarkcolour:kotlinforforge-neoforge:${prop("kotlinforforge_version")}")

    runtimeOnly("org.appliedenergistics:guideme:${prop("guideme_version")}")

    testImplementation(platform("org.junit:junit-bom:${prop("junit_version")}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.ow2.asm:asm:${prop("asm_version")}")
    testImplementation("org.ow2.asm:asm-tree:${prop("asm_version")}")
}

fun optionalProp(name: String): String? = providers.gradleProperty(name).orNull?.takeIf { it.isNotBlank() }

val compatNodeworks: Configuration by configurations.creating { isTransitive = false }
val compatJei: Configuration by configurations.creating { isTransitive = false }

dependencies {
    val nodeworksJar = optionalProp("compat_nodeworks_jar")
    if (nodeworksJar != null) {
        compatNodeworks(files(nodeworksJar))
    } else {
        compatNodeworks("maven.modrinth:nodeworks:${optionalProp("compat_nodeworks_version") ?: prop("nodeworks_version")}")
    }
    val jeiJar = optionalProp("compat_jei_jar")
    if (jeiJar != null) {
        compatJei(files(jeiJar))
    } else {
        compatJei("mezz.jei:jei-$mcVersion-neoforge:${optionalProp("compat_jei_version") ?: prop("jei_version")}")
    }
}

tasks.test {
    useJUnitPlatform()
    inputs.files(compatNodeworks, compatJei)
    val ownClasses = sourceSets.main.get().output
    val nodeworksFiles = compatNodeworks
    val jeiFiles = compatJei
    val nodeworksRange = prop("nodeworks_version_range")
    val jeiRange = prop("jei_version_range")
    doFirst {
        systemProperty("nodeworks_jei_integration.compat.nodeworks", nodeworksFiles.asPath)
        systemProperty("nodeworks_jei_integration.compat.jei", jeiFiles.asPath)
        systemProperty("nodeworks_jei_integration.compat.own", ownClasses.classesDirs.asPath)
        systemProperty("nodeworks_jei_integration.compat.resources", ownClasses.resourcesDir!!.absolutePath)
        systemProperty("nodeworks_jei_integration.compat.nodeworksRange", nodeworksRange)
        systemProperty("nodeworks_jei_integration.compat.jeiRange", jeiRange)
    }
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    outputs.upToDateWhen { false }
}

tasks.processResources {
    val replacements = mapOf(
        "mod_id" to modId,
        "mod_name" to prop("mod_name"),
        "mod_version" to version.toString(),
        "mod_license" to prop("mod_license"),
        "mod_authors" to prop("mod_authors"),
        "mod_description" to prop("mod_description"),
        "nodeworks_version_range" to prop("nodeworks_version_range"),
        "jei_version_range" to prop("jei_version_range"),
    )
    inputs.properties(replacements)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(replacements)
    }
}

tasks.jar {
    from("LICENSE") {
        rename { "LICENSE_$modId" }
    }
    manifest {
        attributes(
            "Specification-Title" to modId,
            "Specification-Vendor" to prop("mod_authors"),
            "Specification-Version" to "1",
            "Implementation-Title" to prop("mod_name"),
            "Implementation-Version" to version.toString(),
            "Implementation-Vendor" to prop("mod_authors"),
        )
    }
}
