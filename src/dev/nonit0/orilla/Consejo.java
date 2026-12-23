package dev.nonit0.orilla;

/** Lo que dice el gato: qué ponerse a esa hora y cuál es el mejor rato del día para salir. */
final class Consejo {
    int cosa = Dibujo.NADA;
    boolean duerme;
    String titulo = "", detalle = "";

    static Consejo para(Tiempo.Datos o, int dia, int h, boolean noche, long ahora) {
        Consejo c = new Consejo();
        int i = o.pos(dia, h), cielo = Escena.cieloDe((int) o.v("weather_code", i));
        double siente = o.v("apparent_temperature", i), llueve = o.v("precipitation_probability", i),
            racha = o.v("wind_gusts_10m", i), uv = o.v("uv_index", i);
        if (Double.isNaN(siente)) siente = o.v("temperature_2m", i);
        if (cielo == Escena.TORMENTA) { c.titulo = "Mejor a cubierto"; c.cosa = Dibujo.PARAGUAS; }
        else if (cielo == Escena.NIEVE) { c.titulo = "Botas y guantes"; c.cosa = Dibujo.GORRO; }
        else if (cielo == Escena.LLUVIA || llueve >= 50) { c.titulo = "Coge el paraguas"; c.cosa = Dibujo.PARAGUAS; }
        else if (racha >= 60) { c.titulo = "Sujeta bien el gorro"; c.cosa = Dibujo.GORRO; }
        else if (siente < 4) { c.titulo = "Abrigo, gorro y bufanda"; c.cosa = Dibujo.GORRO; }
        else if (siente < 11) { c.titulo = "Abrigo y bufanda"; c.cosa = Dibujo.BUFANDA; }
        else if (siente < 17) c.titulo = "Con chaqueta vas bien";
        else if (siente < 23) c.titulo = "Manga larga y poco más";
        else if (siente < 31) { c.titulo = "Manga corta"; if (!noche) c.cosa = Dibujo.GAFAS; }
        else { c.titulo = "Agua y sombra"; if (!noche) c.cosa = Dibujo.GAFAS; }
        if (uv >= 6 && c.cosa != Dibujo.PARAGUAS) { c.titulo += ", y crema solar"; c.cosa = Dibujo.GAFAS; }
        c.duerme = noche && (h < 7 || h >= 23);
        c.detalle = "Sensación de " + Math.round(siente) + "°. " + salir(o, dia, ahora);
        return c;
    }

    /** Las tres horas seguidas de luz con mejor temperatura, menos lluvia y menos viento. */
    private static String salir(Tiempo.Datos o, int dia, long ahora) {
        int hoy = o.dia(ahora);
        if (dia < hoy) return "";
        int desde = o.hora(o.sale(dia)) + 1, hasta = o.hora(o.pone(dia) + 30 * Tiempo.MINUTO) - 1, mejor = -1;
        if (o.pone(dia) <= o.sale(dia)) { desde = 9; hasta = 20; }
        if (dia == hoy) desde = Math.max(desde, o.hora(ahora));
        double nota = -1e9;
        boolean seco = false;
        for (int h = desde; h + 3 <= hasta + 1; h++) {
            double n = 0;
            boolean s = true;
            for (int k = h; k < h + 3; k++) {
                int i = o.pos(dia, k);
                double t = o.v("apparent_temperature", i), p = o.v("precipitation_probability", i), r = o.v("wind_gusts_10m", i);
                if (Double.isNaN(t)) return "";
                boolean moja = o.v("weather_code", i) >= 51;
                n -= Math.abs(t - 21) + (moja ? 25 : 0) + (p > 0 ? p * .3 : 0) + (r > 30 ? (r - 30) * .4 : 0);
                if (moja || p >= 50) s = false;
            }
            if (n > nota) { nota = n; mejor = h; seco = s; }
        }
        if (mejor < 0) return dia == hoy ? "Por hoy ya queda poca luz." : "";
        String rato = "de\u00a0" + mejor + ":00 a\u00a0" + (mejor + 3) + ":00";
        return seco ? "Para salir, mejor " + rato + "." : "No se ve un rato seco; lo menos malo, " + rato + ".";
    }
}
