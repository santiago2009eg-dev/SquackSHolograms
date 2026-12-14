package com.squacks.holograms;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Un efecto de particulas asociado a un holograma. */
public class ParticleEffect {

    public Particle particle;
    public EffectShape shape = EffectShape.BOX;
    public int count = 10;
    public double rx = 3, ry = 3, rz = 3;   // radios / dispersion / altura segun la forma
    public double speed = 0.0;
    public double yOffset = 0.0;            // desplazamiento vertical respecto al holograma
    public double spin = 1.0;               // velocidad de giro de las formas (rad/s)
    public String extra = null;             // color #RRGGBB (polvo/efectos) o material (bloque/item)

    public ParticleEffect(Particle particle) {
        this.particle = particle;
    }

    public static boolean isSupported(Particle p) {
        Class<?> t = p.getDataType();
        return t == Void.class
                || t == Particle.DustOptions.class
                || t == Particle.DustTransition.class
                || t == BlockData.class
                || t == ItemStack.class
                || t == Color.class
                || t == Float.class
                || t == Integer.class;
    }

    public Object buildData() {
        Class<?> t = particle.getDataType();
        if (t == Particle.DustOptions.class) {
            return new Particle.DustOptions(parseColor(extra, Color.RED), 2.0f);
        }
        if (t == Particle.DustTransition.class) {
            return new Particle.DustTransition(parseColor(extra, Color.RED), Color.WHITE, 2.0f);
        }
        if (t == BlockData.class) {
            Material m = parseMaterial(extra, Material.STONE);
            if (!m.isBlock()) m = Material.STONE;
            return Bukkit.createBlockData(m);
        }
        if (t == ItemStack.class) {
            Material m = parseMaterial(extra, Material.DIAMOND);
            if (!m.isItem() || m.isAir()) m = Material.DIAMOND;
            return new ItemStack(m);
        }
        if (t == Color.class) {
            return parseColor(extra, Color.WHITE);
        }
        if (t == Float.class) return 0.0f;
        if (t == Integer.class) return 0;
        return null;
    }

