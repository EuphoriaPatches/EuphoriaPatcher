package com.euphoriapatches.euphoria_patcher.services;

import com.euphoriapatches.euphoria_patcher.PatchInfo;
import com.euphoriapatches.euphoria_patcher.TestEnvironment;
import com.euphoriapatches.euphoria_patcher.util.UserPersistentData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class IncompleteShaderTest {

    @TempDir
    Path shaderpacks;

    @BeforeAll
    static void setUpEnvironment() {
        TestEnvironment.init();
    }

    private ShaderDetector detector() {
        // the file list comes from the patch, which is not in the repository
        assumeTrue(PatchLibrary.getFailure() == null, "no bundled patch");
        return new ShaderDetector("Complementary", "EuphoriaPatches", PatchInfo.VERSION, PatchInfo.PATCH_VERSION,
                "shaders/lib/common.glsl", "shaders/lib/misc/myFile.glsl", shaderpacks);
    }

    private Path incompletePack() throws IOException {
        Path pack = Files.createDirectories(shaderpacks.resolve("Pack/shaders")).getParent();
        String version = PatchInfo.PATCH_VERSION.replace("_", "");
        Files.write(pack.resolve("shaders/pack.json"), ("{\"version\": \"" + version + "\"}").getBytes(StandardCharsets.UTF_8));
        return pack;
    }

    @Test
    void deletesAFolderThatWasNeverComplete() throws IOException {
        ShaderDetector detector = detector();
        Path pack = incompletePack();

        UserPersistentData.rememberAlternativeShaderNames("Pack", "Other");

        assertTrue(detector.deleteIfIncomplete(pack));
        assertFalse(Files.exists(pack));
        // forgotten, so it is created again, unlike one the user deleted
        assertFalse(UserPersistentData.hasKnownAlternativeShaderName("Pack"));
        assertTrue(UserPersistentData.hasKnownAlternativeShaderName("Other"));
    }

    @Test
    void keepsAFolderMarkedByThisInstall() throws IOException {
        ShaderDetector detector = detector();
        Path pack = incompletePack();
        detector.markComplete(pack);

        assertFalse(detector.deleteIfIncomplete(pack));
        assertTrue(Files.exists(pack));
    }

    @Test
    void ignoresAMarkerFromAnotherInstall() throws IOException {
        ShaderDetector detector = detector();
        Path pack = incompletePack();
        String version = PatchInfo.PATCH_VERSION.replace("_", "");
        Files.write(pack.resolve(ShaderDetector.COMPLETE_MARKER), (version + "\nanother").getBytes(StandardCharsets.UTF_8));

        assertTrue(detector.deleteIfIncomplete(pack));
    }
}
