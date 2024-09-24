plugins {
    kotlin("jvm") version "1.9.23"
}

group = "live.lingting.subconverter"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven {
        name = "oss-snapshots"
        url = uri("https://oss.sonatype.org/content/repositories/snapshots/")
    }
}

dependencies {
    implementation(platform("live.lingting.framework:lingting-dependencies:2024.01.24-Bata-2"))
    implementation("live.lingting.framework:lingting-core")
    implementation("live.lingting.framework:lingting-jackson")
    implementation("live.lingting.framework:lingting-http")
    implementation("org.yaml:snakeyaml")
    implementation("org.slf4j:slf4j-api")
    implementation("ch.qos.logback:logback-classic")
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        showStandardStreams = true
    }
    maxParallelForks = Runtime.getRuntime().availableProcessors() * 2
}

tasks.compileKotlin {
    incremental = true
}

kotlin {
    jvmToolchain(17)
}