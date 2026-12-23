import dev.nonit0.orilla.*;
import java.awt.image.BufferedImage; import java.io.File; import javax.imageio.ImageIO; import java.util.*;
/** Hoja con todos los dibujos pequeños, y comprobación de la luna. */
public class Hoja { static BufferedImage o=new BufferedImage(1500,900,1); static int[] P; static { Escena.Estado e=new Escena.Estado(); e.momento=3; P=Escena.pal(e); } static int X=10,Y=10,A=0;
 static void p(Cuadro c){int s=5; if(X+c.w*s>1490){X=10;Y+=A+14;A=0;} for(int y=0;y<c.h*s;y++)for(int x=0;x<c.w*s;x++){int v=c.t[y/s*c.w+x/s]; if(v>=0&&Y+y<900)o.setRGB(X+x,Y+y,P[v]);} X+=c.w*s+14;A=Math.max(A,c.h*s);}
 public static void main(String[] a) throws Exception { for(int y=0;y<900;y++)for(int x=0;x<1500;x++)o.setRGB(x,y,P[13]);
 for(int k:new int[]{0,2,3,45,61,71,95}){p(Dibujo.tiempo(k,false));if(k<3)p(Dibujo.tiempo(k,true));} p(Dibujo.play(5));p(Dibujo.pausa(5));p(Dibujo.chincheta(5));p(Dibujo.gota(4));
 for(int i=0;i<5;i++)p(Dibujo.gato(i,false,i%4)); p(Dibujo.luna(.5f));p(Dibujo.luna(.2f));
 p(Dibujo.recorridoSol(170,.355f,.74f,.55f)); p(Dibujo.escalera(11,3));p(Dibujo.escalera(5,2));p(Dibujo.tarro(.61f,0));p(Dibujo.brujula(30));p(Dibujo.barometro(.6f));p(Dibujo.sierras(11));p(Dibujo.sierras(48));p(Dibujo.tramo(50,.2f,.8f,.5f));
 ImageIO.write(o,"png",new File(a[0]));
 long d=1797980400000L; for(int i=0;i<3;i++){long[] r=Astro.luna(d,d+86400000L,40.42,-3.70); System.out.println("Madrid luna sale "+new Date(r[0])+" pone "+new Date(r[1])+" "+Astro.nombre(Astro.fase(d+43200000L))+" "+Astro.fase(d+43200000L)); d+=86400000L;} }}
