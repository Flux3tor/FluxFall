package io.github.fluxFall;

import org.bukkit.plugin.java.JavaPlugin;

public final class FluxFall extends JavaPlugin {

    @Override
    public void onEnable() {
        GameManager gameManager = new GameManager(this);

        getServer().getPluginManager().registerEvents(gameManager, this);
        getCommand("fluxfall").setExecutor(new FluxFallCommand(gameManager));

        getLogger().info("FluxFall enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("FluxFall disabled!");
    }
}