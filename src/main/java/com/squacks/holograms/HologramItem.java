package com.squacks.holograms;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Un item del juego o una cabeza de jugador que acompana a un holograma.
 * Se mueve, gira y cambia de tamano junto con el holograma: recibe TODOS sus movimientos
 * (flotar, orbitar, girar, latido, ruta...) y queda dentro del area de sus efectos de particulas.
 */
public class HologramItem {

    private static final Pattern HEX64 = Pattern.compile("[0-9a-fA-F]{64}");

    // ---- Que se muestra (solo uno de los tres: stack > head > material) ----
    public Material material = Material.DIAMOND;
    public String head;       // nombre de jugador, UUID, URL de textura o textura base64
    public String texture;    // textura base64 ya resuelta (cache, se guarda en holograms.yml)
    public ItemStack stack;   // item exacto copiado de la mano (nombre, encantamientos, NBT...)

    // ---- Como se muestra ----
    public double ox, oy, oz;                 // posicion relativa al holograma, en bloques
    public float scale = 3f;                  // tamano propio (1 = 1 bloque)
    public ItemDisplay.ItemDisplayTransform mode = ItemDisplay.ItemDisplayTransform.FIXED;
    public Display.Billboard billboard;       // null = igual que el holograma
    public double spin;                       // giro propio en grados por segundo
    public int customModel;                   // custom model data (0 = ninguno)
    public boolean glint;                     // brillo de encantamiento
    public Integer outline;                   // contorno brillante RGB (null = sin contorno)

    private ItemDisplay entity;
    private boolean resolving;

    // ---------- Creacion ----------

    /** "diamond_sword", "head:Notch", "head:<uuid>", "head:<url o textura base64>". null si no es valido. */
    public static HologramItem parse(String spec, float scale) {
        HologramItem it = new HologramItem();
        it.scale = scale;
        int colon = spec.indexOf(':');
        if (colon > 0) {
            String prefix = spec.substring(0, colon).toLowerCase(Locale.ROOT);
            if (prefix.equals("head") || prefix.equals("cabeza") || prefix.equals("skull")) {
                String v = spec.substring(colon + 1).trim();
                if (v.isEmpty()) return null;
                it.head = v;
                it.mode = ItemDisplay.ItemDisplayTransform.HEAD;
                return it;
            }
        }
        Material m = Material.matchMaterial(spec);
        if (m == null || !m.isItem() || m.isAir()) return null;
        it.material = m;
        return it;
    }

    /** Copia exacta del item que lleva el jugador en la mano. */
    public static HologramItem ofStack(ItemStack held, float scale) {
        HologramItem it = new HologramItem();
        it.scale = scale;
        it.stack = held.clone();
        it.stack.setAmount(1);
        if (it.stack.getType() == Material.PLAYER_HEAD) it.mode = ItemDisplay.ItemDisplayTransform.HEAD;
        return it;
    }

    public boolean isHead() {
        return stack == null && head != null;
    }

    /** Cambia lo que se muestra manteniendo posicion, escala y demas ajustes. */
    public void copyKindFrom(HologramItem o) {
        boolean wasHead = isHead() || (stack != null && stack.getType() == Material.PLAYER_HEAD);
        boolean nowHead = o.isHead() || (o.stack != null && o.stack.getType() == Material.PLAYER_HEAD);
        material = o.material;
        head = o.head;
        texture = o.texture;
        stack = o.stack;
        if (wasHead != nowHead) mode = o.mode;
    }

    // ---------- Construccion del item ----------

    private static String textureOf(PlayerProfile p) {
        for (ProfileProperty pr : p.getProperties()) {
            if ("textures".equals(pr.getName())) return pr.getValue();
        }
        return null;
    }

    private static String fromUrl(String url) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    /** Si el texto ya contiene una textura (URL, hash o base64) la devuelve; si es un nombre/UUID, null. */
    private static String directTexture(String spec) {
        if (spec.startsWith("http://") || spec.startsWith("https://")) return fromUrl(spec);
        if (HEX64.matcher(spec).matches()) return fromUrl("http://textures.minecraft.net/texture/" + spec);
        if (spec.length() > 80) return spec;
        return null;
    }

