import dev.iker.dotweather.*;
import java.io.File;

/**
 * Suite de pruebas automáticas para dotWeather (Nothing OS Dark):
 * verifica invariantes de paleta OLED, renderizado Glyph-Matrix, paisajes, iconos, astronomía y recursos.
 */
public class Pruebas {
    private static int ok = 0, fail = 0;

    private static void check(String name, boolean cond) {
        if (cond) { ok++; }
        else { fail++; System.err.println("FAIL: " + name); }
    }

    private static boolean isMonochrome(int rgb) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        return r == g && g == b;
    }

    private static boolean containsColor(int[] px, int targetRgb) {
        int t = targetRgb & 0xFFFFFF;
        for (int p : px) if ((p & 0xFFFFFF) == t) return true;
        return false;
    }

    private static boolean containsTone(Cuadro q, int tone) {
        for (int v : q.t) if (v == tone) return true;
        return false;
    }

    public static void main(String[] args) {
        // 1. Paletas OLED: fondo siempre #000000, acento único #D71921, resto estrictamente monocromo
        for (int momento = 0; momento <= 4; momento++) {
            for (int cielo = 0; cielo <= 6; cielo++) {
                Escena.Estado e = new Escena.Estado();
                e.momento = momento; e.cielo = cielo;
                int[] pal = Escena.pal(e);
                String tag = "pal(m=" + momento + ",c=" + cielo + ")";
                check(tag + " len==18", pal.length == 18);
                check(tag + " bg==#000000", (pal[0] & 0xFFFFFF) == 0x000000);
                check(tag + " panel==#0E0E0E", (pal[Escena.PANEL] & 0xFFFFFF) == 0x0E0E0E);
                check(tag + " acento==#D71921", (pal[Escena.ACENTO] & 0xFFFFFF) == 0xD71921);
                for (int i = 0; i < pal.length; i++) {
                    if (i == Escena.ACENTO) continue;
                    check(tag + " mono[" + i + "]", isMonochrome(pal[i]));
                }
            }
        }

        // 2. Renderizado completo: 5 paisajes × 7 cielos × 2 momentos × 3 tamaños de widget
        int[][] sizes = {{180, 190}, {176, 88}, {110, 120}};
        for (int p = 0; p < 5; p++) {
            for (int c = 0; c <= 6; c++) {
                for (int m : new int[]{Escena.NOCHE, Escena.DIA}) {
                    for (int[] sz : sizes) {
                        Escena.Estado e = new Escena.Estado();
                        e.paisaje = p; e.cielo = c; e.momento = m; e.hora = 14; e.ahora = 10; e.grados = 16;
                        e.temps = new float[24]; e.moja = new boolean[24];
                        for (int h = 0; h < 24; h++) { e.temps[h] = 8 + (h % 12); e.moja[h] = (h % 5 == 0); }
                        Escena esc = new Escena(sz[0], sz[1], e);
                        esc.dibujaNumeros = false;
                        int[] px = esc.pinta(1);
                        check("scene(" + p + "," + c + "," + m + "," + sz[0] + "x" + sz[1] + ") size", px.length == sz[0] * sz[1]);
                        if (esc.conBarras) {
                            check("scene bars red live marker", containsColor(px, 0xD71921));
                        }
                    }
                }
            }
        }

        // 3. Pantalla esqueleto (+)
        {
            Escena.Estado e = new Escena.Estado();
            e.esqueleto = true;
            Escena esc = new Escena(180, 190, e);
            int[] px = esc.pinta(0);
            check("esqueleto renders", px.length == 180 * 190);
            check("esqueleto has red status dot", containsColor(px, 0xD71921));
        }

        // 4. Rasterizador circular LED Glyph Matrix (pintaPuntos)
        {
            int w = 20, h = 15, s = 6;
            int[] src = new int[w * h];
            java.util.Arrays.fill(src, 0xFFF2F2F2);
            int[] dst = new int[w * s * h * s];
            Escena.pintaPuntos(src, w, h, s, dst);
            // La esquina (0,0) de cada celda debe ser negro OLED puro (#000000) y el centro blanco (#F2F2F2)
            check("dot corner is pure OLED black", (dst[0] & 0xFFFFFF) == 0x000000);
            int centerIdx = (s / 2) * (w * s) + (s / 2);
            check("dot center is lit white", (dst[centerIdx] & 0xFFFFFF) == 0xF2F2F2);
        }

        // 5. Iconos del tiempo, consejos instrumentales e instrumentos de telemetría
        for (int code : new int[]{0, 2, 3, 45, 61, 71, 95}) {
            Cuadro q = Dibujo.tiempo(code, false);
            check("tiempo(" + code + ") dims", q.w == 17 && q.h == 14);
            if (code == 95) check("storm icon has red bolt tip", containsTone(q, Escena.ACENTO));
            else check("non-storm icon monochrome", !containsTone(q, Escena.ACENTO));
        }
        for (int cosa = 0; cosa <= 4; cosa++) {
            Cuadro q = Dibujo.consejo(cosa);
            check("consejo(" + cosa + ") dims 19x19", q.w == 19 && q.h == 19);
            if (cosa == Dibujo.NADA) check("calm advice has no red", !containsTone(q, Escena.ACENTO));
            else check("active advice(" + cosa + ") has red accent", containsTone(q, Escena.ACENTO));
        }
        check("uv low has no red", !containsTone(Dibujo.escalera(11, 3, 8), Escena.ACENTO));
        check("uv high has red", containsTone(Dibujo.escalera(11, 9, 8), Escena.ACENTO));
        check("aqi good has no red", !containsTone(Dibujo.escalera(6, 2, 4), Escena.ACENTO));
        check("aqi poor has red", containsTone(Dibujo.escalera(6, 5, 4), Escena.ACENTO));
        check("aireAviso dims 17x14", Dibujo.aireAviso(4).w == 17 && Dibujo.aireAviso(4).h == 14);
        check("aireAviso poor has red", containsTone(Dibujo.aireAviso(4), Escena.ACENTO));
        check("aireAviso good monochrome", !containsTone(Dibujo.aireAviso(2), Escena.ACENTO));
        check("compass has red pointer", containsTone(Dibujo.brujula(90), Escena.ACENTO));
        check("barometer has red live dot", containsTone(Dibujo.barometro(0.5f), Escena.ACENTO));
        check("humidity bar monochrome", !containsTone(Dibujo.humedad(0.75f), Escena.ACENTO));
        check("solar daytime has red dot", containsTone(Dibujo.recorridoSol(80, 0.25f, 0.75f, 0.50f), Escena.ACENTO));
        check("solar nighttime has no red dot", !containsTone(Dibujo.recorridoSol(80, 0.25f, 0.75f, 0.10f), Escena.ACENTO));
        check("moon phase monochrome", !containsTone(Dibujo.luna(0.5f), Escena.ACENTO));
        check("tramo range monochrome", !containsTone(Dibujo.tramo(40, 0.2f, 0.8f, -1f), Escena.ACENTO));

        // 6. Mapeo WMO y astronomía
        check("cieloDe 0 clear", Escena.cieloDe(0) == Escena.DESPEJADO);
        check("cieloDe 2 partly cloudy", Escena.cieloDe(2) == Escena.NUBES);
        check("cieloDe 3 overcast", Escena.cieloDe(3) == Escena.CUBIERTO);
        check("cieloDe 45 fog", Escena.cieloDe(45) == Escena.NIEBLA);
        check("cieloDe 61 rain", Escena.cieloDe(61) == Escena.LLUVIA);
        check("cieloDe 73 snow", Escena.cieloDe(73) == Escena.NIEVE);
        check("cieloDe 95 storm", Escena.cieloDe(95) == Escena.TORMENTA);
        float fase = Astro.fase(1797980400000L);
        check("astro phase in [0,1]", fase >= 0f && fase <= 1f);

        // 7. Casos límite y regresiones de seguridad/robustez
        {
            // Dimensiones cero/negativas no deben lanzar ArithmeticException ni ArrayIndexOutOfBounds
            Escena.Estado e = new Escena.Estado();
            e.temps = new float[]{Float.NaN, Float.NaN, -35f, 52f};
            e.moja = null;
            e.grados = -42;
            Escena tiny = new Escena(0, -10, e, 999);
            check("Escena clamped w>=16", tiny.w >= 16);
            check("Escena clamped h>=16", tiny.h >= 16);
            int[] pxTiny = tiny.pinta(0);
            check("Escena tiny renders safely", pxTiny.length == tiny.w * tiny.h);

            // Escena con barra NaN completa y temperaturas extremas
            Escena.Estado nanState = new Escena.Estado();
            nanState.temps = new float[24];
            java.util.Arrays.fill(nanState.temps, Float.NaN);
            nanState.moja = new boolean[24];
            nanState.grados = 55;
            Escena nanEsc = new Escena(180, 190, nanState);
            check("Escena all-NaN temps renders safely", nanEsc.pinta(0).length == 180 * 190);

            // Equivalencia de pintaPuntos: negro puro, monocromo y Nothing Red
            int[] sample = {0xFF000000, 0xFFF2F2F2, 0xFFD71921, 0xFF8C8C8C};
            int[] dst = new int[4 * 6 * 6];
            Escena.pintaPuntos(sample, 4, 1, 6, dst);
            // Celda 0 (negro) toda negra
            boolean allBlack = true;
            for (int y = 0; y < 6; y++) for (int x = 0; x < 6; x++) if ((dst[y * 24 + x] & 0xFFFFFF) != 0) allBlack = false;
            check("pintaPuntos pure black cell stays pure black", allBlack);
            // Centro de celda 2 (Nothing Red) debe ser exactamente #D71921
            check("pintaPuntos red dot center exact", (dst[3 * 24 + 2 * 6 + 3] & 0xFFFFFF) == 0xD71921);
            // Esquina de celda 2 debe ser #000000
            check("pintaPuntos red dot corner black", (dst[0 * 24 + 2 * 6 + 0] & 0xFFFFFF) == 0x000000);

            // Presupuesto de rendimiento: 1 frame completo 180x218 (s=6) < 25 ms en JVM
            Escena.Estado pe = new Escena.Estado();
            pe.paisaje = 2; pe.cielo = Escena.LLUVIA; pe.momento = Escena.NOCHE; pe.hora = 18; pe.ahora = 18;
            pe.temps = new float[24]; pe.moja = new boolean[24];
            Escena pesc = new Escena(180, 218, pe);
            pesc.dibujaNumeros = false;
            int[] pbuf = new int[180 * 6 * 218 * 6];
            for (int i = 0; i < 10; i++) { int[] p = pesc.pinta(i & 3); Escena.pintaPuntos(p, 180, 218, 6, pbuf); }
            long t0 = System.nanoTime();
            for (int i = 0; i < 20; i++) { int[] p = pesc.pinta(i & 3); Escena.pintaPuntos(p, 180, 218, 6, pbuf); }
            double ms = (System.nanoTime() - t0) / 1e6 / 20.0;
            check("perf 180x218@6 < 25ms (" + String.format(java.util.Locale.US, "%.2f", ms) + "ms)", ms < 25.0);
        }

        // 8. Idioma RU / EN / ES y localización
        {
            String prev = Idioma.elegido;
            Idioma.elegido = "ru";
            check("Idioma ru active", Idioma.ru() && "ru".equals(Idioma.codigo()));
            check("Idioma ru string", "Ветер".equals(Idioma.t("Viento", "Wind", "Ветер")));
            check("Astro ru full moon", "Полнолуние".equals(Astro.nombre(0.5f)));
            Idioma.elegido = "en";
            check("Idioma en active", !Idioma.ru() && !Idioma.es() && "en".equals(Idioma.codigo()));
            check("Astro en full moon", "Full moon".equals(Astro.nombre(0.5f)));
            Idioma.elegido = "es";
            check("Idioma es active", Idioma.es() && "es".equals(Idioma.codigo()));
            check("Astro es full moon", "Luna llena".equals(Astro.nombre(0.5f)));
            Idioma.elegido = prev;
        }

        // 9. Recursos obligatorios presentes
        for (String path : new String[]{
            "res/font/doto.ttf", "res/font/manrope.ttf", "res/font/manrope_medium.ttf", "res/font/jetbrains_mono.ttf",
            "res/values-ru/v.xml",
            "res/drawable/icono_fondo.png", "res/drawable/previa.png", "res/drawable/previa_ancho.png", "res/drawable/previa_chico.png"
        }) {
            File f = new File(path);
            check("asset exists: " + path, f.isFile() && f.length() > 100);
        }

        System.out.println("Pruebas dotWeather: " + ok + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
    }
}
