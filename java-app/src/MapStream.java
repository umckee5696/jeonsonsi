import java.awt.*;
import java.awt.geom.*;

// 약도에서는 복개 구간도 이어 그린다. 분수마루와 역은 물길 밖에 둔다.
final class MapStream {
    static final int MARU_X=278, MARU_Y=390;
    record Bridge(int x,int y,int dx,int dy,int halfWidth){
        Point north(){return new Point(x-dx,y-dy);}
        Point south(){return new Point(x+dx,y+dy);}
        Shape deck(){
            return new BasicStroke(halfWidth*2+4).createStrokedShape(new Line2D.Double(north(),south()));
        }
    }
    static final Bridge MAIN=new Bridge(592,394,5,96,32);
    static final Bridge EAST=new Bridge(932,185,35,76,23);
    private static final int FESTIVAL_X=713;
    private static final Color AMBER=new Color(255,180,97), JADE=new Color(91,217,205);
    private record BankLight(int x,int side){
        Color color(){return side>0?AMBER:JADE;}
    }
    private final java.util.List<BankLight> bankLights=new java.util.ArrayList<>();
    private final Path2D path=new Path2D.Double();
    private final int[] level=new int[1051];
    private final Shape water,festivalWater;
    private final AffineTransform crossing;

    MapStream(){
        path.moveTo(-50,406);
        path.curveTo(8,413,41,422,87,432);
        path.curveTo(190,455,295,475,405,475);
        path.curveTo(468,475,515,438,MAIN.x,MAIN.y);
        path.curveTo(706,329,850,235,EAST.x,EAST.y);
        path.lineTo(1050,112);
        // 같은 곡선을 물결, 반사광과 필지 배치에도 사용한다.
        double[] p=new double[6];
        int x=0;
        double px=-50,py=406;
        for(PathIterator it=path.getPathIterator(null,.3);!it.isDone();it.next()){
            if(it.currentSegment(p)==PathIterator.SEG_LINETO){
                while(x<=p[0]){
                    level[x]=(int)Math.round(py+(p[1]-py)*(x-px)/(p[0]-px));
                    x++;
                }
                px=p[0];py=p[1];
            }
        }
        Area surface=new Area(new BasicStroke(33,1,1).createStrokedShape(path));
        surface.subtract(new Area(MAIN.deck()));
        surface.subtract(new Area(EAST.deck()));
        water=surface;
        x=FESTIVAL_X;
        crossing=AffineTransform.getTranslateInstance(x,y(x));
        crossing.rotate(Math.atan2(y(x+20)-y(x-20),40));
        Area litWater=new Area(surface);
        litWater.subtract(new Area(crossing.createTransformedShape(new Rectangle(-19,-52,38,104))));
        festivalWater=litWater;
        // 등불과 물에 비친 빛이 같은 좌표와 색을 쓰도록 한 번만 배치한다.
        for(int lx=22;lx<=890;lx+=41){
            int side=lx%2==0?1:-1;
            if(Math.abs(lx-MAIN.x())<54 || Math.abs(lx-FESTIVAL_X-side*15)<35)continue;
            bankLights.add(new BankLight(lx,side));
        }
    }

    int y(int x){return level[x];}

    // 원본 약도의 둑을 먼저 판단한 뒤, 물길을 펼쳐 그려도 같은 편에 가게를 놓는다.
    boolean originalSchoolSide(Point p){
        int x=Math.max(0,Math.min(level.length-1,p.x));
        int bank=x<MARU_X ? 365 : y(x)-20;
        return p.y>=bank;
    }

    boolean near(Point p,int radius){
        if(p.distance(MARU_X,MARU_Y)<radius+49)return true;
        if(p.x>=120-radius && p.x<=245+radius && Math.abs(p.y-385)<radius+25)return true;
        // 물길과 양쪽 둑의 반폭은 45. 경사에 따라 세로 여백을 보정한다.
        int a=Math.max(0,p.x-32),b=Math.min(level.length-1,p.x+32);
        double slope=(double)(y(b)-y(a))/(b-a);
        return Math.abs(p.y-y(p.x))<(45+radius)*Math.hypot(1,slope);
    }

