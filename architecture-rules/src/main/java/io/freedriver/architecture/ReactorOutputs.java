package io.freedriver.architecture;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;


/**
 * The main outputs the caller passes, read one output at a time. Each output is a directory or a
 * jar, and a violation names that path as the caller passed it, with {@code /} separators, so a
 * package or a class name that two outputs both hold stays visible.
 */
public final class ReactorOutputs {

    private static final String BECAUSE = "a package's main classes come from one reactor module; two "
            + "modules that share a package cannot both be on a module path, and a class name that two "
            + "modules compile resolves to whichever comes first on the classpath";

    private final List<Location> locations;
    private final Map<String, Set<String>> modulesByPackage;
    private final Map<String, Set<String>> modulesByClass;

    private ReactorOutputs(List<Location> locations, Map<String, Set<String>> modulesByPackage,
                           Map<String, Set<String>> modulesByClass) {
        this.locations = locations;
        this.modulesByPackage = modulesByPackage;
        this.modulesByClass = modulesByClass;
    }

    /**
     * @param outputs each module's output directory, or its jar
     * @throws IllegalArgumentException when an output is missing
     */
    public static ReactorOutputs of(List<Path> outputs) {
        List<Location> locations = new ArrayList<>();
        Map<String, Set<String>> byPackage = new TreeMap<>();
        Map<String, Set<String>> byClass = new TreeMap<>();
        for (Path output : outputs) {
            Path absolute = output.toAbsolutePath().normalize();
            if (!Files.exists(absolute)) {
                throw new IllegalArgumentException(slash(output.normalize()) + " is missing; build that module first");
            }
            boolean jar = Files.isRegularFile(absolute);
            // The violation names the path the caller passed. An absolute path would freeze a checkout.
            String module = slash(output.normalize());
            Location location = jar ? Location.of(URI.create("jar:" + absolute.toUri() + "!/")) : Location.of(absolute);
            locations.add(location);
            for (JavaClass type : new ClassFileImporter().importLocations(List.of(location))) {
                if (!main(type)) {
                    continue;
                }
                byPackage.computeIfAbsent(type.getPackageName(), key -> new TreeSet<>()).add(module);
                byClass.computeIfAbsent(type.getName(), key -> new TreeSet<>()).add(module);
            }
        }
        return new ReactorOutputs(List.copyOf(locations), byPackage, byClass);
    }

    /** Every output's classes together, the subjects of {@link #packagesComeFromOneModule()}. */
    JavaClasses classes() {
        return new ClassFileImporter().importLocations(locations);
    }

    /**
     * No package's main classes come from two reactor modules. Each class in a shared package is its
     * own violation, so a class added to a package that is already split is a new line.
     */
    public ArchRule packagesComeFromOneModule() {
        return ArchRuleDefinition.classes().that(DescribedPredicate.describe(
                        "are main classes of the reactor's modules", ReactorOutputs::main))
                .should(new ArchCondition<>("be in a package that one reactor module holds") {
                    @Override
                    public void check(JavaClass type, ConditionEvents events) {
                        Set<String> compiledIn = modulesByClass.getOrDefault(type.getName(), Set.of());
                        if (compiledIn.size() > 1) {
                            events.add(SimpleConditionEvent.violated(type, type.getName()
                                    + " is compiled in reactor modules " + String.join(" and ", compiledIn)));
                        }
                        Set<String> holders = modulesByPackage.getOrDefault(type.getPackageName(), Set.of());
                        if (holders.size() > 1) {
                            events.add(SimpleConditionEvent.violated(type, type.getName() + " is in package "
                                    + type.getPackageName() + ", whose main classes come from reactor modules "
                                    + String.join(" and ", holders)));
                        }
                    }
                })
                .because(BECAUSE)
                .allowEmptyShould(true);
    }

    /** The caller's path, with {@code /} separators, and {@code .} and {@code ..} removed. */
    private static String slash(Path path) {
        return path.toString().replace('\\', '/');
    }

    private static boolean main(JavaClass type) {
        return !"package-info".equals(type.getSimpleName()) && !"module-info".equals(type.getSimpleName())
                && !type.isAnonymousClass();
    }
}
