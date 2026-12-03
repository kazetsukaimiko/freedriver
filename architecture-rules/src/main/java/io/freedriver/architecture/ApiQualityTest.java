package io.freedriver.architecture;

import java.util.List;

/**
 * The API quality gate for one module. A repository's architecture test extends this, or extends
 * {@link LayeringTest}, and names its utility packages.
 *
 * <p>The rule methods join this class in the implementation pull request. This class is the hook
 * those rules read.
 */
public abstract class ApiQualityTest {

    /**
     * Package prefixes of this repository's utility packages, in the order rule descriptions print
     * them. A prefix matches that package and every package under it.
     */
    protected abstract List<String> utilityPackages();
}
