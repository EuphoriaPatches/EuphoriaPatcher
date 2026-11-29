package com.euphoriapatches.euphoria_patcher.integration.iris;

import com.euphoriapatches.euphoria_patcher.logging.EuphoriaLogger;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class IrisColortexAdder {
    private static final int additionalRenderTargets = 16;

    // Iris keeps this set, so it must be a JDK class.
    public static Set<Integer> withAdditionalRenderTargets(Set<Integer> original) {
        int startIndex = 0;
        for (int target : original) {
            startIndex = Math.max(startIndex, target + 1);
        }

        Set<Integer> extended = new LinkedHashSet<>(original);
        for (int i = startIndex; i < startIndex + additionalRenderTargets; i++) {
            extended.add(i);
        }

        debugLog("Extended colortex amount from " + original.size() + " to " + extended.size());
        return Collections.unmodifiableSet(extended);
    }

    private static void debugLog(String message) {
        EuphoriaLogger.debugLog("[IrisColortexAdder] " + message);
    }
}
