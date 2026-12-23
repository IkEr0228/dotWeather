package dev.nonit0.orilla;

import java.util.Arrays;

/** Dibuja el paisaje en pixel art. Java puro (sin Android) para poder probarlo en el PC. */
public final class Escena {
    // Qué cielo hay
    public static final int DESPEJADO = 0, NUBES = 1, CUBIERTO = 2, NIEBLA = 3, LLUVIA = 4, NIEVE = 5, TORMENTA = 6;
    // Qué momento del día es
    public static final int NOCHE = 0, ALBA = 1, MANANA = 2, DIA = 3, OCASO = 4;
    public static final int FOTOGRAMAS = 4;

    /** Paletas de 6 tonos, de oscuro a claro. */
    static final int[][] PALETAS = {
        {0x07122a, 0x10264c, 0x1d4274, 0x3a6c9c, 0x78a8c0, 0xffe9b0}, // noche
        {0x232b47, 0x8c3a55, 0xc2505c, 0xe57d6c, 0xf6ab84, 0xffe6bd}, // alba
        {0x0f3444, 0x11656c, 0x2a9591, 0x68c0b0, 0xb9e2cb, 0xfff3d6}, // mañana
        {0x0f3046, 0x0f5686, 0x1b79b5, 0x47a5cb, 0x9bd6de, 0xfff3d6}, // día
        {0x2a1626, 0x7d2328, 0xb5371f, 0xdc6620, 0xf29f3a, 0xffe2a0}, // ocaso
        {0x101f2a, 0x243f4a, 0x3a5c63, 0x5e8482, 0x92b1a4, 0xf0efdb}, // lluvia
        {0x070e1a, 0x10202f, 0x1c3547, 0x315365, 0x5d808b, 0xe6e6d0}, // noche cerrada
        {0x1b2e40, 0x355a70, 0x5a8296, 0x8bacb5, 0xbfd3cf, 0xf8f1dc}, // cubierto
        {0x25344e, 0x4c6484, 0x7f98b3, 0xb0c2d4, 0xdbe5ec, 0xffffff}, // nieve
        {0x2a3740, 0x55676c, 0x82918c, 0xa9b4a7, 0xcdd1be, 0xf5eedb}, // niebla
    };

    static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    /** Datos de lo que hay que pintar. */
    public static final class Estado {
        public int cielo, momento;
        /** Por dónde va el sol o la luna en su recorrido, de 0 a 1. */
        public float recorrido = .5f;
        /** Fase lunar: 0 nueva, 0.5 llena, 1 nueva. */
        public float fase = .5f;
        public int grados;
        public boolean hayDatos = true;
        /** Hora elegida, 0-23. */
        public int hora;
        /** Hora actual, para marcarla aunque se mire otra; -1 si es otro día. */
        public int ahora = -1;
        public float[] temps;
        public boolean[] moja;
    }

    public final int w, h, horizonte, suelo, margen, techo;
    public final boolean conBarras;
    public final int[] pal;
    final Estado e;
    final float[] t;
    final float k;      // brillo general
    final boolean noche, cerrado;
    int solX, solY, solR;

    public Escena(int w, int h, Estado e) { this(w, h, e, 0); }
    /** techo: filas de arriba que tapa la barra de estado. */
    public Escena(int w, int h, Estado e, int techo) {
        this.techo = techo;
        this.w = w; this.h = h; this.e = e;
        conBarras = h >= 125;
        margen = Math.max(8, Math.round(w * .07f));
        suelo = conBarras ? h - 50 : h - 7;
        horizonte = Math.round(suelo * (conBarras ? .67f : .74f));
        noche = e.momento == NOCHE;
        cerrado = e.cielo >= CUBIERTO;
        k = noche ? .58f : 1f;
        pal = PALETAS[paleta(e)];
        t = new float[w * h];
        solR = Math.max(6, Math.round(Math.min(w, h * 1.1f) * .058f));
        float f = Math.max(0, Math.min(1, e.recorrido));
        solX = Math.round(w * (.13f + .50f * f));
        float alto = horizonte * (conBarras ? .62f : .55f);
        solY = Math.round(horizonte - solR * 1.1f - (float) Math.sin(Math.PI * f) * (alto - solR * .4f));
        int hueco = inicioNumeros() - solR - 4;     // entre el texto y los números
        if (solY - solR < techo + margen + altoNumero() + 3) solX = Math.min(solX, hueco);
        float sube = Math.max(0, Math.min(1, (techo + margen + 34 - (solY - solR)) / 16f));
        if (solX < hueco) solX += Math.round((hueco - solX) * sube * sube * (3 - 2 * sube));
    }

