package com.isaac.artifactofposeidon;

import org.bukkit.plugin.java.JavaPlugin;

public class ArtifactOfPoseidon extends JavaPlugin {

    private ArtifactOfPoseidonListener listener;

    @Override
    public void onEnable() {
        listener = new ArtifactOfPoseidonListener(this);
        getServer().getPluginManager().registerEvents(listener, this);
        getCommand("artifactofposeidon").setExecutor(listener);
    }
}
