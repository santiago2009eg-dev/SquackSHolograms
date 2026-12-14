package com.squacks.holograms;

/** Resultado acumulado de todos los movimientos de un holograma en un instante. */
public class Motion {
    public double x, y, z;            // desplazamiento en bloques
    public double yaw, pitch, roll;   // giro en grados
    public double sx = 1, sy = 1, sz = 1; // multiplicadores de escala
}