    /** Cielo que corresponde a un código del tiempo de la OMM. */
    public static int cieloDe(int c) {
        if (c >= 95) return TORMENTA;
        if (c >= 71 && c <= 77 || c == 85 || c == 86) return NIEVE;
        if (c >= 51) return LLUVIA;
        if (c == 45 || c == 48) return NIEBLA;
        if (c == 3) return CUBIERTO;
        return c == 2 ? NUBES : DESPEJADO;
    }

    static int paleta(Estado e) {
        if (e.momento == NOCHE) return e.cielo >= CUBIERTO && e.cielo != NIEVE ? 6 : 0;
        switch (e.cielo) {
            case CUBIERTO: return 7;
            case NIEBLA: return 9;
            case LLUVIA: case TORMENTA: return 5;
            case NIEVE: return 8;
            default: return e.momento;
        }
    }

    // ---------- utilidades ----------
    static float azar(int x, int y) {
        int n = x * 374761393 + y * 668265263;
        n = (n ^ (n >>> 13)) * 1274126177;
        n ^= n >>> 16;
        return (n & 0xffff) / 65535f;
    }
    static float ruido(float x, float y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        float fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        float a = azar(xi, yi), b = azar(xi + 1, yi), c = azar(xi, yi + 1), d = azar(xi + 1, yi + 1);
        return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy;
    }
    static float fbm(float x, float y) {
        return ruido(x, y) * .53f + ruido(x * 2.1f + 9, y * 2.1f) * .28f + ruido(x * 4.3f, y * 4.3f + 5) * .19f;
    }
    void pon(int x, int y, float v) { if (x >= 0 && y >= 0 && x < w && y < h) t[y * w + x] = v; }
    float lee(int x, int y) { return t[Math.max(0, Math.min(h - 1, y)) * w + Math.max(0, Math.min(w - 1, x))]; }
    void rect(int x, int y, int an, int al, float v) {
        for (int j = y; j < y + al; j++) for (int i = x; i < x + an; i++) pon(i, j, v);
    }
    static float mezcla(float a, float b, float f) { return a + (b - a) * Math.max(0, Math.min(1, f)); }

