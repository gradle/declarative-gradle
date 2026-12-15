package com.example.greeting;

import org.gradle.api.provider.Property;

public interface Greetings {
    Property<String> getMessage();
}
