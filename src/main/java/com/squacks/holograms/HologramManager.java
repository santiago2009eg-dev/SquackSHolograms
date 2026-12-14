package com.squacks.holograms;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HologramManager {

    private final SquackSHolograms plugin;
    private final Map<String, Hologram> holograms = new LinkedHashMap<>();
    private final File file;
    private BukkitTask particleTask;
    private BukkitTask moveTask;
    private int tickCounter = 0;
    private double particleTime = 0;
    private double moveTime = 0;

    public HologramManager(SquackSHolograms plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "holograms.yml");
    }

    public Collection<Hologram> all() {
        return holograms.values();
    }

    public List<String> names() {
        return new ArrayList<>(holograms.keySet());
    }

    public Hologram get(String name) {
        return holograms.get(name.toLowerCase(Locale.ROOT));
    }

    public Hologram create(String name, Location loc, String firstLine) {
        Location l = loc.clone();
        l.setYaw(0f);
        l.setPitch(0f);
        Hologram h = new Hologram(plugin, name.toLowerCase(Locale.ROOT), l);
        if (firstLine != null) h.lines.add(firstLine);
        holograms.put(h.name, h);
        h.spawn();
        save();
        return h;
    }

    public boolean remove(String name) {
        Hologram h = holograms.remove(name.toLowerCase(Locale.ROOT));
        if (h == null) return false;
        h.despawn();
        releaseTicketAt(h.location.getWorld(), h.location.getBlockX() >> 4, h.location.getBlockZ() >> 4);
        save();
        return true;
    }

    public void move(Hologram h, Location newLoc) {
        World oldWorld = h.location.getWorld();
        int ocx = h.location.getBlockX() >> 4;
        int ocz = h.location.getBlockZ() >> 4;
        h.despawn();
        h.location = newLoc.clone();
        h.location.setYaw(0f);
        h.location.setPitch(0f);
        releaseTicketAt(oldWorld, ocx, ocz);
        h.spawn();
    }

    private void releaseTicketAt(World w, int cx, int cz) {
        if (w == null) return;
        for (Hologram o : holograms.values()) {
            if (o.location.getWorld() == w
                    && (o.location.getBlockX() >> 4) == cx
                    && (o.location.getBlockZ() >> 4) == cz) {
                return;
            }
        }
        w.removePluginChunkTicket(cx, cz, plugin);
    }

    public void spawnAll() {
        for (Hologram h : holograms.values()) h.spawn();
    }

    public void despawnAll() {
        for (Hologram h : holograms.values()) h.despawn();
    }

    // ---------- Persistencia ----------

    public void load() {
        holograms.clear();
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("holograms");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(key);
            if (s == null) continue;
            Hologram h = Hologram.read(plugin, key.toLowerCase(Locale.ROOT), s);
            if (h == null) {
                plugin.getLogger().warning("No se pudo cargar el holograma '" + key + "' (mundo no encontrado).");
                continue;
            }
            holograms.put(h.name, h);
        }
    }

    public void save() {
        plugin.getDataFolder().mkdirs();
        YamlConfiguration yaml = new YamlConfiguration();
        ConfigurationSection root = yaml.createSection("holograms");
        for (Hologram h : holograms.values()) {
            h.write(root.createSection(h.name));
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar holograms.yml: " + e.getMessage());
        }
    }

    // ---------- Tareas ----------

    public void startTask() {
        stopTask();
        final int interval = Math.max(1, plugin.getConfig().getInt("particle-interval-ticks", 5));
        final int max = Math.max(1, plugin.getConfig().getInt("max-particles-per-effect", 300));
        final int mInterval = Math.max(1, Math.min(59, plugin.getConfig().getInt("movement-interval-ticks", 2)));
        final int checkEvery = Math.max(1, 100 / interval);

        particleTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            tickCounter++;
            particleTime += interval / 20.0;
            boolean check = tickCounter % checkEvery == 0;
            for (Hologram h : holograms.values()) {
                if (check && h.needsRespawn()) h.spawn();
                h.spawnParticles(max, particleTime);
            }
        }, 40L, interval);

        moveTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            moveTime += mInterval / 20.0;
            for (Hologram h : holograms.values()) {
                if (h.movements.isEmpty() && !h.hasSpin()) continue;
                World w = h.location.getWorld();
                if (w == null || w.getPlayers().isEmpty()) continue;
                h.animate(moveTime, mInterval);
            }
        }, 40L, mInterval);
    }

    public void stopTask() {
        if (particleTask != null) {
            particleTask.cancel();
            particleTask = null;
        }
        if (moveTask != null) {
            moveTask.cancel();
            moveTask = null;
        }
    }

    public void reload() {
        stopTask();
        despawnAll();
        plugin.reloadConfig();
        load();
        spawnAll();
        startTask();
    }
}
