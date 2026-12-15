class GreetingPluginTest {
    @Test
    void printsTheMessage() {
        BuildResult result = GradleRunner.create()
            .withProjectDir(new File("build/test-builds/greeting"))
            .withArguments(":app:greet", "-q")
            .build();
        assertEquals("Hello, world!", result.getOutput().strip());
    }
}