    void draw(Graphics2D g,int count){
        Graphics2D layer=(Graphics2D)g.create();
        int[] widths={90,79,65,61,46,40,36,28};
        int[] colors={0x172b36,0x29434a,0x697c85,0x536675,0x263844,0x457685,0x23566b,0x163e56};
        for(int i=0;i<widths.length;i++){
            layer.setStroke(new BasicStroke(widths[i],1,1));
            layer.setColor(new Color(colors[i]));
            layer.draw(path);
        }
        boolean festival=MapMilestone.FESTIVAL.reached(count);
        if(MapMilestone.LANTERNS.reached(count)){
            // 물가의 빛은 양쪽 둑으로 갈수록 부드럽게 사라진다.
            layer.setColor(new Color(51,216,219,10));
            for(int width=130;width>=42;width-=11){
                layer.setStroke(new BasicStroke(width,1,1));
                layer.draw(path);
            }
            layer.setStroke(new BasicStroke(34,1,1));
            layer.setPaint(new GradientPaint(265,460,new Color(34,219,206,170),
                    557,400,new Color(40,129,184,139),true));
            layer.draw(path);
            if(!festival){
                for(int x:new int[]{159,303,525,663,848})
                    NeighborhoodMapPanel.glow(layer,x,y(x)-22,45,AMBER,.44f);
            }
        }
        if(festival){
            // 축제 때도 수면의 청록색은 유지하고 양쪽 둑에 등불만 더한다.
            for(BankLight light:bankLights){
                int x=light.x,bank=y(x)+light.side*30;
                if(layer.hitClip(x-27,bank-28,54,56))
                    MapFestival.lantern(layer,x,bank,5,light.color());
            }
            layer.clip(festivalWater);
            for(BankLight light:bankLights)
                NeighborhoodMapPanel.glow(layer,light.x,y(light.x)+light.side*15,14,light.color(),.38f);
        }
        layer.dispose();
    }

    // 출구 앞에는 가로수와 석재 산책로를 두고 분수는 한쪽으로 비켜 놓는다.
    void landmarks(Graphics2D target,int count,MapSeason season){
        Graphics2D g=(Graphics2D)target.create();
        boolean lit=MapMilestone.LANTERNS.reached(count);
        bridge(g,MAIN,lit);
        footbridge(g,lit);
        Path2D walk=new Path2D.Double();
        walk.moveTo(120,363);
        walk.curveTo(153,373,202,390,MARU_X,MARU_Y);
        g.setStroke(new BasicStroke(34,1,1));
        g.setColor(new Color(28,56,54));
        g.draw(walk);
        g.setStroke(new BasicStroke(15,1,1));
        g.setColor(new Color(93,112,120));
        g.draw(walk);
        g.setStroke(new BasicStroke(11,1,1));
        g.setColor(new Color(60,76,88));
        g.draw(walk);
        if(!season.hasSnow()){
            season.grove(g,MapObject.SHADE_TREE,139,350,52);
            season.tree(g,MapObject.TREE,159,368,46);
            season.tree(g,MapObject.SHADE_TREE,174,378,38);
            MapObject.SHRUB.draw(g,212,393,42);
        }
        g.translate(MARU_X,MARU_Y);
        g.setPaint(new GradientPaint(0,-32,new Color(91,110,124),0,33,new Color(34,56,71)));
        g.fillOval(-48,-32,96,64);
        g.setStroke(new BasicStroke(2));
        for(int r=47;r>18;r-=9){
            g.setColor(new Color(185,217,227,r==47?140:65));
            g.drawOval(-r,-r*2/3,r*2,r*4/3);
        }
        if(lit)NeighborhoodMapPanel.glow(g,0,0,62,JADE,.45f);
        if(!season.hasSnow())MapObject.FOUNTAIN.draw(g,0,-5,72);
        if(MapMilestone.FESTIVAL.reached(count)){
            NeighborhoodMapPanel.glow(g,0,0,66,AMBER,.34f);
            g.setColor(new Color(255,220,145));
            g.drawArc(-46,-31,92,62,178,172);
        }
        g.dispose();
    }

    // 역 입구 앞 산책로의 가장자리와 분수마루 위에 놓는다.
    void winterMaru(Graphics2D g){
        WinterTrees.FIRS.draw(g,125,382,51);
        WinterTrees.BRANCHES.draw(g,158,395,41);
        WinterTrees.CHRISTMAS.draw(g,MARU_X,MARU_Y+16,100);
    }

