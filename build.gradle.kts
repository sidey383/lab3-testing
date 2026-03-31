plugins {
    id("java")
    id("application")
    id("com.gradleup.shadow") version "9.3.1"
}

group = "ru.itmo"
version = "1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(11)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.javassist:javassist:3.30.2-GA")
}

tasks.jar {
    manifest {
        attributes(
            "Premain-Class" to "ru.itmo.profiler.ProfilingAgent",
            "Agent-Class" to "ru.itmo.profiler.ProfilingAgent",
            "Can-Redefine-Classes" to true,
            "Can-Retransform-Classes" to true,
            "Can-Set-Native-Method-Prefix" to true,
            "Implementation-Title" to project.name,
            "Implementation-Version" to project.version,
            "Implementation-Vendor" to "Profiling Team"
        )
    }
}

