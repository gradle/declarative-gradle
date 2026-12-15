public class CheckstyleReaction implements Reaction<Checkstyle, Project> {

    @Override
    public void on(Checkstyle data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("checkstyle");
        CheckstyleExtension checkstyle = context.getExtensions().getByType(CheckstyleExtension.class);
        checkstyle.setToolVersion(
                data.checkstyleVersion().getOrElse(CheckstylePlugin.DEFAULT_CHECKSTYLE_VERSION));
    }
}
