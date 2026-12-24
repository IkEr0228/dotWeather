import dev.iker.dotweather.Escena;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Hoja Nothing OS dot-matrix con los 5 paisajes (filas) en 5 cielos y los 3 tamaños de widget, usando Doto y Space Mono. */
public class Parajes {
    public static void main(String[] a) throws Exception {
        Font fDoto = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/doto.ttf"));
        Font fMono = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/jetbrains_mono.ttf"));
        int[][] c = {{0,2,10},{0,4,18},{0,0,22},{4,3,15},{5,3,11}};
        float[] r = {.24f,.88f,.28f,.55f,.38f};
        int s = 3, T = 5, gap = 12, pad = 12;
        int[][] t = {{180,190},{180,190},{180,190},{180,190},{180,190},{176,90},{110,120}};
        int W = pad * 2 - gap;
        for (int[] q : t) W += q[0] * s + gap;
        int rowH = 190 * s + gap;
        BufferedImage o = new BufferedImage(W, pad * 2 + rowH * T - gap, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, o.getWidth(), o.getHeight());

        for (int f = 0; f < T; f++) {
            int X = pad;
            int Y = pad + f * rowH;
            for (int i = 0; i < t.length; i++) {
                int k = i < 5 ? i : i - 5;
                Escena.Estado e = new Escena.Estado();
                e.paisaje = f; e.tropical = i == 3 || i == 6;
                e.cielo = c[k][0]; e.momento = c[k][1]; e.hora = c[k][2]; e.ahora = c[k][2];
                e.recorrido = i == 6 ? .18f : r[k];
                e.grados = new int[]{15, 14, 8, 10, -1}[k];
                e.temps = new float[24]; e.moja = new boolean[24];
                for (int q = 0; q < 24; q++) e.temps[q] = 10 - 6 * (float) Math.cos((q - 3) * Math.PI / 12);
                int w = t[i][0], h = t[i][1];
                BufferedImage tile = Vista.renderTile(e, w, h, s, fDoto, fMono);
                int rad = 26;
                Shape clip = new RoundRectangle2D.Float(X, Y, w * s, h * s, rad, rad);
                Shape old = g.getClip();
                g.setClip(clip);
                g.drawImage(tile, X, Y, null);
                g.setClip(old);
                g.setColor(new Color(0x2A2A2A));
                g.setStroke(new BasicStroke(1.5f));
                g.draw(new RoundRectangle2D.Float(X + 0.75f, Y + 0.75f, w * s - 1.5f, h * s - 1.5f, rad, rad));
                X += w * s + gap;
            }
        }
        g.dispose();
        ImageIO.write(o, "png", new File(a[0]));
    }
}
