package local.common;

import java.util.List;

/** The names that tie the projects of the site build together. */
public final class SiteBuild {

    /**
     * The tasks that write committed files of the repository. A task that checks committed files runs after them, and
     * does not depend on them, so that a check does not update the files that it checks.
     */
    public static final List<String> UPDATE_TASKS = List.of(":automation:snippets:updateSnippets", ":automation:language:updateSnippets",
            ":automation:playground:updateSnippets", ":automation:performance:updateSnippets");

    /** The usage of the variant through which {@code :automation:snippets} shares the minified playground bundle that it builds. */
    public static final String PLAYGROUND_BUNDLE_USAGE = "xdl-playground-bundle-minified";

    /** The file name of the playground bundle. */
    public static final String PLAYGROUND_BUNDLE = "xdl-playground-app.js";

    private SiteBuild() {
    }
}