    private void footbridge(Graphics2D target,boolean lit){
        Graphics2D deck=(Graphics2D)target.create();
        deck.translate(EAST.x,EAST.y);
        deck.rotate(-Math.atan2(EAST.dx,EAST.dy));
        // 배경의 석재 바닥으로 내려가는 디딤돌. 먼 쪽은 다리 원근에 맞춰 좁게 둔다.
        for(int side:new int[]{-1,1}){
            int width=side<0?16:32;
            for(int i=3;i>=0;i--){
                int y=side*(52+i*4);
                int w=width+3*i;
                deck.setColor(new Color(8,15,26,125-i*25));
                deck.fillRoundRect(-w/2,y-1,w,5,3,3);
                deck.setColor(new Color(121,135,150,(lit?185:130)-i*32));
                deck.fillRoundRect(-w/2,y-2,w,4,2,2);
            }
        }
        Graphics2D g=(Graphics2D)deck.create();
        // 그림판의 물과 둑은 제외하고 돌다리의 아치와 양쪽 조명만 산책로에 맞춘다.
        g.scale(EAST.halfWidth/120.0,108.0/390);
        g.translate(-256,-269);
        Path2D stone=new Path2D.Double();
        stone.moveTo(116,462);
        stone.lineTo(116,382);
        stone.lineTo(124,338);
        stone.lineTo(133,326);
        stone.curveTo(143,143,160,25,199,33);
        stone.lineTo(221,76);
        stone.lineTo(291,76);
        stone.lineTo(313,33);
        stone.curveTo(352,25,369,143,379,326);
        stone.lineTo(388,338);
        stone.lineTo(396,382);
        stone.lineTo(396,462);
        stone.closePath();
        g.setColor(new Color(4,12,23,120));
        g.setStroke(new BasicStroke(10,1,1));
        g.draw(stone);
        g.clip(stone);
        MapObject.BRIDGE.draw(g,256,256,512);
        g.setColor(new Color(10,23,40,lit?45:137));
        g.fill(stone);
        g.dispose();
        deck.setComposite(AlphaComposite.SrcOver.derive(.68f));
        MapObject.SHRUB.draw(deck,-22,52,25);
        MapObject.SHRUB.draw(deck,22,53,21);
        MapObject.SHRUB.draw(deck,-13,-58,18);
        MapObject.SHRUB.draw(deck,14,-58,17);
        deck.setComposite(target.getComposite());
        if(lit){
            for(int side:new int[]{-1,1}){
                NeighborhoodMapPanel.glow(deck,side*22,26,24,AMBER,.72f);
                NeighborhoodMapPanel.glow(deck,side*10,-56,15,AMBER,.52f);
            }
        }
        deck.dispose();
    }

    private void bridge(Graphics2D target,Bridge crossing,boolean lit){
        Graphics2D g=(Graphics2D)target.create();
        g.translate(crossing.x,crossing.y);
        g.rotate(-Math.atan2(crossing.dx,crossing.dy));
        int halfWidth=crossing.halfWidth;
        for(int side:new int[]{-1,1}){
            int u=side*halfWidth, v=-side*halfWidth/2;
            g.setColor(new Color(21,35,46));
            g.fillRoundRect(u-3,v-52,6,104,5,5);
            g.setColor(lit?new Color(238,193,122):new Color(137,160,174));
            g.fillRect(u-1,v-51,2,102);
            for(int end:new int[]{v-50,v+50}){
                g.fillRoundRect(u-4,end-4,8,8,3,3);
                if(lit)NeighborhoodMapPanel.glow(g,u,end,27,AMBER,.72f);
            }
        }
        g.dispose();
    }

    void festival(Graphics2D g){
        Graphics2D layer=(Graphics2D)g.create();
        layer.transform(crossing);
        MapFestival.bridge(layer);
        layer.dispose();
    }

    // 양끝이 가늘어지는 작은 물결. 가운데만 밝고 가장자리는 물빛에 녹아든다.
    private static void glint(Graphics2D g,double x,double y,double radius,double height,
                              double bend,Color color,double brightness){
        if(brightness<.03)return;
        Path2D wave=new Path2D.Double();
        wave.moveTo(x-radius,y);
        wave.curveTo(x-radius*.4,y-bend-height,x+radius*.3,y+bend-height,x+radius,y);
        wave.curveTo(x+radius*.3,y+bend+height,x-radius*.4,y-bend+height,x-radius,y);
        int rgb=color.getRGB()&0xffffff;
        Color center=new Color(rgb|((int)(255*brightness)<<24),true);
        g.setPaint(new GradientPaint((float)x,(float)y,center,(float)(x+radius),(float)y,
                new Color(rgb,true),true));
        g.fill(wave);
    }

