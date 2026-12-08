import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Logique MRZ en Kotlin pur : aucune dépendance Android, tests rapides sur la JVM.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kover)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
    testLogging { events("failed"); showStandardStreams = false }
}

// La CI échoue si la couverture des lignes du cœur passe sous 90 %.
kover {
    reports {
        verify {
            rule { minBound(90) }
        }
    }
}
