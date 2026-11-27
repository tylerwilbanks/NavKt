plugins {
    kotlin("jvm") version "2.4.21"
    `java-library`
    `maven-publish`
}

group = "com.minutesock"
version = "0.3.0"

repositories { mavenCentral() }
kotlin { jvmToolchain(17) }
java { withSourcesJar() }

dependencies {
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    testImplementation(kotlin("test-junit"))
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = "kotlin-nav"
            from(components["java"])
            pom {
                name.set("KotlinNav")
                description.set("Engine-independent Kotlin/JVM navigation, typed destinations, and back-stack state")
            }
        }
    }
}

tasks.withType<org.gradle.api.publish.maven.tasks.PublishToMavenLocal>().configureEach {
    dependsOn(tasks.named("check"))
}
