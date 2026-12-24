import dev.iker.dotweather.Escena;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Genera el icono Nothing OS dot-matrix y las vistas previas de los widgets. */
public class Dibujos {
    public static void main(String[] a) throws Exception {
        Escena.Estado e = new Escena.Estado();
        e.cielo = Escena.DESPEJADO; e.momento = Escena.NOCHE; e.hora = 20; e.ahora = 20; e.recorrido = .35f; e.grados = 14; e.fase = .35f;
        e.temps = new float[24]; e.moja = new boolean[24];
        for (int q = 0; q < 24; q++) e.temps[q] = 10 - 6 * (float) Math.cos((q - 3) * Math.PI / 12);

        preview(e, 180, 190, 4, a[0] + "/previa.png");
        preview(e, 180, 88, 4, a[0] + "/previa_ancho.png");
        preview(e, 110, 120, 4, a[0] + "/previa_chico.png");
        icono(a[0] + "/icono_fondo.png");
    }

    static void preview(Escena.Estado e, int w, int h, int s, String f) throws Exception {
        Escena esc = new Escena(w, h, e);
        int[] px = esc.pinta(1);
        int W = w * s, H = h * s;
        int[] buf = new int[W * H];
        Escena.pintaPuntos(px, w, h, s, buf);
        BufferedImage b = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        b.setRGB(0, 0, W, H, buf, 0, W);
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

        // Rejilla 11×11 centrada en la zona segura del adaptive icon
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
                    // Punto vivo Nothing Red
                    col = new Color(0xD71921);
                    r = 3.4f;
                } else if (Math.abs(dist - 3.6) < 0.65 && j <= 6) {
                    // Arco solar LED
                    col = new Color(0xF2F2F2);
                    r = 3.1f;
                } else if (dist <= 1.8 && j <= 5) {
                    // Núcleo solar
                    col = new Color(0xF2F2F2);
                    r = 3.2f;
                } else if (j == 7 && Math.abs(i - 5) <= 4) {
                    // Horizonte
                    col = new Color(0x8C8C8C);
                    r = 2.6f;
                } else if (j == 9 && Math.abs(i - 5) <= 2) {
                    // Reflejo tenue
                    col = new Color(0x4A4A4A);
                    r = 2.2f;
                } else {
                    // Rejilla de matriz apagada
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
