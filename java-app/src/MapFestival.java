import java.awt.*;
import java.awt.geom.*;

// 80곳이 켜지면 다리와 광장에 남는 축제 조명. 정령 연출과 독립적으로 그린다.
final class MapFestival {
    private static final Color GOLD=new Color(255,178,57), ROSE=new Color(255,105,117);
    private static final Color[] LANTERNS={GOLD,ROSE,new Color(116,221,228),new Color(255,151,74)};

    static void lantern(Graphics2D target,double x,double y,double r,Color color){
        Graphics2D g=(Graphics2D)target.create();
        g.translate(x,y);
        g.scale(r,r);
        NeighborhoodMapPanel.glow(g,0,0,4.5,color,.63f);
        g.setColor(new Color(80,43,34));
        g.fill(new Rectangle2D.Double(-.54,-1.27,1.08,2.54));
        g.setPaint(new RadialGradientPaint(0,0,1.3f,new float[]{0,.45f,1},
                new Color[]{new Color(255,255,216),color,color.darker().darker()}));
        g.fill(new Ellipse2D.Double(-1,-1.08,2,2.16));
        g.setColor(new Color(255,250,191,184));
        g.fill(new Ellipse2D.Double(-.36,-.79,.64,1.58));
        g.dispose();
    }

    private static void garland(Graphics2D g,int x,int y,int end,int h,int sag,int bulbs){
        if(!g.hitClip(x-36,Math.min(y,h)-42,end-x+72,Math.abs(y-h)+sag+112))return;
        g.setColor(new Color(36,26,42,210));
        g.setStroke(new BasicStroke(1.25f));
        g.draw(new QuadCurve2D.Double(x,y,end*.5+x*.5,(y+h)*.5+sag*2,end,h));
        for(int i=0;i<bulbs;i++){
            double t=(i+.5)/bulbs;
            double cx=x+(end-x)*t,cy=y+(h-y)*t+4*sag*t*(1-t);
            g.setColor(new Color(74,48,46));
            g.draw(new Line2D.Double(cx,cy,cx,cy+6));
            lantern(g,cx,cy+10,i%2==0?6.7:5.2,LANTERNS[i%4]);
        }
        for(int side:new int[]{0,1}){
            int px=side==0?x:end,py=side==0?y:h;
            g.setPaint(new GradientPaint(px-2,py,new Color(137,89,50),px+2,py,new Color(44,31,42)));
            g.fillRoundRect(px-2,py,4,46,3,3);
            g.fillRoundRect(px-4,py+42,8,5,2,2);
            lantern(g,px,py-2,4.4,GOLD);
        }
    }

    static void illuminate(Graphics2D g){
        // 강변과 캠퍼스의 나무 아래로 번지는 색조명
        for(int[] spot:new int[][]{{111,316,149,0},{338,390,109,2},{818,348,154,2},
                {85,716,163,1},{295,733,104,0},{431,796,131,2},{80,967,164,2},
                {450,984,150,1},{292,1172,136,0},{720,1128,134,1},{903,1276,155,2},
                {231,1427,175,1},{490,1452,215,0},{720,1499,176,2}}){
            NeighborhoodMapPanel.glow(g,spot[0],spot[1],spot[2],LANTERNS[spot[3]],.49f);
        }
    }

    static void lights(Graphics2D target){
        Graphics2D g=(Graphics2D)target.create();
        garland(g,112,706,227,716,13,5);
        garland(g,199,1121,334,1117,13,6);
        garland(g,368,1504,549,1504,18,8);
        garland(g,720,1238,900,1227,15,8);
        g.dispose();
    }

    // 둑 바깥까지 이어지는 나무 데크와 석재 진입부. 물결은 데크 밖에서만 그린다.
    static void bridge(Graphics2D g){
        g.setColor(new Color(7,17,32,112));
        g.fillRoundRect(-19,-50,41,106,6,6);
        for(int side:new int[]{-1,1}){
            for(int k=4;k>=0;k--){
                int y=side*(48+4*k), w=17+k;
                g.setColor(new Color(24,30,46,196-k*30));
                g.fillRoundRect(-w,y-1,2*w,6,3,3);
                g.setColor(new Color(152,139,128,255-k*40));
                g.fillRoundRect(-w,y-2,2*w,4,2,2);
            }
        }
        g.setColor(new Color(55,33,32));
        g.fillRoundRect(-18,-52,36,104,4,4);
        for(int i=0;i<26;i++){
            int y=i*4-52;
            Color wood=new Color(139+i*17%21,81+i*13%19,52+i*3%17);
            g.setPaint(new GradientPaint(0,y,wood.brighter(),0,y+4,wood.darker()));
            g.fill(new Rectangle2D.Double(-16,y,32,3.74));
            g.setStroke(new BasicStroke(.15f));
            for(int j=0;j<4;j++){
                double y0=y+.56+j*.8;
                g.setColor(new Color(80,38,19,55));
                g.draw(new CubicCurve2D.Double(-16,y0,-5,y0+Math.sin(i+j),3,y0-.65,16,y0));
            }
            for(int x:new int[]{-13,13}){
                g.setColor(new Color(67,34,22,160));
                g.fill(new Ellipse2D.Double(x-.32,y+1.5,.64,.64));
            }
        }
        for(int side:new int[]{-1,1}){
            int x=side*16;
            g.setColor(new Color(67,33,47));
            g.fillRoundRect(x-2,-53,5,106,3,3);
            g.setColor(new Color(243,168,76));
            g.fillRect(x-1,-50,1,100);
            for(int y:new int[]{-49,-17,17,49}){
                g.setColor(new Color(82,40,37));
                g.fillRoundRect(x-3,y-2,7,9,2,2);
                lantern(g,x,y-2,3.5,GOLD);
            }
        }
    }
}
