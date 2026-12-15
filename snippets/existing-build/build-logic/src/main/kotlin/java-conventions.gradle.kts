plugins {
    `java-library`
}

group = "com.example"

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
}

tasks.jar {
    manifest {
        attributes("Implementation-Title" to project.name)
    }
}
