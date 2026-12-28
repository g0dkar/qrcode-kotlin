plugins {
    kotlin("jvm")
}

// Pin the JVM target for both compileJava and compileKotlin so the example builds
// regardless of the JDK running Gradle (otherwise Java targets the host JDK while
// Kotlin clamps to the newest target its version supports, e.g. 23 on Kotlin 2.1.x).
// 17 matches the other examples (android, spring-web).
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation("io.github.g0dkar:qrcode-kotlin:4.5.0")
    implementation("org.jfree:org.jfree.svg:5.0.5")
}
