package architecture;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the Dependency Rule on every source file: each layer may only import
 * the layers it is allowed to know about, so source code dependencies point
 * inwards. Views see only the interface adapters (view models and controllers),
 * and the entities and use cases don't import Swing, HTTP or JSON libraries.
 * The app package (the composition root) may import anything.
 */
class DependencyRuleTest {

    private static final Path SOURCES = Path.of("src", "main", "java");
    private static final Pattern PACKAGE = Pattern.compile("^package ([\\w.]+);", Pattern.MULTILINE);
    private static final Pattern IMPORT = Pattern.compile("^import (?:static )?([\\w.]+);",
            Pattern.MULTILINE);

    private static final Map<String, Set<String>> ALLOWED = Map.of(
            "entity", Set.of("entity"),
            "use_case", Set.of("entity", "use_case"),
            "interface_adapter", Set.of("entity", "use_case", "interface_adapter"),
            "data_access", Set.of("entity", "use_case", "data_access"),
            "view", Set.of("interface_adapter", "view"));

    private static final Set<String> PROJECT_LAYERS = Set.of(
            "entity", "use_case", "interface_adapter", "data_access", "view", "app");

    private static final List<String> FRAMEWORKS = List.of(
            "javax.swing.", "java.awt.", "java.net.http.", "com.google.gson.");

    @Test
    void everyImportPointsInwards() throws IOException {
        final List<String> violations = new ArrayList<>();
        for (Path file : javaFiles()) {
            final String source = Files.readString(file);
            final String layer = topLevel(packageOf(source));
            final Set<String> allowed = ALLOWED.get(layer);
            final Matcher imports = IMPORT.matcher(source);
            while (imports.find()) {
                final String imported = imports.group(1);
                final String target = topLevel(imported);
                if (allowed != null && PROJECT_LAYERS.contains(target) && !allowed.contains(target)) {
                    violations.add(SOURCES.relativize(file) + " imports " + imported);
                }
                if (("entity".equals(layer) || "use_case".equals(layer)) && isFramework(imported)) {
                    violations.add(SOURCES.relativize(file) + " imports framework " + imported);
                }
            }
        }
        assertEquals(List.of(), violations, "Dependency Rule violations");
    }

    @Test
    void checksEveryLayer() throws IOException {
        final List<String> layers = new ArrayList<>();
        for (Path file : javaFiles()) {
            layers.add(topLevel(packageOf(Files.readString(file))));
        }
        assertTrue(layers.containsAll(PROJECT_LAYERS), "found layers " + Set.copyOf(layers));
    }

    private static List<Path> javaFiles() throws IOException {
        try (Stream<Path> files = Files.walk(SOURCES)) {
            return files.filter(file -> file.toString().endsWith(".java")).sorted().collect(Collectors.toList());
        }
    }

    private static String packageOf(String source) {
        final Matcher matcher = PACKAGE.matcher(source);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String topLevel(String name) {
        final int dot = name.indexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    private static boolean isFramework(String imported) {
        for (String framework : FRAMEWORKS) {
            if (imported.startsWith(framework)) {
                return true;
            }
        }
        return false;
    }
}
