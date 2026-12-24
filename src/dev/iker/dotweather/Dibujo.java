package dev.iker.dotweather;

/** Iconos e instrumentos en matriz de puntos LED (Nothing OS). Java puro para probarlo en el PC. */
public final class Dibujo {
    // ---------- iconos del tiempo, 17x14 ----------
    public static Cuadro tiempo(int codigo, boolean noche) {
        Cuadro c = new Cuadro(17, 14);
        switch (Escena.cieloDe(codigo)) {
            case Escena.DESPEJADO: if (noche) luna(c, 8, 6.5f, 5.2f); else sol(c, 8, 7, 3.2f); break;
            case Escena.NUBES: if (noche) luna(c, 11, 4.5f, 4.4f); else sol(c, 11, 5, 2.5f); nube(c, 0, 6, Escena.NUBE, Escena.NUBE2); break;
            case Escena.CUBIERTO: nube(c, 4, 1, Escena.NUBE2, Escena.NUBE3); nube(c, 1, 5, Escena.NUBE, Escena.NUBE2); break;
            case Escena.NIEBLA:
                for (int i = 0; i < 4; i++) c.rect(i % 2 == 0 ? 2 : 4, 2 + i * 3, 11 - (i == 3 ? 3 : 0), 1, i % 2 == 0 ? 5 : 4);
                break;
            case Escena.LLUVIA:
                nube(c, 1, 0, Escena.NUBE, Escena.NUBE2);
                for (int i = 0; i < 4; i++) { c.pon(4 + i * 3, 10 + i % 2, 5); c.pon(3 + i * 3, 12 + i % 2, Escena.NUBE2); }
                break;
            case Escena.NIEVE:
                nube(c, 1, 0, Escena.NUBE, Escena.NUBE2);
                for (int i = 0; i < 4; i++) c.pon(3 + i * 3, 10 + i % 2 * 2, 5);
                c.pon(5, 13, Escena.NUBE2).pon(11, 13, Escena.NUBE2).pon(8, 11, 5);
                break;
            default:
                nube(c, 1, 0, Escena.NUBE2, Escena.NUBE3);
                // Rayo: blanco con punta activa en Nothing Red
                c.pon(8, 7, 5).pon(7, 8, 5).pon(8, 9, 5).pon(9, 9, 5).pon(8, 10, 5).pon(7, 11, Escena.ACENTO).pon(6, 12, Escena.ACENTO);
        }
        return c;
    }
    static void sol(Cuadro c, int x, int y, float r) {
        c.disco(x, y, r, 5);
        int d = Math.round(r) + 2;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            if (i == 0 && j == 0) continue;
            float q = i != 0 && j != 0 ? .72f : 1;
            c.pon(Math.round(x + i * d * q), Math.round(y + j * d * q), Escena.NUBE2);
        }
    }
    static void luna(Cuadro c, float x, float y, float r) {
        for (int j = 0; j < c.h; j++) for (int i = 0; i < c.w; i++) {
            float a = i - x, b = j - y, m = a - r * .5f, n = b + r * .35f;
            if (a * a + b * b <= r * r && m * m + n * n > r * r * .72f) c.pon(i, j, 5);
        }
    }
    static void nube(Cuadro c, int x, int y, int luz, int sombra) {
        c.filas(x, y, false,
            ".....LLL.....".replace('L', (char) ('0' + luz)),
            "...LLLLLL....".replace('L', (char) ('0' + luz)),
            "..LLLLLLLLL..".replace('L', (char) ('0' + luz)),
            ".LLLLLLLLLLL.".replace('L', (char) ('0' + luz)),
            "LLLLLLLLLLLLL".replace('L', (char) ('0' + luz)),
            "LSLLSSLLLLSSL".replace('L', (char) ('0' + luz)).replace('S', (char) ('0' + sombra)),
            "SSSSSSSSSSSSS".replace('S', (char) ('0' + sombra)),
            ".SSSSSSSSSSS.".replace('S', (char) ('0' + sombra)));
    }

    // ---------- botones y señales ----------
    public static Cuadro play(int v) { return new Cuadro(7, 9).filas(0, 0, false, vv(v, "1......", "111....", "11111..", "1111111", "1111111", "11111..", "111....", "1......")); }
    public static Cuadro pausa(int v) { return new Cuadro(7, 9).rect(0, 0, 2, 8, v).rect(5, 0, 2, 8, v); }
    public static Cuadro chincheta(int v) { return new Cuadro(7, 9).filas(0, 0, false, vv(v, ".11111.", "11...11", "11.1.11", "11...11", ".11111.", "..111..", "...1...")); }
    public static Cuadro gota(int v) { return new Cuadro(5, 7).filas(0, 0, false, vv(v, "..1..", "..1..", ".111.", "11111", "11111", ".111.")); }
    private static String[] vv(int v, String... f) {
        for (int i = 0; i < f.length; i++) f[i] = f[i].replace('1', (char) ('0' + v));
        return f;
    }

    // ---------- iconos instrumentales de consejo, 19x19 (Nothing OS) ----------
    public static final int NADA = 0, BUFANDA = 1, PARAGUAS = 2, GAFAS = 3, GORRO = 4;

    /** Pictograma instrumental en matriz de puntos según lo que toca llevar. */
    public static Cuadro consejo(int cosa) {
        Cuadro c = new Cuadro(19, 19);
        switch (cosa) {
            case PARAGUAS:
                // Paraguas geométrico + gota roja
                for (int i = -7; i <= 7; i++) {
                    int y = 9 - (int) Math.round(Math.sqrt(Math.max(0, 49 - i * i)) * .78);
                    c.pon(9 + i, y, 5);
                    if (y < 9) c.pon(9 + i, y + 1, Escena.NUBE2);
                }
                for (int i = -7; i <= 7; i += 2) c.pon(9 + i, 9, 5);
                c.pon(9, 2, 5);
                for (int y = 9; y <= 15; y++) c.pon(9, y, 5);
                c.pon(8, 16, 5).pon(7, 16, 5).pon(6, 15, 5);
                c.pon(15, 3, Escena.ACENTO).pon(14, 5, Escena.ACENTO);
                return c;
            case BUFANDA:
                // Termómetro frío con bulbo en Nothing Red
                for (int y = 3; y <= 11; y++) { c.pon(7, y, Escena.NUBE2); c.pon(11, y, Escena.NUBE2); }
                c.pon(8, 2, Escena.NUBE2).pon(9, 2, Escena.NUBE2).pon(10, 2, Escena.NUBE2);
                for (int y = 6; y <= 11; y++) c.pon(9, y, 5);
                c.disco(9, 14, 2.6f, Escena.ACENTO);
                // Marcas laterales
                c.pon(13, 4, Escena.NUBE3).pon(14, 4, Escena.NUBE3);
                c.pon(13, 7, Escena.NUBE3).pon(14, 7, Escena.NUBE3);
                c.pon(13, 10, Escena.NUBE3).pon(14, 10, Escena.NUBE3);
                return c;
            case GORRO:
                // Copo / viento helado de 6 ejes + núcleo rojo
                for (int d = -7; d <= 7; d++) {
                    c.pon(9 + d, 9, 5);
                    c.pon(9, 9 + d, 5);
                    if (Math.abs(d) <= 5) { c.pon(9 + d, 9 + d, Escena.NUBE2); c.pon(9 + d, 9 - d, Escena.NUBE2); }
                }
                c.pon(7, 3, 5).pon(11, 3, 5).pon(7, 15, 5).pon(11, 15, 5);
                c.pon(3, 7, 5).pon(3, 11, 5).pon(15, 7, 5).pon(15, 11, 5);
                c.disco(9, 9, 1.5f, Escena.ACENTO);
                return c;
            case GAFAS:
                // Sol intenso / protección UV: anillo de rayos + núcleo rojo
                c.disco(9, 9, 3.2f, 5);
                c.disco(9, 9, 1.3f, Escena.ACENTO);
                for (int i = 0; i < 8; i++) {
                    double z = i * Math.PI / 4;
                    c.pon(9 + (int) Math.round(Math.cos(z) * 6.5), 9 + (int) Math.round(Math.sin(z) * 6.5), 5);
                    c.pon(9 + (int) Math.round(Math.cos(z) * 8.2), 9 + (int) Math.round(Math.sin(z) * 8.2), Escena.NUBE2);
                }
                return c;
            default:
                // Condiciones estables: dial concéntrico minimalista
                for (int i = 0; i < 24; i++) {
                    double z = i * Math.PI / 12;
                    c.pon(9 + (int) Math.round(Math.cos(z) * 7), 9 + (int) Math.round(Math.sin(z) * 7), Escena.NUBE3);
                }
                for (int i = 0; i < 12; i++) {
                    double z = i * Math.PI / 6;
                    c.pon(9 + (int) Math.round(Math.cos(z) * 4), 9 + (int) Math.round(Math.sin(z) * 4), 5);
                }
                c.pon(9, 9, 5);
                return c;
        }
    }

    /** Icono compacto 17×14 de calidad del aire para la tarjeta de aviso. */
    public static Cuadro aireAviso(int nivel) {
        Cuadro c = new Cuadro(17, 14);
        for (int i = 0; i < 6; i++) {
            int al = 3 + i * 2;
            int tono = i < nivel ? (nivel >= 4 && i >= 3 ? Escena.ACENTO : 5) : 2;
            for (int y = 13 - al; y < 14; y += 2) { c.pon(i * 3, y, tono); c.pon(i * 3 + 1, y, tono); }
        }
        return c;
    }

    /** Compatibilidad para herramientas de prueba PC. */
    public static Cuadro gato(int cosa, boolean durmiendo, int n) { return consejo(cosa); }

    // ---------- sol y luna ----------
    /** Trayectoria solar en puntos sobre horizonte minimalista; punto activo en Nothing Red de día. */
    public static Cuadro recorridoSol(int w, float a, float b, float f) {
        int h = 34, hor = 24;
        Cuadro c = new Cuadro(w, h);
        // Línea de horizonte punteada
        for (int x = 0; x < w; x += 2) c.pon(x, hor, 2);
        // Curva solar punteada
        for (int x = 1; x < w - 1; x += 2) {
            int sy = solY(x / (float) w, a, b, hor);
            c.pon(x, sy, x / (float) w <= f ? Escena.NUBE2 : 2);
        }
        // Marcas de orto y ocaso
        int xa = Math.max(1, Math.min(w - 2, Math.round(a * w)));
        int xb = Math.max(1, Math.min(w - 2, Math.round(b * w)));
        c.pon(xa, hor, 5).pon(xb, hor, 5);
        // Posición actual del sol
        int sx = Math.max(2, Math.min(w - 3, Math.round(f * w))), sy = solY(f, a, b, hor);
        boolean dia = f >= a && f <= b;
        c.disco(sx, sy, 2.3f, dia ? Escena.ACENTO : 5);
        return c;
    }
    private static int solY(float q, float a, float b, int hor) {
        if (b <= a) return hor - 10;
        float medio = (a + b) / 2, semi = (float) Math.cos(Math.PI * (b - a));
        float v = (float) Math.cos((q - medio) * 2 * Math.PI) - semi;
        return Math.max(3, Math.min(31, Math.round(hor - (v > 0 ? v / (1 - semi) * 19 : v / (1 + semi) * 6))));
    }

    public static Cuadro luna(float fase) {
        int r = 9;
        Cuadro c = new Cuadro(2 * r + 1, 2 * r + 1);
        float a = r / 11f;
        for (int y = -r; y <= r; y++) for (int x = -r; x <= r; x++) {
            if (x * x + y * y > r * r + r * .4f) continue;
            double borde = Math.sqrt(Math.max(0, r * r - y * y)) * Math.cos(fase * 2 * Math.PI);
            boolean ilum = Math.abs(fase - .5f) < .034f || (fase < .5f ? x >= borde : x <= -borde);
            boolean cr = Escena.crater(x, y, -3 * a, -4 * a, 3.4f * a) || Escena.crater(x, y, 4 * a, 2 * a, 2.6f * a)
                || Escena.crater(x, y, -4 * a, 5 * a, 1.8f * a) || Escena.crater(x, y, 3 * a, -6 * a, 1.5f * a);
            c.pon(x + r, y + r, ilum ? (cr ? Escena.NUBE2 : 5) : 2);
        }
        return c;
    }

    // ---------- medidores instrumentales, 22 de alto ----------
    static final int MW = 44, MH = 22;

    /** Barra LED escalonada; solo los peldaños en umbral de alerta se encienden en Nothing Red. */
    public static Cuadro escalera(int n, int lleno) { return escalera(n, lleno, n <= 6 ? 4 : 8); }
    public static Cuadro escalera(int n, int lleno, int alertaDesde) {
        Cuadro c = new Cuadro(MW, MH);
        int paso = Math.max(3, MW / n);
        int an = Math.max(2, paso - 1);
        for (int i = 0; i < n; i++) {
            int al = 5 + i * 14 / Math.max(1, n - 1);
            int tono = i < lleno ? (lleno >= alertaDesde && i >= alertaDesde - 1 ? Escena.ACENTO : 5) : 2;
            for (int y = MH - 1 - al; y < MH; y += 2) {
                for (int q = 0; q < an; q++) c.pon(i * paso + q, y, tono);
            }
        }
        return c;
    }

    /** Humedad como barra LED segmentada de 12 puntos (sin animación decorativa). */
    public static Cuadro humedad(float lleno) {
        Cuadro c = new Cuadro(MW, MH);
        int n = 12, enc = Math.round(n * Math.max(0f, Math.min(1f, lleno)));
        for (int i = 0; i < n; i++) {
            int x = i * 3 + 1;
            int tono = i < enc ? 5 : 2;
            c.rect(x, 7, 2, 8, tono);
        }
        return c;
    }
    /** Alias de compatibilidad para herramientas PC. */
    public static Cuadro tarro(float lleno, int n) { return humedad(lleno); }

    /** Brújula de anillo LED; aguja direccional en Nothing Red. */
    public static Cuadro brujula(float hacia) {
        Cuadro c = new Cuadro(MW, MH);
        float cx = 10.5f, cy = 10.5f;
        for (int i = 0; i < 24; i++) {
            double z = i * Math.PI / 12;
            int tono = i % 6 == 0 ? Escena.NUBE2 : 2;
            c.pon((int) Math.round(cx + Math.cos(z) * 9.5), (int) Math.round(cy + Math.sin(z) * 9.5), tono);
        }
        double z = Math.toRadians(hacia);
        float dx = (float) Math.sin(z), dy = -(float) Math.cos(z);
        for (int k = 1; k <= 7; k++) c.pon(Math.round(cx + dx * k), Math.round(cy + dy * k), Escena.ACENTO);
        c.pon(Math.round(cx), Math.round(cy), 5);
        for (int k = 1; k <= 5; k++) c.pon(Math.round(cx - dx * k), Math.round(cy - dy * k), Escena.NUBE2);
        return c;
    }

    /** Barómetro de arco LED semicircular, f de 0 a 1; marca activa en Nothing Red. */
    public static Cuadro barometro(float f) {
        Cuadro c = new Cuadro(MW, MH);
        float cx = 18f, cy = 19f;
        f = Math.max(0f, Math.min(1f, f));
        int puntos = 17;
        int activo = Math.round(f * (puntos - 1));
        for (int i = 0; i < puntos; i++) {
            double z = Math.PI + i * Math.PI / (puntos - 1);
            int px = (int) Math.round(cx + Math.cos(z) * 15.5);
            int py = (int) Math.round(cy + Math.sin(z) * 15.5);
            int tono = i == activo ? Escena.ACENTO : i < activo ? 5 : 2;
            c.disco(px, py, i == activo ? 1.4f : 0.9f, tono);
        }
        c.disco(cx, cy, 1.2f, Escena.NUBE2);
        return c;
    }

    /** Visibilidad en 3 franjas horizontales de densidad de puntos. */
    public static Cuadro sierras(double km) {
        Cuadro c = new Cuadro(MW, MH);
        double[] lejos = {20, 8, 2};
        for (int k = 0; k < 3; k++) {
            int y = 4 + k * 6;
            boolean ok = km >= lejos[k];
            int tono = ok ? (k == 2 ? 5 : Escena.NUBE2) : 2;
            int paso = k == 0 ? 3 : 2;
            for (int x = 0; x < MW - 4; x += paso) {
                c.pon(x, y, tono);
                if (ok && k == 2) c.pon(x, y + 1, tono);
            }
        }
        return c;
    }

    /** Tramo de temperaturas semanal en puntos monocromos (sin arcoíris). */
    public static Cuadro tramo(int w, float a, float b, float punto) {
        Cuadro c = new Cuadro(w, 3);
        for (int x = 0; x < w; x += 2) c.pon(x, 1, 2);
        int x0 = Math.max(0, Math.round(a * (w - 3)));
        int x1 = Math.min(w, Math.round(b * (w - 3)) + 3);
        for (int x = x0; x < x1; x++) { c.pon(x, 0, 5); c.pon(x, 1, 5); c.pon(x, 2, 5); }
        if (punto >= 0) {
            int px = Math.max(1, Math.min(w - 2, Math.round(punto * (w - 3)) + 1));
            c.rect(px - 1, 0, 3, 3, Escena.ACENTO);
        }
        return c;
    }

    /** Un punto por sitio: el activo en Nothing Red, el resto en gris tenue. */
    static Cuadro puntos(int n, int cual, boolean mas) {
        Cuadro c = new Cuadro(n * 6 + (mas ? 7 : 0), 5);
        for (int i = 0; i < n; i++) {
            int x = i * 6 + 1;
            if (i == cual) c.rect(x, 1, 3, 3, Escena.ACENTO);
            else c.rect(x + 1, 2, 1, 1, Escena.NUBE3);
        }
        if (mas) {
            int x = n * 6 + 1, v = cual == n ? Escena.ACENTO : Escena.NUBE3;
            c.rect(x + 2, 0, 1, 5, v).rect(x, 2, 5, 1, v);
        }
        return c;
    }

    /** Huecos para la pantalla de añadir sitio. */
    static Cuadro huecos(int w) {
        Cuadro c = new Cuadro(w, 72);
        int an = 18, n = Math.max(1, (w + 3) / (an + 3)), x = 0;
        for (int i = 0; i < n; i++) {
            int fin = Math.round((i + 1) * (w + 3) / (float) n) - 3;
            tabla(c, x, 0, fin - x, 28, 2);
            x = fin + 3;
        }
        for (int i = 0; i < 3; i++) tabla(c, 0, 34 + i * 13, w, 10, 2);
        return c;
    }
    private static void tabla(Cuadro c, int x, int y, int an, int al, int v) {
        for (int i = 1; i < an - 1; i += 2) { c.pon(x + i, y, v); c.pon(x + i, y + al - 1, v); }
        for (int j = 1; j < al - 1; j += 2) { c.pon(x, y + j, v); c.pon(x + an - 1, y + j, v); }
    }
}
