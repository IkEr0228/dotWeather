package dev.iker.dotweather;

import java.util.Locale;

/** Idioma de la app: automático según el móvil (ru, es, en) o elegido a mano en Ajustes. Java puro. */
public final class Idioma {
    public static final int EN = 0, ES = 1, RU = 2;
    /** Preferencia manual: "", "ru", "en" o "es". */
    public static volatile String elegido = "";

    public static int actual() {
        String e = elegido;
        if ("ru".equals(e)) return RU;
        if ("es".equals(e)) return ES;
        if ("en".equals(e)) return EN;
        String l = Locale.getDefault().getLanguage();
        if ("ru".equals(l)) return RU;
        if ("es ca gl eu ast".contains(l) && !l.isEmpty()) return ES;
        return EN;
    }

    public static boolean es() { return actual() == ES; }
    public static boolean ru() { return actual() == RU; }
    public static String codigo() { int a = actual(); return a == RU ? "ru" : a == ES ? "es" : "en"; }
    public static String t(String es, String en) { return es() ? es : en; }
    public static String t(String es, String en, String ru) {
        int a = actual();
        return a == RU ? ru : a == ES ? es : en;
    }
}
