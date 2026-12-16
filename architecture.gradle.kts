import org.gradle.api.artifacts.ProjectDependency

// ADR-008. The application assembles both implementations and ports.
// The only allowed direction between lower layers is data -> domain.
val expectedEdges = mapOf(
    ":app" to setOf(":data", ":domain"),
    ":data" to setOf(":domain"),
    ":domain" to emptySet(),
)

val checkArchitecture = tasks.register("checkArchitecture") {
    group = "verification"
    description = "Checks project dependencies and imports in the domain, data and UI layers."
}

check(subprojects.map { it.path }.toSet() == expectedEdges.keys) {
    "Update the module graph in architecture.gradle.kts when adding or removing modules."
}

subprojects {
    val module = path
    val expected = expectedEdges.getValue(module)
    val mainSources = fileTree("src/main") { include("**/*.kt", "**/*.java") }

    // Both command line builds and Android Studio Run go through preBuild.
    tasks.matching { it.name == "preBuild" || it.name == "check" }.configureEach {
        dependsOn(checkArchitecture)
    }

    afterEvaluate {
        // Inspect the declared dependencies without resolving or downloading artifacts.
        val dependencies = configurations
            .filter { it.isCanBeDeclared && !it.name.contains("test", ignoreCase = true) }
            .flatMap { it.dependencies }
        val actual = dependencies.filterIsInstance<ProjectDependency>()
            .map { it.path }.filter { it != module }.toSortedSet()
        val jvm = plugins.hasPlugin("org.jetbrains.kotlin.jvm")
        val libraries = dependencies.mapNotNull { it.group }.toSet()
        checkArchitecture.configure {
            inputs.files(mainSources).withPathSensitivity(PathSensitivity.RELATIVE)
            doLast {
                check(actual == expected) {
                    "$module dependencies: expected $expected, found $actual"
                }
                if (module == ":domain") {
                    check(jvm) { ":domain must be a Kotlin/JVM module" }
                    val forbidden = libraries.filter {
                        it.startsWith("androidx.") || it.startsWith("com.android.") || it == "org.json"
                    }
                    check(forbidden.isEmpty()) { "Platform libraries in :domain: $forbidden" }
                }

                val base = "ru.course.cityservices"
                val adapters = listOf(
                    "$base.data", "android.database", "android.content.SharedPreferences",
                    "androidx.room", "androidx.datastore", "org.json", "retrofit2", "okhttp3",
                )
                val problems = mutableListOf<String>()
                val imported = Regex("""^\s*import\s+([\w.*]+)""")
                val uiPackage = Regex("""(?m)^\s*package\s+ru\.course\.cityservices\.(ui|state)\b""")
                for (file in mainSources) {
                    val code = file.readText()
                    val ui = uiPackage.containsMatchIn(code) || "@Composable" in code ||
                        file.nameWithoutExtension.endsWith("ViewModel") ||
                        file.nameWithoutExtension.endsWith("Activity")
                    code.lineSequence().forEachIndexed { index, line ->
                        val name = imported.find(line)?.groupValues?.get(1) ?: return@forEachIndexed
                        fun under(prefix: String) = name == prefix || name.startsWith("$prefix.")
                        val invalid = when (module) {
                            ":domain" -> under("android") || under("androidx") || under("org.json") ||
                                (under(base) && !under("$base.domain"))
                            ":data" -> under(base) && !under("$base.domain") && !under("$base.data")
                            else -> ui && adapters.any { under(it) }
                        }
                        if (invalid) problems.add("${file.name}:${index + 1} -> $name")
                    }
                }
                check(problems.isEmpty()) { "Invalid imports in $module:\n" + problems.joinToString("\n") }
                logger.lifecycle("Architecture: $module -> $actual")
            }
        }
    }
}
