package local.language.host;

import xdl.defaults.AuthorityOrder;
import xdl.defaults.Contribution;
import xdl.defaults.ContributorId;
import xdl.defaults.DefaultsComposer;
import xdl.defaults.DefaultsResolution;
import xdl.defaults.LayerId;
import xdl.defaults.Layers;
import xdl.defaults.PresetActivationKt;
import xdl.eval.EffectiveDefinitionDumper;
import xdl.eval.EvaluationResult;
import xdl.eval.Evaluator;
import xdl.eval.ParsedNamedSchema;
import xdl.eval.RegistryBuildResult;
import xdl.eval.SchemaRegistry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A host on the XDL libraries, for the examples of the language pages that the playground bundle cannot run. The
 * build compiles it against the XDL libraries of the documented Gradle, and a worker calls {@link #run}. The host puts
 * each layer file in its layer, {@code plugin} or {@code settings}, evaluates each other configuration in the layer
 * {@code config}, and names each document as the example names it. It writes the messages of the run, and the
 * effective definition of each configuration.
 */
public final class JvmHost {

    private static final LayerId CONFIG = new LayerId("config");

    private JvmHost() {
    }

    /**
     * Runs one example. Each schema is its document name and its path, on two lines. Each layer file is its layer, its
     * document name and its path. Each other configuration is its file name, its document name and its path.
     */
    public static void run(List<String> schemas, List<String> layerFiles, List<String> configs, String output) throws IOException {
        Path folder = Path.of(output);
        Files.createDirectories(folder);
        List<String> messages = new ArrayList<>();
        SchemaRegistry registry = registry(schemas, messages);
        if (registry != null) {
            List<Contribution> contributions = new ArrayList<>();
            for (String entry : layerFiles) {
                String[] parts = entry.split("\n");
                xdl.data.ParseResult parsed = xdl.data.Parser.INSTANCE.parse(parts[1], Files.readString(Path.of(parts[2])));
                if (parsed instanceof xdl.data.ParseResult.Valid valid) {
                    contributions.addAll(DefaultsComposer.INSTANCE.contributionsFor(parts[1], valid.getFile(), registry,
                            new LayerId(parts[0]), new ContributorId(parts[1]), null));
                } else {
                    messages.addAll(parseErrors(parsed));
                }
            }
            Layers layers = Layers.Companion.of(List.of(new LayerId("plugin"), new LayerId("settings"), CONFIG));
            DefaultsResolution resolution = DefaultsComposer.INSTANCE.resolve(contributions, layers,
                    AuthorityOrder.Companion.getNONE(), registry);
            resolution.getEnvironment().getErrors().forEach(error -> messages.add(error.getMessage()));
            resolution.getEnvironment().getWarnings().forEach(warning -> messages.add(warning.getMessage()));
            for (String entry : configs) {
                String[] parts = entry.split("\n");
                xdl.data.ParseResult parsed = xdl.data.Parser.INSTANCE.parse(parts[1], Files.readString(Path.of(parts[2])));
                if (!(parsed instanceof xdl.data.ParseResult.Valid valid)) {
                    messages.addAll(parseErrors(parsed));
                    continue;
                }
                EvaluationResult result = Evaluator.INSTANCE.evaluate(registry, valid.getFile(), valid.getSourceMap(),
                        resolution.getEnvironment(), resolution.getRuleResolver(),
                        PresetActivationKt.presetResolver(resolution, CONFIG.getLabel(), new ContributorId(parts[1])));
                result.getErrors().forEach(error -> messages.add(error.getMessage()));
                result.getWarnings().forEach(warning -> messages.add(warning.getMessage()));
                if (result.getDefinition() != null) {
                    Files.writeString(folder.resolve(parts[0] + ".effective.txt"),
                            EffectiveDefinitionDumper.INSTANCE.dump(result.getDefinition()));
                }
            }
        }
        Files.writeString(folder.resolve("messages.txt"), String.join("", messages.stream().map(message -> message + "\n").toList()));
    }

    private static SchemaRegistry registry(List<String> entries, List<String> messages) throws IOException {
        List<ParsedNamedSchema> schemas = new ArrayList<>();
        for (String entry : entries) {
            String[] parts = entry.split("\n");
            xdl.schema.ParseResult parsed = xdl.schema.Parser.INSTANCE.parse(parts[0], Files.readString(Path.of(parts[1])));
            if (parsed instanceof xdl.schema.ParseResult.Valid valid) {
                schemas.add(new ParsedNamedSchema(parts[0], valid.getFile(), valid.getSourceMap()));
            } else {
                ((xdl.schema.ParseResult.Invalid) parsed).getErrors().forEach(error -> messages.add(error.getMessage()));
            }
        }
        if (schemas.size() < entries.size()) {
            return null;
        }
        RegistryBuildResult built = SchemaRegistry.Companion.buildFromParsed(schemas);
        if (built instanceof RegistryBuildResult.Errors errors) {
            errors.getErrors().forEach(error -> messages.add(error.getMessage()));
            return null;
        }
        SchemaRegistry registry = ((RegistryBuildResult.Built) built).getRegistry();
        registry.warnings().forEach(warning -> messages.add(warning.getMessage()));
        return registry;
    }

    private static List<String> parseErrors(xdl.data.ParseResult parsed) {
        return ((xdl.data.ParseResult.Invalid) parsed).getErrors().stream().map(error -> error.getMessage()).toList();
    }
}
