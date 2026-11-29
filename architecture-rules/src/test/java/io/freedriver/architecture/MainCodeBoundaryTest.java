package io.freedriver.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

public class MainCodeBoundaryTest {

    private static final List<String> FORBIDDEN = List.of("javax.xml", "org.w3c", "maven.");

    @Test
    public void main_classes_depend_on_neither_xml_apis_nor_the_dom() {
        JavaClasses main = new ClassFileImporter().importPath(Path.of("target", "classes"));
        assertFalse(main.isEmpty());
        noClasses()
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("javax.xml..", "org.w3c..")
                .check(main);
    }

    @Test
    public void main_sources_and_classes_omit_xml_apis_and_maven_properties() throws IOException {
        assertForbiddenAbsent(Path.of("src", "main", "java"), ".java");
        assertForbiddenAbsent(Path.of("target", "classes"), ".class");
    }

    private static void assertForbiddenAbsent(Path root, String suffix) throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            List<Path> files = walk.filter(path -> path.toString().endsWith(suffix)).toList();
            assertFalse(files.isEmpty(), root.toString());
            for (Path file : files) {
                String text = Files.readString(file, StandardCharsets.ISO_8859_1);
                for (String forbidden : FORBIDDEN) {
                    assertFalse(text.contains(forbidden), file + " contains " + forbidden);
                }
            }
        }
    }
}
