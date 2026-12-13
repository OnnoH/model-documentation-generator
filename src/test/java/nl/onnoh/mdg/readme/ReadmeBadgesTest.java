package nl.onnoh.mdg.readme;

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
 * Checks for the EARS acceptance criteria of ONN-579: since the repository is the board's
 * own and no longer part of the Camunda Community Hub, the README carries no hub badges
 * and no links into the hub, while the compatibility and licence badges stay.
 * Every test display name carries the matching @AC-n tag.
 */
class ReadmeBadgesTest {

    private static final String LICENSE_BADGE =
            "[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)]"
                    + "(https://opensource.org/licenses/Apache-2.0)";
    private static final String COMPATIBILITY_BADGE =
            "![Compatible with: Camunda Platform 8]"
                    + "(https://img.shields.io/badge/Compatible%20with-Camunda%20Platform%208-0072Ce)";

    private static final String README = readReadme();

    @Test
    @DisplayName("@AC-1 The README has no Community Extension badge and no link to the hub's community repo")
    void readmeHasNoCommunityExtensionBadge() {
        assertFalse(README.contains("Community%20Extension"),
                "README should not carry the \"Community Extension\" badge any more");
        assertFalse(lowerCaseReadme().contains("camunda-community-hub/community"),
                "README should not link to camunda-community-hub/community any more");
    }

    @Test
    @DisplayName("@AC-2 The README has no Lifecycle: Stable badge and no link to the hub's extension lifecycle")
    void readmeHasNoLifecycleBadge() {
        assertFalse(README.contains("Lifecycle-Stable"),
                "README should not carry the \"Lifecycle: Stable\" badge any more");
        assertFalse(lowerCaseReadme().contains("extension-lifecycle.md"),
                "README should not link to the hub's extension-lifecycle.md any more");
    }

    @Test
    @DisplayName("@AC-3 The README keeps the compatibility badge, without a link to the hub")
    void readmeKeepsCompatibilityBadgeWithoutHubLink() {
        assertTrue(README.contains(COMPATIBILITY_BADGE),
                "README should keep the \"Compatible with: Camunda Platform 8\" badge as a plain image: "
                        + COMPATIBILITY_BADGE);
        assertFalse(README.contains("[" + COMPATIBILITY_BADGE + "]"),
                "the compatibility badge should not be wrapped in a link");
    }

    @Test
    @DisplayName("@AC-4 The README keeps the Apache 2.0 licence badge unchanged")
    void readmeKeepsLicenceBadge() {
        assertTrue(README.contains(LICENSE_BADGE),
                "README should keep the Apache 2.0 licence badge unchanged: " + LICENSE_BADGE);
    }

    private String lowerCaseReadme() {
        return README.toLowerCase(Locale.ROOT);
    }

    private static String readReadme() {
        Path readme = Path.of(System.getProperty("user.dir"), "README.md");
        try {
            return Files.readString(readme, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + readme.toAbsolutePath(), e);
        }
    }
}
