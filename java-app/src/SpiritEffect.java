import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;

// 지도 위에 올리는 어둠과 빛의 막. 방문 기록이나 지도 단계에는 접근하지 않는다.
final class SpiritEffect {
    private static final int W=250,H=400, SAMPLES=100;
    // 반투명 막을 확대할 때 매번 색상에 알파를 곱하지 않도록 미리 계산한다.
    private static final int[] SHADES=new int[256];
    static {
        for(int a=0;a<256;a++)SHADES[a]=(a<<24)|(((3*a+127)/255)<<16)
                |(((6*a+127)/255)<<8)|((14*a+127)/255);
    }
    private final BufferedImage veil=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB_PRE);
    private final int[] pixels=((DataBufferInt)veil.getRaster().getDataBuffer()).getData();
    private final float[] pathLight=new float[W*H];
    private final boolean solar;
    private WalkScene noonScene;
    private int visibleCount;
    private boolean festival;

    void enableFestival(){ festival=true; }

    void reflectOn(WalkScene scene,int count){
        noonScene=scene;
        visibleCount=count;
    }
    private final CompletableFuture<BufferedImage> band;
    private final DeepSky skyField;
    private final float[] arrival=new float[W*H];
    private final Point2D.Double[] route=new Point2D.Double[SAMPLES+1];
    private static final double START=.14, TRAVEL=.54;
    private record Stop(Point shop,double position,double distance) {}
    record Light(Point shop,double start) {}
    private List<Light> lights=List.of();
    private record Pane(Rectangle bounds,Light light){}
    private final List<Pane> windows = new ArrayList<>();

    void scheduleWindows(List<Rectangle> panes){
        windows.clear();
        // 불이 켜지는 시각은 경로순, 빛을 겹쳐 그리는 순서는 정지 화면의 창문 순서다.
        List<Point> centers = new ArrayList<>();
        for (Rectangle pane : panes) {
            centers.add(new Point(pane.x + pane.width / 2, pane.y + pane.height / 2));
        }
        Map<Point, Light> byCenter = new HashMap<>();
        for (Light light : schedule(centers)) {
            byCenter.put(light.shop, light);
        }
        for (int i = 0; i < panes.size(); i++) {
            windows.add(new Pane(panes.get(i), byCenter.get(centers.get(i))));
        }
    }
    private final SpiritStage stage;
    private final Color color;

    private static Color lightColor(SpiritStage stage) {
        switch (stage) {
            case CANDLE: return new Color(255,146,65);
            case LANTERN: return new Color(255,198,113);
            case STAR: return new Color(153,222,255);
            case MOON: return new Color(198,217,255);
            case SUN:
            case SUN_WAVE: return new Color(255,213,110);
            case GALAXY: return new Color(183,164,255);
            case GALAXY_GLOW: return new Color(114,221,255);
            default: throw new IllegalArgumentException(stage.name());
        }
    }

    SpiritEffect(SpiritStage stage,List<Point> road) {
        this.stage=stage;
        band=(stage==SpiritStage.GALAXY || stage==SpiritStage.GALAXY_GLOW)
                ?CompletableFuture.supplyAsync(()->NightSky.BAND):null;
        solar=stage==SpiritStage.SUN || stage==SpiritStage.SUN_WAVE;
        color = lightColor(stage);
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
        if (stage == SpiritStage.GALAXY || stage == SpiritStage.GALAXY_GLOW) {
            skyField = new DeepSky(route[SAMPLES], stage == SpiritStage.GALAXY_GLOW);
        } else {
            skyField = null;
        }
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
        List<Stop> stops = new ArrayList<>();
        for(Point shop:shops){
            double best=Double.POSITIVE_INFINITY,position=0;
            for(int i=0;i<SAMPLES;i++){
                Point2D.Double a = route[i];
                Point2D.Double b = route[i + 1];
                double dx=b.x-a.x,dy=b.y-a.y;
                double f=unit(((shop.x-a.x)*dx+(shop.y-a.y)*dy)/Math.max(.001,dx*dx+dy*dy));
                double d=shop.distanceSq(a.x+f*dx,a.y+f*dy);
                if(d<best){best=d;position=(i+f)/SAMPLES;}
            }
            stops.add(new Stop(shop,position,best));
        }
        stops.sort((a, b) -> {
            int order = Double.compare(a.position, b.position);
            if (order != 0) return order;
            return Double.compare(a.distance, b.distance);
        });
        List<Light> ordered = new ArrayList<>();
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
        for(Pane pane:windows){
            double age=t-pane.light.start;
            if(age<=0)continue;
            Point p=pane.light.shop;
            float rise=(float)smooth(age/.035);
            float pulse=rise*(float)(1-smooth((age-.035)/.085));
            ShopBlock.light(g,pane.bounds,rise,pulse);
            if(stage==SpiritStage.SUN_WAVE && age<.085){
                double f=smooth(age/.085);
                double shine=Math.sin(Math.PI*f);
                NeighborhoodMapPanel.glow(g,p.x,p.y-5,30,new Color(255,195,91),(float)(.44*shine));
                spark(g,p.x-8+16*f,p.y-7,11*shine,new Color(255,247,197));
            }
        }
    }

    private static double unit(double v){return Math.max(0,Math.min(1,v));}
    private static double smooth(double v){double u=unit(v);return u*u*(3-2*u);}
    private Point2D.Double at(double u){
        double f=unit(u)*SAMPLES;
        int i=Math.min(SAMPLES-1,(int)f);
        Point2D.Double a = route[i];
        Point2D.Double b = route[i + 1];
        return new Point2D.Double(a.x+(b.x-a.x)*(f-i),a.y+(b.y-a.y)*(f-i));
    }

    private static final int FRAMES=68;
    private FinaleFrames frames;

    // 마지막 1.12초의 별빛과 햇살은 작업 스레드가 준비한다. 화면에 쓰던 이미지는
    // 다음 장을 선택한 뒤에만 돌려줘서 그리는 도중에 덮어쓰지 않는다.
    private final class FinaleFrames {
        private static final int CAPACITY=10;
        private record Frame(int index,BufferedImage image){}
        private final ArrayBlockingQueue<BufferedImage> free=new ArrayBlockingQueue<>(CAPACITY);
        private final ArrayBlockingQueue<Frame> ready=new ArrayBlockingQueue<>(CAPACITY);
        private final int width,height;
        private final Thread worker;
        private volatile int requested;
        private Frame shown;

        FinaleFrames(int width){
            this.width=width;
            height=(int)Math.round(width*1.6);
            worker=new Thread(() -> produce(),"spirit-finale");
            worker.setDaemon(true);
            worker.start();
        }

        private void produce(){
            try{
                int allocated=0;
                for(int i=1;i<=FRAMES && !Thread.currentThread().isInterrupted();i++){
                    BufferedImage image;
                    if(allocated<CAPACITY){
                        image=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB_PRE);
                        allocated++;
                    }else image=free.take();
                    i=Math.max(i,requested);
                    Graphics2D g=image.createGraphics();
                    g.setComposite(AlphaComposite.Clear);
                    g.fillRect(0,0,width,height);
                    g.setComposite(AlphaComposite.SrcOver);
                    g.scale(width/1000.,height/1600.);
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                    double elapsed=.32*i/FRAMES;
                    if(solar){
                        g.setComposite(AlphaComposite.SrcOver.derive((float)spiritOpacity(START+TRAVEL+elapsed)));
                        sunrise(g,elapsed,route[SAMPLES]);
                    }else skyField.render(g,elapsed);
                    g.dispose();
                    ready.add(new Frame(i,image));
                }
            }catch(InterruptedException cancelled){
                Thread.currentThread().interrupt();
            }
        }

        BufferedImage at(int index){
            requested=index;
            Frame next;
            while((next=ready.peek())!=null && next.index<=index){
                if(shown!=null)free.add(shown.image);
                shown=ready.remove();
            }
            return shown==null?null:shown.image;
        }
    }

    void prepareFinale(double scale){
        if(!solar && stage!=SpiritStage.GALAXY_GLOW)return;
        int width=Math.max(300,Math.min(750,(int)Math.round(1000*scale)));
        if(frames!=null && frames.width==width)return;
        stopFinale();
        frames=new FinaleFrames(width);
    }

    void stopFinale(){
        if(frames!=null)frames.worker.interrupt();
        frames=null;
    }

    private void paintFinale(Graphics2D target,double elapsed){
        if(elapsed<=0 || elapsed>=.32)return;
        if(frames==null){
            if(solar)sunrise(target,elapsed,route[SAMPLES]);
            else skyField.render(target,elapsed);
            return;
        }
        // 화면 스레드에서 1,050개 별을 다시 그리거나 작업 스레드를 기다리지 않는다.
        BufferedImage frame=frames.at(Math.max(1,(int)Math.round(elapsed*FRAMES/.32)));
        if(frame==null)return;
        Graphics2D layer=(Graphics2D)target.create();
        layer.setComposite(AlphaComposite.SrcOver);
        if(Math.abs(layer.getTransform().getScaleX()*1000-frame.getWidth())<1)
            layer.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        layer.drawImage(frame,0,0,1000,1600,null);
        layer.dispose();
    }

    // 정령이 지나간 길에 번지는 빛. 가게 표식보다 먼저 그려 점등 순서와 밝기를 유지한다.
    private void festivalLight(Graphics2D g,double t){
        double travel=(t-START)/TRAVEL;
        for(int i=0;i<6;i++){
            double u=travel-.04*i;
            if(u<=0 || u>=1)continue;
            Point2D.Double p=at(u);
            double strength=smooth(u/.12)*smooth((1-u)/.14)*(1-i/6.);
            NeighborhoodMapPanel.glow(g,p.x,p.y,103+9*i,new Color(255,173,96),.21f*(float)strength);
        }
        // 역에 도착하면 성북천 쪽으로 잔광이 부드럽게 퍼졌다가 가라앉는다.
        double end=unit((t-START-TRAVEL)/.32);
        if(end>0){
            float pulse=(float)Math.pow(Math.sin(Math.PI*end),2);
            NeighborhoodMapPanel.glow(g,MapStream.MARU_X,MapStream.MARU_Y,142+236*smooth(end),
                    new Color(255,182,128),.32f*pulse);
        }
    }

    private static double spiritOpacity(double t){
        return smooth(t/.13)*(1-smooth((t-.76)/.21));
    }

    void paint(Graphics2D target,double t){
        if(t>=1)return;
        double dusk=1-smooth((t-START-TRAVEL)/.115);
        Graphics2D g=(Graphics2D)target.create();
        if(dusk>0){
            for(int i=0;i<pixels.length;i++){
                double age=t-arrival[i];
                double exposed=pathLight[i]*smooth(age/.075);
                int shade=(int)(249*dusk*(1-exposed));
                pixels[i]=SHADES[shade];
            }
            g.drawImage(veil,0,0,1000,1600,null);
            if(stage==SpiritStage.GALAXY) nightStars(g,t);
        }
        if(!solar)sendLight(g,t);
        if(skyField!=null)paintFinale(g,t-START-TRAVEL);
        if(stage==SpiritStage.SUN_WAVE && noonScene!=null){
            double alpha=smooth(t/.13)*(1-smooth((t-START-TRAVEL-.11)/.16));
            if(alpha>0) noonScene.reflectSun(g,at((t-START)/TRAVEL),t*3.5,visibleCount,alpha);
        }
        if(festival) festivalLight(g,t);
        lightShops(g,t);
        if(stage==SpiritStage.GALAXY_GLOW) constellations(g,t,false);
        double fade=spiritOpacity(t);
        double u=unit((t-START)/TRAVEL);
        Point2D.Double p=at(u);
        g.setComposite(AlphaComposite.SrcOver.derive((float)fade));
        boolean galaxy=stage==SpiritStage.GALAXY || stage==SpiritStage.GALAXY_GLOW;
        boolean luminous=stage==SpiritStage.GALAXY_GLOW;
        if(stage==SpiritStage.GALAXY) galaxyTrail(g,p,u,t);
        if(luminous) softGalaxyTrail(g,u,t,fade);
        boolean ribbon=solar || stage==SpiritStage.MOON;
        if(solar) sunlightTrail(g,t);
        else if(ribbon) moonTrail(g,t);
        int strands=ribbon || galaxy?0:1;
        int samples=48;
        for(int k=0;k<strands;k++){
            Color c=color;
            for(int i=1;i<=samples;i++){
                double v=u-i*.004;
                if(v<0)break;
                Point2D.Double q = at(v);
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
        if(stage==SpiritStage.STAR) routeStars(g,t);
        if(luminous) galaxyDust(g,t);
        if(stage==SpiritStage.MOON) moon(g,p,t);
        if(galaxy){
            milkyWay(g,p,t,luminous,false);
            fade=1-smooth((t-(luminous?.91:.85))/(luminous?.09:.14));
            g.setComposite(AlphaComposite.SrcOver.derive((float)(fade*smooth(t/.13))));
        }
        if(solar)paintFinale(g,t-START-TRAVEL);

        double size=158+17*Math.sin(t*13);
        double orbitFade=galaxy?smooth((t-START-TRAVEL)/.06):0;
        NeighborhoodMapPanel.glow(g,p.x,p.y,solar?93:166-62*orbitFade,color,
                solar?.54f:(float)(.82-.57*orbitFade));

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
            Point2D.Double q = at(i/23.);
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
        double elapsed=t-START-TRAVEL;
        if(elapsed<=0)return;
        double rise=smooth(elapsed/.065);
        g=(Graphics2D)g.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float)(rise*(1-smooth((elapsed-.16)/.13)))));
        double cx=p.x+114,cy=p.y-80+24*(1-rise);
        NeighborhoodMapPanel.glow(g,cx,cy,160,color,.58f);
        Area crescent=new Area(new Ellipse2D.Double(cx-76,cy-76,152,152));
        crescent.subtract(new Area(new Ellipse2D.Double(cx-41,cy-94,139,139)));
        g.setPaint(new GradientPaint((float)cx,(float)cy-76,Color.WHITE,(float)cx,(float)cy+76,new Color(255,220,147)));
        g.fill(crescent);
        // 도착 후 별무리는 초승달과 별개로 정령을 중심으로 돈다.
        for(int i=0;i<17;i++){
            double f=smooth((elapsed-.042-.006*(i%9))/.062);
            if(f<=0)continue;
            double a=i*2.4+elapsed*4;
            double r=(110+((i*37)%76))*(.84+.16*f);
            double size=(i%4==0?19:9)*f*(.83+.17*Math.sin(t*44+i*2));
            spark(g,p.x+r*Math.cos(a),p.y+.81*r*Math.sin(a),size,
                    i%4==0?new Color(255,225,154):new Color(204,221,255));
        }
        g.dispose();
    }

    // 길의 접선에 수직인 방향으로 빛의 결을 펼친다. 도착하면 남은 꼬리도 정령 쪽으로 걷힌다.
    private void sunlightTrail(Graphics2D g,double t){
        boolean noon=stage==SpiritStage.SUN_WAVE;
        double duration=noon?.155:.125;
        double elapsed=t-START;
        if(elapsed<=0 || elapsed>=TRAVEL+duration)return;
        Color amber=new Color(255,155,46), ivory=new Color(255,240,165);
        for(int i=0;i<=56;i++){
            double age=i/56.;
            double v=(elapsed-duration*age)/TRAVEL;
            if(v<0)break;
            if(v>1)continue;
            Point2D.Double p = at(v);
            double intensity=(1-smooth(age))*smooth(v/.045);
            double width=(noon?58:45)*(1-.47*age);
            NeighborhoodMapPanel.glow(g,p.x,p.y,width,amber,(float)(intensity*.16));
            NeighborhoodMapPanel.glow(g,p.x,p.y,width*.42,ivory,(float)(intensity*.32));
        }
    }

    private void moonTrail(Graphics2D g,double t){
        double duration=.108;
        double travel=t-START;
        if(travel<=0 || travel>=TRAVEL+duration)return;
        double head=unit(travel/TRAVEL);
        double length=Math.min(head,(TRAVEL+duration-travel)/TRAVEL);
        length=Math.min(length,duration/TRAVEL);
        double fade=smooth(length/.10);
        Color halo=new Color(141,167,255);
        Color[] colors={new Color(206,243,255),new Color(209,191,255)};
        int strands=colors.length;
        int steps=84;
        double[] x=new double[steps+1],y=new double[steps+1],nx=new double[steps+1],ny=new double[steps+1];
        for(int i=0;i<=steps;i++){
            double f=i/(double)steps,v=head-length*f;
            Point2D.Double p = at(v);
            Point2D.Double a = at(v-.024);
            Point2D.Double b = at(v+.024);
            double d=Math.max(1,a.distance(b));
            nx[i]=(a.y-b.y)/d;
            ny[i]=(b.x-a.x)/d;
            x[i]=(a.x+4*p.x+b.x)/6;
            y[i]=(a.y+4*p.y+b.y)/6;
            if(i%2==0)NeighborhoodMapPanel.glow(g,x[i],y[i],42*(1-.5*f),halo,
                    (float)(fade*(1-smooth(f))*.30));
        }
        for(int k=strands-1;k>=0;k--){
            Path2D ribbon=new Path2D.Double();
            Path2D filament=new Path2D.Double();
            for(int j=0;j<=2*steps;j++){
                int i=j<=steps?j:2*steps-j;
                double f=i/(double)steps;
                double envelope=Math.sin(Math.PI*f);
                double phase=7*f-t*17;
                double drift=32*envelope*Math.sin(phase+k*Math.PI);
                double width=(1-f)*fade*5;
                double gleam=.5+.5*Math.cos(11*f+t*28+k*2);
                double edge=drift+(j<=steps?1:-1)*width*(.6+.7*gleam);
                double core=drift+(j<=steps?1:-1)*width*(.12+.28*gleam);
                if(j==0){
                    ribbon.moveTo(x[i]+nx[i]*edge,y[i]+ny[i]*edge);
                    filament.moveTo(x[i]+nx[i]*core,y[i]+ny[i]*core);
                }else{
                    ribbon.lineTo(x[i]+nx[i]*edge,y[i]+ny[i]*edge);
                    filament.lineTo(x[i]+nx[i]*core,y[i]+ny[i]*core);
                }
            }
            Color c=colors[k];
            g.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),(int)(170*fade)));
            g.fill(ribbon);
            g.setColor(new Color(255,255,245,(int)(225*fade)));
            g.fill(filament);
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
            Point2D.Double q = at(v);
            Point2D.Double before = at(v-.009);
            Point2D.Double after = at(v+.009);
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
                Point2D.Double q = at(v);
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

    // 별빛은 정령이 지나간 길을 따라 피었다가 사라진다. 가게 수와 무관하다.
    private void routeStars(Graphics2D g,double t){
        for(int i=0;i<32;i++){
            double position=(i+.28*Math.sin(i*2.4))/31;
            double age=(t-START-TRAVEL*position)/.145;
            if(age<=0 || age>=1)continue;
            Point2D.Double point = at(position);
            double side=(i%2==0?1:-1)*(14+19*Math.sin(i*1.7));
            double x=point.x+side*smooth(age*2);
            double y=point.y-18*age;
            double size=(i%3==0?18:10)*Math.sin(Math.PI*age);
            spark(g,x,y,size,i%3==0?new Color(255,224,153):color);
        }
        for(Light light:lights){
            double age=(t-light.start)/.095;
            if(age<=0)break;
            if(age<1)spark(g,light.shop.x,light.shop.y-6,15*Math.sin(Math.PI*age),color);
        }
    }

    // 일반 은하는 별의 위치를 고정하고, 길이 밝혀진 자리부터 별을 지운다.
    private void nightStars(Graphics2D g,double t){
        double rise=smooth(t/.13);
        for(int i=0;i<145;i++){
            int x=10+(i*613+i*i*7)%980;
            int y=12+(i*937+i*i*11)%1576;
            double darkness=(pixels[(y/4)*W+x/4]>>>24)/255.;
            double twinkle=.5+.5*Math.sin(i*2.39+t*(11+i%14));
            double light=rise*darkness*darkness*(.24+.76*twinkle);
            if(light<.035)continue;
            if(i%9==0){
                g.setComposite(AlphaComposite.SrcOver.derive((float)(light*.82)));
                spark(g,x,y,6+5*twinkle,color);
                g.setComposite(AlphaComposite.SrcOver);
            }else{
                double radius=1.4+1.5*twinkle;
                g.setColor(new Color(215,222,255,(int)(210*light)));
                g.fill(new Ellipse2D.Double(x-radius,y-radius,2*radius,2*radius));
            }
        }
    }

    private void galaxyDust(Graphics2D g,double t){
        for(int i=0;i<48;i++){
            double f=unit((t-.10-(i*37%101)*.005)/.36);
            if(f<=0 || f>=1)continue;
            double a=i*2.4+t*3.7;
            double r=(100+i*131%710)*(1-smooth((t-.51)/.21));
            double x=500+Math.cos(a)*r*.66,y=800+Math.sin(a)*r;
            spark(g,x,y,5*Math.sin(f*Math.PI),i%3==0?new Color(255,210,140):color);
        }
    }

    private void sunrise(Graphics2D g,double elapsed,Point2D.Double p){
        if(elapsed<=0 || elapsed>=.275)return;
        double blue=smooth(elapsed/.105)*(1-smooth((elapsed-.13)/.145));

        Graphics2D sky=(Graphics2D)g.create();
        sky.setComposite(AlphaComposite.SrcOver.derive((float)(blue*.68)));
        if(stage==SpiritStage.SUN_WAVE){
            // 정령에서 가장 먼 모서리까지 하늘빛이 부드럽게 번진다.
            double edge=Math.hypot(Math.max(p.x,1000-p.x),Math.max(p.y,1600-p.y));
            float radius=(float)(110+edge*1.55*smooth(elapsed/.11));
            sky.setPaint(new RadialGradientPaint(p,radius,new float[]{0,.15f,.55f,.8f,1},
                new Color[]{new Color(255,236,177),new Color(114,211,255),
                    new Color(60,168,255,225),new Color(99,185,255,155),new Color(99,185,255,0)}));
        }else{
            sky.setPaint(new LinearGradientPaint(0,0,0,1600,new float[]{0,.5f,.84f,1},
                new Color[]{new Color(31,137,255),new Color(103,201,255,215),
                    new Color(255,234,176,151),new Color(255,171,91,55)}));
        }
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

    // 불씨가 정령에서 가게로 이동한다.
    private void sendLight(Graphics2D g,double t){
        for(Light light:lights){
            double f=(t-light.start+.045)/.08;
            if(f<=0)break;
            if(f>=1)continue;
            Point2D.Double a = at((light.start-.045-START)/TRAVEL);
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

    // 두 은하 모두 정령에서 별이 퍼지고, 빛나는 은하만 화면 전체에 별이 남는다.
    private static final class DeepSky {
        private record Star(double x,double y,double radius,double delay,double speed,double phase,Color tint){}
        private final Star[] stars;
        private final boolean wide;
        private final double cx,cy,far;
        private static final Color[] TINTS={new Color(174,206,255),new Color(238,245,255),
                new Color(199,186,255),new Color(255,225,174)};

        DeepSky(Point2D.Double station,boolean wide){
            this.wide=wide;
            stars=new Star[wide?1050:16];
            int rays=wide?64:stars.length;
            Random rng = new Random(562);
            cx=station.x; cy=station.y;
            far=wide?Math.hypot(Math.max(cx,1000-cx),Math.max(cy,1600-cy)):212;
            for(int i=0;i<stars.length;i++){
                double x=rng.nextDouble()*1000,y=rng.nextDouble()*1600;
                // 역이 좌상단에 있으므로 화면 면적 대신 방향을 균등하게 나눈다.
                if(i<rays){
                    double angle=2*Math.PI*(i+.15+.7*rng.nextDouble())/rays;
                    double dx=Math.cos(angle),dy=Math.sin(angle);
                    double edge=Math.min((dx>0?1000-cx:-cx)/dx,(dy>0?1600-cy:-cy)/dy);
                    double reach=wide?edge*(.44+.5*rng.nextDouble()):Math.min(edge*.92,132+80*rng.nextDouble());
                    x=cx+dx*reach;
                    y=cy+dy*reach;
                }
                double distance=Math.hypot(x-cx,y-cy);
                double radius=i<rays?6+(wide?8:4)*rng.nextDouble():.9+2.5*Math.pow(rng.nextDouble(),3);
                stars[i]=new Star(x,y,radius,.123*distance/far+.024*rng.nextDouble(),
                        29+42*rng.nextDouble(),rng.nextDouble()*Math.PI*2,
                        TINTS[rng.nextInt(10)==0?3:rng.nextInt(3)]);
            }
        }

        void render(Graphics2D target,double elapsed){
            if(elapsed<=0 || elapsed>=.32)return;
            Graphics2D g=(Graphics2D)target.create();
            double fade=1-smooth((elapsed-.225)/.095);
            double spread=1-Math.pow(1-unit(elapsed/.19),2);
            double bloom=smooth(elapsed/.066)*(1-smooth((elapsed-.10)/.19));
            if(!wide){
                NeighborhoodMapPanel.glow(g,cx,cy,85+168*spread,new Color(189,195,255),(float)(.47*bloom));
            }else{
                NeighborhoodMapPanel.glow(g,cx,cy,125+far*1.32*spread,new Color(162,195,255),(float)(.46*bloom));
                NeighborhoodMapPanel.glow(g,cx,cy,310+180*spread,new Color(255,242,218),(float)(.52*bloom));
            }
            for(Star star:stars){
                boolean moving=star.radius>5;
                double age=elapsed-(moving?.018*star.phase/(2*Math.PI):star.delay);
                if(age<=0)continue;
                double pulse=.5+.5*Math.sin(age*star.speed+star.phase);
                double shine=pulse*pulse;
                double alpha=smooth(age/.043)*fade*(.24+.76*shine);
                double r=star.radius*(.66+.34*shine);
                if(moving){
                    double f=unit(age/(.105+.63*star.delay));
                    double travel=1-Math.pow(1-f,2);
                    double dx=star.x-cx,dy=star.y-cy;
                    double x=cx+dx*travel,y=cy+dy*travel;
                    double tail=(wide?.085:0)*Math.sin(Math.PI*f);
                    g.setComposite(AlphaComposite.SrcOver.derive((float)(fade*smooth(age/.025)
                            *(.82+.18*shine)*(1-smooth((f-.7)/.3)) + alpha*smooth((f-.7)/.3))));
                    if(tail>0){
                        g.setPaint(new GradientPaint((float)x,(float)y,star.tint,
                                (float)(x-dx*tail),(float)(y-dy*tail),new Color(175,194,255,0)));
                        g.setStroke(new BasicStroke(2.2f,1,1));
                        g.draw(new Line2D.Double(x,y,x-dx*tail,y-dy*tail));
                    }
                    spark(g,x,y,r*(1+.45*Math.sin(Math.PI*f)),star.tint);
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
            Random rng = new Random(1214);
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
        disk.drawImage(band.join(),-256,-256,null);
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
