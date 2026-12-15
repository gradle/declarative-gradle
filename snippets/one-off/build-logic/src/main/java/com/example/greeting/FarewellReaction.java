public class FarewellReaction implements Reaction<Farewell, Project> {
    @Override
    public void on(Farewell data, Project context, ReactionScope scope) {
        context.getTasks().register("farewell",
                task -> task.doLast(t -> System.out.println("Goodbye!")));
    }
}
