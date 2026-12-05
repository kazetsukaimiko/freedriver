package io.freedriver.architecture;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Rules 1 to 4 and the two role rules for one module. Each rule picks its own subjects by package
 * role, so an API module, a utility module and a service module all extend this class and run the
 * same six. A module with layering rows extends {@link LayeringTest}, which inherits these tests.
 *
 * <p>The module under test is this test's {@code target/classes}. A class compiled anywhere else is
 * a dependency.
 */
public abstract class ApiQualityTest {

    protected ApiQualityTest() {
    }

    /**
     * Package prefixes of this repository's utility packages, in the order rule descriptions print
     * them. A prefix matches that package and every package under it.
     */
    protected abstract List<String> utilityPackages();

    @BeforeEach
    void onTheRecordedJdk() {
        ApiQuality.recordedJdk();
    }

    @Test
    void service_code_depends_on_the_allowlist() {
        ApiQuality.check(ApiQualityRules.serviceDependencies(utilityPackages()), ApiQuality.main());
    }

    @Test
    void api_code_is_a_contract() {
        ApiQuality.check(ApiQualityRules.apiContracts(utilityPackages()), ApiQuality.main());
    }

    @Test
    void implementations_are_implementation_code() {
        ApiQuality.check(ApiQualityRules.implementationsLiveInImpl(utilityPackages()), ApiQuality.main());
    }

    @Test
    void implementation_packages_stay_private() {
        ApiQuality.check(ApiQualityRules.implementationPackagesStayPrivate(utilityPackages()), ApiQuality.main());
    }

    @Test
    void every_class_has_a_package_role() {
        ApiQuality.check(ApiQualityRules.classesHaveAPackageRole(utilityPackages()), ApiQuality.main());
    }

    @Test
    void the_module_holds_one_role() {
        ApiQuality.check(ApiQualityRules.modulesHoldOneRole(utilityPackages()), ApiQuality.main());
    }
}