    private static UUID parseUuid(String s) {
        try {
            return s.length() == 36 ? UUID.fromString(s) : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static PlayerProfile textureProfile(String b64) {
        PlayerProfile p = Bukkit.createProfile(UUID.nameUUIDFromBytes(b64.getBytes(StandardCharsets.UTF_8)), "SquackS");
        p.setProperty(new ProfileProperty("textures", b64));
        return p;
    }

    private PlayerProfile headProfile(Hologram h) {
        if (texture == null) {
            String direct = directTexture(head);
            if (direct != null) texture = direct;
        }
        if (texture != null) return textureProfile(texture);

        UUID id = parseUuid(head);
        Player online = id != null ? Bukkit.getPlayer(id) : Bukkit.getPlayerExact(head);
        if (online != null) {
            String t = textureOf(online.getPlayerProfile());
            if (t != null) {
                texture = t;
                return textureProfile(t);
            }
        }
        // Jugador offline: se consulta a Mojang SIN bloquear el servidor y se guarda la textura.
        resolveAsync(h, id != null ? Bukkit.createProfile(id) : Bukkit.createProfile(head));
        return null; // mientras llega, se ve la cabeza por defecto
    }

    private void resolveAsync(Hologram h, PlayerProfile profile) {
        if (resolving) return;
        resolving = true;
        final String wanted = head;
        final SquackSHolograms plugin = h.plugin();
        profile.update().whenComplete((res, err) -> {
            if (!plugin.isEnabled()) return;
            Bukkit.getScheduler().runTask(plugin, () -> {
                resolving = false;
                if (!Objects.equals(wanted, head)) return; // lo cambiaron mientras tanto
                String t = (res == null || err != null) ? null : textureOf(res);
                if (t == null) {
                    plugin.getLogger().warning("No se encontro la cabeza de '" + wanted + "'.");
                    return;
                }
                texture = t;
                h.update();
                plugin.getManager().save();
            });
        });
    }

    private ItemStack buildStack(Hologram h) {
        ItemStack st;
        if (stack != null) {
            st = stack.clone();
        } else if (head != null) {
            st = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta sm = (SkullMeta) st.getItemMeta();
            PlayerProfile p = headProfile(h);
            if (sm != null && p != null) {
                sm.setPlayerProfile(p);
                st.setItemMeta(sm);
            }
        } else {
            st = new ItemStack(material);
        }
        ItemMeta meta = st.getItemMeta();
        if (meta != null) {
            if (customModel > 0) meta.setCustomModelData(customModel);
            if (glint) {
                Enchantment e = Enchantment.getByKey(NamespacedKey.minecraft("unbreaking"));
                if (e != null) meta.addEnchant(e, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            st.setItemMeta(meta);
        }
        return st;
    }

    // ---------- Entidad ----------

    public boolean needsRespawn() {
        return entity == null || !entity.isValid();
    }

    public void spawn(Hologram h) {
        despawn();
        World w = h.location.getWorld();
        if (w == null) return;
        ItemDisplay d = w.spawn(h.baseLocation(), ItemDisplay.class);
        d.setPersistent(false);
        entity = d;
        apply(h, h.motion(), h.lastTime());
    }

    public void despawn() {
        if (entity != null && entity.isValid()) entity.remove();
        entity = null;
    }

    /** Reaplica todos los ajustes (tras editar). Si la entidad no existe la crea. */
    public void update(Hologram h, boolean stationary) {
        if (needsRespawn()) {
            spawn(h);
            return;
        }
        if (stationary) {
            DisplayCompat.setTeleportDuration(entity, 0);
            entity.teleport(h.baseLocation());
        }
        apply(h, h.motion(), h.lastTime());
    }

    private void apply(Hologram h, Motion m, double t) {
        ItemDisplay d = entity;
        if (d == null) return;
        d.setItemStack(buildStack(h));
        d.setItemDisplayTransform(mode);
        d.setBillboard(billboard != null ? billboard : h.billboard);
        d.setViewRange(h.viewRange);
        d.setBrightness(new Display.Brightness(15, 15));
        d.setRotation(h.yaw, h.pitch);
        if (outline != null) {
            d.setGlowing(true);
            d.setGlowColorOverride(Color.fromRGB(outline & 0xFFFFFF));
        } else {
            d.setGlowing(false);
        }
        d.setTransformation(transformation(m, t));
    }

    /** Movimiento en cada paso: misma posicion/duracion que el texto, asi todo se mueve a la vez. */
    public void animate(Hologram h, Motion m, double t, int dur, Location target) {
        if (entity == null || !entity.isValid()) return;
        DisplayCompat.setTeleportDuration(entity, dur);
        entity.teleport(target);
        entity.setInterpolationDelay(0);
        entity.setInterpolationDuration(dur);
        entity.setTransformation(transformation(m, t));
    }

    /**
     * El item forma un bloque rigido con el holograma: su posicion relativa rota y se escala con los
     * movimientos del holograma (girar, voltear, pulso, latido...), y ademas puede girar sobre si mismo.
     */
    private Transformation transformation(Motion m, double t) {
        Quaternionf group = new Quaternionf().rotateYXZ(
                (float) Math.toRadians(m.yaw),
                (float) Math.toRadians(m.pitch),
                (float) Math.toRadians(m.roll));
        Vector3f offset = new Vector3f((float) (ox * m.sx), (float) (oy * m.sy), (float) (oz * m.sz));
        group.transform(offset);
        Quaternionf left = new Quaternionf(group).rotateY((float) Math.toRadians(spin * t));
        Vector3f size = new Vector3f(
                (float) (scale * m.sx), (float) (scale * m.sy), (float) (scale * m.sz));
        return new Transformation(offset, left, size, new Quaternionf());
    }

    // ---------- Texto para listados ----------

    private static String num(double d) {
        return String.valueOf(Math.round(d * 100) / 100.0);
    }

    public String describe() {
        String what;
        if (stack != null) what = "mano:" + stack.getType().name().toLowerCase(Locale.ROOT);
        else if (head != null) what = "cabeza:" + (head.length() > 16 ? head.substring(0, 13) + "..." : head);
        else what = material.name().toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(what);
        sb.append(" escala ").append(num(scale));
        sb.append(" pos ").append(num(ox)).append(' ').append(num(oy)).append(' ').append(num(oz));
        sb.append(" modo ").append(mode.name().toLowerCase(Locale.ROOT));
        if (billboard != null) sb.append(" billboard ").append(billboard.name().toLowerCase(Locale.ROOT));
        if (spin != 0) sb.append(" giro ").append(num(spin));
        if (customModel > 0) sb.append(" modelo ").append(customModel);
        if (glint) sb.append(" brillo");
        if (outline != null) sb.append(" contorno #").append(String.format("%06x", outline & 0xFFFFFF));
        return sb.toString();
    }

    // ---------- Guardado ----------

    public void write(ConfigurationSection s) {
        if (stack != null) {
            s.set("stack", stack);
        } else if (head != null) {
            s.set("head", head);
            if (texture != null) s.set("texture", texture);
        } else {
            s.set("material", material.name());
        }
        s.set("x", ox);
        s.set("y", oy);
        s.set("z", oz);
        s.set("scale", (double) scale);
        s.set("mode", mode.name());
        s.set("billboard", billboard == null ? "INHERIT" : billboard.name());
        s.set("spin", spin);
        s.set("model", customModel);
        s.set("glint", glint);
        if (outline != null) s.set("outline", outline);
    }

    public static HologramItem read(ConfigurationSection s, float defaultScale) {
        HologramItem it = new HologramItem();
        ItemStack st = s.getItemStack("stack");
        if (st != null && !st.getType().isAir()) {
            it.stack = st;
        } else if (s.getString("head") != null) {
            it.head = s.getString("head");
            it.texture = s.getString("texture");
        } else {
            Material m = Material.matchMaterial(s.getString("material", "DIAMOND"));
            it.material = (m == null || !m.isItem() || m.isAir()) ? Material.DIAMOND : m;
        }
        it.ox = s.getDouble("x");
        it.oy = s.getDouble("y");
        it.oz = s.getDouble("z");
        it.scale = (float) s.getDouble("scale", defaultScale);
        try {
            it.mode = ItemDisplay.ItemDisplayTransform.valueOf(s.getString("mode", "FIXED"));
        } catch (IllegalArgumentException ignored) {
        }
        String bb = s.getString("billboard", "INHERIT");
        if (!bb.equalsIgnoreCase("INHERIT")) {
            try {
                it.billboard = Display.Billboard.valueOf(bb.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
            }
        }
        it.spin = s.getDouble("spin", 0);
        it.customModel = s.getInt("model", 0);
        it.glint = s.getBoolean("glint", false);
        if (s.contains("outline")) it.outline = s.getInt("outline");
        return it;
    }
}
