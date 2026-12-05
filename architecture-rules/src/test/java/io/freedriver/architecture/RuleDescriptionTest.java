package io.freedriver.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

/**
 * Pins every rule description for one sample utility-prefix list. A wording change that would
 * orphan a consumer's frozen store fails here.
 */
class RuleDescriptionTest {

    /**
     * jMolecules lists the annotations a layer excludes from a set, so their order follows the JDK.
     * The words stay the pin; the order is not part of it.
     */
    private static final Pattern EXCLUDED_ANNOTATIONS = Pattern.compile(
            "but not \\(meta-\\)annotated with ([^)]+)");

    private static final List<String> SAMPLE = List.of(
            "io.freedriver.stereotypes",
            "io.freedriver.mcp",
            "io.freedriver.ratelimit");

    @Test
    void descriptions_for_the_sample_utility_list() throws IOException {
        List<ArchRule> rules = new ArrayList<>(ApiQualityRules.all(SAMPLE));
        rules.add(LayeringRules.jaxRsStaysAtTheEdge());
        rules.add(LayeringRules.resourcesImplementTheirApi());
        rules.add(LayeringRules.resourcesCarryNoContractAnnotations());
        rules.add(LayeringRules.resourceMethodsReturnDtos());
        rules.add(LayeringRules.securityIdentityStaysAtTheEdge());
        rules.add(LayeringRules.serviceUnitTestsAvoidJaxRs());
        rules.add(LayeringRules.noSmallRyeRateLimit());
        rules.add(LayeringRules.exceptionsLiveIn("io.freedriver.sample.api"));
        rules.add(LayeringRules.mongoOnlyFromRepositories());
        rules.add(LayeringRules.noForeignClients());
        rules.add(RoleRules.everyClassHasOneRole());
        rules.add(RoleRules.hexagonal());
        rules.add(RoleRules.noStateInProcessMemory());
        rules.add(ReactorOutputs.of(List.of()).packagesComeFromOneModule());

        String printed = "io.freedriver.stereotypes, io.freedriver.mcp and io.freedriver.ratelimit";
        StringBuilder descriptions = new StringBuilder();
        for (ArchRule rule : rules) {
            String description = rule.getDescription();
            if (description.contains("utility packages")) {
                assertTrue(description.contains(printed), description);
            }
            descriptions.append(description).append("\n---\n");
        }
        String expected = new String(RuleDescriptionTest.class.getResourceAsStream("/rule-descriptions.txt")
                .readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(stable(expected), stable(descriptions.toString()));
    }

    /** Sorts each "but not (meta-)annotated with" list so Java 23 and Java 27 describe one rule. */
    private static String stable(String description) {
        return EXCLUDED_ANNOTATIONS.matcher(description).replaceAll(RuleDescriptionTest::sortExcluded);
    }

    private static String sortExcluded(MatchResult match) {
        String list = match.group(1);
        boolean period = list.endsWith(".");
        if (period) {
            list = list.substring(0, list.length() - 1);
        }
        String sorted = Arrays.stream(list.split(", ")).map(String::trim).sorted()
                .collect(Collectors.joining(", "));
        return "but not (meta-)annotated with " + sorted + (period ? "." : "");
    }
}
