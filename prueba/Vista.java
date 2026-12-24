import dev.iker.dotweather.Escena;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class Vista {
    public static void main(String[] a) throws Exception {
        int[][] c = {{0,1,8},{0,2,10},{1,3,13},{0,4,18},{0,0,22},{4,3,15},{2,3,12},{3,2,9},{5,3,11},{6,0,3},{1,0,4},{0,3,14}};
        float[] r = {.03f,.3f,.5f,.96f,.35f,.6f,.5f,.2f,.4f,.5f,.6f,.7f};
        int[] g = {7,15,17,12,8,14,10,3,-2,9,-11,26};
        int W = 180, H = 190, s = 4;
        BufferedImage o = new BufferedImage(W * s * 4 + 36, H * s * 3 + 24, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < 12; i++) {
            Escena.Estado e = new Escena.Estado();
            e.cielo = c[i][0]; e.momento = c[i][1]; e.hora = c[i][2]; e.ahora = c[i][2]; e.recorrido = r[i]; e.grados = g[i]; e.fase = i == 4 ? .45f : .2f;
            e.temps = new float[24]; e.moja = new boolean[24];
            for (int q = 0; q < 24; q++) { e.temps[q] = 10 - 6 * (float) Math.cos((q - 3) * Math.PI / 12); e.moja[q] = q > 14 && q < 17; }
            int hh = i == 11 ? 90 : H;
            int[] p = new Escena(W, hh, e).pinta(i % 4 == 1 ? 1 : 2);
            int[] buf = new int[W * s * hh * s];
            Escena.pintaPuntos(p, W, hh, s, buf);
            o.setRGB(i % 4 * (W * s + 12), i / 4 * (H * s + 12), W * s, hh * s, buf, 0, W * s);
        }
        ImageIO.write(o, "png", new File(a[0]));
    }
}
