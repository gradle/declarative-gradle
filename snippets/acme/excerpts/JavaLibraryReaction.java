public class JavaLibraryReaction implements Reaction<JavaLibrary, Project> {

    @Override
    public void on(JavaLibrary data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("java-library");
        JvmSupport.useJUnitJupiterByDefault(context);
    }
}
