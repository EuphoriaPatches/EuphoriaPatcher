package com.euphoriapatches.euphoria_patcher.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class ArchiveOperationsTest {

    @TempDir
    Path tempDir;

    // ---- reading from zip files ----

    @Test
    void findsAndReadsAFileAtTheExactPath() throws IOException {
        Path zip = zip("exact.zip", "shaders/pack.json", "{\"version\": \"1\"}");

        assertTrue(ArchiveOperations.fileExistsInZip(zip, "shaders/pack.json"));
        // The file is read line by line, every line (also the last one) is returned with a "\n" after it
        assertEquals("{\"version\": \"1\"}\n", ArchiveOperations.readFileFromZip(zip, "shaders/pack.json"));
    }

    @Test
    void textInsideTheZipIsReadAsUtf8WhateverTheDefaultEncodingIs() throws IOException {
        String text = "caf\u00e9 \u20ac \u65e5\u672c";
        Path zip = zip("utf8.zip", "shaders/pack.json", text);

        assertEquals(text + "\n", ArchiveOperations.readFileFromZip(zip, "shaders/pack.json"));
    }

    @Test
    void findsTheFileInsideASingleTopLevelFolder() throws IOException {
        Path zip = zip("nested.zip", "TopFolder/shaders/pack.json", "nested");

        assertTrue(ArchiveOperations.fileExistsInZip(zip, "shaders/pack.json"));
        assertEquals("nested\n", ArchiveOperations.readFileFromZip(zip, "shaders/pack.json"));
    }

    @Test
    void doesNotLookMoreThanOneFolderDeep() throws IOException {
        Path zip = zip("deep.zip", "A/B/shaders/pack.json", "too deep");

        assertFalse(ArchiveOperations.fileExistsInZip(zip, "shaders/pack.json"));
        assertNull(ArchiveOperations.readFileFromZip(zip, "shaders/pack.json"));
    }

    @Test
    void acceptsBackslashesAndALeadingSlashInTheRequestedPath() throws IOException {
        Path zip = zip("slashes.zip", "shaders/pack.json", "x");

        assertTrue(ArchiveOperations.fileExistsInZip(zip, "\\shaders\\pack.json"));
    }

    @Test
    void aFolderEntryDoesNotCountAsAFile() throws IOException {
        Path zip = tempDir.resolve("folder-entry.zip");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            out.putNextEntry(new ZipEntry("shaders/pack.json/"));
            out.closeEntry();
        }

        assertFalse(ArchiveOperations.fileExistsInZip(zip, "shaders/pack.json"));
        assertNull(ArchiveOperations.readFileFromZip(zip, "shaders/pack.json"));
    }

    @Test
    void reportsMissingEntriesAndUnusableArchives() throws IOException {
        Path zip = zip("other.zip", "shaders/other.txt", "x");
        Path notAZip = tempDir.resolve("not-a-zip.zip");
        write(notAZip, "this is not a zip");
        Path wrongExtension = tempDir.resolve("data.txt");
        write(wrongExtension, "x");

        assertFalse(ArchiveOperations.fileExistsInZip(zip, "shaders/pack.json"));
        assertNull(ArchiveOperations.readFileFromZip(zip, "shaders/pack.json"));
        assertFalse(ArchiveOperations.fileExistsInZip(notAZip, "shaders/pack.json"));
        assertNull(ArchiveOperations.readFileFromZip(notAZip, "shaders/pack.json"));
        assertFalse(ArchiveOperations.fileExistsInZip(wrongExtension, "shaders/pack.json"));
        assertFalse(ArchiveOperations.fileExistsInZip(tempDir.resolve("missing.zip"), "shaders/pack.json"));
        assertNull(ArchiveOperations.readFileFromZip(tempDir.resolve("missing.zip"), "shaders/pack.json"));
    }

    // ---- helpers ----

    private static void write(Path file, String content) throws IOException {
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
    }

    private Path zip(String name, String entryName, String content) throws IOException {
        Path zip = tempDir.resolve(name);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            out.putNextEntry(new ZipEntry(entryName));
            out.write(content.getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }
        return zip;
    }
}
