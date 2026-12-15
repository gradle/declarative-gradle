package local.snippets;

import org.gradle.api.GradleException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Excerpts {

    record Excerpt(String text, int first, int last) {

        String anchor() {
            return "#L" + first + "-L" + last;
        }
    }

    private static final Pattern RANGE = Pattern.compile("(\\d+)(?::(\\d*))?");

    private Excerpts() {
    }

    static Excerpt cut(String text, String spec, String path) {
        return cut(text, spec, path, "build.gradle.xdl");
    }

    /** The lines {@code spec} of {@code text}, such as {@code 1:1,6:11}, with {@code source} naming where the spec is written. */
    public static String cutText(String text, String spec, String path, String source) {
        return cut(text, spec, path, source).text();
    }

    private static Excerpt cut(String text, String spec, String path, String source) {
        List<String> lines = lines(text);
        List<Integer> selected = new ArrayList<>();
        for (String part : spec.split(",")) {
            Matcher matcher = RANGE.matcher(part.trim());
            if (!matcher.matches()) {
                throw invalid(spec, path, source, "'" + part.trim() + "' is not a line range. Write first:last, first: or first, "
                        + "such as 12:16,18:");
            }
            int first = Integer.parseInt(matcher.group(1));
            int last = matcher.group(2) == null || matcher.group(2).isEmpty() ? lines.size() : Integer.parseInt(matcher.group(2));
            if (first < 1 || last < first || last > lines.size()) {
                throw invalid(spec, path, source, "'" + part.trim() + "' is not within lines 1 to " + lines.size()
                        + ", the lines of the file at the commit of the snippets");
            }
            for (int line = first; line <= last; line++) {
                selected.add(line);
            }
        }
        StringBuilder builder = new StringBuilder();
        for (int line : selected) {
            builder.append(lines.get(line - 1)).append('\n');
        }
        return new Excerpt(builder.toString(), selected.getFirst(), selected.getLast());
    }

    private static GradleException invalid(String spec, String path, String source, String reason) {
        return new GradleException("The lines \"" + spec + "\" of " + path + " in " + source + " are not valid: " + reason + ".");
    }

    private static List<String> lines(String text) {
        List<String> lines = new ArrayList<>(Arrays.asList(text.split("\n", -1)));
        if (!lines.isEmpty() && lines.getLast().isEmpty()) {
            lines.removeLast();
        }
        return lines;
    }
}
