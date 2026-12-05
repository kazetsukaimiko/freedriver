package io.freedriver.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

public class PublishedSurfaceTest {

    private static final List<String> SAMPLE_PREFIXES = List.of(
            "io.freedriver.stereotypes",
            "io.freedriver.mcp",
            "io.freedriver.ratelimit");

    @Test
    public void consumers_see_the_three_test_bases_and_the_package_hook() throws Exception {
        assertTrue(Modifier.isPublic(ApiQualityTest.class.getModifiers()));
        assertTrue(Modifier.isPublic(LayeringTest.class.getModifiers()));
        assertTrue(Modifier.isPublic(RolesTest.class.getModifiers()));
        assertTrue(Modifier.isAbstract(ApiQualityTest.class.getModifiers()));
        assertTrue(Modifier.isAbstract(LayeringTest.class.getModifiers()));
        assertTrue(Modifier.isAbstract(RolesTest.class.getModifiers()));
        assertEquals(ApiQualityTest.class, LayeringTest.class.getSuperclass());

        assertHook(ApiQualityTest.class.getDeclaredMethod("utilityPackages"));
        assertHook(RolesTest.class.getDeclaredMethod("utilityPackages"));
        assertEquals(Set.of(
                "utilityPackages",
                "onTheRecordedJdk",
                "service_code_depends_on_the_allowlist",
                "api_code_is_a_contract",
                "implementations_are_implementation_code",
                "implementation_packages_stay_private",
                "every_class_has_a_package_role",
                "the_module_holds_one_role"), declaredMethods(ApiQualityTest.class));
        assertEquals(Set.of(
                "utilityPackages",
                "every_class_has_one_role",
                "the_roles_keep_the_hexagonal_rules",
                "application_and_adapters_keep_no_state_in_process_memory"), declaredMethods(RolesTest.class));
        assertEquals(Set.of(
                "exceptionPackage",
                "onTheRecordedJdk",
                "jakarta_ws_rs_stays_at_the_edge",
                "every_resource_implements_its_api",
                "contract_annotations_sit_on_the_api",
                "resource_methods_return_dtos",
                "security_identity_stays_at_the_edge",
                "service_unit_tests_avoid_jakarta_ws_rs",
                "smallrye_rate_limit_is_not_used",
                "domain_exceptions_live_in_one_package",
                "mongo_only_from_repositories",
                "no_foreign_http_redis_or_keycloak_clients",
                "command"), declaredMethods(LayeringTest.class));
        assertFactory(ApiQualityRules.class, "all", List.class);
        assertFactory(ApiQualityRules.class, "serviceDependencies", List.class);
        assertFactory(ApiQualityRules.class, "apiContracts", List.class);
        assertFactory(ApiQualityRules.class, "implementationsLiveInImpl", List.class);
        assertFactory(ApiQualityRules.class, "implementationPackagesStayPrivate", List.class);
        assertFactory(ApiQualityRules.class, "classesHaveAPackageRole", List.class);
        assertFactory(ApiQualityRules.class, "modulesHoldOneRole", List.class);
        assertFactory(LayeringRules.class, "jaxRsStaysAtTheEdge");
        assertFactory(LayeringRules.class, "resourcesImplementTheirApi");
        assertFactory(LayeringRules.class, "resourcesCarryNoContractAnnotations");
        assertFactory(LayeringRules.class, "resourceMethodsReturnDtos");
        assertFactory(LayeringRules.class, "securityIdentityStaysAtTheEdge");
        assertFactory(LayeringRules.class, "serviceUnitTestsAvoidJaxRs");
        assertFactory(LayeringRules.class, "noSmallRyeRateLimit");
        assertFactory(LayeringRules.class, "mongoOnlyFromRepositories");
        assertFactory(LayeringRules.class, "noForeignClients");
        assertTrue(Modifier.isPublic(LayeringRules.class.getMethod("exceptionsLiveIn", String.class).getModifiers()));
        assertFactory(RoleRules.class, "everyClassHasOneRole");
        assertFactory(RoleRules.class, "hexagonal");
        assertFactory(RoleRules.class, "noStateInProcessMemory");
        assertTrue(Modifier.isPublic(ReactorOutputs.class.getMethod("of", List.class).getModifiers()));

        Method exceptionPackage = LayeringTest.class.getDeclaredMethod("exceptionPackage");
        assertTrue(Modifier.isProtected(exceptionPackage.getModifiers()));
        assertTrue(Modifier.isAbstract(exceptionPackage.getModifiers()));
        assertEquals(String.class, exceptionPackage.getReturnType());
        assertEquals(23, LayeringTest.RECORDED_JAVA);
        assertTrue(Modifier.isPublic(LayeringTest.class.getField("RECORDED_JAVA").getModifiers()));
    }

    @Test
    public void utility_prefixes_keep_the_order_the_subclass_supplies() {
        ApiQualityTest api = new ApiQualityTest() {
            @Override
            protected List<String> utilityPackages() {
                return SAMPLE_PREFIXES;
            }
        };
        RolesTest roles = new RolesTest() {
            @Override
            protected List<String> utilityPackages() {
                return SAMPLE_PREFIXES;
            }
        };
        LayeringTest layering = new LayeringTest() {
            @Override
            protected List<String> utilityPackages() {
                return SAMPLE_PREFIXES;
            }

            @Override
            protected String exceptionPackage() {
                return "io.freedriver.example.api";
            }
        };
        assertEquals(SAMPLE_PREFIXES, api.utilityPackages());
        assertEquals(SAMPLE_PREFIXES, roles.utilityPackages());
        assertEquals(SAMPLE_PREFIXES, layering.utilityPackages());
        assertEquals("io.freedriver.example.api", layering.exceptionPackage());
    }

    @Test
    public void withdrawn_reactor_types_are_absent() {
        for (String type : List.of(
                "io.freedriver.architecture.ReactorBinding",
                "io.freedriver.architecture.ReactorModule",
                "io.freedriver.architecture.ConsumerGate")) {
            assertThrows(ClassNotFoundException.class, () -> Class.forName(type));
        }
        for (Class<?> type : List.of(ApiQualityTest.class, LayeringTest.class, RolesTest.class)) {
            assertFalse(declaredMethods(type).contains("reactorRoot"), type.getName());
            assertFalse(declaredMethods(type).contains("groupPrefix"), type.getName());
        }
    }

    private static void assertFactory(Class<?> type, String name, Class<?>... parameters) throws Exception {
        Method method = type.getMethod(name, parameters);
        assertTrue(Modifier.isPublic(method.getModifiers()), type.getSimpleName() + "." + name);
    }

    private static void assertHook(Method method) {
        assertTrue(Modifier.isProtected(method.getModifiers()));
        assertTrue(Modifier.isAbstract(method.getModifiers()));
        assertEquals(List.class, method.getReturnType());
        assertEquals(0, method.getParameterCount());
    }

    private static Set<String> declaredMethods(Class<?> type) {
        return Stream.of(type.getDeclaredMethods())
                .filter(method -> !Modifier.isPrivate(method.getModifiers()))
                .map(Method::getName)
                .collect(Collectors.toSet());
    }
}
