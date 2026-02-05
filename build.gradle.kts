plugins {
    id("org.jetbrains.kotlin.jvm") version "2.0.21"
    id("application")
}

group = "com.jpradd"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.1")
    implementation("net.java.dev.jna:jna:5.14.0")
    implementation("net.java.dev.jna:jna-platform:5.14.0")

    testImplementation(kotlin("test"))
}

application {
    mainClass = "com.jpradd.ramtray.MainKt"
}

kotlin {
    jvmToolchain(17)
}

tasks.test {
    useJUnitPlatform()
}
