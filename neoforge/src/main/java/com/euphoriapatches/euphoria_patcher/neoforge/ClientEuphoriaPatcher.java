package com.euphoriapatches.euphoria_patcher.neoforge;

import com.euphoriapatches.euphoria_patcher.EuphoriaPatcher;
import com.euphoriapatches.euphoria_patcher.util.mod.ModLoaderSpecifics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.common.Mod;

@Mod("euphoria_patcher")
public class ClientEuphoriaPatcher {

    public ClientEuphoriaPatcher() {
        // Check if we're on server and abort if so
        if (isDedicatedServer()) {
            System.err.println("[EuphoriaPatcher] Server Detected! The Euphoria Patcher Mod disables itself gracefully on a server. Disabling...");
            return;
        }

        NeoforgeModLoaderSpecifics neoforgeSpecifics = new NeoforgeModLoaderSpecifics();
        ModLoaderSpecifics.setInstance(neoforgeSpecifics);

        new EuphoriaPatcher();
    }

    private static boolean isDedicatedServer() {
        try {
            // getDist() replaced the dist field in NeoForge 1.21.10+
            return FMLEnvironment.class.getMethod("getDist").invoke(null) == Dist.DEDICATED_SERVER;
        } catch (NoSuchMethodException e) {
            return FMLEnvironment.dist == Dist.DEDICATED_SERVER;
        } catch (Throwable t) {
            return false;
        }
    }

}
