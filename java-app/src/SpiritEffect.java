import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.util.List;

// 지도 위에 올리는 어둠과 빛의 막. 방문 기록이나 지도 단계에는 접근하지 않는다.
final class SpiritEffect {
    private static final int W=250,H=400, SAMPLES=100;
    private final BufferedImage veil=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);
    private final int[] pixels=((DataBufferInt)veil.getRaster().getDataBuffer()).getData();
    private final float[] pathLight=new float[W*H];
    private final boolean solar;
    private final BufferedImage band;
    private final DeepSky skyField;
    private final float[] arrival=new float[W*H];
    private final Point2D.Double[] route=new Point2D.Double[SAMPLES+1];
    private static final double START=.14, TRAVEL=.54;
    private record Stop(Point shop,double position,double distance) {}
    record Light(Point shop,double start) {}
    private List<Light> lights=List.of();
    private final SpiritStage stage;
    private final Color color;

    SpiritEffect(SpiritStage stage,List<Point> road) {
        this.stage=stage;
        band=(stage==SpiritStage.GALAXY || stage==SpiritStage.GALAXY_GLOW)?NightSky.BAND:null;
        solar=stage==SpiritStage.SUN || stage==SpiritStage.SUN_WAVE;
        color=switch(stage){
            case CANDLE -> new Color(255,146,65);
            case LANTERN -> new Color(255,198,113);
            case STAR -> new Color(153,222,255);
            case MOON -> new Color(198,217,255);
            case SUN,SUN_WAVE -> new Color(255,213,110);
            case GALAXY -> new Color(183,164,255);
            case GALAXY_GLOW -> new Color(114,221,255);
        };
        SpiritImages.of(stage);
        double[] length=new double[road.size()];
        for(int i=1;i<road.size();i++)length[i]=length[i-1]+road.get(i-1).distance(road.get(i));
        int j=1;
        for(int i=0;i<=SAMPLES;i++){
            double d=length[length.length-1]*i/SAMPLES;
            while(j<length.length-1 && length[j]<d)j++;
            double u=(d-length[j-1])/Math.max(.001,length[j]-length[j-1]);
            Point a=road.get(j-1),b=road.get(j);
            route[i]=new Point2D.Double(a.x+(b.x-a.x)*u,a.y+(b.y-a.y)*u);
        }
        skyField=stage==SpiritStage.GALAXY_GLOW?new DeepSky(route[SAMPLES]):null;
        // 모든 정령이 같은 속도로 길을 밝힌다. 경로에서 멀수록 어둠을 더 남긴다.
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){
            double nearest=Double.POSITIVE_INFINITY;
            int step=0;
            for(int k=0;k<=SAMPLES;k++){
                double d=route[k].distanceSq(x*4,y*4);
                if(d<nearest){nearest=d;step=k;}
            }
            arrival[y*W+x]=(float)(START+TRAVEL*step/SAMPLES);
            pathLight[y*W+x]=(float)Math.exp(-nearest/24500);
        }
    }

    // 정령과 같은 경로에 각 가게를 투영한다. 같은 위치에서는 가까운 가게부터 켠다.
    List<Light> schedule(List<Point> shops){
        var stops=new java.util.ArrayList<Stop>();
        for(Point shop:shops){
            double best=Double.POSITIVE_INFINITY,position=0;
            for(int i=0;i<SAMPLES;i++){
                var a=route[i];var b=route[i+1];
                double dx=b.x-a.x,dy=b.y-a.y;
                double f=unit(((shop.x-a.x)*dx+(shop.y-a.y)*dy)/Math.max(.001,dx*dx+dy*dy));
                double d=shop.distanceSq(a.x+f*dx,a.y+f*dy);
                if(d<best){best=d;position=(i+f)/SAMPLES;}
            }
            stops.add(new Stop(shop,position,best));
        }
        stops.sort(java.util.Comparator.comparingDouble(Stop::position).thenComparingDouble(Stop::distance));
        var ordered=new java.util.ArrayList<Light>();
        double previous=0;
        for(Stop stop:stops){
            double start=Math.max(START+TRAVEL*stop.position,previous+.009);
            ordered.add(new Light(stop.shop,start));
            previous=start;
        }
        // 밀집 구간은 간격을 압축해 야경이 완성되기 전에 마지막 가게까지 켠다.
        double next=.80, gap=Math.min(.006,.52/Math.max(1,ordered.size()));
        for(int i=ordered.size()-1;i>=0;i--){
            Light light=ordered.get(i);
            double start=Math.min(next,light.start);
            ordered.set(i,new Light(light.shop,start));
            next=start-gap;
        }
        lights=List.copyOf(ordered);
        return lights;
    }

    private void lightShops(Graphics2D g,double t){
        for(Light light:lights){
            double age=t-light.start;
            if(age<=0)break;
            Point p=light.shop;
            float rise=(float)smooth(age/.035);
            float pulse=rise*(float)(1-smooth((age-.035)/.085));
            WalkScene.shopLamp(g,p,true,rise,pulse);
        }
    }

    private static double unit(double v){return Math.max(0,Math.min(1,v));}
    private static double smooth(double v){double u=unit(v);return u*u*(3-2*u);}
    private Point2D.Double at(double u){
        double f=unit(u)*SAMPLES;
        int i=Math.min(SAMPLES-1,(int)f);
        var a=route[i];var b=route[i+1];
        return new Point2D.Double(a.x+(b.x-a.x)*(f-i),a.y+(b.y-a.y)*(f-i));
    }

    void paint(Graphics2D target,double t){
        if(t>=1)return;
        double dusk=1-smooth((t-START-TRAVEL)/.115);
        for(int i=0;i<pixels.length;i++){
            double age=t-arrival[i];
            double exposed=pathLight[i]*smooth(age/.075);
            int shade=(int)(249*dusk*(1-exposed));
            pixels[i]=(shade<<24)|0x03060e;
        }
        Graphics2D g=(Graphics2D)target.create();
        g.drawImage(veil,0,0,1000,1600,null);
        if(!solar)sendLight(g,t);
        if(skyField!=null)skyField.paint(g,t-START-TRAVEL);
        lightShops(g,t);
        if(stage==SpiritStage.GALAXY_GLOW) constellations(g,t,false);
        double fade=smooth(t/.13)*(1-smooth((t-.76)/.21));
        double u=unit((t-START)/TRAVEL);
        Point2D.Double p=at(u);
        g.setComposite(AlphaComposite.SrcOver.derive((float)fade));
        boolean galaxy=stage==SpiritStage.GALAXY || stage==SpiritStage.GALAXY_GLOW;
        boolean luminous=stage==SpiritStage.GALAXY_GLOW;
        if(stage==SpiritStage.GALAXY) galaxyTrail(g,p,u,t);
        if(luminous) softGalaxyTrail(g,u,t,fade);
        int strands=stage==SpiritStage.SUN_WAVE || galaxy?0:1;
        int samples=48;
        for(int k=0;k<strands;k++){
            Color c=color;
            for(int i=1;i<=samples;i++){
                double v=u-i*.004;
                if(v<0)break;
                var q=at(v);
                double a=1-i/(samples+1.);
                double angle=v*23+t*8+k*2*Math.PI/strands;
                double spread=10;
                double x=q.x+spread*Math.cos(angle),y=q.y+spread*Math.sin(angle);
                NeighborhoodMapPanel.glow(g,x,y,24,c,(float)(a*.32));
                if(stage==SpiritStage.CANDLE && i%5==0)
                    spark(g,x+28*Math.sin(i+t*14),y-35*(1-a),7*a,c);
            }
        }
        if(stage==SpiritStage.LANTERN) lanterns(g,t);
        if(stage==SpiritStage.MOON || luminous) stardust(g,t,luminous);
        if(stage==SpiritStage.MOON) moon(g,p,t);
        if(stage==SpiritStage.STAR || stage==SpiritStage.MOON || galaxy){
            int meteors=luminous?0:Math.min(13,lights.size());
            for(int i=0;i<meteors;i++){
                Light goal=lights.get(i*(lights.size()-1)/Math.max(1,meteors-1));
                double f=unit(1+(t-goal.start-.035)/.16);
                if(f<=0 || f>=1)continue;
                double x=goal.shop.x+(1-f)*140,y=goal.shop.y-(1-f)*287;
                g.setPaint(new GradientPaint((float)x,(float)y,Color.WHITE,(float)x+66,(float)y-135,new Color(120,207,255,0)));
                g.setStroke(new BasicStroke(5,1,1));g.draw(new Line2D.Double(x,y,x+66,y-135));
                spark(g,x,y,18*Math.sin(f*Math.PI),color);
            }
        }
        if(galaxy){
            milkyWay(g,p,t,luminous,false);
            fade=1-smooth((t-(luminous?.91:.85))/(luminous?.09:.14));
            g.setComposite(AlphaComposite.SrcOver.derive((float)(fade*smooth(t/.13))));
        }
        if(solar) sunrise(g,t,p);

        double size=158+17*Math.sin(t*13);
        double orbitFade=galaxy?smooth((t-START-TRAVEL)/.06):0;
        NeighborhoodMapPanel.glow(g,p.x,p.y,solar?93:166-62*orbitFade,color,
                solar?.54f:(float)(.82-.57*orbitFade));
        if(stage==SpiritStage.SUN_WAVE) sunGlint(g,p,t,u);

        SpiritImages.draw(g,stage,p.x-size/2,p.y-size/2,size,1);

        if(galaxy) milkyWay(g,p,t,luminous,true);
        if(stage==SpiritStage.GALAXY_GLOW) constellations(g,t,true);
        g.dispose();
    }

    // 등불은 정령 뒤에서 위로 떠오르며 서서히 꺼진다.
    private void lanterns(Graphics2D g,double t){
        for(int i=0;i<24;i++){
            double f=unit((t-.12-i*.024)/.29);
            if(f<=0 || f>=1)continue;
            var q=at(i/23.);
            double x=q.x+Math.sin(i*13+f)*180*f,y=q.y-235*f;
            double r=12*Math.sin(Math.PI*f);
            NeighborhoodMapPanel.glow(g,x,y,4*r,color,.55f);
            g.setColor(new Color(255,179,74));
            g.fill(new RoundRectangle2D.Double(x-r,y-1.3*r,r*2,r*2.6,r,r));
            g.setColor(new Color(255,247,189));
            g.fill(new Ellipse2D.Double(x-r*.5,y-r*.4,r,r*1.4));
        }
    }

    private void moon(Graphics2D g,Point2D.Double p,double t){
        double cx=p.x+114, cy=p.y-80+15*Math.sin(t*13);
        NeighborhoodMapPanel.glow(g,cx,cy,160,color,.58f);
        Area crescent=new Area(new Ellipse2D.Double(cx-76,cy-76,152,152));
        crescent.subtract(new Area(new Ellipse2D.Double(cx-41,cy-94,139,139)));
        g.setPaint(new GradientPaint((float)cx,(float)cy-76,Color.WHITE,(float)cx,(float)cy+76,new Color(255,220,147)));
        g.fill(crescent);
        for(int i=0;i<7;i++){
            double a=t*4+i*2.4,r=110+16*i;
            spark(g,p.x+r*Math.cos(a),p.y+r*.8*Math.sin(a),
                10+12*(.5+.5*Math.sin(i*5+t*19)),new Color(255,221,152));
        }
    }

    // 부드러운 빛을 미리 그려 놓고, 경로를 따라 겹쳐서 잔광을 만든다.
    private static BufferedImage trailGlow(Color tint){
        BufferedImage stamp=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=stamp.createGraphics();
        g.setPaint(new RadialGradientPaint(32,32,32,new float[]{0,.32f,.68f,1},
                new Color[]{tint,new Color(tint.getRed(),tint.getGreen(),255,155),
                    new Color(tint.getRed(),tint.getGreen(),255,38),new Color(0,0,255,0)}));
        g.fillRect(0,0,64,64);
        g.dispose();
        return stamp;
    }

    private static final Color[] TRAIL_COLORS={new Color(81,226,255),new Color(221,139,255)};
    private static final BufferedImage[] TRAIL_GLOW={trailGlow(TRAIL_COLORS[0]),trailGlow(TRAIL_COLORS[1])};

    private void softGalaxyTrail(Graphics2D target,double u,double t,double fade){
        double strength=fade*(1-smooth((t-START-TRAVEL)/.18));
        if(strength<=0)return;
        Graphics2D g=(Graphics2D)target.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for(int i=1;i<=64;i++){
            double f=i/64.,v=u-.432*f;
            if(v<=0)break;
            var q=at(v);
            var before=at(v-.009);
            var after=at(v+.009);
            double x=(before.x+2*q.x+after.x)/4,y=(before.y+2*q.y+after.y)/4;
            double alpha=strength*smooth(v/.035)*(1-smooth(f));
            double phase=v*23+t*8;
            double dx=78*f*Math.cos(phase),dy=78*f*Math.sin(phase);
            for(int k=0;k<2;k++){
                double sx=x+(k==0?dx:-dx),sy=y+(k==0?dy:-dy);
                g.setComposite(AlphaComposite.SrcOver.derive((float)(.25*alpha)));
                g.drawImage(TRAIL_GLOW[k],(int)Math.round(sx)-32,(int)Math.round(sy)-32,null);
                if(i%5==0){
                    g.setComposite(AlphaComposite.SrcOver.derive((float)alpha));
                    spark(g,sx,sy,9-6*f,i%15==0?new Color(255,215,141):TRAIL_COLORS[k]);
                }
            }
        }
        g.dispose();
    }

    // 점마다 광원을 만들지 않고 두 곡선에 각각 한 번씩 색을 입힌다.
    private void galaxyTrail(Graphics2D target,Point2D.Double head,double u,double t){
        double length=Math.min(u,.33);
        double fade=smooth(length/.07)*(1-smooth((t-START-TRAVEL)/.16));
        if(fade<=0)return;
        for(int k=0;k<2;k++){
            Graphics2D g=(Graphics2D)target.create();
            Color tint=k==0?new Color(114,221,255):new Color(199,164,255);
            Path2D path=new Path2D.Double();
            path.moveTo(head.x,head.y);
            double x=head.x,y=head.y;
            for(int i=1;i<=36;i++){
                double f=i/36., v=u-length*f;
                var q=at(v);
                double phase=v*23+t*8+k*Math.PI;
                double width=58*Math.sin(f*2.25)*smooth(length/.18);
                x=q.x+width*Math.cos(phase);
                y=q.y+width*Math.sin(phase);
                path.lineTo(x,y);
                if(i%8==4)spark(g,x,y,9*(1-f)*fade,tint);
            }
            Color clear=new Color(tint.getRed(),tint.getGreen(),tint.getBlue(),0);
            g.setPaint(new GradientPaint(head,tint,new Point2D.Double(x,y),clear));
            for(int layer=0;layer<3;layer++){
                float size=layer==0?29:layer==1?13:4;
                double opacity=layer==0?.11:layer==1?.24:.82;
                g.setComposite(AlphaComposite.SrcOver.derive((float)(fade*opacity)));
                g.setStroke(new BasicStroke(size,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.draw(path);
            }
            g.dispose();
        }
    }

    private void stardust(Graphics2D g,double t,boolean galaxy){
        int count=galaxy?48:38;
        for(int i=0;i<count;i++){
            double f=unit((t-.10-(i*37%101)*.005)/.36);
            if(f<=0 || f>=1)continue;
            double x=42+i*613%910,y=80+i*307%1450-80*f;
            if(galaxy){
                double a=i*2.4+t*3.7;
                double r=(100+i*131%710)*(1-smooth((t-.51)/.21));
                x=500+Math.cos(a)*r*.66;
                y=800+Math.sin(a)*r;
            }
            double size=(stage==SpiritStage.GALAXY_GLOW?5:i%4==0?18:8)*Math.sin(f*Math.PI);
            spark(g,x,y,size,i%3==0?new Color(255,210,140):color);
        }
    }

    private void sunrise(Graphics2D g,double t,Point2D.Double p){
        double elapsed=t-(START+TRAVEL);
        if(elapsed<=0)return;
        double blue=smooth(elapsed/.105)*(1-smooth((elapsed-.13)/.145));

        Graphics2D sky=(Graphics2D)g.create();
        sky.setComposite(AlphaComposite.SrcOver.derive((float)(blue*.68)));
        sky.setPaint(new LinearGradientPaint(0,0,0,1600,new float[]{0,.5f,.84f,1},
            new Color[]{new Color(31,137,255),new Color(103,201,255,215),
                new Color(255,234,176,151),new Color(255,171,91,55)}));
        sky.fillRect(0,0,1000,1600);
        sky.dispose();
        // 역에 도착한 뒤에만 짧게 펼치고, 길이는 유지한 채 밝기만 낮춘다.
        double spread=smooth(elapsed/.094);
        double intensity=spread*(1-smooth((elapsed-.094)/.13));
        if(intensity<=0)return;

        if(stage==SpiritStage.SUN_WAVE){
            fan(g,p,12,520*spread,.22,intensity);
        }else{
            fan(g,p,8,205*spread,.24,intensity*.72);
        }
    }

    private void fan(Graphics2D g,Point2D.Double p,int rays,double radius,double offset,double intensity){
        for(int i=0;i<rays;i++){
            double a=i*2*Math.PI/rays+offset, len=radius*(i%2==0?1:.68);
            Graphics2D ray=(Graphics2D)g.create();
            ray.translate(p.x,p.y);ray.rotate(a);
            ray.setPaint(new GradientPaint(0,0,new Color(255,250,199,(int)(42*intensity)),(float)len,0,new Color(255,219,142,0)));
            for(int k=1;k<=7;k++){
                double half=len*k*.017;
                Path2D wedge=new Path2D.Double();
                wedge.moveTo(0,0);wedge.lineTo(len,-half);wedge.lineTo(len,half);wedge.closePath();
                ray.fill(wedge);
            }
            ray.dispose();
        }
    }

    // 정령이 통과한 도로에만 따뜻한 반사광을 남긴다.
    private void sunGlint(Graphics2D target,Point2D.Double p,double t,double u){
        double strength=smooth(t/.15)*(1-smooth((t-START-TRAVEL)/.14));
        if(strength<=0)return;
        Graphics2D g=(Graphics2D)target.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float)strength));
        double length=Math.min(u,.17);
        if(length>0){
            Path2D road=new Path2D.Double();
            road.moveTo(p.x,p.y);
            Point2D.Double end=p;
            for(int i=1;i<=24;i++){
                end=at(u-length*i/24);
                road.lineTo(end.x,end.y);
            }
            g.setPaint(new GradientPaint(p,new Color(255,201,103,42),end,new Color(255,148,56,0)));
            for(int i=1;i<=8;i++){
                g.setStroke(new BasicStroke(i*12,1,1));
                g.draw(road);
            }
        }
        g.translate(p.x,p.y);
        double gleam=.5+.5*Math.cos(19*t);
        NeighborhoodMapPanel.glow(g,0,0,154,new Color(255,185,76),.46f);
        g.rotate(-.12);
        g.scale(1,.085);
        NeighborhoodMapPanel.glow(g,0,0,142+78*gleam,new Color(255,235,164),.82f);
        g.scale(1,.19);
        NeighborhoodMapPanel.glow(g,0,0,184+68*gleam,Color.WHITE,.92f);
        g.dispose();
    }

    // 불씨가 정령에서 가게로 이동한다.
    private void sendLight(Graphics2D g,double t){
        for(Light light:lights){
            double f=(t-light.start+.045)/.08;
            if(f<=0)break;
            if(f>=1)continue;
            var a=at((light.start-.045-START)/TRAVEL);
            Point b=light.shop;
            double x=a.x+(b.x-a.x)*f;
            double y=a.y+(b.y-a.y)*f-24*Math.sin(f*Math.PI);
            spark(g,x,y,9*Math.sin(f*Math.PI),color);
        }
    }

    // 점등된 가게만 순서대로 연결한다. 은하수가 펼쳐질 때 같은 길을 잠깐 다시 보여 준다.
    private void constellations(Graphics2D target,double t,boolean afterglow){
        double show=afterglow?smooth((t-.79)/.09)*(1-smooth((t-.91)/.09)):
                1-smooth((t-.64)/.09);
        if(show<=0 || lights.isEmpty())return;
        Graphics2D g=(Graphics2D)target.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float)show));
        for(int i=0;i<lights.size();i++){
            Light light=lights.get(i);
            double age=t-light.start;
            if(age<=0)break;
            Point p=light.shop;
            double rise=smooth(age/.035);
            // 가게가 가장 밝아지는 순간에 별이 완성된다. 먼 골목을 가로지르지 않는다.
            double strength=afterglow?.55:1-smooth((age-.035)/.105);
            if(strength<=0)continue;
            if(i>0 && i%4!=0){
                Point previous=lights.get(i-1).shop;
                if(previous.distanceSq(p)<=145*145){
                    g.setStroke(new BasicStroke(1.7f,1,1));
                    g.setColor(new Color(207,239,255,(int)(198*strength*rise)));
                    g.draw(new Line2D.Double(previous,p));
                }
            }
            spark(g,p.x,p.y,rise*strength*10,new Color(224,248,255));
        }
        g.dispose();
    }

    // 별의 자리는 고정하고 밝기와 반짝이는 주기만 별마다 다르게 한다.
    private static final class DeepSky {
        private record Star(double x,double y,double radius,double delay,double speed,double phase,Color tint){}
        private final Star[] stars=new Star[1050];
        private static final Color[] TINTS={new Color(174,206,255),new Color(238,245,255),
                new Color(199,186,255),new Color(255,225,174)};

        DeepSky(Point2D.Double station){
            var rng=new java.util.Random(562);
            double cx=station.x,cy=station.y+6;
            double far=Math.hypot(Math.max(cx,1000-cx),Math.max(cy,1600-cy));
            for(int i=0;i<stars.length;i++){
                double x=rng.nextDouble()*1000,y=rng.nextDouble()*1600;
                double distance=Math.hypot(x-cx,y-cy);
                double radius=i<64?6+8*rng.nextDouble():.9+2.5*Math.pow(rng.nextDouble(),3);
                stars[i]=new Star(x,y,radius,.123*distance/far+.024*rng.nextDouble(),
                        29+42*rng.nextDouble(),rng.nextDouble()*Math.PI*2,
                        TINTS[rng.nextInt(10)==0?3:rng.nextInt(3)]);
            }
        }

        void paint(Graphics2D target,double elapsed){
            if(elapsed<=0 || elapsed>=.32)return;
            Graphics2D g=(Graphics2D)target.create();
            double fade=1-smooth((elapsed-.225)/.095);
            g.setColor(new Color(3,7,29,(int)(85*smooth(elapsed/.16)*fade)));
            g.fillRect(0,0,1000,1600);
            for(Star star:stars){
                double age=elapsed-star.delay;
                if(age<=0)continue;
                double pulse=.5+.5*Math.sin(age*star.speed+star.phase);
                double shine=pulse*pulse;
                double alpha=smooth(age/.043)*fade*(.24+.76*shine);
                double r=star.radius*(.66+.34*shine);
                if(star.radius>5){
                    g.setComposite(AlphaComposite.SrcOver.derive((float)alpha));
                    spark(g,star.x,star.y,r,star.tint);
                }else{
                    g.setColor(new Color(star.tint.getRed(),star.tint.getGreen(),star.tint.getBlue(),(int)(255*alpha)));
                    g.fill(new Ellipse2D.Double(star.x-r,star.y-r,2*r,2*r));
                }
                if(star.radius>5)g.setComposite(AlphaComposite.SrcOver);
            }
            g.dispose();
        }
    }

    // 원반 위에 나선팔과 먼지 띠를 고정하고, 원반을 회전시킨 뒤 비스듬히 투영한다.
    private static class NightSky {
        static final BufferedImage BAND=makeBand();
        static BufferedImage makeBand(){
            BufferedImage image=new BufferedImage(512,512,BufferedImage.TYPE_INT_ARGB_PRE);
            var rng=new java.util.Random(1214);
            for(int y=0;y<512;y++)for(int x=0;x<512;x++){
                double r=Math.hypot(x-256,y-256)/250;
                if(r>=1)continue;
                double a=Math.atan2(y-256,x-256);
                double phase=2*a-10*Math.log(1+r*2)+.24*Math.sin(5*a+12*r);
                double arm=Math.pow(.5+.5*Math.cos(phase),5);
                double dust=Math.pow(.5+.5*Math.cos(phase-.8),12);
                double glow=(.19+1.06*arm)*(1-.96*dust)*(.69+.48*rng.nextDouble());
                double edge=(1-smooth((r-.69)/.31))*smooth((r-.13)/.24);
                double cool=smooth((r-.24)/.49);
                image.setRGB(x,y,((int)(255*unit(glow*edge))<<24)|
                        ((int)(255-110*cool)<<16)|((int)(212-37*cool)<<8)|(int)(164+91*cool));
            }
            Graphics2D g=image.createGraphics();
            for(int i=0;i<1800;i++){
                double r=68+166*rng.nextDouble();
                double a=5*Math.log(1+r/125)+(i%2)*Math.PI+rng.nextGaussian()*(i%4==0?1:.19);
                double x=256+r*Math.cos(a),y=256+r*Math.sin(a);
                g.setColor(new Color(225,233,255,45+rng.nextInt(161)));
                int d=i%7==0?3:2;
                g.fillRect((int)x,(int)y,d,d);
            }
            g.dispose();
            return image;
        }
    }

    private void milkyWay(Graphics2D target,Point2D.Double p,double t,boolean luminous,boolean front){
        double f=unit((t-START-TRAVEL)/.32);
        if(f<=0 || f>=1)return;
        double alpha=smooth(f/.17)*(1-smooth((f-.74)/.26));
        double radius=(luminous?193:165)*(.56+.44*smooth(f/.22));
        double turn=2*Math.PI*(1.25*f-.25*f*f);
        Graphics2D g=(Graphics2D)target.create();
        g.translate(p.x,p.y+6);
        g.rotate(-.23);
        g.setComposite(AlphaComposite.SrcOver.derive((float)alpha));
        if(!front)NeighborhoodMapPanel.glow(g,0,0,radius*.62,new Color(255,204,137),.72f);
        Graphics2D disk=(Graphics2D)g.create();
        disk.clipRect(-220,front?0:-120,440,120);
        if(front){
            Area visible=new Area(new Rectangle2D.Double(-220,0,440,120));
            visible.subtract(new Area(new Ellipse2D.Double(-39,-26,78,52)));
            disk.clip(visible);
        }
        disk.scale(radius/256,radius*.46/256);
        disk.rotate(turn);
        disk.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        disk.drawImage(band,-256,-256,null);
        disk.dispose();
        for(int i=0;i<(luminous?8:5);i++){
            double angle=turn+i*2.4;
            if((Math.sin(angle)>=0)!=front)continue;
            double r=radius*(.61+.34*(i*37%101)/100.);
            double size=(i%4==0?7:4)*(.8+.2*Math.cos(angle*3));
            spark(g,r*Math.cos(angle),r*.46*Math.sin(angle),size,
                    i%3==0?new Color(255,212,157):new Color(156,204,255));
        }
        g.dispose();
    }

    private static void spark(Graphics2D g,double x,double y,double r,Color c){
        NeighborhoodMapPanel.glow(g,x,y,r*2,c,.84f);
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(x-r*.18,y-r,r*.36,r*2));
        g.fill(new Ellipse2D.Double(x-r,y-r*.18,r*2,r*.36));
    }
}
