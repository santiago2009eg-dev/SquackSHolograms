package com.squacks.holograms;

import org.bukkit.Particle;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Efectos prefabricados listos para usar. */
public final class EffectPresets {

    private EffectPresets() {
    }

    public static List<String> names() {
        return List.of("fuego", "llamas", "corazones", "corazon", "nieve", "lluvia", "tormenta",
                "magia", "aura", "portal", "estrella", "fuente", "torbellino", "almas", "lava",
                "aro", "esfera", "cerezos", "musica");
    }

    private static ParticleEffect e(String particle, EffectShape shape, int count,
                                    double rx, double ry, double rz,
                                    double speed, double y, double spin, String extra) {
        Particle p = ParticleCompat.find(particle);
        if (p == null) return null;
        ParticleEffect pe = new ParticleEffect(p);
        pe.shape = shape;
        pe.count = count;
        pe.rx = rx;
        pe.ry = ry;
        pe.rz = rz;
        pe.speed = speed;
        pe.yOffset = y;
        pe.spin = spin;
        pe.extra = extra;
        return pe;
    }

    private static List<ParticleEffect> list(ParticleEffect... arr) {
        List<ParticleEffect> l = new ArrayList<>();
        for (ParticleEffect p : arr) if (p != null) l.add(p);
        return l;
    }

    public static List<ParticleEffect> create(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "fuego", "fire" -> list(
                    e("FLAME", EffectShape.BOX, 40, 3, 2, 3, 0.02, 0, 1, null),
                    e("LAVA", EffectShape.BOX, 3, 3, 1, 3, 0, 0, 1, null));
            case "llamas" -> list(
                    e("FLAME", EffectShape.TORNADO, 70, 4, 8, 4, 0, 0, 2, null),
                    e("SMOKE", EffectShape.BOX, 6, 3, 2, 3, 0, 8, 1, null));
            case "corazones", "hearts" -> list(
                    e("HEART", EffectShape.BOX, 6, 6, 4, 6, 0, 0, 1, null));
            case "corazon", "heart" -> list(
                    e("DUST", EffectShape.HEART, 90, 5, 6, 5, 0, 0, 0.6, "#FF2060"));
            case "nieve", "snow" -> list(
                    e("SNOWFLAKE", EffectShape.RAIN, 80, 20, 15, 20, 0.08, 0, 1, null));
            case "lluvia", "rain" -> list(
                    e("FALLING_WATER", EffectShape.RAIN, 150, 20, 18, 20, 0, 0, 1, null));
            case "tormenta", "storm" -> list(
                    e("FALLING_WATER", EffectShape.RAIN, 200, 25, 20, 25, 0, 0, 1, null),
                    e("ELECTRIC_SPARK", EffectShape.BOX, 15, 10, 6, 10, 0, 8, 1, null),
                    e("CLOUD", EffectShape.BOX, 25, 10, 1, 10, 0, 18, 1, null));
            case "magia", "magic" -> list(
                    e("ENCHANT", EffectShape.HELIX, 80, 3, 8, 3, 0, 0, 1.5, null),
                    e("WITCH", EffectShape.BOX, 12, 4, 3, 4, 0, 0, 1, null));
            case "aura" -> list(
                    e("END_ROD", EffectShape.HELIX, 50, 2, 6, 2, 0, 0, 2, null));
            case "portal" -> list(
                    e("PORTAL", EffectShape.SPHERE, 100, 4, 4, 4, 0, 0, 1, null));
            case "estrella", "star" -> list(
                    e("END_ROD", EffectShape.STAR, 80, 5, 6, 5, 0, 0, 1, null));
            case "fuente", "fountain" -> list(
                    e("FIREWORK", EffectShape.FOUNTAIN, 30, 1, 1, 1, 0.5, 0, 1, null));
            case "torbellino" -> list(
                    e("CLOUD", EffectShape.TORNADO, 80, 6, 12, 6, 0, 0, 2, null));
            case "almas" -> list(
                    e("SOUL_FIRE_FLAME", EffectShape.HELIX, 60, 3, 8, 3, 0, 0, 1.5, null),
                    e("SOUL", EffectShape.BOX, 8, 3, 4, 3, 0, 0, 1, null));
            case "lava" -> list(
                    e("DRIPPING_LAVA", EffectShape.RAIN, 60, 8, 10, 8, 0, 0, 1, null));
            case "aro" -> list(
                    e("DUST", EffectShape.RING_V, 80, 5, 5, 5, 0, 0, 1, "#FFD700"));
            case "esfera", "sphere" -> list(
                    e("END_ROD", EffectShape.SPHERE, 120, 5, 5, 5, 0, 0, 0.8, null));
            case "cerezos" -> list(
                    e("CHERRY_LEAVES", EffectShape.RAIN, 40, 15, 12, 15, 0.05, 0, 1, null));
            case "musica", "music" -> list(
                    e("NOTE", EffectShape.BOX, 5, 4, 3, 4, 0, 0, 1, null));
            default -> null;
        };
    }
}
