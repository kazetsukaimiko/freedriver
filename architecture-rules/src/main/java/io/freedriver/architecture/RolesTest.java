package io.freedriver.architecture;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

/**
 * The architecture-role rules for one module. A repository's {@code ClassRolesTest} extends this
 * and names the same utility packages as its {@link ApiQualityTest}.
 *
 * <p>The classes come from the module's own {@code target/classes}. Every violation fails.
 */
public abstract class RolesTest {

    protected RolesTest() {
    }

    /**
     * Package prefixes of this repository's utility packages, in the order rule descriptions print
     * them. A prefix matches that package and every package under it. The same prefixes
     * {@link ApiQualityTest} supplies.
     */
    protected abstract List<String> utilityPackages();

    @Test
    void every_class_has_one_role() {
        RoleRules.everyClassHasOneRole().check(main());
    }

    @Test
    void the_roles_keep_the_hexagonal_rules() {
        RoleRules.hexagonal().check(main());
    }

    @Test
    void application_and_adapters_keep_no_state_in_process_memory() {
        RoleRules.noStateInProcessMemory().check(main());
    }

    private static JavaClasses main() {
        Path path = Path.of("target", "classes");
        if (!Files.isDirectory(path)) {
            throw new IllegalStateException(path.toAbsolutePath() + " is missing; run the test from the module directory");
        }
        return RoleRules.prodClasses(new ClassFileImporter().importPath(path));
    }
}
