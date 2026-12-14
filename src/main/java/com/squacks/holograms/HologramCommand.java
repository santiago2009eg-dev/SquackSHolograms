package com.squacks.holograms;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class HologramCommand implements CommandExecutor, TabCompleter {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("fire", "FLAME"), Map.entry("fuego", "FLAME"),
            Map.entry("heart", "HEART"), Map.entry("hearts", "HEART"),
            Map.entry("corazon", "HEART"), Map.entry("corazones", "HEART"),
            Map.entry("snow", "SNOWFLAKE"), Map.entry("nieve", "SNOWFLAKE"), Map.entry("copos", "SNOWFLAKE"),
            Map.entry("lluvia", "RAIN"), Map.entry("agua", "FALLING_WATER"),
            Map.entry("humo", "SMOKE"), Map.entry("magia", "WITCH"), Map.entry("estrellas", "END_ROD"));

    private static final List<String> SUBS = List.of(
            "create", "delete", "list", "info", "tp", "movehere", "addline", "setline", "removeline",
            "scale", "billboard", "bg", "shadow", "seethrough", "align", "viewrange", "linewidth",
            "rotate", "effect", "move", "path", "item", "createitem", "particles", "shapes", "presets",
            "reload", "help");

    private static final List<String> ITEM_ACTIONS = List.of("add", "set", "remove", "clear", "list");
    private static final List<String> ITEM_KEYS = List.of(
            "item", "scale", "pos", "x", "y", "z", "mode", "billboard", "spin", "model", "glint", "outline");

    private static List<String> materialNameCache;

    private static final List<String> EFFECT_KEYS = List.of(
            "shape=", "count=", "r=", "rx=", "ry=", "rz=", "speed=", "y=", "spin=", "extra=");

    private static List<String> particleNameCache;

    private final SquackSHolograms plugin;
    private final HologramManager mgr;

    public HologramCommand(SquackSHolograms plugin) {
        this.plugin = plugin;
        this.mgr = plugin.getManager();
    }

    // ---------- Utilidades ----------

    private static String esc(String s) {
        return MM.escapeTags(s);
    }

    private void msg(CommandSender s, String m) {
        s.sendMessage(MM.deserialize("<gradient:#ff5555:#ffaa00><bold>SquackS</bold></gradient> <dark_gray>»</dark_gray> " + m));
    }

    private void raw(CommandSender s, String m) {
        s.sendMessage(MM.deserialize(m));
    }

    private static String join(String[] a, int from) {
        return String.join(" ", Arrays.copyOfRange(a, from, a.length));
    }

    private static void need(String[] a, int n) {
        if (a.length < n) throw new IllegalArgumentException("uso");
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static Particle parseParticle(String s) {
        String key = s.toLowerCase(Locale.ROOT);
        String real = ALIASES.getOrDefault(key, s.toUpperCase(Locale.ROOT));
        return ParticleCompat.find(real);
    }

    private static List<String> particleNames() {
        if (particleNameCache == null) {
            List<String> l = ParticleCompat.allNames();
            l.addAll(ALIASES.keySet());
            particleNameCache = l;
        }
        return particleNameCache;
    }

    private static List<String> materialNames() {
        if (materialNameCache == null) {
            List<String> l = new ArrayList<>();
            for (Material m : Material.values()) {
                if (m.isItem() && !m.isAir() && !m.name().startsWith("LEGACY_")) l.add(m.name().toLowerCase(Locale.ROOT));
            }
            materialNameCache = l;
        }
        return materialNameCache;
    }

    private static List<String> modeNames() {
        List<String> l = new ArrayList<>();
        for (ItemDisplay.ItemDisplayTransform t : ItemDisplay.ItemDisplayTransform.values()) {
            l.add(t.name().toLowerCase(Locale.ROOT));
        }
        return l;
    }

    private static List<String> indexList(int size) {
        List<String> l = new ArrayList<>();
        for (int i = 1; i <= size; i++) l.add(String.valueOf(i));
        return l;
    }

    private static int parseRgb(String s) {
        String hex = s.startsWith("#") ? s.substring(1) : s;
        if (hex.length() != 6) throw new IllegalArgumentException("color");
        return Integer.parseInt(hex, 16);
    }

    private static int parseBg(String s) {
        if (s.equalsIgnoreCase("none")) return 0;
        String hex = s.startsWith("#") ? s.substring(1) : s;
        if (hex.length() == 6) return (0x80 << 24) | Integer.parseInt(hex, 16);
        if (hex.length() == 8) return (int) Long.parseLong(hex, 16);
        throw new IllegalArgumentException("bg");
    }

    private static List<String> filter(List<String> options, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(p)).collect(Collectors.toList());
    }

    // ---------- Comandos ----------

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (a.length == 0) {
            help(s, a);
            return true;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help", "ayuda" -> help(s, a);
            case "list", "lista" -> list(s);
            case "particles", "particulas" -> particles(s);
            case "shapes", "formas" -> shapes(s);
            case "presets" -> presets(s);
            case "reload" -> {
                mgr.reload();
                msg(s, "<green>Configuración y hologramas recargados.");
            }
            case "create", "crear" -> create(s, a);
            case "effect", "efecto" -> effect(s, a);
            case "move", "mover", "movimiento" -> move(s, a);
            case "path", "ruta" -> path(s, a);
            case "item", "items", "objeto" -> item(s, a);
            case "createitem", "crearitem" -> createItem(s, a);
            default -> edit(s, sub, a);
        }
        return true;
    }

    private void help(CommandSender s, String[] a) {
        int page = 1;
        if (a.length > 1) {
            try {
                page = Math.max(1, Math.min(3, Integer.parseInt(a[1])));
            } catch (NumberFormatException ignored) {
            }
        }
        String[] lines;
        if (page == 1) {
            msg(s, "<yellow>Comandos (1/3):");
            lines = new String[]{
                    "/sqh create <nombre> [texto]",
                    "/sqh createitem <nombre> <item|head:jugador|hand>",
                    "/sqh delete|info|tp|movehere <nombre>",
                    "/sqh addline <nombre> <texto>",
                    "/sqh setline <nombre> <n> <texto>",
                    "/sqh removeline <nombre> <n>",
                    "/sqh scale <nombre> <tamaño>  (ej: 30)",
                    "/sqh viewrange <nombre> <x64 bloques>",
                    "/sqh billboard <nombre> center|fixed|vertical|horizontal",
                    "/sqh bg <nombre> none|#RRGGBB|#AARRGGBB",
                    "/sqh shadow|seethrough <nombre> true|false",
                    "/sqh align <nombre> center|left|right",
                    "/sqh rotate <nombre> <yaw> <pitch>",
                    "/sqh list | reload",
                    "/sqh help 2 = efectos y movimientos | /sqh help 3 = items y cabezas"
            };
        } else if (page == 2) {
            msg(s, "<yellow>Comandos (2/3):");
            lines = new String[]{
                    "/sqh effect add <nombre> <particula> [forma=helice count=60 r=3 ry=8 speed=0 y=0 spin=1 extra=#ff0000]",
                    "/sqh effect preset <nombre> <preset>   (ver /sqh presets)",
                    "/sqh effect remove <nombre> <n> | clear | list",
                    "/sqh particles | shapes | presets",
                    "/sqh move add <nombre> <tipo> [velocidad] [amplitud]",
                    "/sqh move types  (lista de movimientos)",
                    "/sqh move remove <nombre> <n> | clear | list",
                    "/sqh path add|clear|list <nombre>  (ruta para el movimiento 'ruta')",
                    "Los movimientos y efectos del holograma tambien los reciben sus items y cabezas."
            };
        } else {
            msg(s, "<yellow>Items y cabezas (3/3):");
            lines = new String[]{
                    "/sqh item add <nombre> <item> [escala] [x y z]",
                    "   <item> = diamond_sword | head:Notch | head:<uuid> | head:<url/textura> | hand (item de tu mano)",
                    "/sqh item set <nombre> <n> <clave> <valor>",
                    "   claves: item, scale, pos <x y z>, x, y, z, mode, billboard, spin, model, glint, outline",
                    "/sqh item list|clear <nombre>",
                    "/sqh item remove <nombre> <n>",
                    "/sqh createitem <nombre> <item>  (holograma solo con item, sin texto)",
                    "mode: fixed, head, gui, ground, none, thirdperson_righthand... (como se dibuja el item)",
                    "spin = giro propio en grados/seg | outline = contorno de color o none | glint = brillo true/false"
            };
        }
        for (String l : lines) raw(s, "<gray> " + esc(l));
        if (page == 1) raw(s, "<dark_gray> Texto: acepta &c, &l, &#ff8800 y MiniMessage.");
    }

    private void list(CommandSender s) {
        if (mgr.all().isEmpty()) {
            msg(s, "<gray>No hay hologramas. Crea uno con <white>/sqh create <nombre>");
            return;
        }
        msg(s, "<yellow>Hologramas (" + mgr.all().size() + "):");
        for (Hologram h : mgr.all()) {
            String w = h.location.getWorld() == null ? "?" : h.location.getWorld().getName();
            raw(s, "<gray> - <white>" + esc(h.name) + " <dark_gray>[" + w + " "
                    + h.location.getBlockX() + " " + h.location.getBlockY() + " " + h.location.getBlockZ() + "]");
        }
    }

    private void particles(CommandSender s) {
        List<String> names = particleNames();
        msg(s, "<yellow>Partículas disponibles (" + names.size() + "):");
        raw(s, "<gray>" + esc(String.join(", ", names)));
    }

    private void shapes(CommandSender s) {
        msg(s, "<yellow>Formas de efecto (usa forma=<nombre>):");
        for (EffectShape sh : EffectShape.values()) {
            raw(s, "<white> " + sh.es() + " <gray>- " + esc(sh.description()));
        }
    }

    private void presets(CommandSender s) {
        msg(s, "<yellow>Presets de efectos (/sqh effect preset <holograma> <preset>):");
        raw(s, "<gray>" + esc(String.join(", ", EffectPresets.names())));
    }

    private void moveTypes(CommandSender s) {
        msg(s, "<yellow>Movimientos (/sqh move add <holograma> <tipo> [velocidad] [amplitud]):");
        for (MoveType t : MoveType.values()) {
            raw(s, "<white> " + t.es() + " <gray>- " + esc(t.description()));
        }
        raw(s, "<dark_gray> Puedes combinar varios a la vez. Velocidad negativa = al revés.");
    }

    private void create(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            msg(s, "<red>Solo un jugador puede crear hologramas.");
            return;
        }
        if (a.length < 2) {
            msg(s, "<red>Uso: <white>/sqh create <nombre> [texto]");
            return;
        }
        if (!a[1].matches("[a-zA-Z0-9_-]+")) {
            msg(s, "<red>El nombre solo puede tener letras, números, _ y -");
            return;
        }
        if (mgr.get(a[1]) != null) {
            msg(s, "<red>Ya existe un holograma con ese nombre.");
            return;
        }
        String text = a.length > 2 ? join(a, 2) : "&6&lSquackS";
        mgr.create(a[1], p.getLocation(), text);
        msg(s, "<green>Holograma <white>" + esc(a[1].toLowerCase(Locale.ROOT)) + "<green> creado. Prueba <white>/sqh scale " + esc(a[1]) + " 30");
    }

    private void info(CommandSender s, Hologram h) {
        msg(s, "<yellow>Holograma <white>" + esc(h.name));
        raw(s, "<gray> Escala: <white>" + h.scale + " <gray>| Alcance: <white>" + h.viewRange
                + " <gray>(" + Math.round(h.viewRange * 64) + " bloques) | Billboard: <white>" + h.billboard);
        int i = 1;
        for (String l : h.lines) {
            raw(s, "<dark_gray> " + (i++) + ". <white>" + esc(l));
        }
        raw(s, "<gray> Efectos: <white>" + h.effects.size() + " <gray>| Movimientos: <white>" + h.movements.size()
                + " <gray>| Items/cabezas: <white>" + h.items.size() + " <gray>| Puntos de ruta: <white>" + h.waypoints.size());
    }

    // ---------- Items y cabezas ----------

    private HologramItem parseItem(CommandSender s, String spec, float scale) {
        if (spec.equalsIgnoreCase("hand") || spec.equalsIgnoreCase("mano")) {
            if (!(s instanceof Player p)) {
                msg(s, "<red>Solo un jugador puede usar <white>hand<red>.");
                return null;
            }
            org.bukkit.inventory.ItemStack held = p.getInventory().getItemInMainHand();
            if (held.getType().isAir()) {
                msg(s, "<red>No llevas ningún item en la mano.");
                return null;
            }
            return HologramItem.ofStack(held, scale);
        }
        HologramItem it = HologramItem.parse(spec, scale);
        if (it == null) {
            msg(s, "<red>Item desconocido: <white>" + esc(spec) + "<red>. Usa un item (diamond_sword), <white>head:Jugador<red> o <white>hand<red>.");
        }
        return it;
    }

    private void createItem(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            msg(s, "<red>Solo un jugador puede crear hologramas.");
            return;
        }
        if (a.length < 3) {
            msg(s, "<red>Uso: <white>/sqh createitem <nombre> <item|head:jugador|hand>");
            return;
        }
        if (!a[1].matches("[a-zA-Z0-9_-]+")) {
            msg(s, "<red>El nombre solo puede tener letras, números, _ y -");
            return;
        }
        if (mgr.get(a[1]) != null) {
            msg(s, "<red>Ya existe un holograma con ese nombre.");
            return;
        }
        float scale = (float) plugin.getConfig().getDouble("default-item-scale", 3.0);
        HologramItem it = parseItem(s, a[2], scale);
        if (it == null) return;
        Hologram h = mgr.create(a[1], p.getLocation(), null);
        h.items.add(it);
        h.update();
        mgr.save();
        msg(s, "<green>Holograma <white>" + esc(h.name) + "<green> creado con <white>" + esc(it.describe())
                + "<green>. Añádele <white>/sqh move add " + esc(h.name) + " girar<green> o efectos.");
    }

    private void item(CommandSender s, String[] a) {
        if (a.length < 3) {
            msg(s, "<red>Uso: <white>/sqh item <add|set|remove|clear|list> <nombre> ...  <gray>(ver /sqh help 3)");
            return;
        }
        String action = a[1].toLowerCase(Locale.ROOT);
        Hologram h = mgr.get(a[2]);
        if (h == null) {
            msg(s, "<red>No existe el holograma <white>" + esc(a[2]));
            return;
        }
        try {
            switch (action) {
                case "add", "agregar" -> {
                    need(a, 4);
                    float scale = (float) plugin.getConfig().getDouble("default-item-scale", 3.0);
                    if (a.length > 4) scale = clamp(Float.parseFloat(a[4]), 0.01f, 1000f);
                    if (a.length == 6 || a.length == 7 || a.length > 8) throw new IllegalArgumentException("args");
                    HologramItem it = parseItem(s, a[3], scale);
                    if (it == null) return;
                    if (a.length == 8) {
                        it.ox = Double.parseDouble(a[5]);
                        it.oy = Double.parseDouble(a[6]);
                        it.oz = Double.parseDouble(a[7]);
                    }
                    h.items.add(it);
                    msg(s, "<green>Añadido #" + h.items.size() + ": <white>" + esc(it.describe()));
                }
                case "set", "editar" -> {
                    need(a, 6);
                    int i = Integer.parseInt(a[3]);
                    if (i < 1 || i > h.items.size()) throw new IllegalArgumentException("idx");
                    HologramItem it = h.items.get(i - 1);
                    setItemField(s, it, a[4].toLowerCase(Locale.ROOT), a);
                    msg(s, "<green>Item #" + i + ": <white>" + esc(it.describe()));
                }
                case "remove", "quitar" -> {
                    need(a, 4);
                    int i = Integer.parseInt(a[3]);
                    if (i < 1 || i > h.items.size()) throw new IllegalArgumentException("idx");
                    h.items.remove(i - 1).despawn();
                    msg(s, "<green>Item eliminado.");
                }
                case "clear", "limpiar" -> {
                    for (HologramItem it : h.items) it.despawn();
                    h.items.clear();
                    msg(s, "<green>Todos los items y cabezas eliminados.");
                }
                case "list", "lista" -> {
                    if (h.items.isEmpty()) msg(s, "<gray>Este holograma no tiene items ni cabezas. Usa <white>/sqh item add " + esc(h.name) + " diamond");
                    int i = 1;
                    for (HologramItem it : h.items) {
                        raw(s, "<dark_gray> " + (i++) + ". <white>" + esc(it.describe()));
                    }
                    return;
                }
                default -> {
                    msg(s, "<red>Acción desconocida. Usa add, set, remove, clear o list.");
                    return;
                }
            }
        } catch (IllegalArgumentException ex) {
            msg(s, "<red>Valor o uso inválido. Escribe <white>/sqh help 3");
            return;
        }
        h.update();
        mgr.save();
    }

    /** a = [item, set, holo, n, clave, valor...] */
    private void setItemField(CommandSender s, HologramItem it, String key, String[] a) {
        String v = a[5];
        switch (key) {
            case "item", "objeto", "material" -> {
                HologramItem n = parseItem(s, v, it.scale);
                if (n == null) throw new IllegalArgumentException("item");
                it.copyKindFrom(n);
            }
            case "scale", "escala" -> it.scale = clamp(Float.parseFloat(v), 0.01f, 1000f);
            case "pos", "posicion" -> {
                need(a, 8);
                it.ox = Double.parseDouble(a[5]);
                it.oy = Double.parseDouble(a[6]);
                it.oz = Double.parseDouble(a[7]);
            }
            case "x" -> it.ox = Double.parseDouble(v);
            case "y" -> it.oy = Double.parseDouble(v);
            case "z" -> it.oz = Double.parseDouble(v);
            case "mode", "modo" -> it.mode = ItemDisplay.ItemDisplayTransform.valueOf(v.toUpperCase(Locale.ROOT));
            case "billboard" -> it.billboard = (v.equalsIgnoreCase("inherit") || v.equalsIgnoreCase("heredar"))
                    ? null : Display.Billboard.valueOf(v.toUpperCase(Locale.ROOT));
            case "spin", "giro" -> it.spin = Double.parseDouble(v);
            case "model", "modelo" -> it.customModel = Math.max(0, Integer.parseInt(v));
            case "glint", "brillo" -> it.glint = Boolean.parseBoolean(v);
            case "outline", "contorno" -> it.outline = (v.equalsIgnoreCase("none") || v.equalsIgnoreCase("off"))
                    ? null : Integer.valueOf(parseRgb(v));
            default -> throw new IllegalArgumentException("clave");
        }
    }

    // ---------- Efectos ----------

    private void parseEffectArgs(ParticleEffect e, String[] a, int from) {
        String[] positional = {"count", "rx", "ry", "rz", "speed", "y", "extra"};
        int pos = 0;
        for (int i = from; i < a.length; i++) {
            String tok = a[i];
            String key;
            String val;
            int eq = tok.indexOf('=');
            if (eq > 0) {
                key = tok.substring(0, eq).toLowerCase(Locale.ROOT);
                val = tok.substring(eq + 1);
            } else {
                if (pos >= positional.length) throw new IllegalArgumentException("args");
                key = positional[pos++];
                val = tok;
            }
            setEffectField(e, key, val);
        }
    }

    private void setEffectField(ParticleEffect e, String key, String val) {
        switch (key) {
            case "count", "cantidad", "n" -> e.count = Integer.parseInt(val);
            case "rx" -> e.rx = Double.parseDouble(val);
            case "ry", "alto", "h" -> e.ry = Double.parseDouble(val);
            case "rz" -> e.rz = Double.parseDouble(val);
            case "r", "radio" -> {
                double d = Double.parseDouble(val);
                e.rx = d;
                e.rz = d;
            }
            case "speed", "vel", "velocidad" -> e.speed = Double.parseDouble(val);
            case "y", "yoffset" -> e.yOffset = Double.parseDouble(val);
            case "spin", "giro" -> e.spin = Double.parseDouble(val);
            case "shape", "forma" -> {
                EffectShape sh = EffectShape.parse(val);
                if (sh == null) throw new IllegalArgumentException("forma");
                e.shape = sh;
            }
            case "extra", "color", "material" -> e.extra = val;
            default -> throw new IllegalArgumentException("clave");
        }
    }

    private void effect(CommandSender s, String[] a) {
        if (a.length < 3) {
            msg(s, "<red>Uso: <white>/sqh effect <add|preset|remove|clear|list> <nombre> ...");
            return;
        }
        String action = a[1].toLowerCase(Locale.ROOT);
        Hologram h = mgr.get(a[2]);
        if (h == null) {
            msg(s, "<red>No existe el holograma <white>" + esc(a[2]));
            return;
        }
        try {
            switch (action) {
                case "add" -> {
                    need(a, 4);
                    Particle p = parseParticle(a[3]);
                    if (p == null) {
                        msg(s, "<red>Partícula desconocida. Mira <white>/sqh particles");
                        return;
                    }
                    if (!ParticleEffect.isSupported(p)) {
                        msg(s, "<red>Esa partícula necesita datos especiales y no está soportada.");
                        return;
                    }
                    ParticleEffect e = new ParticleEffect(p);
                    parseEffectArgs(e, a, 4);
                    e.count = Math.max(1, e.count);
                    h.effects.add(e);
                    msg(s, "<green>Efecto <white>" + ParticleCompat.name(p).toLowerCase(Locale.ROOT) + "<green> ("
                            + e.shape.es() + ") añadido.");
                }
                case "preset" -> {
                    need(a, 4);
                    List<ParticleEffect> list = EffectPresets.create(a[3]);
                    if (list == null || list.isEmpty()) {
                        msg(s, "<red>Preset desconocido. Mira <white>/sqh presets");
                        return;
                    }
                    h.effects.addAll(list);
                    msg(s, "<green>Preset <white>" + esc(a[3]) + "<green> añadido (" + list.size() + " efectos).");
                }
                case "remove" -> {
                    need(a, 4);
                    int i = Integer.parseInt(a[3]);
                    if (i < 1 || i > h.effects.size()) throw new IllegalArgumentException("idx");
                    h.effects.remove(i - 1);
                    msg(s, "<green>Efecto eliminado.");
                }
                case "clear" -> {
                    h.effects.clear();
                    msg(s, "<green>Todos los efectos eliminados.");
                }
                case "list" -> {
                    if (h.effects.isEmpty()) {
                        msg(s, "<gray>Este holograma no tiene efectos.");
                    }
                    int i = 1;
                    for (ParticleEffect e : h.effects) {
                        raw(s, "<dark_gray> " + (i++) + ". <white>" + ParticleCompat.name(e.particle).toLowerCase(Locale.ROOT)
                                + " <gray>forma " + e.shape.es() + " x" + e.count + " r " + e.rx + "/" + e.ry + "/" + e.rz
                                + " vel " + e.speed + " y+" + e.yOffset + (e.extra == null ? "" : " extra " + esc(e.extra)));
                    }
                    return;
                }
                default -> {
                    msg(s, "<red>Acción desconocida. Usa add, preset, remove, clear o list.");
                    return;
                }
            }
        } catch (IllegalArgumentException ex) {
            msg(s, "<red>Valor o uso inválido. Escribe <white>/sqh help 2");
            return;
        }
        mgr.save();
    }

    // ---------- Movimiento ----------

    private void move(CommandSender s, String[] a) {
        if (a.length < 2) {
            msg(s, "<red>Uso: <white>/sqh move <add|remove|clear|list|types> <nombre> ...");
            return;
        }
        String action = a[1].toLowerCase(Locale.ROOT);
        if (action.equals("types") || action.equals("tipos")) {
            moveTypes(s);
            return;
        }
        if (a.length < 3) {
            msg(s, "<red>Uso: <white>/sqh move " + esc(action) + " <nombre> ...");
            return;
        }
        Hologram h = mgr.get(a[2]);
        if (h == null) {
            msg(s, "<red>No existe el holograma <white>" + esc(a[2]));
            return;
        }
        try {
            switch (action) {
                case "add", "agregar" -> {
                    need(a, 4);
                    MoveType t = MoveType.parse(a[3]);
                    if (t == null) {
                        msg(s, "<red>Tipo desconocido. Mira <white>/sqh move types");
                        return;
                    }
                    Movement mv = new Movement(t);
                    if (a.length > 4) mv.speed = Double.parseDouble(a[4]);
                    if (a.length > 5) mv.amplitude = Double.parseDouble(a[5]);
                    h.movements.add(mv);
                    msg(s, "<green>Movimiento <white>" + t.es() + "<green> añadido.");
                    if (t == MoveType.PATH && h.waypoints.isEmpty()) {
                        msg(s, "<yellow>Define la ruta: ponte en un punto y usa <white>/sqh path add " + esc(h.name));
                    }
                }
                case "remove", "quitar" -> {
                    need(a, 4);
                    int i = Integer.parseInt(a[3]);
                    if (i < 1 || i > h.movements.size()) throw new IllegalArgumentException("idx");
                    h.movements.remove(i - 1);
                    msg(s, "<green>Movimiento eliminado.");
                }
                case "clear", "limpiar" -> {
                    h.movements.clear();
                    msg(s, "<green>Movimientos eliminados. El holograma vuelve a su sitio.");
                }
                case "list", "lista" -> {
                    if (h.movements.isEmpty()) {
                        msg(s, "<gray>Este holograma no tiene movimientos.");
                    }
                    int i = 1;
                    for (Movement mv : h.movements) {
                        raw(s, "<dark_gray> " + (i++) + ". <white>" + mv.type.es()
                                + " <gray>vel " + mv.speed + " amplitud " + mv.amplitude);
                    }
                    return;
                }
                default -> {
                    msg(s, "<red>Acción desconocida. Usa add, remove, clear, list o types.");
                    return;
                }
            }
        } catch (IllegalArgumentException ex) {
            msg(s, "<red>Valor o uso inválido. Escribe <white>/sqh help 2");
            return;
        }
        h.update();
        mgr.save();
    }

    private void path(CommandSender s, String[] a) {
        if (a.length < 3) {
            msg(s, "<red>Uso: <white>/sqh path <add|clear|list> <nombre>");
            return;
        }
        String action = a[1].toLowerCase(Locale.ROOT);
        Hologram h = mgr.get(a[2]);
        if (h == null) {
            msg(s, "<red>No existe el holograma <white>" + esc(a[2]));
            return;
        }
        switch (action) {
            case "add", "agregar" -> {
                if (!(s instanceof Player p)) {
                    msg(s, "<red>Solo jugadores.");
                    return;
                }
                double[] rel = {
                        p.getLocation().getX() - h.location.getX(),
                        p.getLocation().getY() - h.location.getY(),
                        p.getLocation().getZ() - h.location.getZ()};
                h.waypoints.add(rel);
                msg(s, "<green>Punto " + h.waypoints.size() + " añadido. Con el movimiento <white>ruta<green> el holograma lo recorrerá en orden y volverá al inicio.");
            }
            case "clear", "limpiar" -> {
                h.waypoints.clear();
                msg(s, "<green>Ruta borrada.");
            }
            case "list", "lista" -> {
                if (h.waypoints.isEmpty()) {
                    msg(s, "<gray>No hay puntos de ruta.");
                }
                int i = 1;
                for (double[] p : h.waypoints) {
                    raw(s, "<dark_gray> " + (i++) + ". <white>" + Math.round(p[0] * 10) / 10.0 + " "
                            + Math.round(p[1] * 10) / 10.0 + " " + Math.round(p[2] * 10) / 10.0);
                }
                return;
            }
            default -> {
                msg(s, "<red>Acción desconocida. Usa add, clear o list.");
                return;
            }
        }
        mgr.save();
    }

    // ---------- Edicion general ----------

    private void edit(CommandSender s, String sub, String[] a) {
        if (a.length < 2) {
            help(s, new String[0]);
            return;
        }
        Hologram h = mgr.get(a[1]);
        if (h == null) {
            msg(s, "<red>No existe el holograma <white>" + esc(a[1]) + "<red>. Usa <white>/sqh list");
            return;
        }
        try {
            switch (sub) {
                case "delete", "remove", "borrar" -> {
                    mgr.remove(h.name);
                    msg(s, "<green>Holograma <white>" + esc(h.name) + "<green> eliminado.");
                    return;
                }
                case "info" -> {
                    info(s, h);
                    return;
                }
                case "tp" -> {
                    if (!(s instanceof Player p)) {
                        msg(s, "<red>Solo jugadores.");
                        return;
                    }
                    p.teleport(h.location);
                    return;
                }
                case "movehere" -> {
                    if (!(s instanceof Player p)) {
                        msg(s, "<red>Solo jugadores.");
                        return;
                    }
                    mgr.move(h, p.getLocation());
                    mgr.save();
                    msg(s, "<green>Holograma movido a tu posición.");
                    return;
                }
                case "addline" -> {
                    need(a, 3);
                    h.lines.add(join(a, 2));
                }
                case "setline" -> {
                    need(a, 4);
                    int i = Integer.parseInt(a[2]);
                    if (i < 1 || i > h.lines.size()) throw new IllegalArgumentException("idx");
                    h.lines.set(i - 1, join(a, 3));
                }
                case "removeline" -> {
                    need(a, 3);
                    int i = Integer.parseInt(a[2]);
                    if (i < 1 || i > h.lines.size() || h.lines.size() <= 1 && h.items.isEmpty()) throw new IllegalArgumentException("idx");
                    h.lines.remove(i - 1);
                }
                case "scale" -> {
                    need(a, 3);
                    h.scale = clamp(Float.parseFloat(a[2]), 0.05f, 1000f);
                }
                case "viewrange" -> {
                    need(a, 3);
                    h.viewRange = clamp(Float.parseFloat(a[2]), 0.1f, 128f);
                }
                case "billboard" -> {
                    need(a, 3);
                    h.billboard = Display.Billboard.valueOf(a[2].toUpperCase(Locale.ROOT));
                }
                case "bg" -> {
                    need(a, 3);
                    h.bgArgb = parseBg(a[2]);
                }
                case "shadow" -> {
                    need(a, 3);
                    h.shadow = Boolean.parseBoolean(a[2]);
                }
                case "seethrough" -> {
                    need(a, 3);
                    h.seeThrough = Boolean.parseBoolean(a[2]);
                }
                case "align" -> {
                    need(a, 3);
                    h.alignment = TextDisplay.TextAlignment.valueOf(a[2].toUpperCase(Locale.ROOT));
                }
                case "linewidth" -> {
                    need(a, 3);
                    h.lineWidth = Math.max(1, Math.min(100000, Integer.parseInt(a[2])));
                }
                case "rotate" -> {
                    need(a, 4);
                    h.yaw = Float.parseFloat(a[2]);
                    h.pitch = Float.parseFloat(a[3]);
                }
                default -> {
                    help(s, new String[0]);
                    return;
                }
            }
        } catch (IllegalArgumentException ex) {
            msg(s, "<red>Valor o uso inválido. Escribe <white>/sqh help");
            return;
        }
        h.update();
        mgr.save();
        msg(s, "<green>Holograma actualizado.");
    }

    // ---------- Tab completion ----------

    private static List<String> itemSpecs() {
        List<String> l = new ArrayList<>();
        l.add("hand");
        for (Player p : Bukkit.getOnlinePlayers()) l.add("head:" + p.getName());
        l.addAll(materialNames());
        return l;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        if (a.length == 1) return filter(SUBS, a[0]);
        String sub = a[0].toLowerCase(Locale.ROOT);

        if (sub.equals("effect") || sub.equals("efecto")) {
            if (a.length == 2) return filter(List.of("add", "preset", "remove", "clear", "list"), a[1]);
            if (a.length == 3) return filter(mgr.names(), a[2]);
            if (a.length == 4 && a[1].equalsIgnoreCase("add")) return filter(particleNames(), a[3]);
            if (a.length == 4 && a[1].equalsIgnoreCase("preset")) return filter(EffectPresets.names(), a[3]);
            if (a.length >= 5 && a[1].equalsIgnoreCase("add")) {
                String cur = a[a.length - 1];
                String low = cur.toLowerCase(Locale.ROOT);
                if (low.startsWith("shape=") || low.startsWith("forma=")) {
                    List<String> opts = new ArrayList<>();
                    for (String n : EffectShape.spanishNames()) opts.add("shape=" + n);
                    return filter(opts, cur);
                }
                return filter(EFFECT_KEYS, cur);
            }
            return List.of();
        }
        if (sub.equals("item") || sub.equals("items") || sub.equals("objeto")) {
            if (a.length == 2) return filter(ITEM_ACTIONS, a[1]);
            if (a.length == 3) return filter(mgr.names(), a[2]);
            Hologram th = mgr.get(a[2]);
            String act = a[1].toLowerCase(Locale.ROOT);
            if (act.equals("add")) {
                if (a.length == 4) return filter(itemSpecs(), a[3]);
                if (a.length == 5) return filter(List.of("1", "3", "5", "10"), a[4]);
                if (a.length >= 6 && a.length <= 8) return filter(List.of("0", "1", "-1", "3", "5"), a[a.length - 1]);
                return List.of();
            }
            if (th == null) return List.of();
            if (act.equals("remove")) {
                return a.length == 4 ? filter(indexList(th.items.size()), a[3]) : List.of();
            }
            if (act.equals("set")) {
                if (a.length == 4) return filter(indexList(th.items.size()), a[3]);
                if (a.length == 5) return filter(ITEM_KEYS, a[4]);
                if (a.length == 6) {
                    return switch (a[4].toLowerCase(Locale.ROOT)) {
                        case "item" -> filter(itemSpecs(), a[5]);
                        case "mode" -> filter(modeNames(), a[5]);
                        case "billboard" -> filter(List.of("inherit", "center", "fixed", "vertical", "horizontal"), a[5]);
                        case "glint" -> filter(List.of("true", "false"), a[5]);
                        case "outline" -> filter(List.of("none", "#ffffff", "#ffd700", "#ff0000"), a[5]);
                        case "spin" -> filter(List.of("0", "45", "90", "180", "-90"), a[5]);
                        case "scale" -> filter(List.of("1", "3", "5", "10"), a[5]);
                        default -> List.of();
                    };
                }
            }
            return List.of();
        }
        if (sub.equals("move") || sub.equals("mover") || sub.equals("movimiento")) {
            if (a.length == 2) return filter(List.of("add", "remove", "clear", "list", "types"), a[1]);
            if (a.length == 3 && !a[1].equalsIgnoreCase("types")) return filter(mgr.names(), a[2]);
            if (a.length == 4 && a[1].equalsIgnoreCase("add")) return filter(MoveType.spanishNames(), a[3]);
            return List.of();
        }
        if (sub.equals("path") || sub.equals("ruta")) {
            if (a.length == 2) return filter(List.of("add", "clear", "list"), a[1]);
            if (a.length == 3) return filter(mgr.names(), a[2]);
            return List.of();
        }
        if (sub.equals("createitem") || sub.equals("crearitem")) {
            return a.length == 3 ? filter(itemSpecs(), a[2]) : List.of();
        }
        if (a.length == 2) {
            if (sub.equals("create") || sub.equals("crear") || sub.equals("list")
                    || sub.equals("help") || sub.equals("particles") || sub.equals("shapes")
                    || sub.equals("presets") || sub.equals("reload")) {
                return List.of();
            }
            return filter(mgr.names(), a[1]);
        }
        if (a.length == 3) {
            return switch (sub) {
                case "billboard" -> filter(List.of("center", "fixed", "vertical", "horizontal"), a[2]);
                case "align" -> filter(List.of("center", "left", "right"), a[2]);
                case "shadow", "seethrough" -> filter(List.of("true", "false"), a[2]);
                case "bg" -> filter(List.of("none", "#000000", "#80000000"), a[2]);
                case "scale" -> filter(List.of("10", "30", "60", "100"), a[2]);
                case "viewrange" -> filter(List.of("8", "16", "32", "64"), a[2]);
                default -> List.of();
            };
        }
        return List.of();
    }
}
