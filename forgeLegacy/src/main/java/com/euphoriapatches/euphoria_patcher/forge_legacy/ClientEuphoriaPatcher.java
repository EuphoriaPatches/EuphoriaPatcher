package com.euphoriapatches.euphoria_patcher.forge_legacy;

import com.euphoriapatches.euphoria_patcher.EuphoriaPatcher;
import com.euphoriapatches.euphoria_patcher.util.mod.ModLoaderSpecifics;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;

@Mod(modid= ClientEuphoriaPatcher.MODID, name = ClientEuphoriaPatcher.NAME)
public class ClientEuphoriaPatcher {
    public static final String MODID = "euphoria_patcher";
    public static final String NAME = "Euphoria Patcher";

    public ClientEuphoriaPatcher() {
        // Check if we're on server and abort if so
        if (FMLCommonHandler.instance().getSide().isServer()) {
            System.err.println("[EuphoriaPatcher] Server Detected! The Euphoria Patcher Mod disables itself gracefully on a server. Disabling...");
            return;
        }

        ForgeLegacyModLoaderSpecifics forgeLegacySpecifics = new ForgeLegacyModLoaderSpecifics();
        ModLoaderSpecifics.setInstance(forgeLegacySpecifics);

        new EuphoriaPatcher();
    }
}
