package com.squacks.holograms;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Un movimiento aplicado a un holograma. Se pueden combinar varios a la vez. */
public class Movement {

    public MoveType type;
    public double speed = 1.0;
    public double amplitude;

    public Movement(MoveType type) {
        this.type = type;
        this.amplitude = type.defaultAmplitude();
    }

    private static double frac(double x) {
        return x - Math.floor(x);
    }

    private static double tri(double a) {
        return 2.0 / Math.PI * Math.asin(Math.sin(a));
    }

    private static double bump(double x) {
        return Math.exp(-(x * x) / 0.003);
    }

    private static double dist(double[] a, double[] b) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static void scaleAll(Motion m, double f) {
        f = Math.max(0.01, f);
        m.sx *= f;
        m.sy *= f;
        m.sz *= f;
    }

    private static void square(double c, double A, Motion m) {
        double p = c * 4;
        int side = (int) p;
        double f = p - side;
        switch (side) {
            case 0 -> { m.x += -A + 2 * A * f; m.z += -A; }
            case 1 -> { m.x += A; m.z += -A + 2 * A * f; }
            case 2 -> { m.x += A - 2 * A * f; m.z += A; }
            default -> { m.x += -A; m.z += A - 2 * A * f; }
        }
    }

    private void path(double t, Motion m, Hologram h) {
        if (h.waypoints.isEmpty()) return;
        List<double[]> pts = new ArrayList<>();
        pts.add(new double[]{0, 0, 0});
        pts.addAll(h.waypoints);
        pts.add(new double[]{0, 0, 0});
        double total = 0;
        for (int i = 0; i < pts.size() - 1; i++) total += dist(pts.get(i), pts.get(i + 1));
        if (total < 0.0001) return;
        double d = (t * speed * 2.0) % total;
        if (d < 0) d += total;
        for (int i = 0; i < pts.size() - 1; i++) {
            double[] p0 = pts.get(i);
            double[] p1 = pts.get(i + 1);
            double seg = dist(p0, p1);
            if (d <= seg || i == pts.size() - 2) {
                double f = seg < 0.0001 ? 0 : Math.min(1.0, d / seg);
                m.x += p0[0] + (p1[0] - p0[0]) * f;
                m.y += p0[1] + (p1[1] - p0[1]) * f;
                m.z += p0[2] + (p1[2] - p0[2]) * f;
                return;
            }
            d -= seg;
        }
    }

    /** Suma el efecto de este movimiento en el instante t (segundos). */
    public void apply(double t, Motion m, Hologram h) {
        double a = t * speed;
        double A = amplitude;
        double cyc = frac(a / (2 * Math.PI));
        switch (type) {
            case FLOAT -> m.y += A * Math.sin(a);
            case BOUNCE -> m.y += A * Math.abs(Math.sin(a));
            case SWAY -> m.x += A * Math.sin(a);
            case SWAY_Z -> m.z += A * Math.sin(a);
            case CIRCLE -> {
                m.x += A * Math.cos(a);
                m.z += A * Math.sin(a);
            }
            case VCIRCLE -> {
                m.x += A * Math.cos(a);
                m.y += A * Math.sin(a);
            }
            case SPIRAL -> {
                m.x += A * Math.cos(a * 3);
                m.z += A * Math.sin(a * 3);
                m.y += A * (2 * cyc - 1);
            }
            case TORNADO -> {
                double r = A * cyc;
                m.x += r * Math.cos(a * 4);
                m.z += r * Math.sin(a * 4);
                m.y += A * 1.5 * cyc;
            }
            case EIGHT -> {
                m.x += A * Math.sin(a);
                m.z += A * 0.7 * Math.sin(2 * a);
            }
            case SQUARE -> square(cyc, A, m);
            case ZIGZAG -> {
                m.x += A * tri(a);
                m.y += A * 0.5 * tri(a * 2);
            }
            case PATROL -> m.x += A * tri(a);
            case PATROL_Z -> m.z += A * tri(a);
            case ELEVATOR -> m.y += A * tri(a);
            case RISE -> m.y += A * cyc;
            case FALL -> m.y -= A * cyc;
            case SHAKE -> {
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                m.x += rnd.nextDouble(-1, 1) * A * 0.2;
                m.y += rnd.nextDouble(-1, 1) * A * 0.2;
                m.z += rnd.nextDouble(-1, 1) * A * 0.2;
            }
            case WAVE -> {
                m.y += A * Math.sin(a);
                m.x += A * 0.6 * Math.sin(a * 0.5);
            }
            case WANDER -> {
                m.x += A * 0.5 * (Math.sin(a * 0.7) + Math.sin(a * 1.31 + 1.7));
                m.z += A * 0.5 * (Math.sin(a * 0.9 + 0.5) + Math.sin(a * 1.17 + 4.0));
                m.y += A * 0.25 * (Math.sin(a * 0.5 + 2.0) + Math.sin(a * 1.1));
            }
            case PENDULUM -> {
                double s = Math.sin(a);
                m.x += A * s;
                m.y += A * 0.3 * s * s;
                m.roll += -25 * s;
            }
            case SPIN -> m.yaw += t * speed * 90;
            case FLIP -> m.pitch += t * speed * 90;
            case ROLL -> m.roll += t * speed * 90;
            case WOBBLE -> m.yaw += A * Math.sin(a);
            case NOD -> m.pitch += A * Math.sin(a);
            case TILT -> m.roll += A * Math.sin(a);
            case PULSE -> scaleAll(m, 1 + A * Math.sin(a));
            case HEARTBEAT -> {
                double p = frac(t * speed * 0.8);
                double b = bump(p) + 0.7 * bump(p - 0.25);
                scaleAll(m, 1 + A * b);
            }
            case BREATHE -> scaleAll(m, 1 + A * Math.sin(a * 0.5));
            case JELLY -> {
                double s = A * Math.sin(a * 3);
                m.sx *= Math.max(0.01, 1 + s);
                m.sy *= Math.max(0.01, 1 - s);
                m.sz *= Math.max(0.01, 1 + s);
            }
            case PATH -> path(t, m, h);
            default -> { }
        }
    }

    public Map<String, Object> serialize() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type.name());
        m.put("speed", speed);
        m.put("amplitude", amplitude);
        return m;
    }

    public static Movement deserialize(Map<?, ?> m) {
        Object name = m.get("type");
        if (name == null) return null;
        MoveType t;
        try {
            t = MoveType.valueOf(name.toString());
        } catch (IllegalArgumentException e) {
            return null;
        }
        Movement mv = new Movement(t);
        Object sp = m.get("speed");
        Object am = m.get("amplitude");
        if (sp instanceof Number n) mv.speed = n.doubleValue();
        if (am instanceof Number n) mv.amplitude = n.doubleValue();
        return mv;
    }
}
