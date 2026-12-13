package nl.onnoh.mdg.renovate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Check for the acceptance criterion of ONN-583: Maven Central answers HTTP 429 to Mend's
 * shared runners, and a single failed lookup leaves every update branch unchanged, so
 * Renovate reads Maven data from Google's public mirror of Maven Central instead. The
 * automerge rule stays as it is. The Maven build itself keeps using Central.
 */
class RenovateConfigTest {

    private static final String MIRROR_URL =
            "https://maven-central.storage-download.googleapis.com/maven2/";

    private static final String CONFIG = readConfig();
    private static final String COMPACT = CONFIG.replaceAll("\\s+", "");

    @Test
    @DisplayName("@AC-1 renovate.json keeps the automerge rule for minor, patch, pin and digest updates")
    void keepsTheAutomergeRule() {
        assertTrue(COMPACT.contains("\"matchUpdateTypes\":[\"minor\",\"patch\",\"pin\",\"digest\"]"),
                "renovate.json should keep the automerge rule's update types");
        assertTrue(COMPACT.contains("\"automerge\":true"),
                "renovate.json should keep \"automerge\": true");
    }

    @Test
    @DisplayName("@AC-1 renovate.json reads Maven data from Google's Maven Central mirror")
    void readsMavenDataFromTheGoogleMirror() {
        assertTrue(COMPACT.contains("\"matchDatasources\":[\"maven\"]"),
                "renovate.json should carry a package rule matching the maven datasource");
        assertTrue(COMPACT.contains("\"registryUrls\":[\"" + MIRROR_URL + "\"]"),
                "renovate.json should point Maven lookups at " + MIRROR_URL);
    }

    private static String readConfig() {
        Path config = Path.of(System.getProperty("user.dir"), "renovate.json");
        try {
            return Files.readString(config, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + config.toAbsolutePath(), e);
        }
    }
}
