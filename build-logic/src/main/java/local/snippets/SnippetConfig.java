package local.snippets;

import java.io.Serializable;
import java.util.List;

/** Serializable copies of the records of the {@code snippets} block, for the inputs of the snippet tasks. */
final class SnippetConfig {

    private SnippetConfig() {
    }

    /** A copy of a {@link SourceFile}. */
    record Entry(String path, String lines, String link, String output) implements Serializable {

        boolean whole() {
            return lines == null || lines.isEmpty();
        }

        String target() {
            return output == null || output.isEmpty() ? path : output;
        }

        boolean xdl() {
            return path.endsWith(".xdl") || path.endsWith(".xdls");
        }
    }

    /** A copy of a {@link SourceLink}. */
    record Link(String name, String path) implements Serializable {
    }

    /** A copy of a {@link TreeNote}. */
    record Note(String path, String note) implements Serializable {
    }

    /** A copy of a {@link FileTreeSource}. */
    record Tree(String output, String root, List<Note> notes, List<String> collapsed, List<String> hidden)
            implements Serializable {
    }

    /** A copy of an {@link EffectiveSource}. */
    record Effective(String output, String file, String property) implements Serializable {
    }

    /** A copy of an {@link OutputSegment}. */
    record Segment(String from, String until) implements Serializable {
    }

    /** A copy of a {@link VariantSource}. */
    record Variant(String name, String base, List<String> command, boolean fails, List<Segment> output,
                   List<Entry> files, List<String> removes, boolean zip) implements Serializable {
    }

    /** A copy of a {@link ToolRun}. */
    record Run(List<String> command, String stdin, int exit, String output, String stream, List<Segment> segments)
            implements Serializable {
    }

    /** A copy of a {@link SampleOutput}. */
    record Output(String path, List<Segment> segments, String buildDuration) implements Serializable {
    }

    /** A copy of a {@link SampleSource}. */
    record Sample(String name, String folder, List<String> command, Output output, List<Entry> files,
                  List<Entry> generated, List<Tree> trees, List<Effective> effective, List<Entry> synced,
                  List<Variant> variants, List<Run> toolRuns)
            implements Serializable {

        String buildFolder() {
            return folder == null || folder.isEmpty() ? name : folder;
        }
    }

    static List<Sample> samples(List<SampleSource> samples) {
        return samples.stream().map(SnippetConfig::sample).toList();
    }

    private static Sample sample(SampleSource sample) {
        List<Tree> trees = sample.trees().getOrElse(List.of()).stream().map(SnippetConfig::tree).toList();
        List<Effective> effective = sample.effective().getOrElse(List.of()).stream()
                .map(e -> new Effective(e.output().get(), e.file().get(), e.property().get()))
                .toList();
        List<Variant> variants = sample.variants().getOrElse(List.of()).stream()
                .map(v -> new Variant(v.name().get(), v.base().getOrNull(), v.command().get(), v.fails().get(),
                        segments(v.output().get()),
                        entries(v.files().getOrElse(List.of())), v.removes().getOrElse(List.of()),
                        v.zip().getOrElse(false)))
                .toList();
        List<Run> runs = sample.toolRuns().getOrElse(List.of()).stream()
                .map(run -> new Run(run.command().get(), run.stdin().getOrElse(""), run.exit().getOrElse(0),
                        run.output().getOrNull(), run.stream().getOrElse("stdout"),
                        segments(run.segments().getOrElse(List.of()))))
                .toList();
        Output output = sample.output()
                .map(o -> new Output(o.path().get(), segments(o.segments().getOrElse(List.of())), o.buildDuration().getOrNull()))
                .getOrNull();
        return new Sample(sample.name().get(), sample.folder().getOrNull(), sample.command().get(), output,
                entries(sample.files().get()), entries(sample.generated().getOrElse(List.of())), trees, effective,
                entries(sample.synced().getOrElse(List.of())), variants, runs);
    }

    private static List<Segment> segments(List<OutputSegment> segments) {
        return segments.stream().map(segment -> new Segment(segment.from().get(), segment.until().getOrNull())).toList();
    }

    static List<Entry> entries(List<SourceFile> files) {
        return files.stream()
                .map(file -> new Entry(file.path().get(), file.lines().getOrNull(), file.link().getOrNull(),
                        file.output().getOrNull()))
                .toList();
    }

    static List<Link> links(List<SourceLink> links) {
        return links.stream().map(link -> new Link(link.name().get(), link.path().get())).toList();
    }

    static Tree tree(FileTreeSource tree) {
        return new Tree(tree.output().get(), tree.root().getOrNull(), notes(tree.notes().getOrElse(List.of())),
                tree.collapsed().getOrElse(List.of()), tree.hidden().getOrElse(List.of()));
    }

    static List<Note> notes(List<TreeNote> notes) {
        return notes.stream().map(note -> new Note(note.path().get(), note.note().get())).toList();
    }
}
