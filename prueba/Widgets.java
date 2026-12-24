import dev.iker.dotweather.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Genera la composición widgets.png con los tres tamaños (2×2, 4×2 y 4×4) en estética Nothing OS Dark. */
public class Widgets {
    private static Font fDoto, fSans, fSansMed, fMono;

    public static void main(String[] a) throws Exception {
        fDoto = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/doto.ttf"));
        fSans = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/space_grotesk.otf"));
        fSansMed = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/space_grotesk_medium.otf"));
        fMono = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/space_mono.ttf"));

        int pad = 32, gap = 28;
        int wSmall = 360, hSmall = 360;
        int wWide = 740, hWide = 360;
        int wBig = 720, hBig = 748;
        int W = pad * 2 + wWide + gap + wBig;
        int H = pad * 2 + hBig;

        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 2×2 Ciudad de noche (2 = Ciudad)
        Escena.Estado e2 = estado(2, Escena.DESPEJADO, Escena.NOCHE, 22, 8, .15f);
        drawCard(g, pad, pad, wSmall, hSmall, renderWidget(e2, wSmall, hSmall, "22:14", "Madrid", "Clear night", true));

        // 2×2 Costa al atardecer (1 = Costa)
        Escena.Estado e2b = estado(1, Escena.DESPEJADO, Escena.OCASO, 18, 16, .92f);
        drawCard(g, pad + wSmall + 20, pad, wSmall, hSmall, renderWidget(e2b, wSmall, hSmall, "18:14", "Cadiz", "Clear", true));

        // 4×2 Desierto de día (4 = Desierto)
        Escena.Estado e42 = estado(4, Escena.DESPEJADO, Escena.DIA, 14, 24, .55f);
        drawCard(g, pad, pad + hSmall + gap, wWide, hWide, renderWidget(e42, wWide, hWide, "14:14", "Merzouga", "Clear sky", false));

        // 4×4 Lago con barras LED 24h y punto rojo Nothing Red (0 = Lago)
        Escena.Estado e44 = estado(0, Escena.DESPEJADO, Escena.NOCHE, 20, 12, .42f);
        drawCard(g, pad + wWide + gap, pad, wBig, hBig, renderWidget(e44, wBig, hBig, "20:14", "Zurich", "Clear night", false));

        g.dispose();
        ImageIO.write(out, "png", new File(a[0]));
    }

    static Escena.Estado estado(int paisaje, int cielo, int momento, int hora, int grados, float rec) {
        Escena.Estado e = new Escena.Estado();
        e.paisaje = paisaje; e.cielo = cielo; e.momento = momento;
        e.hora = hora; e.ahora = hora; e.grados = grados; e.recorrido = rec; e.fase = .42f;
        e.temps = new float[24]; e.moja = new boolean[24];
        for (int q = 0; q < 24; q++) {
            e.temps[q] = grados - 4 + 5 * (float) Math.sin((q - 8) * Math.PI / 12);
            e.moja[q] = (q == 15 || q == 16);
        }
        return e;
    }

    static BufferedImage renderWidget(Escena.Estado e, int W, int H, String clock, String city, String cond, boolean narrow) {
        int s = narrow ? 3 : 4;
        Escena esc = new Escena(W / s, H / s, e);
        esc.dibujaNumeros = false;
        int rw = esc.w * s, rh = esc.h * s;
        int[] px = esc.pinta(1);
        int[] buf = new int[rw * rh];
        Escena.pintaPuntos(px, esc.w, esc.h, s, buf);

        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, W, H);
        BufferedImage dots = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_RGB);
        dots.setRGB(0, 0, rw, rh, buf, 0, rw);
        g.drawImage(dots, 0, 0, W, H, null);

        // Velo superior OLED sutil
        GradientPaint gp = new GradientPaint(0, 0, new Color(0, 0, 0, 210), 0, H * 0.36f, new Color(0, 0, 0, 0));
        g.setPaint(gp);
        g.fillRect(0, 0, W, Math.round(H * 0.36f));

        int m = Math.round(esc.margen * s);
        // Temperatura Doto arriba a la derecha
        float tSize = Math.min(narrow ? 96f : 132f, H * 0.30f);
        g.setFont(fDoto.deriveFont(tSize));
        g.setColor(new Color(0xF2F2F2));
        String tStr = e.grados + "°";
        FontMetrics fmT = g.getFontMetrics();
        g.drawString(tStr, W - m - fmT.stringWidth(tStr), m + Math.round(tSize * 0.78f));

        if (narrow) {
            // Reloj + ciudad + estado en la banda inferior OLED
            g.setFont(fMono.deriveFont(36f));
            g.setColor(new Color(0xF2F2F2));
            g.drawString(clock, m, H - 86);
            g.setFont(fSansMed.deriveFont(28f));
            g.drawString(city, m, H - 48);
            g.setFont(fSans.deriveFont(22f));
            g.setColor(new Color(0x8C8C8C));
            g.drawString(cond, m, H - 18);
        } else {
            // Reloj arriba izquierda + ciudad + estado
            g.setFont(fMono.deriveFont(46f));
            g.setColor(new Color(0xF2F2F2));
            g.drawString(clock, m, m + 42);
            g.setFont(fSansMed.deriveFont(34f));
            g.drawString(city, m, m + 88);
            g.setFont(fSans.deriveFont(26f));
            g.setColor(new Color(0x8C8C8C));
            g.drawString(cond, m, m + 122);
        }

        if (esc.conBarras) {
            g.setFont(fMono.deriveFont(22f));
            g.setColor(new Color(0x8C8C8C));
            for (int h = 0; h < 24; h += 6) {
                String lbl = h + ":00";
                FontMetrics fm = g.getFontMetrics();
                int hx = Math.round(esc.centroBarra(h) * s - fm.stringWidth(lbl) / 2f);
                hx = Math.max(m, Math.min(W - m - fm.stringWidth(lbl), hx));
                g.drawString(lbl, hx, H - 14);
            }
            g.setFont(fMono.deriveFont(26f));
            g.setColor(new Color(0xF2F2F2));
            String cur = e.hora + ":00";
            FontMetrics fm = g.getFontMetrics();
            int cx = Math.round(esc.centroBarra(e.hora) * s - fm.stringWidth(cur) / 2f);
            cx = Math.max(m, Math.min(W - m - fm.stringWidth(cur), cx));
            g.drawString(cur, cx, Math.round((esc.baseBarras() - 21) * s));
        }

        g.dispose();
        return img;
    }

    static void drawCard(Graphics2D g, int x, int y, int w, int h, BufferedImage content) {
        Shape clip = new RoundRectangle2D.Float(x, y, w, h, 44, 44);
        Shape old = g.getClip();
        g.setClip(clip);
        g.drawImage(content, x, y, null);
        g.setClip(old);
        g.setColor(new Color(0x2A2A2A));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Float(x + 1, y + 1, w - 2, h - 2, 44, 44));
    }
}
