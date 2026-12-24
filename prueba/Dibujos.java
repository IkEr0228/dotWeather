import dev.nonit0.orilla.Escena;
import java.awt.*; import java.awt.image.BufferedImage; import java.io.File; import javax.imageio.ImageIO;
/** Genera el icono y las vistas previas del selector de widgets. */
public class Dibujos { public static void main(String[] a) throws Exception {
 Escena.Estado e=new Escena.Estado(); e.cielo=0;e.momento=Escena.MANANA;e.hora=10;e.recorrido=.3f;e.grados=15;
 e.temps=new float[24];e.moja=new boolean[24];for(int q=0;q<24;q++)e.temps[q]=10-6*(float)Math.cos((q-3)*Math.PI/12);
 g(e,195,205,3,0,0,195,205,a[0]+"/previa.png");
 g(e,184,90,3,0,0,184,90,a[0]+"/previa_ancho.png"); g(e,115,125,4,0,0,115,125,a[0]+"/previa_chico.png");
 e.hayDatos=false;e.temps=null; g(e,195,205,2,20,18,96,96,a[0]+"/icono_fondo.png"); }
 static void g(Escena.Estado e,int w,int h,int s,int x0,int y0,int an,int al,String f) throws Exception {
 int[] p=new Escena(w,h,e).pinta(1); BufferedImage b=new BufferedImage(an*s,al*s,2);
 for(int y=0;y<al*s;y++)for(int x=0;x<an*s;x++)b.setRGB(x,y,p[(y0+y/s)*w+x0+x/s]);
 ImageIO.write(b,"png",new File(f)); }}