    // ---------- pintado ----------
    /** Devuelve w*h píxeles ARGB del fotograma n. */
    public int[] pinta(int n) {
        Arrays.fill(t, 0);
        cielo(n);
        if (!cerrado) astro();
        nubes();
        montanas();
        orillaLejana();
        casa(n);
        abetos();
        agua(n);
        if (!cerrado) estela(n);
        barca();
        primerPlano();
        if (e.cielo == NIEBLA) bruma();
        if (e.cielo == LLUVIA || e.cielo == TORMENTA) lluvia(n);
        if (e.cielo == NIEVE) nieve(n);
        if (e.hayDatos) numeros();
        if (conBarras && e.temps != null) barras();
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float u = (BAYER[(y & 3) * 4 + (x & 3)] + .5f) / 16f;
            int i = (int) Math.floor(t[y * w + x] + u);
            px[y * w + x] = 0xff000000 | pal[Math.max(0, Math.min(5, i))];
        }
        return px;
    }

    void cielo(int n) {
        for (int y = 0; y <= horizonte; y++) {
            float v = y / (float) horizonte;
            for (int x = 0; x < w; x++) {
                float s;
                if (cerrado) {
                    float m = fbm(x / 34f + y / 60f, y / 11f);
                    s = mezcla(.55f, 3.3f, v * v) + (m - .5f) * 2.6f * (1 - v * .6f);
                    if (e.cielo == NIEVE || e.cielo == CUBIERTO) s += .5f;
                    if (e.cielo == NIEBLA) s = 2.4f + v * 1.3f + (m - .5f);
                } else {
                    s = mezcla(noche ? .35f : 1.75f, noche ? 3.5f : 3.35f, (float) Math.pow(v, 1.5));
                    float dx = x - solX, dy = y - solY;
                    float d = (float) Math.sqrt(dx * dx + dy * dy) / solR;
                    s += (noche ? 1.9f * luz() : 1.7f) * (float) Math.exp(-(d - 1) / 2.1f);
                    s = Math.min(s, 4.3f);
                }
                t[y * w + x] = s * k;
            }
        }
        if (e.cielo == TORMENTA && n == 2) {   // relámpago
            for (int y = 0; y <= horizonte; y++) for (int x = 0; x < w; x++) t[y * w + x] += .7f;
            int x = Math.round(w * .2f);
            for (int y = horizonte / 4; y < horizonte - 8; y++) {
                x += azar(y / 3, 77) > .45f ? 1 : -1;
                pon(x, y, 5); pon(x + 1, y, 5);
            }
        }
        if (noche && !cerrado) {
            int total = w * horizonte / 190;
            for (int i = 0; i < total; i++) {
                int x = (int) (azar(i, 1) * w), y = (int) (azar(i, 2) * horizonte * .8f);
                boolean parpadea = i % 5 == n;
                pon(x, y, parpadea ? 2.5f : azar(i, 3) > .5f ? 5 : 4);
                if (i % 13 == 0 && !parpadea) { pon(x - 1, y, 4); pon(x + 1, y, 4); pon(x, y - 1, 4); pon(x, y + 1, 4); pon(x, y, 5); }
            }
        }
        // pájaros
        if (!noche && !cerrado) {
            int bx = Math.round(w * .50f), by = Math.round(horizonte * .47f);
            int[][] p = {{0, 0}, {9, 4}, {-8, 5}, {16, -1}};
            for (int i = 0; i < p.length; i++) {
                int x = bx + p[i][0], y = by + p[i][1], a = (n + i) % 4 < 2 ? -1 : 0;
                pon(x, y, .6f); pon(x - 1, y + a, .6f); pon(x + 1, y + a, .6f); pon(x - 2, y + a, .6f); pon(x + 2, y + a, .6f);
            }
        }
    }

    float luz() { return (1 - (float) Math.cos(e.fase * 2 * Math.PI)) / 2; }

    void astro() {
        for (int y = -solR; y <= solR; y++) for (int x = -solR; x <= solR; x++) {
            if (x * x + y * y > solR * solR + solR * .6f) continue;
            float v = 5;
            if (noche) {
                // terminador de la fase: a la derecha si crece, a la izquierda si mengua
                double borde = Math.sqrt(Math.max(0, solR * solR - y * y)) * Math.cos(e.fase * 2 * Math.PI);
                boolean ilum = e.fase < .5f ? x >= borde : x <= -borde;
                if (!ilum) v = 1.1f;
                else {
                    float a = solR / 11f;
                    if (crater(x, y, -3 * a, -4 * a, 3.4f * a) || crater(x, y, 4 * a, 2 * a, 2.6f * a)
                        || crater(x, y, -4 * a, 5 * a, 1.8f * a) || crater(x, y, 3 * a, -6 * a, 1.5f * a)) v = 4;
                }
            }
            pon(solX + x, solY + y, v);
        }
    }
    static boolean crater(int x, int y, float cx, float cy, float r) {
        return (x - cx) * (x - cx) + (y - cy) * (y - cy) < r * r;
    }

    void nubes() {
        if (cerrado) return;
        // {x, y, tamaño} en fracciones
        float[][] c = e.cielo == NUBES
            ? new float[][]{{.10f, .50f, 1.25f}, {.52f, .56f, 1.0f}, {.88f, .66f, 1.35f}, {.33f, .30f, .8f}}
            : new float[][]{{.07f, .58f, .85f}, {.86f, .68f, .95f}};
        for (float[] a : c) {
            int cx = Math.round(a[0] * w), base = Math.round(a[1] * horizonte);
            float r = a[2] * Math.min(w, h * 1.2f) / 200f;
            float[][] bolas = {{-19, -2, 5}, {-11, -5, 7}, {0, -9, 10}, {11, -5, 8}, {20, -2, 5}, {29, 0, 3}};
            int an = Math.round(36 * r), al = Math.round(21 * r);
            for (int y = -al; y <= 2; y++) for (int x = -an; x <= an; x++) {
                float cerca = 9;
                for (float[] b : bolas) {
                    float dx = x - b[0] * r, dy = (y - b[1] * r) * 1.12f;
                    cerca = Math.min(cerca, (float) Math.sqrt(dx * dx + dy * dy) / (b[2] * r));
                }
                cerca += (fbm((cx + x) / 5f, (base + y) / 4f) - .5f) * .5f;
                if (cerca > 1 || y > 0 && azar(cx + x, y) > .4f) continue;
                float arriba = -y / (float) al;
                float v = 3.1f + arriba * 2.6f + (cerca > .8f && y < -3 ? .5f : 0);
                pon(cx + x, base + y, Math.min(5, v) * (noche ? .5f : 1));
            }
        }
    }

    float cresta(float x) {      // perfil de la montaña grande, 0..1
        float d = Math.abs(x - .34f) / (x < .34f ? .27f : .31f);
        float v = Math.max(0, 1 - d);
        v = (float) Math.pow(v, 1.12) + (ruido(x * 26, 3) - .5f) * .13f * Math.min(1, v * 4) + (ruido(x * 70, 8) - .5f) * .08f * Math.min(1, v * 4);
        return Math.max(0, v);
    }

    void montanas() {
        float alto = horizonte * .56f;
        float aire = cerrado ? 2.2f : 3.0f;
        boolean nevada = e.cielo == NIEVE || e.momento == DIA || e.momento == MANANA;
        for (int x = 0; x < w; x++) {
            float fx = x / (float) w;
            // sierra del fondo
            float s2 = (.16f + .20f * (float) Math.exp(-Math.pow((fx - .86f) / .16f, 2)) + .10f * (float) Math.exp(-Math.pow((fx - .02f) / .12f, 2))
                + (fbm(fx * 13, 40) - .5f) * .13f) * horizonte;
            for (int y = horizonte - Math.round(s2); y <= horizonte; y++) {
                float b = (horizonte - y) / Math.max(1, s2);
                pon(x, y, mezcla(aire, 2.3f, b) * k);
            }
            float a = cresta(fx) * alto;
            if (a < 1) continue;
            int cima = horizonte - Math.round(a);
            for (int y = cima; y <= horizonte; y++) {
                float b = (horizonte - y) / alto;                       // 1 en la cumbre
                float arista = .34f * w + (ruido(y / 5f, 21) - .5f) * 13 + (1 - b) * 9;
                float grano = fbm(x / 3.2f + y / 5f, y / 4f - x / 9f);
                boolean solana = (x < arista) == (solX < .34f * w || cerrado || e.momento == ALBA);
                float v = solana ? 2.55f : 1.55f;
                v += (grano - .5f) * 1.5f;
                if (nevada && b > .42f && grano + (b - .42f) * 1.1f > .62f) v = solana ? 4.7f : 3.3f;
                v = mezcla(aire, v, b * 2.6f);
                pon(x, y, v * k);
            }
        }
    }

    void abeto(int cx, int base, int alto, float v) {
        for (int y = 0; y < alto; y++) {
            float f = y / (float) alto;
            int paso = 4;
            float ancho = alto * .23f * f + 0.4f + ((y % paso) - 1.5f) * .45f * Math.min(1, f * 3);
            int an = Math.round(ancho + (azar(cx + y, alto) - .5f) * 1.4f);
            if (y > alto - 3) an = 0;
            for (int x = -Math.max(0, an); x <= Math.max(0, an); x++) {
                float vv = v + (x < 0 && azar(cx + x, y) > .62f ? .9f * k : 0);
                if (e.cielo == NIEVE && (y % paso) == 0 && azar(cx + x, y) > .3f) vv = 4.4f * k;
                pon(cx + x, base - alto + y, vv);
            }
        }
    }

    void orillaLejana() {
        for (int x = 0; x < w; x++) {
            float f = x / (float) w;
            float a = 3 + 6.5f * fbm(f * 9, 60) + 7 * (float) Math.pow(Math.max(0, 1 - f * 3.2f), 1.2);
            for (int y = horizonte - Math.round(a); y <= horizonte; y++) pon(x, y, (1.15f + (azar(x, y) - .5f) * .8f) * (noche ? .7f : 1));
        }
        for (int i = 0; i < w / 7; i++) {
            int x = Math.round(azar(i, 31) * w);
            abeto(x, horizonte + 1, 7 + Math.round(azar(i, 32) * 8), .55f);
        }
        for (int i = 0; i < 5; i++) abeto(Math.round(w * (.21f + i * .021f)), horizonte + 1, 9 + Math.round(azar(i, 35) * 8), .3f);
        rect(0, horizonte, w, 1, .2f);
    }

    void casa(int n) {
        int x = Math.round(w * .655f), y = horizonte - 1;
        float pared = noche ? 1.5f : cerrado ? 3.7f : e.momento == OCASO ? 4.4f : 5, lado = noche ? 1.1f : pared - .9f;
        float tejado = noche ? .2f : .55f;
        // cuerpo lateral
        rect(x + 9, y - 9, 20, 9, lado);
        // tejado
        for (int j = 0; j < 7; j++) rect(x + 5 + (6 - j) / 2, y - 16 + j, 26 - (6 - j) / 2, 1, tejado);
        // hastial
        for (int j = 0; j < 7; j++) rect(x + 5 - j * 5 / 6, y - 16 + j, 1 + j * 10 / 6, 1, pared);
        rect(x, y - 9, 11, 9, pared);
        for (int j = 0; j < 8; j++) { pon(x + 5 - j * 5 / 6 - 1, y - 16 + j, tejado); pon(x + 5 - j * 5 / 6, y - 17 + j, tejado); }
        // chimenea y humo
        rect(x + 22, y - 20, 3, 5, tejado);
        if (!cerrado || e.cielo == NIEVE) for (int i = 0; i < 7; i++) {
            int hx = x + 23 + Math.round((float) Math.sin((i + n) * 1.57f) * 1.2f + i * .5f);
            if ((i + n) % 4 != 0) pon(hx, y - 22 - i * 2, noche ? 2.2f : 4.4f);
        }
        if (e.cielo == NIEVE) rect(x + 6, y - 17, 22, 2, 5);
        // ventanas: encendidas de noche, al anochecer y con mal tiempo
        boolean encendida = noche || cerrado || e.momento == OCASO;
        float vent = encendida ? 5 : .6f;
        int[] vx = {x + 4, x + 14, x + 22};
        for (int v : vx) {
            if (encendida && !noche) rect(v - 1, y - 7, 5, 5, .7f);
            rect(v, y - 6, 3, 3, vent);
        }
        pon(x + 5, y - 11, vent);
        // embarcadero
        rect(x - 10, y + 1, 50, 1, .1f);
        for (int i = 0; i < 5; i++) rect(x - 8 + i * 9, y + 1, 1, 3, .1f);
    }

    void abetos() {
        for (int i = 0; i < 17; i++) {
            float f = i / 16f;
            int x = Math.round(w * (.83f + .18f * f)) + Math.round((azar(i, 51) - .5f) * 5);
            int a = Math.round((14 + 20 * f + azar(i, 52) * 11) * Math.min(1.15f, horizonte / 100f + .12f));
            abeto(x, horizonte + 1, a, .12f + (i % 3) * .22f);
        }
    }

    void agua(int n) {
        int hondo = suelo + 6;
        for (int y = horizonte + 1; y < Math.min(h, hondo); y++) {
            float p = (y - horizonte) / (float) (hondo - horizonte);
            int espejo = horizonte - Math.round((y - horizonte) * 1.25f);
            for (int x = 0; x < w; x++) {
                float onda = (fbm(x / (12f + 22 * p) + n * .06f, y / 1.7f + n * .13f) - .5f);
                float v = lee(x + Math.round(onda * (3 + 10 * p)), espejo);
                v = mezcla(v * .84f, (noche ? 1.05f : cerrado ? 2.1f : 2.35f) * (1 - .22f * p), .25f + p * .5f);
                v += onda * (noche ? 1.7f : 2.5f) * (.5f + p * .6f);
                t[y * w + x] = Math.max(0, Math.min(4.2f, v));
            }
        }
    }

    void estela(int n) {
        float fuerza = noche ? luz() : 1;
        if (fuerza < .12f) return;
        int fin = suelo + 2;
        for (int y = horizonte + 2; y < fin; y++) {
            float p = (y - horizonte) / (float) (fin - horizonte);
            float medio = solR * (.55f + 1.15f * p) * (.7f + .3f * fuerza);
            float corte = azar(y, 90 + n);
            int cx = solX + Math.round((float) Math.sin(y * 1.9f + n * 1.57f) * (1 + 2 * p));
            if (y % 3 == 0 && corte < .55f) medio *= .45f;
            medio *= .72f + .5f * corte;
            for (int x = Math.round(cx - medio); x <= cx + medio; x++) {
                float b = Math.abs(x - cx) / medio;
                if ((y % 3 == 1) && ruido(x / 4f + n * 2.3f, y) > .50f) continue;
                if (b > .75f && azar(x + n, y) > .5f) continue;
                pon(x, y, 5);
            }
        }
    }

    void barca() {
        int x = Math.round(w * .41f), y = horizonte + Math.round((suelo - horizonte) * .27f);
        float v = noche ? 3.2f : 4.8f;
        rect(x, y, 15, 1, v); pon(x - 1, y - 1, v); pon(x + 15, y - 1, v);
        rect(x + 1, y + 1, 13, 1, .5f); rect(x + 3, y + 2, 9, 1, .5f);
    }

    void primerPlano() {
        for (int x = 0; x < w; x++) {
            float f = x / (float) w;
            float a = (float) Math.pow(Math.abs(f - .52f) * 2, 2) * 15 + 2 + fbm(f * 16, 70) * 4;
            float brizna = azar(x, 71) > .45f ? azar(x, 72) * 6 : 0;
            for (int y = suelo - Math.round(a + brizna); y < h; y++) pon(x, y, 0);
        }
        // juncos
        for (int i = 0; i < 15; i++) {
            boolean der = i >= 11;
            int x = der ? w - 3 - Math.round(azar(i, 81) * w * .09f) : 1 + Math.round(azar(i, 81) * w * .19f);
            float cerca = der ? .55f : 1 - x / (w * .27f);
            int a = Math.round((17 + 19 * azar(i, 82)) * cerca * Math.min(1, (suelo - horizonte) / 48f)) + 9;
            int inclina = azar(i, 83) > .5f ? 1 : -1;
            for (int j = 0; j < a; j++) pon(x + (j > a * .6f ? inclina : 0), suelo - 5 - j, 0);
            if (i % 2 == 0 && a > 17) rect(x + inclina, suelo - 5 - a, 2, 6, 0);
        }
    }

    void bruma() {
        for (int y = horizonte / 3; y < suelo; y++) for (int x = 0; x < w; x++) {
            float d = Math.abs(y - horizonte) / (float) (suelo - horizonte);
            float m = fbm(x / 40f, y / 7f) * 1.5f - d * .55f;
            t[y * w + x] = mezcla(t[y * w + x], 3.6f * k, m * .85f * Math.min(1, (suelo - 4 - y) / 18f));
        }
    }

    void lluvia(int n) {
        int gotas = w * suelo / 260;
        for (int i = 0; i < gotas; i++) {
            int largo = 4 + (int) (azar(i, 101) * 5);
            float y0 = azar(i, 102) * suelo + n * suelo / 4f;
            int y = Math.round(y0) % suelo, x = Math.round(azar(i, 103) * (w + 40)) - Math.round(y * .3f);
            for (int j = 0; j < largo && y + j < suelo - 4; j++) pon(x - j / 3, y + j, i % 3 == 0 ? 5 : 4);
        }
        int alto = suelo - horizonte;
        for (int i = 0; i < 16; i++) {       // ondas en el agua
            int edad = (n + i) % 4;
            float p = .15f + .75f * azar(i, 111);
            int cx = Math.round(azar(i, 112) * w), cy = horizonte + Math.round(p * alto);
            float rx = (1.5f + edad * 2.2f) * (.5f + p), ry = rx * .36f;
            for (int g = 0; g < 40; g++) {
                double q = g * Math.PI / 20;
                int y = cy + (int) Math.round(Math.sin(q) * ry);
                if (y < suelo - 5) pon(cx + (int) Math.round(Math.cos(q) * rx), y, edad == 3 ? 3 : 4.3f);
            }
        }
    }

    void nieve(int n) {
        for (int i = 0; i < w * suelo / 210; i++) {
            int y = Math.round(azar(i, 121) * suelo + n * suelo / 4f) % suelo;
            int x = Math.round(azar(i, 122) * w + (float) Math.sin(y / 9f + i) * 3);
            pon(x, y, 5);
            if (i % 4 == 0) { pon(x + 1, y, 5); pon(x, y + 1, 5); pon(x + 1, y + 1, 5); }
        }
    }

    // ---------- temperatura ----------
    // Trazos de cada cifra en una rejilla de 4x10
    static final int[][][] CIFRAS = {
        {{1, 0, 3, 0, 4, 1, 4, 9, 3, 10, 1, 10, 0, 9, 0, 1, 1, 0}},
        {{0, 1, 2, 0, 2, 10}, {0, 10, 4, 10}},
        {{0, 2, 0, 1, 1, 0, 3, 0, 4, 1, 4, 4, 0, 9, 0, 10, 4, 10}},
        {{0, 1, 1, 0, 3, 0, 4, 1, 4, 4, 3, 5, 1, 5}, {3, 5, 4, 6, 4, 9, 3, 10, 1, 10, 0, 9}},
        {{3, 0, 0, 7, 4, 7}, {3, 4, 3, 10}},
        {{4, 0, 0, 0, 0, 4, 3, 4, 4, 5, 4, 9, 3, 10, 1, 10, 0, 9}},
        {{4, 1, 3, 0, 1, 0, 0, 1, 0, 9, 1, 10, 3, 10, 4, 9, 4, 6, 3, 5, 0, 5}},
        {{0, 0, 4, 0, 4, 2, 1, 10}},
        {{1, 0, 3, 0, 4, 1, 4, 4, 3, 5, 1, 5, 0, 4, 0, 1, 1, 0}, {1, 5, 0, 6, 0, 9, 1, 10, 3, 10, 4, 9, 4, 6, 3, 5}},
        {{4, 5, 1, 5, 0, 4, 0, 1, 1, 0, 3, 0, 4, 1, 4, 9, 3, 10, 1, 10, 0, 9}},
    };

    int altoNumero() { return Math.round(Math.min(40, suelo * .27f)); }

    /** Borde izquierdo de los números, para que el texto no los pise. */
    public int inicioNumeros() {
        return e.hayDatos ? w - margen - anchoNumeros() : w - margen;
    }
    int anchoNumeros() {
        int a = altoNumero(), an = Math.round(a * .44f), hueco = Math.round(a * .24f), g = Math.max(3, Math.round(a * .14f));
        String s = Integer.toString(e.grados);
        return s.length() * (an + hueco) + Math.round(a * .32f) + g / 2;
    }

    void numeros() {
        int a = altoNumero(), an = Math.round(a * .44f), hueco = Math.round(a * .24f), g = Math.max(3, Math.round(a * .14f));
        String s = Integer.toString(e.grados);
        for (int capa = 0; capa < 2; capa++) {
            int d = capa == 0 ? 1 : 0;
            float v = capa == 0 ? 0 : 5;
            int x = inicioNumeros() + g / 2 + d, y = techo + margen + g / 2 - 1 + d;
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '-') trazo(x, y + a / 2, x + an - 2, y + a / 2, g, v);
                else for (int[] tr : CIFRAS[c - '0']) for (int q = 0; q + 3 < tr.length; q += 2)
                    trazo(x + tr[q] * an / 4f, y + tr[q + 1] * a / 10f, x + tr[q + 2] * an / 4f, y + tr[q + 3] * a / 10f, g, v);
                x += an + hueco;
            }
            float r = a * .13f, cx = x + r, cy = y + r;
            for (int q = 0; q < 48; q++) {
                double z = q * Math.PI / 24;
                float px = cx + (float) Math.cos(z) * r, py = cy + (float) Math.sin(z) * r;
                trazo(px, py, px, py, Math.max(2, g * 2 / 3), v);
            }
        }
    }

    void trazo(float x0, float y0, float x1, float y1, int g, float v) {
        int pasos = Math.max(1, Math.round(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) * 2));
        for (int i = 0; i <= pasos; i++) {
            float x = x0 + (x1 - x0) * i / pasos, y = y0 + (y1 - y0) * i / pasos;
            int ix = Math.round(x) - g / 2, iy = Math.round(y) - g / 2;
            for (int b = 0; b < g; b++) for (int a = 0; a < g; a++) {
                boolean esquina = g > 3 && (a == 0 || a == g - 1) && (b == 0 || b == g - 1);
                if (!esquina) pon(ix + a, iy + b, v);
            }
        }
    }

    // ---------- barras de las 24 horas ----------
    public float centroBarra(int i) { return margen + (w - 2 * margen) * (i + .5f) / 24f; }
    public int baseBarras() { return h - 15; }

    void barras() {
        float mn = 99, mx = -99;
        for (float v : e.temps) { mn = Math.min(mn, v); mx = Math.max(mx, v); }
        float rango = Math.max(6, mx - mn);
        float paso = (w - 2 * margen) / 24f;
        int an = Math.max(2, (int) (paso * .62f));
        int base = baseBarras();
        for (int i = 0; i < 24 && i < e.temps.length; i++) {
            if (Math.abs(i - e.hora) * paso < 7 && i != e.hora) continue;
            int x = Math.round(centroBarra(i) - an / 2f);
            if (i == e.hora) continue;
            int a = 4 + Math.round((e.temps[i] - mn) / rango * 15);
            float v = i < e.hora ? 4 : noche ? 3 : 2;
            for (int y = base - a; y < base; y++) for (int q = 0; q < an; q++)
                if (!e.moja[i] || ((x + q + y) & 1) == 0) pon(x + q, y, v);
        }
        if (e.ahora >= 0 && e.ahora != e.hora) rect(Math.round(centroBarra(e.ahora) - an / 2f), base + 1, an, 1, 5);
        icono(Math.round(centroBarra(e.hora)), base - 9);
    }

    void icono(int cx, int cy) {
        for (int y = -8; y <= 8; y++) for (int x = -8; x <= 8; x++) {
            boolean si;
            float v = 5;
            switch (e.cielo) {
                case LLUVIA: case TORMENTA:
                    if (e.cielo == TORMENTA) {
                        si = y < 0 ? (x >= -1 - (y + 8) / 3 && x <= 4 - (y + 8) / 3) || y > -3 && x > -5 && x < 5
                                   : x >= 1 - y * 5 / 7 && x <= 4 - y;
                        break;
                    }
                    si = y > 0 ? x * x + (y - 2) * (y - 2) <= 32 : Math.abs(x) <= (y + 8) * .68f;
                    break;
                case NIEVE:
                    si = Math.abs(x) + Math.abs(y) <= 8 && (x == 0 || y == 0 || Math.abs(x) == Math.abs(y))
                        || Math.abs(x) + Math.abs(y) == 6 && (Math.abs(x) == 1 || Math.abs(y) == 1);
                    break;
                case CUBIERTO: case NIEBLA:
                    if (e.cielo == NIEBLA) { si = Math.abs(y) <= 5 && (y + 6) % 3 != 0 && Math.abs(x + (y > 0 ? 1 : -1)) <= 6; break; }
                    si = y <= 4 && (crater(x, y, -4, 1, 3.7f) || crater(x, y, 0, -1, 5.2f) || crater(x, y, 5, 1.5f, 3.3f));
                    break;
                default:
                    if (noche) si = x * x + y * y <= 46 && !crater(x, y, 3.5f, -2.5f, 6);
                    else si = x * x + y * y <= 40;
            }
            if (si) pon(cx + x, cy + y, v);
        }
    }
}
