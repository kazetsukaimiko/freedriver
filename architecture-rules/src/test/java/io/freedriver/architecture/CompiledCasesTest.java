package io.freedriver.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import org.junit.jupiter.api.Test;

/**
 * Compiled fixture classes for every API-quality rule, layering rule and role rule. The module
 * build writes each fixture output under {@code target/fixture-name/target/classes}.
 */
class CompiledCasesTest {

    private static final List<String> PREFIXES = List.of(
            "io.freedriver.stereotypes",
            "io.freedriver.mcp",
            "io.freedriver.ratelimit");

    @Test
    void service_code_of_the_own_output_may_use_api_from_a_second_output_and_not_its_service() {
        String report = report(ApiQualityRules.serviceDependencies(PREFIXES), "service", "api", "remote");
        assertTrue(report.contains("io.freedriver.sample.service.UsesRemoteService depends on "
                + "io.freedriver.other.service.RemoteService is " + printed("remote")), report);
        assertTrue(report.contains("io.freedriver.sample.service.UsesLibrary depends on "
                + "com.tngtech.archunit.lang.ArchRule is a third-party library"), report);
        assertAbsent(report, "io.freedriver.sample.service.OwnService depends");
    }

    @Test
    void a_jar_keeps_the_package_role_of_an_api_class_and_a_utility_class() throws Exception {
        Path apiJar = fixtureJar("api");
        Path utilityJar = fixtureJar("utility");
        JavaClasses classes = new ClassFileImporter().importLocations(List.of(
                Location.of(output("service")),
                jarLocation(apiJar),
                jarLocation(utilityJar),
                Location.of(output("remote"))));
        String dependencies = text(ApiQualityRules.serviceDependencies(PREFIXES).evaluate(classes));
        assertAbsent(dependencies, "io.freedriver.sample.api.RemoteApi");
        assertAbsent(dependencies, "io.freedriver.stereotypes.Marker");
        assertTrue(dependencies.contains("io.freedriver.sample.service.UsesRemoteService depends on "
                + "io.freedriver.other.service.RemoteService is " + printed("remote")), dependencies);

        String implementations = text(ApiQualityRules.implementationsLiveInImpl(PREFIXES).evaluate(classes));
        assertTrue(implementations.contains("io.freedriver.sample.service.ServiceImplements implements "
                + "io.freedriver.sample.api.LocalApi from API package io.freedriver.sample.api"), implementations);
        assertFalse(implementations.contains(apiJar.toString()), implementations);

        Path serviceJar = Path.of("target", "fixture-remote.jar");
        jarClasses(output("remote"), serviceJar);
        JavaClasses fromJar = new ClassFileImporter().importLocations(List.of(
                Location.of(output("service")),
                jarLocation(serviceJar.toAbsolutePath().normalize())));
        String serviceInJar = text(ApiQualityRules.serviceDependencies(PREFIXES).evaluate(fromJar));
        assertTrue(serviceInJar.contains("io.freedriver.sample.service.UsesRemoteService depends on "
                + "io.freedriver.other.service.RemoteService is service code in another module"), serviceInJar);
        assertFalse(serviceInJar.contains(".jar"), serviceInJar);
    }

    @Test
    void api_code_allows_an_interface_and_refuses_a_plain_class() {
        String report = report(ApiQualityRules.apiContracts(PREFIXES), "api");
        assertTrue(report.contains("io.freedriver.sample.api.PlainApiClass is a plain class"), report);
        assertAbsent(report, "io.freedriver.sample.api.LocalApi ");
        assertAbsent(report, "io.freedriver.sample.api.RemoteApi ");
    }

    @Test
    void an_implementation_of_an_api_interface_lives_in_an_impl_package() {
        String report = report(ApiQualityRules.implementationsLiveInImpl(PREFIXES), "service", "api", "impl");
        assertTrue(report.contains("io.freedriver.sample.service.ServiceImplements implements "
                + "io.freedriver.sample.api.LocalApi from API module " + printed("api")), report);
        assertAbsent(report, "io.freedriver.sample.impl.memory.MemoryAdapter ");
    }

    @Test
    void an_implementation_package_is_private_to_itself() {
        String report = report(ApiQualityRules.implementationPackagesStayPrivate(PREFIXES), "apiedge", "impl");
        assertTrue(report.contains("io.freedriver.sample.api.ApiDependsOnImpl depends on "
                + "io.freedriver.sample.impl.memory.MemoryAdapter in implementation "
                + "io.freedriver.sample.impl.memory from outside it"), report);
        assertAbsent(report, "io.freedriver.sample.impl.memory.MemoryAdapter depends");
    }

