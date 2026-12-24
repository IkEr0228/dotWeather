import dev.iker.dotweather.Escena;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Hoja Nothing OS dot-matrix con los 5 paisajes (filas) en 5 cielos y los 3 tamaños de widget. */
public class Parajes {
    public static void main(String[] a) throws Exception {
        int[][] c = {{0,2,10},{0,4,18},{0,0,22},{4,3,15},{5,3,11}};
        float[] r = {.3f,.96f,.35f,.6f,.4f};
        int s = 3, T = 5;
        int[][] t = {{180,190},{180,190},{180,190},{180,190},{180,190},{176,88},{110,120}};
        int W = 0; for (int[] q : t) W += q[0] * s + 10;
        BufferedImage o = new BufferedImage(W, (190 * s + 10) * T, BufferedImage.TYPE_INT_RGB);
        for (int f = 0; f < T; f++) {
            int X = 0;
            for (int i = 0; i < t.length; i++) {
                int k = i < 5 ? i : i - 5;
                Escena.Estado e = new Escena.Estado();
                e.paisaje = f; e.tropical = i == 3 || i == 6;
                e.cielo = c[k][0]; e.momento = c[k][1]; e.hora = c[k][2]; e.ahora = c[k][2];
                e.recorrido = r[k]; e.grados = new int[]{15, 14, 8, 10, -1}[k];
                e.temps = new float[24]; e.moja = new boolean[24];
                for (int q = 0; q < 24; q++) e.temps[q] = 10 - 6 * (float) Math.cos((q - 3) * Math.PI / 12);
                int w = t[i][0], h = t[i][1];
                int[] p = new Escena(w, h, e).pinta(1);
                int[] buf = new int[w * s * h * s];
                Escena.pintaPuntos(p, w, h, s, buf);
                o.setRGB(X, f * (190 * s + 10), w * s, h * s, buf, 0, w * s);
                X += w * s + 10;
            }
        }
        ImageIO.write(o, "png", new File(a[0]));
    }
}
