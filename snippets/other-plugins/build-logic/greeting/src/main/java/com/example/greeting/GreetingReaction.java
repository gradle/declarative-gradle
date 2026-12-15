public class GreetingReaction implements Reaction<GreetingApp, Project> {
    @Override
    public void on(GreetingApp data, Project context, ReactionScope scope) {
        Greetings greetings = context.getExtensions().create("greetings", Greetings.class);
        greetings.getMessage().set(data.greeting().zip(data.recipient(),
                (greeting, recipient) -> greeting + ", " + recipient + "!"));
        Provider<String> message = greetings.getMessage();
        context.getTasks().register("greet", task -> task.doLast(t -> System.out.println(message.get())));
    }
}
