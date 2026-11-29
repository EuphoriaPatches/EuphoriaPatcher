package com.euphoriapatches.euphoria_patcher.util.mod;

import com.euphoriapatches.euphoria_patcher.TestEnvironment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.UnsupportedEncodingException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ModsDirectoryTest {

    @TempDir
    Path gameDirectory;

    @BeforeAll
    static void setUp() {
        TestEnvironment.init();
    }

    @AfterEach
    void removeModSwitcher() {
        TestEnvironment.setModsCanChange(false);
    }

    private static void assertJarPath(String expected, String uri) throws UnsupportedEncodingException {
        assertEquals(expected, ModsDirectory.getJarPath(uri));
    }

    @Test
    void aLinuxOrMacPathKeepsItsLeadingSlash() throws Exception {
        assertJarPath("/home/me/.minecraft/mods/EP.jar", "file:/home/me/.minecraft/mods/EP.jar");
        assertJarPath("/Users/me/mods/EP.jar", "jar:file:/Users/me/mods/EP.jar!/");
        assertJarPath("/home/me/mods/EP.jar", "union:/home/me/mods/EP.jar%23123!/");
    }

    @Test
    void aWindowsPathStartsWithTheDriveLetter() throws Exception {
        assertJarPath("C:/Users/me/mods/EP.jar", "file:/C:/Users/me/mods/EP.jar");
        assertJarPath("C:/mods/EP.jar", "union:/C:/mods/EP.jar%23123!/");
    }

    @Test
    void aNetworkPathStaysOne() throws Exception {
        assertJarPath("////server/share/mods/EP.jar", "file:////server/share/mods/EP.jar");
    }

    @Test
    void encodedCharactersAreDecodedAndAPlusStays() throws Exception {
        assertJarPath("/home/me/My Games+#/EP.jar", "file:/home/me/My%20Games+%23/EP.jar");
    }

    @Test
    void aUriWithoutAJarGivesNothing() throws Exception {
        assertNull(ModsDirectory.getJarPath("file:/home/me/build/classes/"));
    }

    @Test
    void theUriOfARealJarLeadsBackToIt() throws Exception {
        File jar = gameDirectory.resolve("my mods+#").resolve("EP.jar").toFile().getAbsoluteFile();

        assertEquals(jar, new File(ModsDirectory.getJarPath(jar.toURI().toString())));
    }

    @Test
    void withAModSwitcherOnlyTheModsFolderIsTrusted() throws Exception {
        Path modsFolder = Files.createDirectories(ModLoaderSpecifics.modsFolder());
        Path downloads = Files.createDirectories(gameDirectory.resolve("Downloads"));
        TestEnvironment.setModsCanChange(true);

        assertFalse(ModsDirectory.isOutsideModsFolder(modsFolder));
        assertFalse(ModsDirectory.isOutsideModsFolder(modsFolder.resolve("..").resolve(modsFolder.getFileName())));
        assertTrue(ModsDirectory.isOutsideModsFolder(downloads));
        assertTrue(ModsDirectory.isOutsideModsFolder(gameDirectory.resolve("hotwire/store/i5Yuafoq")));
    }

    @Test
    void withoutOneTheFolderOfTheJarIsUsedWhereverItIs() {
        assertFalse(ModsDirectory.isOutsideModsFolder(gameDirectory.resolve("my-own-mods")));
    }
}