    @Test
    void a_class_needs_a_role_package_or_a_utility_package_and_a_third_party_class_is_not_judged() throws Exception {
        String report = report(ApiQualityRules.classesHaveAPackageRole(PREFIXES), "norole", "service", "utility");
        assertTrue(report.contains("io.freedriver.sample.plain.NoRole is in package "
                + "io.freedriver.sample.plain, which names no role"), report);
        assertAbsent(report, "io.freedriver.sample.service.OwnService ");
        assertAbsent(report, "io.freedriver.stereotypes.Marker ");

        List<Location> locations = new ArrayList<>();
        locations.add(Location.of(output("norole")));
        locations.add(Location.of(output("service")));
        locations.add(Location.of(output("utility")));
        Path jar = Path.of(com.tngtech.archunit.lang.ArchRule.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        locations.add(Location.of(jar));
        String withThirdParty = text(ApiQualityRules.classesHaveAPackageRole(PREFIXES)
                .evaluate(new ClassFileImporter().importLocations(locations)));
        assertFalse(withThirdParty.contains("com.tngtech.archunit"), withThirdParty);
        assertTrue(withThirdParty.contains("NoRole"), withThirdParty);
    }

    @Test
    void a_module_holds_one_package_role() {
        String report = report(ApiQualityRules.modulesHoldOneRole(PREFIXES), "mix", "service");
        assertTrue(report.contains("io.freedriver.sample.api.MixApi is API code in module " + printed("mix")
                + ", where most classes are service code"), report);
        assertAbsent(report, "io.freedriver.sample.service.MixService ");
        assertAbsent(report, "io.freedriver.sample.service.OwnService ");
    }

    @Test
    void reactor_outputs_name_each_module_by_the_path_the_caller_passes() {
        Path left = output("splita");
        Path right = output("splitb");
        ReactorOutputs outputs = ReactorOutputs.of(List.of(left, right));
        String report = text(outputs.packagesComeFromOneModule().evaluate(outputs.classes()));
        assertTrue(report.contains("io.freedriver.split.Left"), report);
        assertTrue(report.contains(printed("splita")), report);
        assertTrue(report.contains(printed("splitb")), report);
        assertAbsent(report, "io.freedriver.split.solo.Only ");
        assertThrows(IllegalArgumentException.class,
                () -> ReactorOutputs.of(List.of(left.resolve("missing"))));
    }

    @Test
    void a_sibling_directory_is_relative_to_the_working_directory() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        Path sibling = cwd.getParent().resolve("other/target/classes");
        assertEquals("../other/target/classes", ApiQualityRules.relativeDirectory(sibling.toString()));
    }

    @Test
    void a_report_does_not_name_the_working_directory() throws Exception {
        String cwd = Path.of("").toAbsolutePath().normalize().toString();
        List<String> reports = new ArrayList<>();
        reports.add(report(ApiQualityRules.serviceDependencies(PREFIXES), "service", "api", "remote"));
        reports.add(report(ApiQualityRules.implementationsLiveInImpl(PREFIXES), "service", "api", "impl"));
        reports.add(report(ApiQualityRules.modulesHoldOneRole(PREFIXES), "mix", "service"));
        Path serviceJar = Path.of("target", "fixture-remote.jar");
        jarClasses(output("remote"), serviceJar);
        JavaClasses fromJar = new ClassFileImporter().importLocations(List.of(
                Location.of(output("service")),
                jarLocation(fixtureJar("api")),
                jarLocation(serviceJar.toAbsolutePath().normalize())));
        reports.add(text(ApiQualityRules.serviceDependencies(PREFIXES).evaluate(fromJar)));
        reports.add(text(ApiQualityRules.implementationsLiveInImpl(PREFIXES).evaluate(fromJar)));
        ReactorOutputs split = ReactorOutputs.of(List.of(output("splita"), output("splitb")));
        reports.add(text(split.packagesComeFromOneModule().evaluate(split.classes())));
        for (String one : reports) {
            assertFalse(one.contains(cwd), one);
        }
    }

    @Test
    void layering_rules_name_the_violating_class_and_pass_the_allowed_class() {
        JavaClasses classes = imported("layer");
        assertRule(LayeringRules.jaxRsStaysAtTheEdge(), classes,
                "io.freedriver.fixture.layer.UsesJaxRs", "io.freedriver.fixture.layer.EdgeResource");
        assertRule(LayeringRules.resourcesImplementTheirApi(), classes,
                "io.freedriver.fixture.layer.PlainResource implements no PlainApi",
                "io.freedriver.fixture.layer.WidgetsResource");
        assertRule(LayeringRules.resourcesCarryNoContractAnnotations(), classes,
                "io.freedriver.fixture.layer.NotedResource", "io.freedriver.fixture.layer.BareResource");
        assertRule(LayeringRules.resourceMethodsReturnDtos(), classes,
                "DtoResource.raw()", "DtoResource.ok()");
        assertRule(LayeringRules.securityIdentityStaysAtTheEdge(), classes,
                "io.freedriver.fixture.layer.UsesIdentity", "io.freedriver.fixture.layer.SecureResource");
        assertRule(LayeringRules.serviceUnitTestsAvoidJaxRs(), classes,
                "io.freedriver.fixture.layer.OrdersTest", "io.freedriver.fixture.layer.BillingTest");
        assertRule(LayeringRules.noSmallRyeRateLimit(), classes,
                "io.freedriver.fixture.layer.Limited", "io.freedriver.fixture.layer.Unlimited");
        assertRule(LayeringRules.exceptionsLiveIn("io.freedriver.fixture.layer.errors"), classes,
                "io.freedriver.fixture.layer.BadException", "io.freedriver.fixture.layer.errors.GoodException");
        assertRule(LayeringRules.mongoOnlyFromRepositories(), classes,
                "io.freedriver.fixture.layer.UsesMongo", "io.freedriver.fixture.layer.ThingRepository");
        assertRule(LayeringRules.noForeignClients(), classes,
                "io.freedriver.fixture.layer.UsesHttp", "io.freedriver.fixture.layer.LocalCaller");
    }

