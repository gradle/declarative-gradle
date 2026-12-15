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
