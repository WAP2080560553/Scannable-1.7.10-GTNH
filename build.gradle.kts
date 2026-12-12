plugins {
    id("java-library")
    id("eclipse")
    id("com.gtnewhorizons.retrofuturagradle") version "2.0.6"
}

group = "li.cil.scannable"

// The mod version. Bumped by one patch digit for every change, so the release
// tag, the jar name and the GitHub release all agree.
version = providers.gradleProperty("modVersion").getOrElse("1.0.3-GTNH")

base {
    archivesName.set("scannable-1.7.10")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

minecraft {
    mcVersion.set("1.7.10")
    username.set("Developer")
    extraRunJvmArguments.add("-ea:li.cil.scannable")
}

repositories {
    maven {
        name = "CleanroomMC Maven"
        url = uri("https://maven.cleanroommc.com")
    }
    maven {
        name = "GTNH Maven"
        url = uri("https://nexus.gtnewhorizons.com/repository/public/")
    }
}

// --------------------------------------------------------------------------- //
// Optional integrations.
//
// The mod works without GregTech, CoFH Core and IC2: it detects them at runtime
// (see integration/*). They are only needed on the compile classpath, because
// the integration classes reference their types directly.
//
// Two sources are supported, and either can be used on its own:
//
//  1. A local GTNH instance, via -PgtnhModsDir=<path to the mods folder>. This
//     is what a developer normally uses and it is what keeps the compile
//     classpath identical to the runtime one.
//  2. Public Maven. GregTech and GTNHLib are published on the GTNH Nexus and
//     are resolved from there when the local jar is missing. CoFH Core and IC2
//     are *not* published to any public repository, so for those two the build
//     falls back to the compile-only stubs in stubs/ (see the note there).
//
// CI uses source 2, which is why a clean checkout builds with no local setup.
// --------------------------------------------------------------------------- //

val gtnhModsDir: String = providers.gradleProperty("gtnhModsDir").getOrElse("")

/** A compile-only dependency available either as a local jar or from Maven. */
class OptionalDependency(
    val localJarName: String,
    val mavenCoordinate: String?
)

val optionalDependencies = listOf(
    OptionalDependency("gregtech-5.09.54.277.jar", "com.github.GTNewHorizons:GT5-Unofficial:5.09.54.277"),
    OptionalDependency("gtnhlib-0.11.58.jar", "com.github.GTNewHorizons:GTNHLib:0.11.58"),
    OptionalDependency("CoFHCore-[1.7.10]3.1.4-329.jar", null),
    OptionalDependency("industrialcraft-2-2.2.828-experimental.jar", null)
)

val localOptionalJars = optionalDependencies.map { file("$gtnhModsDir/${it.localJarName}") }
val missingFromLocal = optionalDependencies.filterIndexed { index, _ ->
    !localOptionalJars[index].isFile
}

// CoFH Core and IC2 have no public artifact, so their stubs are compiled in
// whenever the real jar is not present locally.
//
// The stubs share main's source set - they need Minecraft on their compile
// classpath, which only main gets from the mod loader plugin - and are excluded
// from every jar instead. Packaging them would be actively harmful: a stub
// cofh.api.energy.IEnergyContainerItem in the mod jar would shadow the real
// class from CoFH Core at runtime.
val stubSourceDirs = buildList {
    if (missingFromLocal.any { it.localJarName.startsWith("CoFHCore") }) {
        add("stubs/cofh")
    }
    if (missingFromLocal.any { it.localJarName.startsWith("industrialcraft") }) {
        add("stubs/ic2")
    }
}

sourceSets.main {
    java {
        stubSourceDirs.forEach { srcDir(it) }
    }
}

dependencies {
    compileOnly(files(localOptionalJars.filter { it.isFile }))

    // Non-transitive on purpose: GT5-Unofficial's published POM declares a long
    // list of siblings hosted only on CurseMaven, which would make the build
    // depend on a third-party mirror for jars that are never actually needed
    // here. Only the GregTech classes this mod references are required.
    missingFromLocal
        .mapNotNull { it.mavenCoordinate }
        .forEach { compileOnly(it) { isTransitive = false } }
}

tasks.processResources.configure {
    val displayVersion = "1.7.10-" + project.version
    inputs.property("version", displayVersion)
    inputs.property("mcversion", "1.7.10")
    filesMatching("mcmod.info") {
        expand(mapOf("version" to displayVersion, "mcversion" to "1.7.10"))
    }
}

tasks.named<Jar>("jar").configure {
    manifest {
        attributes(
            mapOf(
                "Specification-Title" to "Scannable",
                "Specification-Vendor" to "MightyPirates",
                "Specification-Version" to project.version,
                "Implementation-Title" to project.name,
                "Implementation-Version" to project.version,
                "Implementation-Vendor" to "MightyPirates"
            )
        )
    }
}

// The stubs are compiled together with the mod but must never be packaged: a
// stub cofh.api.energy.IEnergyContainerItem inside the mod jar would shadow the
// real class from CoFH Core at runtime, and IC2 would break the same way. They
// exist only to satisfy javac on a machine without those mods. Every jar task
// (binary, dev, sources) drops them, and the main jar verifies it afterwards.
val stubPackages = stubSourceDirs.map { it.removePrefix("stubs/") }

tasks.withType<Jar>().configureEach {
    stubPackages.forEach { exclude("$it/**") }
}

tasks.named<Jar>("jar").configure {
    doLast {
        if (stubPackages.isEmpty()) {
            return@doLast
        }
        // Verify rather than assume, so a future refactor that drops the
        // excludes above fails the build instead of shipping broken classes.
        // An empty pattern set would match everything, hence the early return.
        val jarFile = archiveFile.get().asFile
        val leaked = stubPackages.flatMap { pkg ->
            zipTree(jarFile).matching { include("$pkg/**") }.files.map { it.path }
        }
        if (leaked.isNotEmpty()) {
            throw GradleException(
                "Stub classes reached the jar: $leaked. " +
                    "Stubs are compile-only and must not be packaged."
            )
        }
    }
}
