plugins {
    kotlin("jvm") version "1.9.23"
}

group = "live.lingting.subconverter"
version = "1.0-SNAPSHOT"

val profiles = project.properties["profiles"]?.toString()

if (profiles == "github") {
    println("run in github ci")
    repositories {
        mavenCentral()
    }
}

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:3.3.6"))
    implementation("com.fasterxml.jackson.core:jackson-core")
    implementation("com.fasterxml.jackson.core:jackson-databind")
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
    jvmToolchain(21)
}