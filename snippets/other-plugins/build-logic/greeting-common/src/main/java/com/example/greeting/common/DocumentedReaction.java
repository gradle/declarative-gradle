public class DocumentedReaction implements Reaction<Documented, Project> {
    @Override
    public void on(Documented data, Project context, ReactionScope scope) {
        String path = context.getPath();
        Provider<String> docs = data.publishDocs().orElse(false)
                .map(publish -> "Docs of " + path + (publish ? ", published" : ""));
        context.getTasks().register("docs", task -> task.doLast(t -> System.out.println(docs.get())));
    }
}
