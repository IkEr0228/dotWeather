import dev.iker.dotweather.Escena;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Genera el icono Nothing OS dot-matrix y las vistas previas de los widgets con Doto/Space Grotesk/Space Mono. */
public class Dibujos {
    public static void main(String[] a) throws Exception {
        Font fDoto = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/doto.ttf"));
        Font fSans = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/space_grotesk.otf"));
        Font fSansMed = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/space_grotesk_medium.otf"));
        Font fMono = Font.createFont(Font.TRUETYPE_FONT, new File("res/font/space_mono.ttf"));

        Escena.Estado e = new Escena.Estado();
        e.cielo = Escena.DESPEJADO; e.momento = Escena.NOCHE; e.hora = 20; e.ahora = 20; e.recorrido = .24f; e.grados = 14; e.fase = .35f;
        e.temps = new float[24]; e.moja = new boolean[24];
        for (int q = 0; q < 24; q++) e.temps[q] = 10 - 6 * (float) Math.cos((q - 3) * Math.PI / 12);

        preview(e, 180, 190, 4, false, fDoto, fSans, fSansMed, fMono, a[0] + "/previa.png");
        preview(e, 180, 88, 4, false, fDoto, fSans, fSansMed, fMono, a[0] + "/previa_ancho.png");
        e.recorrido = .16f;
        preview(e, 110, 120, 4, true, fDoto, fSans, fSansMed, fMono, a[0] + "/previa_chico.png");
        icono(a[0] + "/icono_fondo.png");
    }

    static void preview(Escena.Estado e, int w, int h, int s, boolean narrow, Font fDoto, Font fSans, Font fSansMed, Font fMono, String f) throws Exception {
        Escena esc = new Escena(w, h, e);
        esc.dibujaNumeros = false;
        int W = w * s, H = h * s;
        int[] px = esc.pinta(1);
        int[] buf = new int[W * H];
        Escena.pintaPuntos(px, w, h, s, buf);
        BufferedImage b = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        b.setRGB(0, 0, W, H, buf, 0, W);

        Graphics2D g = b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        float scrimH = Math.min(H * 0.40f, (esc.margen + 46) * s);
        g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 210), 0, scrimH, new Color(0, 0, 0, 0)));
        g.fillRect(0, 0, W, Math.round(scrimH));

        int m = esc.margen * s;
        float tSize = Math.min(Math.min(36f * s, W * 0.30f), esc.suelo * s * 0.34f);
        g.setFont(fDoto.deriveFont(tSize));
        g.setColor(new Color(0xF2F2F2));
        String tStr = e.grados + "°";
        FontMetrics fmT = g.getFontMetrics();
        g.drawString(tStr, W - m - fmT.stringWidth(tStr), m + Math.round(tSize * 0.78f));

        if (narrow) {
            g.setFont(fMono.deriveFont(12f * s));
            g.setColor(new Color(0xF2F2F2));
            g.drawString("20:14", m, H - 28 * s);
            g.setFont(fSansMed.deriveFont(9.5f * s));
            g.drawString("Madrid", m, H - 16 * s);
            g.setFont(fSans.deriveFont(7.5f * s));
            g.setColor(new Color(0x8C8C8C));
            g.drawString("Clear night", m, H - 6 * s);
        } else {
            g.setFont(fMono.deriveFont(12f * s));
            g.setColor(new Color(0xF2F2F2));
            g.drawString("20:14", m, m + 12 * s);
            g.setFont(fSansMed.deriveFont(9.5f * s));
            g.drawString("Madrid", m, m + 25 * s);
            g.setFont(fSans.deriveFont(7.5f * s));
            g.setColor(new Color(0x8C8C8C));
            g.drawString("Clear night", m, m + 35 * s);
        }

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
        ImageIO.write(b, "png", new File(f));
    }

    /** Icono adaptativo 192×192: negro OLED, matriz de puntos blancos formando sol/horizonte y un punto Nothing Red. */
    static void icono(String f) throws Exception {
        int S = 192;
        BufferedImage b = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, S, S);

        int n = 11, pitch = 9, start = (S - (n - 1) * pitch) / 2;
        double cx = 5.0, cy = 5.0;
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                double dx = i - cx, dy = j - cy;
                double dist = Math.sqrt(dx * dx + dy * dy);
                if (dist > 5.3) continue;
                int x = start + i * pitch, y = start + j * pitch;
                Color col;
                float r;
                if (i == 8 && j == 2) {
                    col = new Color(0xD71921);
                    r = 3.4f;
                } else if (Math.abs(dist - 3.6) < 0.65 && j <= 6) {
                    col = new Color(0xF2F2F2);
                    r = 3.1f;
                } else if (dist <= 1.8 && j <= 5) {
                    col = new Color(0xF2F2F2);
                    r = 3.2f;
                } else if (j == 7 && Math.abs(i - 5) <= 4) {
                    col = new Color(0x8C8C8C);
                    r = 2.6f;
                } else if (j == 9 && Math.abs(i - 5) <= 2) {
                    col = new Color(0x4A4A4A);
                    r = 2.2f;
                } else {
                    col = new Color(0x1E1E1E);
                    r = 1.9f;
                }
                g.setColor(col);
                g.fillOval(Math.round(x - r), Math.round(y - r), Math.round(r * 2), Math.round(r * 2));
            }
        }
        g.dispose();
        ImageIO.write(b, "png", new File(f));
    }
}
