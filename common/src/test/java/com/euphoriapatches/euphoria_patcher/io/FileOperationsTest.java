package com.euphoriapatches.euphoria_patcher.io;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class FileOperationsTest {

    @TempDir
    Path tempDir;

    // ---- readFileAsString ----

    @Test
    void readsTheWholeFileAndKeepsLineBreaks() throws IOException {
        Path file = tempDir.resolve("multi.txt");
        Files.write(file, "line one\r\nline two\nline three".getBytes(StandardCharsets.UTF_8));

        assertEquals("line one\r\nline two\nline three", FileOperations.readFileAsString(file));
    }

    @Test
    void readsUtf8() throws IOException {
        Path file = tempDir.resolve("utf8.txt");
        Files.write(file, "caf\u00e9 \u20ac".getBytes(StandardCharsets.UTF_8));

        assertEquals("caf\u00e9 \u20ac", FileOperations.readFileAsString(file));
    }

    @Test
    void emptyFileGivesEmptyString() throws IOException {
        Path file = tempDir.resolve("empty.txt");
        Files.write(file, new byte[0]);

        assertEquals("", FileOperations.readFileAsString(file));
    }

    @Test
    void returnsNullForMissingFileAndNullPath() {
        assertNull(FileOperations.readFileAsString(tempDir.resolve("nope.txt")));
        assertNull(FileOperations.readFileAsString(null));
    }

    @Test
    void returnsNullForInvalidUtf8InsteadOfGuessing() throws IOException {
        Path file = tempDir.resolve("broken.txt");
        Files.write(file, new byte[]{'a', (byte) 0xff, (byte) 0xfe, 'b'});

        assertNull(FileOperations.readFileAsString(file));
    }

    // ---- deleteRecursively ----

    @Test
    void deletesAFolderWithEverythingInIt() throws IOException {
        Path root = tempDir.resolve("pack");
        Files.createDirectories(root.resolve("shaders/lib/deeper"));
        write(root.resolve("shaders/lib/deeper/a.glsl"), "a");
        write(root.resolve("shaders/b.glsl"), "b");
        write(root.resolve("top.txt"), "top");

        FileOperations.deleteRecursively(root);

        assertFalse(Files.exists(root));
        assertFalse(Files.exists(root.resolve("shaders/lib/deeper/a.glsl")));
    }

    @Test
    void deletesASingleFile() throws IOException {
        Path file = tempDir.resolve("single.txt");
        write(file, "x");

        FileOperations.deleteRecursively(file);

        assertFalse(Files.exists(file));
    }

    @Test
    void deletesAnEmptyFolder() throws IOException {
        Path empty = Files.createDirectory(tempDir.resolve("empty"));

        FileOperations.deleteRecursively(empty);

        assertFalse(Files.exists(empty));
    }

    @Test
    void throwsForAPathThatDoesNotExist() {
        assertThrows(NoSuchFileException.class, () -> FileOperations.deleteRecursively(tempDir.resolve("missing")));
    }

    @Test
    void deletingALinkKeepsWhatItPointsTo() throws Exception {
        Path target = realFolderWithFile("target");
        Path link = tempDir.resolve("link");
        Assumptions.assumeTrue(createDirectoryLink(link, target), "cannot create a symlink or junction here");

        FileOperations.deleteRecursively(link);

        assertFalse(Files.exists(link, java.nio.file.LinkOption.NOFOLLOW_LINKS), "the link itself must be gone");
        assertTrue(Files.exists(target.resolve("keep/precious.txt")), "the target and its content must be untouched");
    }

    @Test
    void deletingAFolderWithALinkInsideKeepsWhatTheLinkPointsTo() throws Exception {
        Path target = realFolderWithFile("target");
        Path holder = tempDir.resolve("holder");
        Files.createDirectories(holder.resolve("inner"));
        write(holder.resolve("inner/own.txt"), "own");
        Assumptions.assumeTrue(createDirectoryLink(holder.resolve("link"), target), "cannot create a symlink or junction here");

        FileOperations.deleteRecursively(holder);

        assertFalse(Files.exists(holder), "the folder and its own files must be gone");
        assertTrue(Files.exists(target.resolve("keep/precious.txt")), "the target and its content must be untouched");
    }

    // ---- helpers ----

    private Path realFolderWithFile(String name) throws IOException {
        Path folder = tempDir.resolve(name);
        Files.createDirectories(folder.resolve("keep"));
        write(folder.resolve("keep/precious.txt"), "precious");
        return folder;
    }

    private static void write(Path file, String content) throws IOException {
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Creates a directory junction on Windows (no admin rights needed) or a symbolic link elsewhere.
     * @return false if the link could not be created, so the calling test can be skipped
     */
    private static boolean createDirectoryLink(Path link, Path target) throws Exception {
        try {
            if (System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win")) {
                Process process = new ProcessBuilder("cmd", "/c", "mklink", "/J", link.toString(), target.toString())
                        .redirectErrorStream(true).start();
                process.getInputStream().close();
                if (process.waitFor() != 0) {
                    return false;
                }
            } else {
                Files.createSymbolicLink(link, target);
            }
            return Files.exists(link);
        } catch (IOException | UnsupportedOperationException e) {
            return false;
        }
    }
}
