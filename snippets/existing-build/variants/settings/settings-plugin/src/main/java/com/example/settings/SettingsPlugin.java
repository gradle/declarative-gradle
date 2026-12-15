public class SettingsPlugin implements Plugin<Settings> {
    @Override
    public void apply(Settings settings) {
        File directory = new File(settings.getSettingsDir(), "build-cache");
        settings.getBuildCache().getLocal().setDirectory(directory);
    }
}
