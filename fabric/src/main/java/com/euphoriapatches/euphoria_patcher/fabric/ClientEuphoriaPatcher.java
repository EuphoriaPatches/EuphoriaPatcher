package com.euphoriapatches.euphoria_patcher.fabric;

import com.euphoriapatches.euphoria_patcher.EuphoriaPatcher;
import com.euphoriapatches.euphoria_patcher.util.mod.ModLoaderSpecifics;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public class ClientEuphoriaPatcher implements ModInitializer {
    @Override
    public void onInitialize() {
        // Check if we're on server and abort if so
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
            System.err.println("[EuphoriaPatcher] Server Detected! The Euphoria Patcher Mod disables itself gracefully on a server. Disabling...");
            return;
        }

        // Initialize Fabric-specific ModLoaderSpecifics
        FabricModLoaderSpecifics fabricSpecifics = new FabricModLoaderSpecifics();
        ModLoaderSpecifics.setInstance(fabricSpecifics);

        // Initialize the common EuphoriaPatcher
        new EuphoriaPatcher();
    }
}