    // 물길 방향을 기준으로 둑에서 멀어질수록 반사광이 잘게 흩어진다.
    private void reflection(Graphics2D target,int x,double t,Color tint){
        if(!target.hitClip(x-35,y(x)-35,70,70))return;
        Graphics2D g=(Graphics2D)target.create();
        g.translate(x,y(x));
        g.rotate(Math.atan2(y(x+18)-y(x-18),36));
        double phase=x*.73+t*1.35;
        NeighborhoodMapPanel.glow(g,1.7*Math.sin(phase),-6,18,tint,.23f+.03f*(float)Math.sin(phase));
        Color light=new Color((tint.getRed()+255)/2,(tint.getGreen()+248)/2,(tint.getBlue()+220)/2);
        for(int i=0;i<24;i++){
            double seed=x+i*2.4;
            double depth=(i+.4*Math.sin(seed*3))/24;
            double drift=phase+seed+t*.24*Math.cos(seed);
            double pulse=.5+.5*Math.sin(drift*1.8);
            double dx=(5+8*depth)*Math.sin(seed)+2.6*Math.sin(drift);
            double dy=-12+25*depth+1.3*Math.cos(drift);
            double radius=(1.6+3.8*pulse)*(1+.45*Math.cos(seed*7));
            double strength=(.12+.7*pulse*pulse)*(1-.7*depth);
            glint(g,dx,dy,radius,.25+.46*pulse,1.35*Math.sin(drift),i%3==0?tint:light,strength);
            if(i%2==0){
                double side=Math.cos(seed)>0 ? 1 : -1;
                glint(g,dx+side*(radius+1.2),dy+.65*Math.cos(drift),radius*.35,.32,
                        .48*Math.sin(seed),light,strength*.8);
            }
        }
        g.dispose();
    }

    // 물길을 따라 짧은 빛 조각의 폭과 밝기가 서로 다른 주기로 변한다.
    void sunlight(Graphics2D target,Point2D.Double sun,double time,int count){
        Graphics2D g=(Graphics2D)target.create();
        g.clip(MapMilestone.FESTIVAL.reached(count)?festivalWater:water);
        for(int x=7;x<1010;x+=7){
            double proximity=1-sun.distance(x,y(x))/305;
            if(proximity<=0)continue;
            double phase=(x/7)*2.39+time*1.9;
            double offset=11*Math.sin(phase);
            double shine=proximity*proximity*(.5+.5*Math.cos(phase*3+time*7));
            int len=3+(int)(21*shine);
            if(x%3==0)NeighborhoodMapPanel.glow(g,x,y(x)+offset,19,new Color(255,192,75),(float)(.68*shine));
            g.setStroke(new BasicStroke((float)(1+4*shine),1,1));
            g.setColor(new Color(255,232,161,(int)(255*shine)));
            int left=Math.max(0,x-len);
            g.draw(new Line2D.Double(left,y(left)+offset,x+len,y(x+len)+offset));
        }
        g.dispose();
    }

    void ripple(Graphics2D target,double t,int count){
        Graphics2D g=(Graphics2D)target.create();
        boolean festival=MapMilestone.FESTIVAL.reached(count);
        g.clip(festival ? festivalWater : water);
        Color sky=new Color(158,223,245);
        for(int x=18;x<990;x+=23){
            if(festival && Math.abs(x-FESTIVAL_X)<35)continue;
            if(!g.hitClip(x-16,y(x)-18,32,36))continue;
            double phase=t*1.3+x*.48;
            double pulse=.5+.5*Math.cos(phase);
            Graphics2D layer=(Graphics2D)g.create();
            layer.translate(x,y(x));
            layer.rotate(Math.atan2(y(x+12)-y(x-12),24));
            glint(layer,4*Math.sin(phase),10*Math.sin(x)+Math.sin(phase),4+6*pulse,
                    .6,1.6*Math.sin(phase),sky,.12+.31*pulse);
            layer.dispose();
        }
        if(festival){
            // 물길 가운데는 비워 두고 각 등불과 가까운 쪽에 짧은 윤슬만 남긴다.
            for(BankLight light:bankLights){
                int x=light.x;
                if(!g.hitClip(x-10,y(x)-20,20,40))continue;
                for(int i=0;i<4;i++){
                    double phase=x*.73+t*1.6+i*2.4;
                    double dx=2.4*Math.sin(phase);
                    double dy=light.side*(14-2.6*i+.6*Math.cos(phase));
                    glint(g,x+dx,y(x)+dy,3.5+1.7*Math.cos(phase),.84,
                            .7*Math.sin(phase),light.color(),(.53+.22*Math.cos(phase))*(1-i*.20));
                }
            }
            reflection(g,FESTIVAL_X+39,t,AMBER);
        }else if(MapMilestone.LANTERNS.reached(count)){
            reflection(g,302,t,AMBER);
            reflection(g,525,t,AMBER);
            reflection(g,663,t,JADE);
            reflection(g,848,t,AMBER);
        }
        g.dispose();
    }
}
