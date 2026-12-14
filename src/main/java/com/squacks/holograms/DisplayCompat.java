package com.squacks.holograms;

import org.bukkit.entity.Display;

import java.lang.reflect.Method;

/**
 * Display#setTeleportDuration solo existe desde la 1.20.2. En 1.20 / 1.20.1 no se llama
 * (el holograma se mueve igual, solo que sin suavizado entre teletransportes).
 */
public final class DisplayCompat {

    private static final Method TELEPORT_DURATION = find();

    private DisplayCompat() {
    }

    private static Method find() {
        try {
            return Display.class.getMethod("setTeleportDuration", int.class);
        } catch (NoSuchMethodException | SecurityException e) {
            return null;
        }
    }

    public static boolean hasSmoothTeleport() {
        return TELEPORT_DURATION != null;
    }

    public static void setTeleportDuration(Display d, int ticks) {
        if (TELEPORT_DURATION == null) return;
        try {
            TELEPORT_DURATION.invoke(d, ticks);
        } catch (ReflectiveOperationException ignored) {
        }
    }
}
