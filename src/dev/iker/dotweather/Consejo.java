package dev.iker.dotweather;

/** Recomendación de abrigo y mejor tramo del día para salir. */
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
        if (cielo == Escena.TORMENTA) { c.titulo = Idioma.t("Mejor a cubierto", "Better stay in", "Лучше остаться дома"); c.cosa = Dibujo.PARAGUAS; }
        else if (cielo == Escena.NIEVE) { c.titulo = Idioma.t("Botas y guantes", "Boots and gloves", "Тёплая обувь и перчатки"); c.cosa = Dibujo.GORRO; }
        else if (cielo == Escena.LLUVIA || llueve >= 50) { c.titulo = Idioma.t("Coge el paraguas", "Take an umbrella", "Возьми зонт"); c.cosa = Dibujo.PARAGUAS; }
        else if (racha >= 60) { c.titulo = Idioma.t("Sujeta bien el gorro", "Hold on to your hat", "Сильный ветер, оденься теплее"); c.cosa = Dibujo.GORRO; }
        else if (siente < 4) { c.titulo = Idioma.t("Abrigo, gorro y bufanda", "Coat, hat and scarf", "Пальто, шапка и шарф"); c.cosa = Dibujo.GORRO; }
        else if (siente < 11) { c.titulo = Idioma.t("Abrigo y bufanda", "Coat and scarf", "Пальто и шарф"); c.cosa = Dibujo.BUFANDA; }
        else if (siente < 17) c.titulo = Idioma.t("Con chaqueta vas bien", "A jacket will do", "Хватит куртки");
        else if (siente < 23) c.titulo = Idioma.t("Manga larga y poco más", "Long sleeves are enough", "Подойдёт лонгслив");
        else if (siente < 31) { c.titulo = Idioma.t("Manga corta", "Short sleeves", "Футболка"); if (!noche) c.cosa = Dibujo.GAFAS; }
        else { c.titulo = Idioma.t("Agua y sombra", "Water and shade", "Вода и тень"); if (!noche) c.cosa = Dibujo.GAFAS; }
        if (uv >= 6 && c.cosa != Dibujo.PARAGUAS) { c.titulo += Idioma.t(", y crema solar", ", and sunscreen", " и крем от солнца"); c.cosa = Dibujo.GAFAS; }
        c.duerme = noche && (h < 7 || h >= 23);
        c.detalle = Idioma.t("Sensación de ", "Feels like ", "Ощущается как ") + Tiempo.grados(siente) + "°. " + salir(o, dia, ahora);
        return c;
    }

    /** Lo gordo que viene en las próximas 12 horas, con su dibujo, o null. */
    static final class Aviso {
        final String texto;
        final Pixel.Fuente dibujo;
        Aviso(String t, Pixel.Fuente d) { texto = t; dibujo = d; }
    }
    static Aviso aviso(Tiempo.Datos o, long ahora) {
        int hoy = o.dia(ahora), h = o.hora(ahora);
        if (hoy < 0) return null;
        int ya = o.pos(hoy, h), cielo = Escena.cieloDe((int) o.v("weather_code", ya));
        Aviso nieve = null, racha = null, lluvia = null;
        for (int k = h + 1; k <= h + 12; k++) {
            int d = hoy + k / 24;
            if (!o.vale(d)) break;
            int i = o.pos(d, k % 24), cod = (int) o.v("weather_code", i), c = Escena.cieloDe(cod);
            boolean noche = o.noche(o.momento(d, k % 24 * 60));
            String a = Idioma.t(" sobre las\u00a0", " around\u00a0", " около\u00a0") + Tiempo.hora(k % 24);
            Pixel.Fuente dibujo = w -> Dibujo.tiempo(cod, noche);
            double mm = o.v("precipitation", i), r = o.v("wind_gusts_10m", i), di = o.v("wind_direction_10m", i);
            if (c == Escena.TORMENTA && cielo != Escena.TORMENTA) return new Aviso(Idioma.t("Viene tormenta", "Storm coming", "Ожидается гроза") + a, dibujo);
            if (c == Escena.NIEVE && cielo != Escena.NIEVE && nieve == null) nieve = new Aviso(Idioma.t("Va a nevar", "Snow expected", "Ожидается снег") + a, dibujo);
            if (r >= 60 && !(o.v("wind_gusts_10m", ya) >= 50) && racha == null)
                racha = new Aviso(Idioma.t("Rachas de ", "Gusts of ", "Порывы до ") + Tiempo.viento(r) + a, w -> Dibujo.brujula((float) di + 180));
            if (cielo < Escena.LLUVIA && lluvia == null && (c == Escena.LLUVIA && !(o.v("precipitation_probability", i) < 30) || mm >= .5))
                lluvia = new Aviso(Idioma.t("Va a llover", "Rain expected", "Ожидается дождь") + a, w -> Dibujo.tiempo(Math.max(cod, 61), noche));
        }
        if (racha != null) return racha;
        if (nieve != null) return nieve;
        if (lluvia != null) return lluvia;
        double aqi = o.aire("european_aqi", ahora);
        return aqi > 60 ? new Aviso(Idioma.t("Ahora mismo el aire es malo", "Air quality is poor right now", "Сейчас плохое качество воздуха"), w -> Dibujo.aireAviso(aqi <= 80 ? 4 : aqi <= 100 ? 5 : 6)) : null;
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
        if (mejor < 0) return dia == hoy ? Idioma.t("Por hoy ya queda poca luz.", "Not much daylight left today.", "Светлого времени почти не осталось.") : "";
        String rato = Idioma.t("de\u00a0", "from\u00a0", "с\u00a0") + Tiempo.hora(mejor) + Idioma.t(" a\u00a0", " to\u00a0", " до\u00a0") + Tiempo.hora(mejor + 3);
        return seco
            ? Idioma.t("Para salir, mejor ", "Best time to go out: ", "Лучшее время выйти: ") + rato + "."
            : Idioma.t("No se ve un rato seco; lo menos malo, ", "No dry spell in sight; least bad, ", "Сухого окна нет — лучшее время ") + rato + ".";
    }
}
