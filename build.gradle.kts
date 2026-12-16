plugins {
    id("com.android.application") version "9.0.0" apply false
    id("com.android.library") version "9.0.0" apply false
    kotlin("jvm") version "2.2.10" apply false
    kotlin("plugin.compose") version "2.2.10" apply false
    id("com.google.devtools.ksp") version "2.3.4" apply false
}

// На Windows java.exe читает файлы аргументов Gradle Test в системной кодировке.
// Убираем кириллицу из пути к .class и упакованным ресурсам на таких машинах.
if (File.separatorChar == '\\' && rootDir.path.any { it.code > 127 }) {
    val key = rootDir.absolutePath.hashCode().toUInt().toString(16)
    subprojects {
        layout.buildDirectory.set(gradle.gradleUserHomeDir.resolve("city-services-build/$key/$name"))
    }
}

apply(from = "architecture.gradle.kts")
