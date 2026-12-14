package com.squacks.holograms;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Hologram {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Pattern LEGACY = Pattern.compile("&(#[0-9a-fA-F]{6}|[0-9a-fk-orA-FK-OR])");
    private static final Map<Character, String> TAGS = Map.ofEntries(
            Map.entry('0', "black"), Map.entry('1', "dark_blue"), Map.entry('2', "dark_green"),
            Map.entry('3', "dark_aqua"), Map.entry('4', "dark_red"), Map.entry('5', "dark_purple"),
            Map.entry('6', "gold"), Map.entry('7', "gray"), Map.entry('8', "dark_gray"),
            Map.entry('9', "blue"), Map.entry('a', "green"), Map.entry('b', "aqua"),
            Map.entry('c', "red"), Map.entry('d', "light_purple"), Map.entry('e', "yellow"),
            Map.entry('f', "white"), Map.entry('k', "obfuscated"), Map.entry('l', "bold"),
            Map.entry('m', "strikethrough"), Map.entry('n', "underlined"), Map.entry('o', "italic"),
            Map.entry('r', "reset"));

    private final SquackSHolograms plugin;
    public final String name;
    public Location location;
    public final List<String> lines = new ArrayList<>();
    public final List<ParticleEffect> effects = new ArrayList<>();
    public final List<Movement> movements = new ArrayList<>();
    public final List<double[]> waypoints = new ArrayList<>(); // ruta, relativa a la posicion base
    public final List<HologramItem> items = new ArrayList<>();  // items y cabezas que acompanan al texto

    public float scale = 10f;
    public float viewRange = 16f;
    public Display.Billboard billboard = Display.Billboard.CENTER;
    public TextDisplay.TextAlignment alignment = TextDisplay.TextAlignment.CENTER;
    public int bgArgb = 0; // 0 = transparente
    public boolean shadow = true;
    public boolean seeThrough = false;
    public int lineWidth = 400;
    public float yaw = 0f;
    public float pitch = 0f;

    private TextDisplay entity;
    private Motion motion = new Motion();
    private double lastT = 0;

    public Hologram(SquackSHolograms plugin, String name, Location location) {
        this.plugin = plugin;
        this.name = name;
        this.location = location;
        this.scale = (float) plugin.getConfig().getDouble("default-scale", 10.0);
        this.viewRange = (float) plugin.getConfig().getDouble("default-view-range", 16.0);
    }

    public SquackSHolograms plugin() {
        return plugin;
    }

    Motion motion() {
        return motion;
    }

    double lastTime() {
        return lastT;
    }

    /** true si algun item gira sobre si mismo (necesita animacion aunque no haya movimientos). */
    public boolean hasSpin() {
        for (HologramItem it : items) if (it.spin != 0) return true;
        return false;
    }

    // ---------- Texto ----------

    public static String legacyToMini(String s) {
        Matcher m = LEGACY.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String g = m.group(1);
            String rep = g.startsWith("#")
                    ? "<" + g + ">"
                    : "<" + TAGS.get(Character.toLowerCase(g.charAt(0))) + ">";
            m.appendReplacement(sb, Matcher.quoteReplacement(rep));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private Component buildText() {
        Component result = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) result = result.append(Component.newline());
            result = result.append(MM.deserialize(legacyToMini(lines.get(i))));
        }
        return result;
    }

    // ---------- Entidad ----------

    public Location baseLocation() {
        Location l = location.clone();
        l.setYaw(yaw);
        l.setPitch(pitch);
        return l;
    }

    public boolean needsRespawn() {
        if (entity == null || !entity.isValid()) return true;
        for (HologramItem it : items) if (it.needsRespawn()) return true;
        return false;
    }

    public void spawn() {
        despawn();
        World w = location.getWorld();
        if (w == null) return;
        int cx = location.getBlockX() >> 4;
        int cz = location.getBlockZ() >> 4;
        if (plugin.getConfig().getBoolean("keep-chunks-loaded", true)) {
            w.addPluginChunkTicket(cx, cz, plugin);
        } else if (!w.isChunkLoaded(cx, cz)) {
            return;
        }
        // Sin Consumer: ese overload cambia entre versiones (org.bukkit.util / java.util.function)
        TextDisplay td = w.spawn(baseLocation(), TextDisplay.class);
        td.setPersistent(false);
        apply(td);
        entity = td;
        for (HologramItem it : items) it.spawn(this);
    }

    public void despawn() {
        for (HologramItem it : items) it.despawn();
        if (entity != null && entity.isValid()) entity.remove();
        entity = null;
    }

    public void update() {
        if (movements.isEmpty()) motion = new Motion();
        if (entity != null && entity.isValid()) {
            boolean still = movements.isEmpty();
            if (still) {
                DisplayCompat.setTeleportDuration(entity, 0);
                entity.teleport(baseLocation());
            }
            apply(entity);
            for (HologramItem it : items) it.update(this, still);
        } else {
            spawn();
        }
    }

    private Transformation buildTransformation(Motion m) {
        Quaternionf q = new Quaternionf().rotateYXZ(
                (float) Math.toRadians(m.yaw),
                (float) Math.toRadians(m.pitch),
                (float) Math.toRadians(m.roll));
        return new Transformation(
                new Vector3f(0f, 0f, 0f),
                q,
                new Vector3f((float) (scale * m.sx), (float) (scale * m.sy), (float) (scale * m.sz)),
                new Quaternionf());
    }

    private void apply(TextDisplay td) {
        td.text(buildText());
        td.setBillboard(billboard);
        td.setTransformation(buildTransformation(motion));
        td.setViewRange(viewRange);
        td.setShadowed(shadow);
        td.setSeeThrough(seeThrough);
        td.setAlignment(alignment);
        td.setLineWidth(lineWidth);
        td.setDefaultBackground(false);
        td.setBackgroundColor(Color.fromARGB(bgArgb));
        td.setBrightness(new Display.Brightness(15, 15));
        td.setRotation(yaw, pitch);
    }

    // ---------- Movimiento ----------

    /** Calcula y aplica todos los movimientos en el instante t (segundos). */
    public void animate(double t, int interval) {
        if (movements.isEmpty() && !hasSpin()) return;
        if (entity == null || !entity.isValid()) return;
        lastT = t;
        Motion m = new Motion();
        for (Movement mv : movements) mv.apply(t, m, this);
        motion = m;

        int dur = Math.max(0, Math.min(59, interval));
        Location target = location.clone().add(m.x, m.y, m.z);
        target.setYaw(yaw);
        target.setPitch(pitch);
        DisplayCompat.setTeleportDuration(entity, dur);
        entity.teleport(target);

        entity.setInterpolationDelay(0);
        entity.setInterpolationDuration(dur);
        entity.setTransformation(buildTransformation(m));

        for (HologramItem it : items) it.animate(this, m, t, dur, target);
    }

    // ---------- Particulas ----------

    public void spawnParticles(int maxCount, double t) {
        World w = location.getWorld();
        if (w == null || effects.isEmpty()) return;
        if (!w.isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) return;
        if (w.getPlayers().isEmpty()) return;
        Location base = location;
        if (plugin.getConfig().getBoolean("particles-follow-movement", true)) {
            base = location.clone().add(motion.x, motion.y, motion.z);
        }
        // force = true dentro de emit -> las particulas se ven desde hasta 512 bloques
        for (ParticleEffect e : effects) e.emit(w, base, t, maxCount);
    }

    // ---------- Guardado ----------

    public void write(ConfigurationSection s) {
        World w = location.getWorld();
        s.set("world", w == null ? "world" : w.getName());
        s.set("x", location.getX());
        s.set("y", location.getY());
        s.set("z", location.getZ());
        s.set("yaw", (double) yaw);
        s.set("pitch", (double) pitch);
        s.set("lines", new ArrayList<>(lines));
        s.set("scale", (double) scale);
        s.set("view-range", (double) viewRange);
        s.set("billboard", billboard.name());
        s.set("alignment", alignment.name());
        s.set("background", bgArgb);
        s.set("shadow", shadow);
        s.set("see-through", seeThrough);
        s.set("line-width", lineWidth);
        List<Map<String, Object>> list = new ArrayList<>();
        for (ParticleEffect e : effects) list.add(e.serialize());
        s.set("effects", list);
        List<Map<String, Object>> mv = new ArrayList<>();
        for (Movement m : movements) mv.add(m.serialize());
        s.set("movements", mv);
        List<List<Double>> wp = new ArrayList<>();
        for (double[] p : waypoints) wp.add(List.of(p[0], p[1], p[2]));
        s.set("path", wp);
        ConfigurationSection is = s.createSection("items");
        int n = 1;
        for (HologramItem it : items) it.write(is.createSection(String.valueOf(n++)));
    }

    public static Hologram read(SquackSHolograms plugin, String name, ConfigurationSection s) {
        World w = plugin.getServer().getWorld(s.getString("world", "world"));
        if (w == null) return null;
        Location loc = new Location(w, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"));
        Hologram h = new Hologram(plugin, name, loc);
        h.lines.addAll(s.getStringList("lines"));
        ConfigurationSection is = s.getConfigurationSection("items");
        if (is != null) {
            float defScale = (float) plugin.getConfig().getDouble("default-item-scale", 3.0);
            for (String key : is.getKeys(false)) {
                ConfigurationSection c = is.getConfigurationSection(key);
                if (c != null) h.items.add(HologramItem.read(c, defScale));
            }
        }
        if (h.lines.isEmpty() && h.items.isEmpty()) h.lines.add("&6&lSquackS");
        h.scale = (float) s.getDouble("scale", h.scale);
        h.viewRange = (float) s.getDouble("view-range", h.viewRange);
        h.yaw = (float) s.getDouble("yaw", 0);
        h.pitch = (float) s.getDouble("pitch", 0);
        try {
            h.billboard = Display.Billboard.valueOf(s.getString("billboard", "CENTER"));
            h.alignment = TextDisplay.TextAlignment.valueOf(s.getString("alignment", "CENTER"));
        } catch (IllegalArgumentException ignored) {
        }
        h.bgArgb = s.getInt("background", 0);
        h.shadow = s.getBoolean("shadow", true);
        h.seeThrough = s.getBoolean("see-through", false);
        h.lineWidth = s.getInt("line-width", 400);
        for (Map<?, ?> m : s.getMapList("effects")) {
            ParticleEffect e = ParticleEffect.deserialize(m);
            if (e != null) h.effects.add(e);
        }
        for (Map<?, ?> m : s.getMapList("movements")) {
            Movement mv = Movement.deserialize(m);
            if (mv != null) h.movements.add(mv);
        }
        List<?> path = s.getList("path", new ArrayList<>());
        if (path != null) {
            for (Object o : path) {
                if (o instanceof List<?> l && l.size() == 3
                        && l.get(0) instanceof Number a
                        && l.get(1) instanceof Number b
                        && l.get(2) instanceof Number c) {
                    h.waypoints.add(new double[]{a.doubleValue(), b.doubleValue(), c.doubleValue()});
                }
            }
        }
        return h;
    }
}
