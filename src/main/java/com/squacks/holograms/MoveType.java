package com.squacks.holograms;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public enum MoveType {
    FLOAT("flotar", 0.5, "Sube y baja suave"),
    BOUNCE("rebotar", 1.5, "Rebota como una pelota"),
    SWAY("balanceo", 1.0, "Va de lado a lado (eje X)"),
    SWAY_Z("balanceoz", 1.0, "Va de lado a lado (eje Z)"),
    CIRCLE("orbitar", 3.0, "Gira en un circulo horizontal"),
    VCIRCLE("loop", 3.0, "Gira en un circulo vertical"),
    SPIRAL("espiral", 3.0, "Circulo que va subiendo y reinicia"),
    TORNADO("tornado", 4.0, "Espiral que crece y sube"),
    EIGHT("ocho", 3.0, "Dibuja un 8 en el aire"),
    SQUARE("cuadrado", 3.0, "Recorre un cuadrado"),
    ZIGZAG("zigzag", 3.0, "Va en zigzag"),
    PATROL("patrulla", 5.0, "Va y viene en linea recta (eje X)"),
    PATROL_Z("patrullaz", 5.0, "Va y viene en linea recta (eje Z)"),
    ELEVATOR("ascensor", 3.0, "Sube y baja a velocidad constante"),
    RISE("subir", 5.0, "Sube y reaparece abajo"),
    FALL("caer", 5.0, "Cae y reaparece arriba"),
    SHAKE("temblar", 0.5, "Tiembla"),
    WAVE("ola", 1.0, "Movimiento de ola"),
    WANDER("vagar", 3.0, "Deambula suavemente al azar"),
    PENDULUM("pendulo", 2.0, "Se balancea como un pendulo"),
    SPIN("girar", 0.0, "Gira sobre si mismo (velocidad = vueltas)"),
    FLIP("voltear", 0.0, "Da volteretas hacia adelante"),
    ROLL("rodar", 0.0, "Rueda de lado"),
    WOBBLE("oscilar", 30.0, "Gira izquierda-derecha (amplitud en grados)"),
    NOD("asentir", 15.0, "Cabecea arriba-abajo (grados)"),
    TILT("inclinar", 15.0, "Se inclina de lado a lado (grados)"),
    PULSE("pulso", 0.2, "Se agranda y se encoge"),
    HEARTBEAT("latido", 0.3, "Late como un corazon"),
    BREATHE("respirar", 0.1, "Respira lentamente"),
    JELLY("gelatina", 0.2, "Se estira y aplasta como gelatina"),
    PATH("ruta", 0.0, "Recorre la ruta que definas con /sqh path add");

    private final String es;
    private final double defaultAmplitude;
    private final String description;

    MoveType(String es, double defaultAmplitude, String description) {
        this.es = es;
        this.defaultAmplitude = defaultAmplitude;
        this.description = description;
    }

    public String es() { return es; }
    public double defaultAmplitude() { return defaultAmplitude; }
    public String description() { return description; }

    private static String norm(String s) {
        return s.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
    }

    public static MoveType parse(String s) {
        String k = norm(s);
        for (MoveType t : values()) {
            if (norm(t.name()).equals(k) || t.es.equals(k)) return t;
        }
        return null;
    }

    public static List<String> spanishNames() {
        List<String> l = new ArrayList<>();
        for (MoveType t : values()) l.add(t.es);
        return l;
    }
}
