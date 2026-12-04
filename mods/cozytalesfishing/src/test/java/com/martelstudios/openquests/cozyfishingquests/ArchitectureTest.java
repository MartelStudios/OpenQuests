package com.martelstudios.openquests.cozyfishingquests;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;

class ArchitectureTest {

    @Test
    void onlyCozyPackageImportsCozyTalesFishing() throws Exception {
        Path sources = Path.of("src/main/java");
        Path boundary = sources.resolve("com/martelstudios/openquests/cozyfishingquests/cozy");
        try (var paths = Files.walk(sources)) {
            for (Path file : paths.filter(path -> path.toString().endsWith(".java")).toList()) {
                if (!file.startsWith(boundary)) {
                    assertFalse(Files.readString(file).contains("com.hexvane"), file.toString());
                }
            }
        }
    }
}
