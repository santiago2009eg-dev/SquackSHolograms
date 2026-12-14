package com.squacks.holograms;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * SquackSHolograms - hologramas gigantes con particulas, movimientos, items y cabezas de jugador.
 * Un producto de SquackS.
 */
public class SquackSHolograms extends JavaPlugin {

    private HologramManager manager;

    @Override
    public void onEnable() {
        migrateOldData();
        saveDefaultConfig();
        manager = new HologramManager(this);
        manager.load();
        manager.spawnAll();
        manager.startTask();

        HologramCommand handler = new HologramCommand(this);
        PluginCommand command = getCommand("sqh");
        if (command != null) {
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }
        getLogger().info("SquackSHolograms " + getDescription().getVersion() + " activado con "
                + manager.all().size() + " hologramas.");
    }

    @Override
    public void onDisable() {
        if (manager != null) {
            manager.stopTask();
            manager.save();
            manager.despawnAll();
        }
    }

    public HologramManager getManager() {
        return manager;
    }

    /** Si venias de la version anterior (carpeta CraftWarHolograms), copia tus hologramas automaticamente. */
    private void migrateOldData() {
        File mine = new File(getDataFolder(), "holograms.yml");
        File old = new File(getDataFolder().getParentFile(), "CraftWarHolograms/holograms.yml");
        if (mine.exists() || !old.exists()) return;
        try {
            getDataFolder().mkdirs();
            Files.copy(old.toPath(), mine.toPath(), StandardCopyOption.REPLACE_EXISTING);
            getLogger().info("Hologramas importados desde plugins/CraftWarHolograms/holograms.yml");
        } catch (IOException e) {
            getLogger().warning("No se pudieron importar los hologramas antiguos: " + e.getMessage());
        }
    }
}
