package nl.onnoh.mdg.mutation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The EARS acceptance criteria of ONN-645: mutation testing with PIT as a CI gate.
 * PIT itself cannot assert these, since a run that stays above the floor says nothing
 * about what happens below it; what makes the gate a gate is the configuration, so these
 * tests read pom.xml and .github/workflows/CI.yml the way the Renovate tests read
 * renovate.json.
 *
 * <ul>
 *   <li>@AC-1 below mutationThreshold in pom.xml, the job "Mutation testing (PIT)" fails.
 *   <li>@AC-2 the job keeps the PIT report as the artifact pit-report, a failure included.
 * </ul>
 */
class MutationGateTest {

    private static final Path REPO_ROOT = Path.of(System.getProperty("user.dir"));

    private static final String POM = read("pom.xml");
    private static final String WORKFLOW = read(".github/workflows/CI.yml");

    /** The job's own lines, comments left out, from "  mutation:" up to the next job. */
    private static final String MUTATION_JOB = job("mutation");

    private static final Pattern THRESHOLD =
            Pattern.compile("<mutationThreshold>\\s*(\\d+)\\s*</mutationThreshold>");

    @Test
    @DisplayName("@AC-1 pom.xml runs PIT with a mutation score floor, so a lower score fails the build")
    void pomCarriesAMutationThreshold() {
        assertTrue(POM.contains("<artifactId>pitest-maven</artifactId>"),
                "pom.xml should declare the pitest-maven plugin");
        assertTrue(POM.contains("<artifactId>pitest-junit5-plugin</artifactId>"),
                "PIT needs the JUnit 5 plugin to see this project's tests");

        Matcher threshold = THRESHOLD.matcher(POM);
        assertTrue(threshold.find(),
                "without <mutationThreshold> PIT reports a score and the build passes anyway");
        int floor = Integer.parseInt(threshold.group(1));
        assertTrue(floor > 0 && floor <= 100,
                "the mutation score floor should be a percentage above 0, not " + floor);

        assertTrue(POM.contains("<targetClasses>"),
                "the floor only means something over the classes we write ourselves");
    }

    @Test
    @DisplayName("@AC-1 the job \"Mutation testing (PIT)\" runs PIT and does not swallow its failure")
    void workflowFailsOnALowerScore() {
        assertFalse(MUTATION_JOB.isBlank(), "CI.yml should carry a job \"mutation\"");
        assertTrue(MUTATION_JOB.contains("name: Mutation testing (PIT)"),
                "the job should show up in the checks as \"Mutation testing (PIT)\"");
        assertTrue(MUTATION_JOB.contains("org.pitest:pitest-maven:mutationCoverage"),
                "the job should run PIT's mutationCoverage goal");
        assertFalse(MUTATION_JOB.contains("continue-on-error"),
                "continue-on-error would leave the job green below the floor");
    }

    @Test
    @DisplayName("@AC-2 the job keeps the PIT report as the artifact pit-report, also when it fails")
    void workflowKeepsTheReport() {
        String upload = step("upload-artifact");
        assertFalse(upload.isBlank(),
                "the mutation job should upload the PIT report with actions/upload-artifact");
        assertTrue(upload.contains("if: always()"),
                "without if: always() the report is lost in exactly the run that needs it");
        assertTrue(upload.contains("name: pit-report"),
                "the artifact should be called pit-report");
        assertTrue(upload.contains("path: target/pit-reports"),
                "PIT writes its report to target/pit-reports");
        assertTrue(POM.contains("<timestampedReports>false</timestampedReports>"),
                "timestamped reports would land in a subdirectory per run");
    }

    /** The lines of one job, its leading comments and any comment lines left out. */
    private static String job(String name) {
        StringBuilder block = new StringBuilder();
        boolean inJob = false;
        for (String line : WORKFLOW.split("\n", -1)) {
            boolean jobHeader = line.matches("^ {2}[^\\s#].*");
            if (jobHeader && line.strip().equals(name + ":")) {
                inJob = true;
                continue;
            }
            if (!inJob) {
                continue;
            }
            if (jobHeader) {
                break;
            }
            if (!line.strip().startsWith("#")) {
                block.append(line).append('\n');
            }
        }
        return block.toString();
    }

    /** The lines of the first step of the mutation job that mentions {@code marker}. */
    private static String step(String marker) {
        List<String> steps = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : MUTATION_JOB.split("\n", -1)) {
            if (line.strip().startsWith("- name:")) {
                steps.add(current.toString());
                current = new StringBuilder();
            }
            current.append(line).append('\n');
        }
        steps.add(current.toString());
        return steps.stream().filter(step -> step.contains(marker)).findFirst().orElse("");
    }

    private static String read(String path) {
        Path file = REPO_ROOT.resolve(path);
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + file.toAbsolutePath(), e);
        }
    }
}
