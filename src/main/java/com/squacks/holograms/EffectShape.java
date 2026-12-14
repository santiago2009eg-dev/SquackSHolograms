package com.squacks.holograms;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public enum EffectShape {
    BOX("caja", "Area aleatoria alrededor del holograma (por defecto)"),
    CIRCLE("circulo", "Circulo horizontal que gira"),
    RING_V("aro", "Aro vertical que gira"),
    SPHERE("esfera", "Esfera que gira"),
    HELIX("helice", "Doble helice que sube"),
    TORNADO("tornado", "Embudo de tornado"),
    BEAM("rayo", "Columna vertical"),
    HEART("corazon", "Corazon dibujado con particulas"),
    STAR("estrella", "Estrella de 5 puntas"),
    RAIN("lluvia", "Cae desde arriba (lluvia, nieve, hojas...)"),
    FOUNTAIN("fuente", "Chorro que sale hacia arriba");

    private final String es;
    private final String description;

    EffectShape(String es, String description) {
        this.es = es;
        this.description = description;
    }

    public String es() { return es; }
    public String description() { return description; }

    private static String norm(String s) {
        return s.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
    }

    public static EffectShape parse(String s) {
        String k = norm(s);
        for (EffectShape e : values()) {
            if (norm(e.name()).equals(k) || e.es.equals(k)) return e;
        }
        return null;
    }

    public static List<String> spanishNames() {
        List<String> l = new ArrayList<>();
        for (EffectShape e : values()) l.add(e.es);
        return l;
    }
}
