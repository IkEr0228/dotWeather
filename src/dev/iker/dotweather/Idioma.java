package dev.iker.dotweather;

import java.util.Locale;

/** Los textos siguen el idioma del móvil: castellano, o inglés si es cualquier otro. Java puro. */
final class Idioma {
    /** Con el móvil en catalán, gallego, euskera o asturiano se entiende mejor el castellano que el inglés. */
    static boolean es() { return "es ca gl eu ast".contains(Locale.getDefault().getLanguage()); }
    static String codigo() { return es() ? "es" : "en"; }
    static String t(String es, String en) { return es() ? es : en; }
}
