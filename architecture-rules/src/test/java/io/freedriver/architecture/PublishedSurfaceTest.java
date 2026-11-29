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
        assertEquals(Set.of("utilityPackages"), declaredMethods(ApiQualityTest.class));
        assertEquals(Set.of("utilityPackages"), declaredMethods(RolesTest.class));
        assertEquals(Set.of("exceptionPackage"), declaredMethods(LayeringTest.class));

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

    private static void assertHook(Method method) {
        assertTrue(Modifier.isProtected(method.getModifiers()));
        assertTrue(Modifier.isAbstract(method.getModifiers()));
        assertEquals(List.class, method.getReturnType());
        assertEquals(0, method.getParameterCount());
    }

    private static Set<String> declaredMethods(Class<?> type) {
        return Stream.of(type.getDeclaredMethods()).map(Method::getName).collect(Collectors.toSet());
    }
}
