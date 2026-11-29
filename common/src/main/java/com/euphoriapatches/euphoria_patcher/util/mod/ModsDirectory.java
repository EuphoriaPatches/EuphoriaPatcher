package com.euphoriapatches.euphoria_patcher.util.mod;

import com.euphoriapatches.euphoria_patcher.EuphoriaPatcher;
import com.euphoriapatches.euphoria_patcher.logging.EuphoriaLogger;

import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModsDirectory {

    private static Path modsDirectory;


    /**
     * Get the mods directory path
     * @return Path to the mods directory
     */
    public static Path get() {
        if (modsDirectory == null) {
            modsDirectory = findModsDirectory();
            debugLog("Found mods directory: " + modsDirectory);
        } else {
            debugLog("Using cached mods directory: " + modsDirectory);
        }
        return modsDirectory;
    }

    private static Path findModsDirectory() {

        Path currentModLocation = getCurrentModLocation();
        if (currentModLocation != null) {
            debugLog("EuphoriaPatcher mod is running from: " + currentModLocation);
            if (isOutsideModsFolder(currentModLocation)) {
                debugLog("That is not a mods folder, using: " + ModLoaderSpecifics.modsFolder());
                return ModLoaderSpecifics.modsFolder();
            }
            return currentModLocation;
        }
        return ModLoaderSpecifics.modsFolder();
    }

    public static boolean isRunningOutsideModsFolder() {
        Path currentModLocation = getCurrentModLocation();
        return currentModLocation != null && isOutsideModsFolder(currentModLocation);
    }

    // Hotwire can run an added jar from wherever the player picked it, such as the downloads folder
    static boolean isOutsideModsFolder(Path location) {
        if (!ModLoaderSpecifics.canModsChangeAtRuntimeStatic()) {
            return false;
        }
        try {
            return !Files.isSameFile(location, ModLoaderSpecifics.modsFolder());
        } catch (IOException e) {
            debugLog("Could not compare " + location + " with the mods folder: " + e);
            return true;
        }
    }

    private static Path getCurrentModLocation() {
        try {
            java.net.URI uri = EuphoriaPatcher.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            String uriString = uri.toString();

            debugLog("Code source URI: " + uriString + " (scheme: " + uri.getScheme() + ")");

            String jarPath = getJarPath(uriString);
            if (jarPath == null) {
                debugLog("Could not find .jar in URI");
                return null;
            }

            debugLog("Extracted JAR path: " + jarPath);
            Path jarFile = new File(jarPath).toPath();
            debugLog("Mod JAR file: " + jarFile);
            return jarFile.getParent();

        } catch (Exception e) {
            debugLog("Could not determine current mod location: " + e.getMessage());
            return null;
        }
    }

    // Null if there is no jar in the URI
    static String getJarPath(String uriString) throws UnsupportedEncodingException {
        int jarIndex = uriString.indexOf(".jar");
        if (jarIndex == -1) {
            return null;
        }
        String jarPath = uriString.substring(0, jarIndex + 4);

        // The slash after the scheme is the root of a Linux or macOS path
        for (String scheme : new String[]{"union:", "jar:file:", "file:", "jar:"}) {
            if (jarPath.startsWith(scheme)) {
                jarPath = jarPath.substring(scheme.length());
                break;
            }
        }

        // URLDecoder would turn "+" into a space
        jarPath = URLDecoder.decode(jarPath.replace("+", "%2B"), "UTF-8");

        // /C:/ -> C:/
        if (jarPath.length() > 2 && jarPath.charAt(0) == '/' && jarPath.charAt(2) == ':') {
            jarPath = jarPath.substring(1);
        }
        return jarPath;
    }

    private static void debugLog(String message) {
        EuphoriaLogger.debugLog("[ModDirectory] " + message);
    }
}
