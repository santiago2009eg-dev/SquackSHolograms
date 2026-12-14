package com.squacks.holograms;

import org.bukkit.Particle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Compatibilidad de nombres de particulas entre versiones.
 * En 1.20.5 Mojang renombro muchas particulas (REDSTONE -> DUST, SPELL_WITCH -> WITCH...).
 * Aqui se aceptan los dos nombres en cualquier version y se guarda siempre el nombre moderno,
 * asi holograms.yml sigue funcionando si actualizas (o bajas) la version del servidor.
 */
public final class ParticleCompat {

    private ParticleCompat() {
    }

    /** nombre moderno -> nombre antiguo (1.20 - 1.20.4) */
    private static final Map<String, String> MODERN_TO_LEGACY = new HashMap<>();
    /** nombre antiguo -> nombre moderno */
    private static final Map<String, String> LEGACY_TO_MODERN = new HashMap<>();

    private static void pair(String modern, String legacy) {
        MODERN_TO_LEGACY.put(modern, legacy);
        LEGACY_TO_MODERN.put(legacy, modern);
    }

    static {
        pair("POOF", "EXPLOSION_NORMAL");
        pair("EXPLOSION", "EXPLOSION_LARGE");
        pair("EXPLOSION_EMITTER", "EXPLOSION_HUGE");
        pair("FIREWORK", "FIREWORKS_SPARK");
        pair("BUBBLE", "WATER_BUBBLE");
        pair("SPLASH", "WATER_SPLASH");
        pair("FISHING", "WATER_WAKE");
        pair("UNDERWATER", "SUSPENDED");
        pair("ENCHANTED_HIT", "CRIT_MAGIC");
        pair("SMOKE", "SMOKE_NORMAL");
        pair("LARGE_SMOKE", "SMOKE_LARGE");
        pair("EFFECT", "SPELL");
        pair("INSTANT_EFFECT", "SPELL_INSTANT");
        pair("ENTITY_EFFECT", "SPELL_MOB");
        pair("WITCH", "SPELL_WITCH");
        pair("DRIPPING_WATER", "DRIP_WATER");
        pair("DRIPPING_LAVA", "DRIP_LAVA");
        pair("ANGRY_VILLAGER", "VILLAGER_ANGRY");
        pair("HAPPY_VILLAGER", "VILLAGER_HAPPY");
        pair("MYCELIUM", "TOWN_AURA");
        pair("ENCHANT", "ENCHANTMENT_TABLE");
        pair("DUST", "REDSTONE");
        pair("ITEM_SNOWBALL", "SNOWBALL");
        pair("ITEM_SLIME", "SLIME");
        pair("ITEM", "ITEM_CRACK");
        pair("BLOCK", "BLOCK_CRACK");
        pair("DUST_PILLAR", "BLOCK_DUST");
        pair("RAIN", "WATER_DROP");
        pair("ELDER_GUARDIAN", "MOB_APPEARANCE");
    }

    private static Particle direct(String name) {
        try {
            return Particle.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Busca una particula por nombre moderno o antiguo. Devuelve null si no existe en esta version. */
    public static Particle find(String name) {
        if (name == null) return null;
        String n = name.trim().toUpperCase(Locale.ROOT);
        Particle p = direct(n);
        if (p != null) return p;
        String legacy = MODERN_TO_LEGACY.get(n);
        if (legacy != null && (p = direct(legacy)) != null) return p;
        String modern = LEGACY_TO_MODERN.get(n);
        if (modern != null && (p = direct(modern)) != null) return p;
        return null;
    }

    /** Nombre moderno (el que se guarda y se muestra), da igual la version del servidor. */
    public static String name(Particle p) {
        String n = p.name();
        return LEGACY_TO_MODERN.getOrDefault(n, n);
    }

    /** Todas las particulas de esta version, con nombre moderno en minusculas. */
    public static List<String> allNames() {
        List<String> l = new ArrayList<>();
        for (Particle p : Particle.values()) {
            if (ParticleEffect.isSupported(p)) l.add(name(p).toLowerCase(Locale.ROOT));
        }
        return l;
    }
}
