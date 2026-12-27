import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

// Run from the project root with JDK 17: java artwork/Renaissance.java
public class Renaissance {
    static final Color gold = new Color(255,209,139);
    static BufferedImage voidStar(int n) {
        BufferedImage im = new BufferedImage(n,n,2);
        for (int j=0;j<n;j++) for(int i=0;i<n;i++){
            double a=6.4*((i+.5)/n-.5), b=6.4*((j+.5)/n-.5);
            double x=.966*a-.259*b, y=.259*a+.966*b;
            double r=hypot(x,y), phi=atan2(y,x);
            double z=y-.47*exp(-x*x*.6);
            double band=abs(z)/(.035+.038*abs(x)+.09*exp(-x*x));
            double cloud=0;
            for(int k=1;k<=7;k++)
                cloud+=sin((band*4 + x*.85 + .48*sin(x*3+band*.6))*k*k+sin(11*x+k)*.15)/k;
            double disk=exp(-band*.67)*(.62+.16*cloud)+1.5*exp(-band*4)+.04*exp(-band*.16);
            disk*=max(0,min(1,(3.18-abs(x))*.8))*(1-.18*x);
            double edge=abs(r-1), dist=abs(r-1.10);
            double ring=(.19*exp(-edge*5)+1.9*exp(-edge*75)+.68*exp(-dist*16))*(1-.44*cos(phi));
            ring*=.92+.19*sin(142*r+2*phi+sin(7*phi))+.13*cos(270*r+phi*2);
            if(r<.99)ring*=exp(-edge*95);
            if(y>0)ring*=.53;
            double f=(ring+disk)*max(0,min(1,(3.2-r)*1.6));
            int red=(int)(255*(1-exp(-f*3.3))),green=(int)(255*(1-exp(-f*1.73))),blue=(int)(255*(1-exp(-f*1.01)));
            int alpha=r<1?255:red;
            if(alpha>0)im.setRGB(i,j,alpha<<24|(red*255/alpha)<<16|(green*255/alpha)<<8|blue*255/alpha);
        }
        Graphics2D g=graphics(im);
        g.scale(n/640.,n/640.);g.translate(320,320);
        g.setColor(new Color(255,222,167,146));g.setStroke(new BasicStroke(1.7f));
        for(int radius:new int[]{196,212})g.drawOval(-radius,-radius,2*radius,2*radius);
        g.setStroke(new BasicStroke(1.2f));
        g.drawLine(0,-249,0,-117);g.drawLine(0,117,0,249);
        g.rotate(.63);g.drawOval(-267,-135,534,270);
        for(double t:new double[]{.24,2.1,3.8}) {
            double px=196*cos(t), py=196*sin(t);
            g.setColor(gold);g.fill(new Ellipse2D.Double(px-5,py-5,10,10));
        }
        g.dispose();return im;
    }
    static Graphics2D graphics(BufferedImage b) {
        Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        return g;
    }
    static void lettering(Graphics2D g) {
        Path2D p=new Path2D.Double();p.moveTo(0,0);p.lineTo(45,100);p.lineTo(90,0);
        for(int x:new int[]{130,491})for(int y:new int[]{2,50,98}){p.moveTo(x,y);p.lineTo(x+(y==50?67:75),y);}
        p.moveTo(326,2);p.lineTo(273,2);p.curveTo(238,2,238,50,273,50);p.lineTo(302,50);p.curveTo(336,50,336,98,302,98);p.lineTo(246,98);
        for(int x:new int[]{373,607}){p.moveTo(x,100);p.lineTo(x,2);p.lineTo(x+50,2);p.curveTo(x+83,2,x+83,52,x+50,52);p.lineTo(x,52);}
        p.moveTo(640,52);p.lineTo(681,100);
        g.setColor(Color.WHITE);g.setStroke(new BasicStroke(9));g.draw(p);
        g.setColor(gold);g.setFont(new Font("SansSerif",Font.PLAIN,48));
        String title="RENAISSANCE";
        for(int j=0;j<title.length();j++) {
            String c=title.substring(j,j+1);
            g.drawString(c,16+65*j-g.getFontMetrics().stringWidth(c)/2,185);
        }
    }
    public static void main(String[] args)throws Exception{
        BufferedImage hole=voidStar(960);
        String res="app/src/main/res/";
        ImageIO.write(hole,"png",new File(res+"drawable-nodpi/orbit19.png"));
        BufferedImage icon=new BufferedImage(384,384,1);
        Graphics2D g=graphics(icon);
        g.drawImage(hole,-25,-25,434,434,null);g.dispose();
        ImageIO.write(icon,"png",new File(res+"drawable-xxxhdpi/ic_vesper.png"));
        BufferedImage banner=new BufferedImage(640,360,1);
        g=graphics(banner);g.drawImage(hole,-14,51,258,258,null);
        g.translate(246,127);g.scale(.525,.525);lettering(g);g.dispose();
        ImageIO.write(banner,"png",new File("app/src/tv/res/drawable-xxxhdpi/tv_banner.png"));
    }
}
