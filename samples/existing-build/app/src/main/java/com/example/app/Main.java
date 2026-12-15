package com.example.app;

import com.example.lib.Greetings;

public class Main {
    public static void main(String[] args) {
        System.out.println(Greetings.of(args[0]));
    }
}
