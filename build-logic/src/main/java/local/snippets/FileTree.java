package local.snippets;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class FileTree {

    private record Line(String text, String note) {
    }

    private final File root;
    private final Map<String, String> notes;
    private final Set<String> collapsed;
    private final Set<String> hidden;
    private final List<Line> lines = new ArrayList<>();

    private FileTree(File root, Map<String, String> notes, Set<String> collapsed, Set<String> hidden) {
        this.root = root;
        this.notes = notes;
        this.collapsed = collapsed;
        this.hidden = hidden;
    }

    static String render(File root, SnippetConfig.Tree config) {
        Map<String, String> notes = new LinkedHashMap<>();
        config.notes().forEach(note -> notes.put(note.path(), note.note()));
        FileTree tree = new FileTree(root, notes, new LinkedHashSet<>(config.collapsed()), new LinkedHashSet<>(config.hidden()));
        tree.lines.add(new Line(root.getName() + "/", null));
        tree.children(root, "", "");
        int column = tree.lines.stream().filter(line -> line.note() != null)
                .mapToInt(line -> line.text().length()).max().orElse(0) + 3;
        StringBuilder builder = new StringBuilder();
        for (Line line : tree.lines) {
            builder.append(line.text());
            if (line.note() != null) {
                builder.append(" ".repeat(column - line.text().length())).append("# ").append(line.note());
            }
            builder.append('\n');
        }
        return builder.toString();
    }

    private void children(File dir, String relative, String prefix) {
        List<File> entries = visible(dir).stream().filter(entry -> !hidden.contains(path(relative, entry))).toList();
        for (int i = 0; i < entries.size(); i++) {
            File entry = entries.get(i);
            boolean last = i == entries.size() - 1;
            String path = path(relative, entry);
            String label = entry.getName();
            File target = entry;
            if (entry.isDirectory()) {
                while (!collapsed.contains(path)) {
                    List<File> inside = visible(target);
                    if (inside.size() != 1 || !inside.getFirst().isDirectory()) {
                        break;
                    }
                    target = inside.getFirst();
                    label = label + "/" + target.getName();
                    path = path + "/" + target.getName();
                }
                label = label + "/";
            }
            lines.add(new Line(prefix + (last ? "└── " : "├── ") + label, notes.get(path)));
            if (target.isDirectory() && !collapsed.contains(path)) {
                children(target, path, prefix + (last ? "    " : "│   "));
            }
        }
    }

    private static String path(String relative, File entry) {
        return relative.isEmpty() ? entry.getName() : relative + "/" + entry.getName();
    }

    private static List<File> visible(File dir) {
        File[] files = dir.listFiles();
        if (files == null) {
            return List.of();
        }
        return Arrays.stream(files)
                .filter(file -> !file.getName().startsWith("."))
                .filter(file -> !(file.isDirectory() && file.getName().equals("build")))
                .sorted(Comparator.comparing((File file) -> !file.isDirectory()).thenComparing(File::getName))
                .toList();
    }
}