    @Test
    void role_rules_name_the_violating_class_and_pass_the_allowed_class() {
        JavaClasses all = imported("roles");
        assertRule(RoleRules.everyClassHasOneRole(), all,
                "io.freedriver.fixture.roles.orphan.Orphan has no role",
                "io.freedriver.fixture.roles.app.Core ");
        assertRule(RoleRules.noStateInProcessMemory(), all,
                "io.freedriver.fixture.roles.mutable.Mutable.name",
                "io.freedriver.fixture.roles.app.Core");
        String hexagonal = text(RoleRules.hexagonal().evaluate(importedPackage("roles",
                "io/freedriver/fixture/roles/app", "io/freedriver/fixture/roles/port")));
        assertFalse(hexagonal.contains("Core"), hexagonal);
        String leak = text(RoleRules.hexagonal().evaluate(importedPackage("roles",
                "io/freedriver/fixture/roles/leak", "io/freedriver/fixture/roles/adapter")));
        assertEquals("""
                Constructor <io.freedriver.fixture.roles.leak.Leak.<init>(io.freedriver.fixture.roles.adapter.Edge)> has parameter of type <io.freedriver.fixture.roles.adapter.Edge> in (Leak.java:0)
                Constructor <io.freedriver.fixture.roles.leak.Leak.<init>(io.freedriver.fixture.roles.adapter.Edge)> has parameter of type <io.freedriver.fixture.roles.adapter.Edge> in (Leak.java:0)
                Field <io.freedriver.fixture.roles.leak.Leak.edge> has type <io.freedriver.fixture.roles.adapter.Edge> in (Leak.java:0)
                Field <io.freedriver.fixture.roles.leak.Leak.edge> has type <io.freedriver.fixture.roles.adapter.Edge> in (Leak.java:0)
                Method <io.freedriver.fixture.roles.leak.Leak.name()> calls method <io.freedriver.fixture.roles.adapter.Edge.name()> in (Leak.java:13)
                Method <io.freedriver.fixture.roles.leak.Leak.name()> calls method <io.freedriver.fixture.roles.adapter.Edge.name()> in (Leak.java:13)""",
                leak);
    }

    private static void assertRule(ArchRule rule, JavaClasses classes, String violating, String allowed) {
        String report = text(rule.evaluate(classes));
        assertTrue(report.contains(violating), report);
        assertFalse(report.contains(allowed), report);
    }

    private static void assertAbsent(String report, String text) {
        assertFalse(report.contains(text), report);
    }

    private static String report(ArchRule rule, String... fixtures) {
        return text(rule.evaluate(imported(fixtures)));
    }

    private static String text(EvaluationResult result) {
        return String.join("\n", result.getFailureReport().getDetails());
    }

    private static JavaClasses imported(String... fixtures) {
        List<Location> locations = new ArrayList<>();
        for (String fixture : fixtures) {
            locations.add(Location.of(output(fixture)));
        }
        return new ClassFileImporter().importLocations(locations);
    }

    private static JavaClasses importedPackage(String fixture, String... packages) {
        List<Location> locations = new ArrayList<>();
        for (String pkg : packages) {
            locations.add(Location.of(output(fixture).resolve(pkg)));
        }
        return new ClassFileImporter().importLocations(locations);
    }

    private static Path output(String name) {
        return Path.of("target", "fixture-" + name, "target", "classes");
    }

    /** The path a violation prints: the caller's path, normalised, with {@code /}. */
    private static String printed(String name) {
        return output(name).normalize().toString().replace('\\', '/');
    }

    private static void jarClasses(Path classes, Path jar) throws IOException {
        Files.createDirectories(jar.getParent());
        try (OutputStream file = Files.newOutputStream(jar);
                JarOutputStream out = new JarOutputStream(file);
                Stream<Path> walk = Files.walk(classes)) {
            for (Path classFile : walk.filter(Files::isRegularFile).toList()) {
                out.putNextEntry(new JarEntry(classes.relativize(classFile).toString().replace('\\', '/')));
                Files.copy(classFile, out);
                out.closeEntry();
            }
        }
    }

    private static Path fixtureJar(String name) {
        return Path.of("target", "fixture-" + name + ".jar").toAbsolutePath().normalize();
    }

    /** A jar location, so the class file's URI has the {@code jar} scheme. */
    private static Location jarLocation(Path jar) {
        return Location.of(URI.create("jar:" + jar.toUri() + "!/"));
    }
}