    private static Color parseColor(String s, Color def) {
        if (s == null) return def;
        String hex = s.startsWith("#") ? s.substring(1) : s;
        try {
            return Color.fromRGB(Integer.parseInt(hex, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static Material parseMaterial(String s, Material def) {
        if (s == null) return def;
        Material m = Material.matchMaterial(s);
        return m == null ? def : m;
    }

    // ---------- Emision ----------

    private static double[] rot(double x, double z, double ang) {
        double c = Math.cos(ang), s = Math.sin(ang);
        return new double[]{x * c - z * s, x * s + z * c};
    }

    private void one(World w, double x, double y, double z, Object data) {
        w.spawnParticle(particle, x, y, z, 1, 0, 0, 0, speed, data, true);
    }

    private void vel(World w, double x, double y, double z, double dx, double dy, double dz, double spd, Object data) {
        // count = 0 -> (dx,dy,dz) se interpreta como direccion y spd como velocidad
        w.spawnParticle(particle, x, y, z, 0, dx, dy, dz, spd, data, true);
    }

    public void emit(World w, Location base, double t, int max) {
        int n = Math.max(1, Math.min(count, max));
        double ox = base.getX();
        double oy = base.getY() + yOffset;
        double oz = base.getZ();
        Object data = buildData();

        if (shape == EffectShape.BOX) {
            w.spawnParticle(particle, ox, oy, oz, n, rx, ry, rz, speed, data, true);
            return;
        }

        double sa = t * spin;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        switch (shape) {
            case CIRCLE -> {
                for (int i = 0; i < n; i++) {
                    double a = sa + 2 * Math.PI * i / n;
                    one(w, ox + rx * Math.cos(a), oy, oz + rz * Math.sin(a), data);
                }
            }
            case RING_V -> {
                for (int i = 0; i < n; i++) {
                    double a = 2 * Math.PI * i / n;
                    double[] p = rot(rx * Math.cos(a), 0, sa);
                    one(w, ox + p[0], oy + ry + rx * Math.sin(a), oz + p[1], data);
                }
            }
            case SPHERE -> {
                for (int i = 0; i < n; i++) {
                    double phi = Math.acos(1 - 2.0 * (i + 0.5) / n);
                    double th = Math.PI * (1 + Math.sqrt(5)) * (i + 0.5) + sa;
                    one(w,
                            ox + rx * Math.sin(phi) * Math.cos(th),
                            oy + ry * Math.cos(phi),
                            oz + rz * Math.sin(phi) * Math.sin(th), data);
                }
            }
            case HELIX -> {
                int half = Math.max(1, n / 2);
                for (int i = 0; i < n; i++) {
                    int strand = i % 2;
                    double k = (double) (i / 2) / half;
                    double h = k * ry;
                    double ang = h * 1.5 + sa + strand * Math.PI;
                    one(w, ox + rx * Math.cos(ang), oy + h, oz + rz * Math.sin(ang), data);
                }
            }
            case TORNADO -> {
                for (int i = 0; i < n; i++) {
                    double k = (double) i / n;
                    double h = k * ry;
                    double ang = h * 2 + sa + (i % 3) * 2 * Math.PI / 3;
                    one(w, ox + rx * k * Math.cos(ang), oy + h, oz + rz * k * Math.sin(ang), data);
                }
            }
            case BEAM -> {
                for (int i = 0; i < n; i++) {
                    one(w, ox, oy + ry * i / n, oz, data);
                }
            }
            case HEART -> {
                double sc = rx / 16.0;
                for (int i = 0; i < n; i++) {
                    double u = 2 * Math.PI * i / n;
                    double hx = 16 * Math.pow(Math.sin(u), 3);
                    double hy = 13 * Math.cos(u) - 5 * Math.cos(2 * u) - 2 * Math.cos(3 * u) - Math.cos(4 * u);
                    double[] p = rot(hx * sc, 0, sa * 0.5);
                    one(w, ox + p[0], oy + ry + hy * sc, oz + p[1], data);
                }
            }
            case STAR -> {
                double[][] v = new double[5][2];
                for (int k = 0; k < 5; k++) {
                    double ang = -Math.PI / 2 + k * 4 * Math.PI / 5;
                    v[k][0] = rx * Math.cos(ang);
                    v[k][1] = rx * Math.sin(ang);
                }
                for (int i = 0; i < n; i++) {
                    double pos = 5.0 * i / n;
                    int e = (int) pos;
                    double f = pos - e;
                    double[] a0 = v[e % 5];
                    double[] b0 = v[(e + 1) % 5];
                    double lx = a0[0] + (b0[0] - a0[0]) * f;
                    double ly = a0[1] + (b0[1] - a0[1]) * f;
                    double[] p = rot(lx, 0, sa);
                    one(w, ox + p[0], oy + ry + ly, oz + p[1], data);
                }
            }
            case RAIN -> {
                double spd = speed > 0 ? speed : 0.3;
                for (int i = 0; i < n; i++) {
                    vel(w, ox + rnd.nextDouble(-1, 1) * rx, oy + ry, oz + rnd.nextDouble(-1, 1) * rz,
                            0, -1, 0, spd, data);
                }
            }
            case FOUNTAIN -> {
                double spd = speed > 0 ? speed : 0.6;
                for (int i = 0; i < n; i++) {
                    vel(w, ox, oy, oz, rnd.nextDouble(-0.3, 0.3), 1, rnd.nextDouble(-0.3, 0.3), spd, data);
                }
            }
            default -> { }
        }
    }

    // ---------- Guardado ----------

    public Map<String, Object> serialize() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("particle", ParticleCompat.name(particle));
        m.put("shape", shape.name());
        m.put("count", count);
        m.put("rx", rx);
        m.put("ry", ry);
        m.put("rz", rz);
        m.put("speed", speed);
        m.put("yoffset", yOffset);
        m.put("spin", spin);
        if (extra != null) m.put("extra", extra);
        return m;
    }

    public static ParticleEffect deserialize(Map<?, ?> m) {
        Object name = m.get("particle");
        if (name == null) return null;
        Particle p = ParticleCompat.find(name.toString());
        if (p == null) return null;
        ParticleEffect e = new ParticleEffect(p);
        Object sh = m.get("shape");
        if (sh != null) {
            try {
                e.shape = EffectShape.valueOf(sh.toString());
            } catch (IllegalArgumentException ignored) {
            }
        }
        e.count = (int) num(m, "count", 10);
        e.rx = num(m, "rx", 3);
        e.ry = num(m, "ry", 3);
        e.rz = num(m, "rz", 3);
        e.speed = num(m, "speed", 0);
        e.yOffset = num(m, "yoffset", 0);
        e.spin = num(m, "spin", 1);
        Object ex = m.get("extra");
        e.extra = ex == null ? null : ex.toString();
        return e;
    }

    private static double num(Map<?, ?> m, String key, double def) {
        Object o = m.get(key);
        return o instanceof Number n ? n.doubleValue() : def;
    }
}
