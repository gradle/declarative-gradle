plugins {
    application
}

dependencies {
    implementation(project(":lib"))
}

application {
    mainClass = "com.example.app.Main"
}

tasks.named<JavaExec>("run") {
    args("world")
}
