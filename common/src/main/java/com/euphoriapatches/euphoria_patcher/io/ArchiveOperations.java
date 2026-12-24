package com.euphoriapatches.euphoria_patcher.io;

import com.euphoriapatches.euphoria_patcher.EuphoriaPatcher;
import com.euphoriapatches.euphoria_patcher.logging.EuphoriaLogger;
import com.euphoriapatches.shaderpatcher.ShaderPatcher;
import com.euphoriapatches.shaderpatcher.exception.ShaderPatcherException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ArchiveOperations {

    private static void debugLog(String message) {
        EuphoriaLogger.debugLog("[ArchiveOperations] " + message);
    }

    /**
     * Unpacks a zip shader into a folder. A folder is returned as is, nothing is copied.
     * Returns null (after logging) if the archive cannot be extracted.
     */
    public static Path extract(Path source, Path targetDir, String operationName) {
        debugLog("Extracting: " + source.getFileName() + " to " + targetDir);
        if (Files.isDirectory(source)) {
            debugLog("Source is already a directory, no extraction needed");
            return source; // Already a directory
        }
        try {
            ShaderPatcher.extract(source, targetDir);
            debugLog("Extraction completed successfully");
            return targetDir;
        } catch (ShaderPatcherException e) {
            debugLog("Error " + operationName + ": " + e.getMessage());
            EuphoriaPatcher.log(2, "Error " + operationName + ": " + e.getMessage());
            return null;
        }
    }

    private static String normalizeZipEntryPath(String path) {
        String normalized = path.replace("\\", "/");
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    /**
     * Finds an entry by exact path first, then by the same path nested one directory deeper.
     * Example fallback: "folder/shaders/file.glsl" for requested "shaders/file.glsl".
     */
    private static ZipEntry findEntryWithOptionalSingleTopLevelFolder(ZipFile zipFile, String filePathInZip) {
        String normalizedPath = normalizeZipEntryPath(filePathInZip);

        ZipEntry exactMatch = zipFile.getEntry(normalizedPath);
        if (exactMatch != null && !exactMatch.isDirectory()) {
            return exactMatch;
        }

        String nestedSuffix = "/" + normalizedPath;
        Enumeration<? extends ZipEntry> entries = zipFile.entries();
        while (entries.hasMoreElements()) {
            ZipEntry candidate = entries.nextElement();
            if (candidate == null || candidate.isDirectory()) {
                continue;
            }

            String candidatePath = normalizeZipEntryPath(candidate.getName());
            if (!candidatePath.endsWith(nestedSuffix)) {
                continue;
            }

            String topLevelFolder = candidatePath.substring(0, candidatePath.length() - nestedSuffix.length());
            if (!topLevelFolder.isEmpty() && topLevelFolder.indexOf('/') == -1) {
                debugLog("Resolved nested zip entry: " + candidatePath + " for requested path: " + normalizedPath);
                return candidate;
            }
        }

        return null;
    }

    /**
     * Check if a file exists inside a zip archive
     * @param zipPath Path to the zip file
     * @param filePathInZip Path to the file inside the zip (e.g., "shaders/myFile.glsl")
     * @return true if the file exists in the zip
     */
    public static boolean fileExistsInZip(Path zipPath, String filePathInZip) {
        if (!Files.exists(zipPath) || !zipPath.toString().endsWith(".zip")) {
            return false;
        }

        int maxAttempts = 3;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try (ZipFile zipFile = new ZipFile(zipPath.toFile())) {
                ZipEntry entry = findEntryWithOptionalSingleTopLevelFolder(zipFile, filePathInZip);
                boolean exists = entry != null && !entry.isDirectory();

                debugLog("Checked for " + filePathInZip + " in " + zipPath.getFileName() + ": " + exists + " (attempt " + attempt + ")");
                return exists;

            } catch (IOException e) {
                debugLog("Error checking file in zip (attempt " + attempt + "): " + e.getMessage());
            }
        }

        debugLog("Failed after " + maxAttempts + " attempts, returning false");
        return false;
    }

    /**
     * Read a file's content from a zip archive
     * @param zipPath Path to the zip file
     * @param filePathInZip Path to the file inside the zip (e.g., "shaders/pack.json")
     * @return The file content as a String, or null if the file doesn't exist or an error occurs
     */
    public static String readFileFromZip(Path zipPath, String filePathInZip) {
        if (!Files.exists(zipPath) || !zipPath.toString().endsWith(".zip")) {
            return null;
        }

        try (ZipFile zipFile = new ZipFile(zipPath.toFile())) {
            ZipEntry entry = findEntryWithOptionalSingleTopLevelFolder(zipFile, filePathInZip);
            if (entry == null || entry.isDirectory()) {
                debugLog("File not found in zip: " + filePathInZip);
                return null;
            }

            // Read the file content
            StringBuilder content = new StringBuilder();
            try (java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(zipFile.getInputStream(entry), java.nio.charset.StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line).append("\n");
                }
            }

            debugLog("Read " + content.length() + " bytes from " + filePathInZip + " in " + zipPath.getFileName());
            return content.toString();
        } catch (IOException e) {
            debugLog("Error reading file from zip: " + e.getMessage());
            return null;
        }
    }
}
