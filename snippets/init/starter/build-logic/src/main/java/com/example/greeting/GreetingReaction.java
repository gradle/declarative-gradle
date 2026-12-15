public class GreetingReaction implements Reaction<GreetingApp, Project> {

    @Override
    public void on(GreetingApp data, Project context, ReactionScope scope) {
        String greeting = data.greeting().get();
        String recipient = data.recipient().get();
        context.getTasks().register("greet", task ->
            task.doLast(t -> System.out.println(greeting + ", " + recipient + "!")));
    }
}
