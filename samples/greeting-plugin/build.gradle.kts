plugins {
    id("java-gradle-plugin")
    id("maven-publish")
    id("xdl-gradle-plugin")
}
group = "com.example"
version = "1.0"
publishing {
    repositories {
        maven {
            name = "test"
            url = uri(layout.buildDirectory.dir("repo"))
        }
    }
}
repositories {
    mavenCentral()
}
testing {
    suites {
        named<JvmTestSuite>("test") {
            useJUnitJupiter()
        }
    }
}
val testBuilds = tasks.register<Sync>("testBuilds") {
    from("src/test/builds")
    into(layout.buildDirectory.dir("test-builds"))
}
tasks.test {
    dependsOn("publishAllPublicationsToTestRepository")
    inputs.files(testBuilds)
        .withPropertyName("testBuilds")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
