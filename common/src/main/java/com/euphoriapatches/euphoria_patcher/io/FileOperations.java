package com.euphoriapatches.euphoria_patcher.io;

import com.euphoriapatches.euphoria_patcher.EuphoriaPatcher;
import com.euphoriapatches.euphoria_patcher.logging.EuphoriaLogger;
import org.apache.commons.io.FileUtils;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;

public class FileOperations {

    private static void debugLog(String message) {
        EuphoriaLogger.debugLog("[FileOperations] " + message);
    }

    /**
     * Read a file's content as a string
     * @param filePath Path to the file
     * @return The file content as a String, or null if the file does not exist, cannot be read or is not valid UTF-8
     */
    public static String readFileAsString(Path filePath) {
        if (filePath == null || !Files.exists(filePath)) {
            return null;
        }

        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(Files.readAllBytes(filePath))).toString();
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Deletes a file, or a folder with everything in it. A symbolic link or junction is only removed itself, what it
     * points to is never entered, so a linked shaderpacks folder cannot lose its real contents.
     * Stops at the first entry that cannot be deleted, which is reported by the thrown exception.
     */
    public static void deleteRecursively(Path path) throws IOException {
        if (isRealDirectory(path)) {
            try (DirectoryStream<Path> entries = Files.newDirectoryStream(path)) {
                for (Path entry : entries) {
                    deleteRecursively(entry);
                }
            }
        }
        Files.delete(path);
    }

    // Java reports a Windows junction as isDirectory + isOther (not as a symbolic link), so both have to be checked
    private static boolean isRealDirectory(Path path) throws IOException {
        BasicFileAttributes attributes = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        return attributes.isDirectory() && !attributes.isSymbolicLink() && !attributes.isOther();
    }

    /**
     * Create a temporary directory for shader operations
     */
    public static Path createTempDirectory() {
        try {
            Path temp = Files.createTempDirectory("euphoria-patcher-");
            debugLog("Created temporary directory: " + temp);
            return temp;
        } catch (IOException e) {
            debugLog("Error creating temporary directory: " + e.getMessage());
            EuphoriaPatcher.log(3, "Error creating temporary directory: " + e.getMessage());
            return null;
        }
    }

    /**
     * Cleans up a temporary directory
     */
    public static void deleteTempDirectory(Path tempDir) {
        if (tempDir == null || !Files.exists(tempDir)) {
            debugLog("Temp directory is null or does not exist: " + tempDir);
            return;
        }
        try {
            debugLog("Cleaning up temp directory: " + tempDir);
            FileUtils.deleteDirectory(tempDir.toFile());
        } catch (IOException e) {
            debugLog("Failed to clean up temp directory: " + e.getMessage());
        }
    }
}
