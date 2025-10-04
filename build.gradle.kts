plugins {
    id("java") apply true
}

allprojects {
    group = "com.example.dupenames"
    version = "1.0.0"

    repositories {
        mavenCentral()
        maven { url = uri("https://repo.papermc.io/repository/maven-public/") }
        maven { url = uri("https://repo.spongepowered.org/maven") }
        maven { url = uri("https://oss.sonatype.org/content/repositories/snapshots/") }
        maven {
            name = "papermc"
            url = uri("https://repo.papermc.io/repository/maven-public/")
        }
    }
}

subprojects {
    apply(plugin = "java")

    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
        withSourcesJar()
    }

    tasks.withType(JavaCompile::class.java) {
        options.encoding = "UTF-8"
        options.release.set(21)
    }
}
