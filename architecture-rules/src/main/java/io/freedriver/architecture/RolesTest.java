package io.freedriver.architecture;

import java.util.List;

/**
 * The architecture-role rules for one module. A repository's {@code ClassRolesTest} extends this
 * and names the same utility packages as its {@link ApiQualityTest}.
 *
 * <p>The role checks join this class in the implementation pull request. This class is the hook
 * those rules read.
 */
public abstract class RolesTest {

    /**
     * Package prefixes of this repository's utility packages, in the order rule descriptions print
     * them. A prefix matches that package and every package under it. The same prefixes
     * {@link ApiQualityTest} supplies.
     */
    protected abstract List<String> utilityPackages();
}
