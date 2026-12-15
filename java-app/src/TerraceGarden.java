import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;

// 원화의 1024×1536 좌표로 돌담 윤곽을 잡는다. 돌과 수풀은 화면 배율로 따로 그린다.
final class TerraceGarden {
    private final BufferedImage shrub=nightLeaves(MapObject.SHRUB);
    private final BufferedImage tree=nightLeaves(MapObject.TREE);
    private final BufferedImage shade=nightLeaves(MapObject.SHADE_TREE);
    private static final Color MORTAR=new Color(13,23,37);
    private static final Color RIM=new Color(187,207,224,100);

    // 가로수 그림에서 잎의 명암을 가져와 배경 숲의 달빛에 맞춘다.
    private static BufferedImage nightLeaves(MapObject type){
        BufferedImage src=type.tile();
        if(src==null)return null;
        int w=src.getWidth(),h=src.getHeight();
        int[] pixels=src.getRGB(0,0,w,h,null,0,w);
        for(int i=0;i<pixels.length;i++){
            int p=pixels[i],green=(p>>8)&255;
            double light=Math.pow(green/255.,2)*(.78+.35*(i%w)/w);
            int r=(int)(5+113*light),g=(int)(14+153*light),b=(int)(18+147*light);
            pixels[i]=(p&0xff000000)|(r<<16)|(g<<8)|b;
        }
        src=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);
        src.setRGB(0,0,w,h,pixels,0,w);
        return src;
    }

    private void plant(Graphics2D g,BufferedImage plant,int x,int y,int size){
        if(plant==null || !g.hitClip(x-size/2,y-size,size,size+6))return;
        Graphics2D base=(Graphics2D)g.create();
        base.translate(x,y-size*.04);
        base.scale(1,.32);
        NeighborhoodMapPanel.glow(base,0,0,size*.41,new Color(0,6,17),.58f);
        base.dispose();
        g.drawImage(plant,x-size/2,y-size+(plant==shrub?size/4:size/16),size,size,null);
    }

    private void hedge(Graphics2D g,CubicCurve2D line,int count,int size){
        Random random=new Random(count);
        for(int i=0;i<count;i++){
            double t=(i+random.nextDouble()*.4)/count;
            int x=(int)bezier(line.getX1(),line.getCtrlX1(),line.getCtrlX2(),line.getX2(),t);
            int y=(int)bezier(line.getY1(),line.getCtrlY1(),line.getCtrlY2(),line.getY2(),t);
            plant(g,shrub,x,y+random.nextInt(5),size+random.nextInt(size/2));
        }
    }

    private static double bezier(double a,double b,double c,double d,double t){
        double u=1-t;
        return u*u*u*a+3*u*u*t*b+3*u*t*t*c+t*t*t*d;
    }

    // 곡선의 각 지점에서 돌을 한 단씩 쌓고, 윗면은 달빛을 받도록 밝게 한다.
    private static void wall(Graphics2D g,CubicCurve2D line,int rows){
        double x0=line.getX1(), x1=line.getX2(), length=x1-x0;
        int bricks=(int)Math.ceil(length/16);
        Random random=new Random((long)x0);
        for(int row=rows-1;row>=-1;row--){
            double top=row<0?-4:row*7, bottom=row<0?1:top+7.3;
            for(int i=0;i<=bricks;i++){
                double start=(i-((row&1)*.5))/bricks;
                double a=Math.max(0,start), b=Math.min(1,start+1./bricks);
                if(b<=a)continue;
                double x=x0+length*a,end=x0+length*b;
                double y=bezier(line.getY1(),line.getCtrlY1(),line.getCtrlY2(),line.getY2(),a);
                double z=bezier(line.getY1(),line.getCtrlY1(),line.getCtrlY2(),line.getY2(),b);
                int light=random.nextInt(10)+(row<0?72:28+row*5);
                if(!g.hitClip((int)x-1,(int)(Math.min(y,z)+top)-1,22,(int)Math.abs(y-z)+11))continue;
                Graphics2D stone=(Graphics2D)g.create();
                stone.translate(x,y+top);
                stone.shear(0,(z-y)/(end-x));
                double w=end-x,h=bottom-top;
                stone.setColor(MORTAR);
                stone.fill(new Rectangle2D.Double(-.1,0,w+.3,h));
                Color c=new Color(light,light+15,light+34);
                stone.setPaint(new GradientPaint(0,0,row<0?c.brighter():c,0,(float)h,row<0?c:c.darker()));
                stone.fill(new RoundRectangle2D.Double(.15,.12,w-.3,h-.35,.85,.85));
                stone.setColor(row<0?RIM:new Color(148,183,204,48));
                stone.fill(new Rectangle2D.Double(.46,.3,w-.92,row<0?.72:.29));
                stone.dispose();
            }
        }
    }

    private static void stairs(Graphics2D g,int x,int y,int startWidth,int endWidth,int height,int n){
        if(!g.hitClip(x-endWidth/2-5,y,endWidth+10,height))return;
        for(int i=0;i<n;i++){
            double t=(double)i/n,h=(double)height/n;
            double width=startWidth+(endWidth-startWidth)*t*t;
            float top=(float)(y+i*h);
            g.setPaint(new LinearGradientPaint(0,top,0,top+(float)h,new float[]{0,.15f,.49f,.53f,1},
                    new Color[]{new Color(112,129,148),new Color(127,142,160),new Color(112,126,145),new Color(41,51,70),new Color(27,40,55)}));
            g.fill(new Rectangle2D.Double(x-width/2,top,width,h+.4));
            g.setColor(new Color(15,27,44,110));
            for(double joint=x-width/2+((i%2==0)?12:24);joint<x+width/2;joint+=24)
                g.fill(new Rectangle2D.Double(joint,top,.25,h));
        }
        for(int side:new int[]{-1,1}){
            QuadCurve2D rail=new QuadCurve2D.Double(x+side*startWidth*.5,y,
                    x+side*startWidth*.5,y+height*.5,x+side*endWidth*.5,y+height);
            for(int w:new int[]{10,8,6}){
                g.setColor(w==10?MORTAR:w==8?new Color(117,131,149):new Color(73,86,104));
                g.setStroke(new BasicStroke(w,1,1));
                g.draw(rail);
            }
        }
    }

    void draw(Graphics2D target){
        Graphics2D g=(Graphics2D)target.create();
        g.scale(1000./1024,1600./1536);
        for(int side:new int[]{14,1014}){
            for(int y=16;y<1570;y+=45){
                if(side>500 && (y<70 || y>300 && y<390 || y>530 && y<630))continue;
                plant(g,y%2==0?tree:shade,side+(int)(11*Math.sin(y)),y,70+(int)(14*Math.cos(y)));
            }
        }
        for(int x:new int[]{35,109,273,356,464,534,834,923,992})
            plant(g,tree,x,48,65);
        for(int x:new int[]{718,993}){
            for(int y:new int[]{710,852,999,1132,1242})plant(g,tree,x,y,55);
        }
        if(g.hitClip(0,480,565,1060)){
            hedge(g,new CubicCurve2D.Double(72,702,133,760,215,727,268,810),13,32);
            hedge(g,new CubicCurve2D.Double(112,635,178,578,415,649,480,730),18,26);
            stairs(g,228,791,51,59,61,11);
            stairs(g,290,1124,105,180,108,14);
            wall(g,new CubicCurve2D.Double(260,806,333,807,406,800,479,746),5);
            hedge(g,new CubicCurve2D.Double(261,861,350,852,401,849,491,783),17,32);
            wall(g,new CubicCurve2D.Double(259,870,335,865,411,849,487,799),3);
            wall(g,new CubicCurve2D.Double(351,1145,397,1152,443,1147,489,1075),5);
            hedge(g,new CubicCurve2D.Double(29,1050,98,1080,171,1079,225,1119),14,28);
            hedge(g,new CubicCurve2D.Double(119,989,143,1028,264,1045,348,1112),15,28);
            for(int[] a:new int[][]{{40,652,91},{61,638,58},{39,855,105},{48,965,79},{36,1092,108},
                    {42,1247,96},{173,977,69},{218,996,50},{347,670,77},{410,680,64},{467,742,72},
                    {507,792,88},{496,899,104},{460,948,73},{517,993,89},{447,1137,75},
                    {496,1174,65},{126,1478,81},{53,1522,108}})
                plant(g,tree,a[0],a[1],a[2]);
            hedge(g,new CubicCurve2D.Double(479,871,523,879,477,919,526,941),8,35);
        }
        g.dispose();
    }
}
