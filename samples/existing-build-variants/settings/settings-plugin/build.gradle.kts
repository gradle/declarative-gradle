plugins {
    id("java-gradle-plugin")
}
gradlePlugin {
    plugins {
        create("settings") {
            id = "com.example.settings"
            implementationClass = "com.example.settings.SettingsPlugin"
        }
    }
}
