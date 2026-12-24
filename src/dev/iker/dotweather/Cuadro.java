package dev.iker.dotweather;

import java.util.Arrays;

/** Rejilla pequeña de píxeles: cada celda guarda un tono de la paleta (0-5) o -1 si es transparente. */
public final class Cuadro {
    public final int w, h;
    public final int[] t;
    public Cuadro(int w, int h) { this.w = w; this.h = h; t = new int[w * h]; Arrays.fill(t, -1); }

    Cuadro pon(int x, int y, int v) { if (x >= 0 && y >= 0 && x < w && y < h) t[y * w + x] = v; return this; }
    int lee(int x, int y) { return x >= 0 && y >= 0 && x < w && y < h ? t[y * w + x] : -1; }
    Cuadro rect(int x, int y, int an, int al, int v) {
        for (int j = y; j < y + al; j++) for (int i = x; i < x + an; i++) pon(i, j, v);
        return this;
    }
    Cuadro disco(float cx, float cy, float r, int v) {
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++)
            if ((x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r) pon(x, y, v);
        return this;
    }
    Cuadro linea(float x0, float y0, float x1, float y1, int v) {
        int n = Math.max(1, Math.round(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0))));
        for (int i = 0; i <= n; i++) pon(Math.round(x0 + (x1 - x0) * i / n), Math.round(y0 + (y1 - y0) * i / n), v);
        return this;
    }
    Cuadro pega(Cuadro o, int x, int y) {
        for (int j = 0; j < o.h; j++) for (int i = 0; i < o.w; i++) if (o.t[j * o.w + i] >= 0) pon(x + i, y + j, o.t[j * o.w + i]);
        return this;
    }
    /** Dibuja filas de texto; cada carácter es un tono (0-5) y el punto es transparente. */
    Cuadro filas(int x, int y, boolean espejo, String... f) {
        for (int j = 0; j < f.length; j++) for (int i = 0; i < f[j].length(); i++) {
            char c = f[j].charAt(i);
            if (c != '.') pon(x + (espejo ? f[j].length() - 1 - i : i), y + j, c - '0');
        }
        return this;
    }
}
