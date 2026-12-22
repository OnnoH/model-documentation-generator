package nl.onnoh.mdg.renovate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Renovate configuration of this repository, as the acceptance criteria it carries.
 *
 * <p>ONN-583: Maven Central answers HTTP 429 to Mend's shared runners, and a single failed
 * lookup leaves every update branch unchanged, so Renovate reads Maven data from Google's
 * public mirror of Maven Central instead. The Maven build itself keeps using Central.
 *
 * <p>ONN-627 made Renovate quieter: one grouped pull request for the GitHub Actions
 * updates, a weekly window, no Dependency Dashboard issue, and no automerge rule - the
 * ruleset on main wants QA's approval, so Renovate could never merge anything itself.
 *
 * <ul>
 *   <li>ONN-627 @AC-1 every GitHub Actions update comes as one pull request, majors
 *       included.
 *   <li>ONN-627 @AC-2 pull requests come in a weekly window, read in Europe/Amsterdam; a
 *       security update does not wait for it.
 *   <li>ONN-627 @AC-3 the Dependency Dashboard is off.
 *   <li>ONN-627 @AC-4 automerge appears nowhere.
 *   <li>ONN-627 @AC-5 the Maven mirror rule of ONN-583 is still there.
 * </ul>
 *
 * <p>ONN-627 @AC-6 (renovate-config-validator accepts the file) needs Node, not the JVM:
 * it is the renovate-config job in .github/workflows/CI.yml, which runs the same command
 * as the other six OnnoH repositories.
 */
class RenovateConfigTest {

    private static final String MIRROR_URL =
            "https://maven-central.storage-download.googleapis.com/maven2/";

    private static final Path REPO_ROOT = Path.of(System.getProperty("user.dir"));

    private static final String CONFIG = readConfig();
    private static final String COMPACT = CONFIG.replaceAll("\\s+", "");

    @Test
    @DisplayName("@AC-1 every GitHub Actions update comes as one pull request, majors included")
    void groupsTheGithubActionsUpdates() {
        assertTrue(COMPACT.contains("\"matchManagers\":[\"github-actions\"]"),
                "renovate.json should carry a package rule matching the github-actions manager");
        assertTrue(COMPACT.contains("\"groupName\":\"github-actions\""),
                "without a groupName every GitHub Actions update gets its own pull request");
        assertTrue(COMPACT.contains("\"separateMajorMinor\":false"),
                "without separateMajorMinor false a major splits off into a pull request of its own");
    }

    @Test
    @DisplayName("@AC-2 pull requests come in a weekly window, security updates at any time")
    void opensPullRequestsOnceAWeek() {
        assertTrue(COMPACT.contains("\"timezone\":\"Europe/Amsterdam\""),
                "the window is read in the board's timezone");
        assertTrue(COMPACT.contains("\"schedule\":[\"before6amonmonday\"]"),
                "renovate.json should open pull requests in a weekly window");
        assertTrue(COMPACT.contains("\"vulnerabilityAlerts\":{")
                        && COMPACT.contains("\"schedule\":[\"atanytime\"]"),
                "a security update may not wait for the weekly window");
    }

    @Test
    @DisplayName("@AC-3 the Dependency Dashboard is off")
    void keepsNoDependencyDashboardIssue() {
        assertTrue(COMPACT.contains("\"dependencyDashboard\":false"),
                "Renovate would keep a Dependency Dashboard issue open");
    }

    @Test
    @DisplayName("@AC-4 renovate.json mentions automerge nowhere")
    void dropsTheAutomergeRule() {
        // Removed, not set to false: the ruleset on main needs an approval by someone
        // other than the last pusher, so Renovate could never merge anything itself.
        assertFalse(CONFIG.toLowerCase(Locale.ROOT).contains("automerge"),
                "renovate.json should no longer mention automerge");
    }

    @Test
    @DisplayName("@AC-5 renovate.json reads Maven data from Google's Maven Central mirror")
    void readsMavenDataFromTheGoogleMirror() {
        assertTrue(COMPACT.contains("\"matchDatasources\":[\"maven\"]"),
                "renovate.json should carry a package rule matching the maven datasource");
        assertTrue(COMPACT.contains("\"registryUrls\":[\"" + MIRROR_URL + "\"]"),
                "renovate.json should point Maven lookups at " + MIRROR_URL);
    }

    private static String readConfig() {
        Path config = REPO_ROOT.resolve("renovate.json");
        try {
            return Files.readString(config, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + config.toAbsolutePath(), e);
        }
    }
}
