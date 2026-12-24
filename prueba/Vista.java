import dev.iker.dotweather.Escena;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Genera vista.png (12 estados del cielo) con el renderizado real de dotWeather: matriz LED, Doto y Space Mono. */
public class Vista {
    public static void main(String[] a) throws Exception {
        Font fDoto = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/doto.ttf"));
        Font fMono = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/jetbrains_mono.ttf"));
        int[][] c = {{0,1,8},{0,2,10},{1,3,13},{0,4,18},{0,0,22},{4,3,15},{2,3,12},{3,2,9},{5,3,11},{6,0,3},{1,0,4},{0,3,14}};
        float[] r = {.05f,.25f,.42f,.88f,.28f,.55f,.48f,.20f,.38f,.50f,.55f,.45f};
        int[] gVal = {7,15,17,12,8,14,10,3,-2,9,-11,26};
        int W = 180, H = 190, s = 4, gap = 16, pad = 16;
        int tw = W * s, th = H * s;
        BufferedImage o = new BufferedImage(pad * 2 + tw * 4 + gap * 3, pad * 2 + th * 3 + gap * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, o.getWidth(), o.getHeight());

        for (int i = 0; i < 12; i++) {
            Escena.Estado e = new Escena.Estado();
            e.cielo = c[i][0]; e.momento = c[i][1]; e.hora = c[i][2]; e.ahora = c[i][2];
            e.recorrido = r[i]; e.grados = gVal[i]; e.fase = i == 4 ? .45f : .22f;
            e.temps = new float[24]; e.moja = new boolean[24];
            for (int q = 0; q < 24; q++) {
                e.temps[q] = 10 - 6 * (float) Math.cos((q - 3) * Math.PI / 12);
                e.moja[q] = q > 14 && q < 17;
            }
            int hh = i == 11 ? 92 : H;
            BufferedImage tile = renderTile(e, W, hh, s, fDoto, fMono);
            int ox = pad + (i % 4) * (tw + gap);
            int oy = pad + (i / 4) * (th + gap);
            drawCard(g, ox, oy, tile);
        }
        g.dispose();
        ImageIO.write(o, "png", new File(a[0]));
    }

    static BufferedImage renderTile(Escena.Estado e, int w, int h, int s, Font fDoto, Font fMono) {
        Escena esc = new Escena(w, h, e);
        esc.dibujaNumeros = false;
        int W = w * s, H = h * s;
        int[] px = esc.pinta(1);
        int[] buf = new int[W * H];
        Escena.pintaPuntos(px, w, h, s, buf);
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, W, H, buf, 0, W);

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        float scrimH = Math.min(H * 0.40f, (esc.margen + 46) * s);
        g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 210), 0, scrimH, new Color(0, 0, 0, 0)));
        g.fillRect(0, 0, W, Math.round(scrimH));

        int m = esc.margen * s;
        float tSize = Math.min(Math.min(36f * s, W * 0.28f), esc.suelo * s * 0.34f);
        g.setFont(fDoto.deriveFont(tSize));
        g.setColor(new Color(0xF2F2F2));
        String tStr = e.grados + "°";
        FontMetrics fmT = g.getFontMetrics();
        g.drawString(tStr, W - m - fmT.stringWidth(tStr), m + Math.round(tSize * 0.78f));

        if (esc.conBarras && e.temps != null) {
            g.setFont(fMono.deriveFont(7.0f * s));
            g.setColor(new Color(0x8C8C8C));
            FontMetrics fm = g.getFontMetrics();
            for (int hh = 0; hh < 24; hh += 6) {
                String lbl = hh + ":00";
                int hx = Math.round(esc.centroBarra(hh) * s - fm.stringWidth(lbl) / 2f);
                hx = Math.max(m, Math.min(W - m - fm.stringWidth(lbl), hx));
                g.drawString(lbl, hx, H - Math.round(3.5f * s));
            }
            g.setFont(fMono.deriveFont(8.4f * s));
            g.setColor(new Color(0xF2F2F2));
            FontMetrics fmCur = g.getFontMetrics();
            String cur = e.hora + ":00";
            int cx = Math.round(esc.centroBarra(e.hora) * s - fmCur.stringWidth(cur) / 2f);
            cx = Math.max(m, Math.min(W - m - fmCur.stringWidth(cur), cx));
            g.drawString(cur, cx, Math.round((esc.baseBarras() - 21) * s));
        }
        g.dispose();
        return img;
    }

    static void drawCard(Graphics2D g, int x, int y, BufferedImage tile) {
        int w = tile.getWidth(), h = tile.getHeight();
        Shape clip = new RoundRectangle2D.Float(x, y, w, h, 36, 36);
        Shape old = g.getClip();
        g.setClip(clip);
        g.drawImage(tile, x, y, null);
        g.setClip(old);
        g.setColor(new Color(0x2A2A2A));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Float(x + 1, y + 1, w - 2, h - 2, 36, 36));
    }
}
