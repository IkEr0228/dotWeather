import dev.iker.dotweather.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;

/** Hoja Nothing OS dot-matrix con todos los iconos e instrumentos en puntos circulares LED. */
public class Hoja {
    static BufferedImage o = new BufferedImage(1400, 760, BufferedImage.TYPE_INT_RGB);
    static Graphics2D g = o.createGraphics();
    static int[] P;
    static {
        Escena.Estado e = new Escena.Estado();
        e.momento = Escena.NOCHE;
        P = Escena.pal(e);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }
    static int X = 20, Y = 20, A = 0;

    static void p(Cuadro c) {
        int s = 6;
        if (X + c.w * s + 24 > o.getWidth() - 20) { X = 20; Y += A + 24; A = 0; }
        g.setColor(new Color(0x0E0E0E));
        g.fillRoundRect(X - 8, Y - 8, c.w * s + 16, c.h * s + 16, 16, 16);
        g.setColor(new Color(0x2A2A2A));
        g.drawRoundRect(X - 8, Y - 8, c.w * s + 16, c.h * s + 16, 16, 16);
        float r = s * 0.40f;
        for (int y = 0; y < c.h; y++) for (int x = 0; x < c.w; x++) {
            int v = c.t[y * c.w + x];
            if (v < 0 || v >= P.length) continue;
            g.setColor(new Color(P[v]));
            float cx = X + x * s + s * 0.5f, cy = Y + y * s + s * 0.5f;
            g.fillOval(Math.round(cx - r), Math.round(cy - r), Math.round(r * 2), Math.round(r * 2));
        }
        X += c.w * s + 28;
        A = Math.max(A, c.h * s + 16);
    }

    public static void main(String[] a) throws Exception {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, o.getWidth(), o.getHeight());
        for (int k : new int[]{0, 2, 3, 45, 61, 71, 95}) { p(Dibujo.tiempo(k, false)); if (k < 3) p(Dibujo.tiempo(k, true)); }
        p(Dibujo.play(5)); p(Dibujo.pausa(Escena.ACENTO)); p(Dibujo.chincheta(5)); p(Dibujo.gota(5));
        for (int i = 0; i < 5; i++) p(Dibujo.consejo(i));
        p(Dibujo.luna(.5f)); p(Dibujo.luna(.2f));
        p(Dibujo.recorridoSol(120, .30f, .74f, .52f));
        p(Dibujo.escalera(11, 3, 8)); p(Dibujo.escalera(11, 9, 8)); p(Dibujo.escalera(6, 5, 4));
        p(Dibujo.humedad(.64f)); p(Dibujo.brujula(35)); p(Dibujo.barometro(.62f));
        p(Dibujo.sierras(11)); p(Dibujo.sierras(48)); p(Dibujo.tramo(48, .2f, .8f, .5f));
        g.dispose();
        ImageIO.write(o, "png", new File(a[0]));
        long d = 1797980400000L;
        for (int i = 0; i < 3; i++) {
            long[] r = Astro.luna(d, d + 86400000L, 40.42, -3.70);
            System.out.println("Madrid luna sale " + new Date(r[0]) + " pone " + new Date(r[1]) + " " + Astro.nombre(Astro.fase(d + 43200000L)) + " " + Astro.fase(d + 43200000L));
            d += 86400000L;
        }
    }
}
