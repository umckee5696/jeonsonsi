import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

// 역 주변은 넓히고 학교 쪽은 큰길을 따라 단순화한 등굣길 약도.
final class WalkScene {
    private final Map<Restaurant,Point> shops = new LinkedHashMap<>();
    private final List<List<Point>> roads = new ArrayList<>();
    private final StreetSurface streets;
    private final MapStream stream=new MapStream(248,-.29,1000);
    private record Site(Point point, int size, MapObject item, int threshold) {}
    private final List<Site> sites = new ArrayList<>();
    private final List<Point> lamps = new ArrayList<>();
    final Point gate = new Point(490,1410), station = new Point(205,284);
    private static final BufferedImage terrain = load("terraces.png");
    private static final Color GOLD = new Color(255,192,99);
    private static final BufferedImage landmarks = load("landmarks.png"), local = load("local.png"), world = load("world.png"), garden = load("garden.png");
    private static BufferedImage load(String name) {
        try { return ImageIO.read(AppPath.file("map",name)); }
        catch (java.io.IOException e) { return null; }
    }

    Point at(Restaurant r) { return shops.get(r); }
    private Point project(int x, int y) {
        if (y<890) return new Point(655-(x-450), 875+(890-y)*7/10);
        // 역 근처의 도로와 가게에 같은 회전·확대 변환을 적용한다.
        double bend=Math.max(0, (1293-y)/403.0);
        return new Point((int)(590-1.32*(x-432)-.42*(y-1293)-81*bend),
                         (int)(360+.58*(x-432)-1.20*(y-1293)));
    }

    WalkScene(MapLayout layout, RestaurantList list) {
        List<Line2D> segments = new ArrayList<>();
        int mainSegments=0;
        for (MapLayout.Road road : layout.roads) {
            List<Point> path = new ArrayList<>();
            if (road.main) {
                path.addAll(List.of(gate,new Point(621,1410),new Point(642,1401),
                    new Point(650,1380),new Point(655,875)));
            }
            for (Point p : road.points) {
                if (!road.main || p.y>=890) {
                    Point mapped=project(p.x,p.y);
                    if(path.isEmpty() || !mapped.equals(path.get(path.size()-1))) path.add(mapped);
                }
            }
            if (road.main && !station.equals(path.get(path.size()-1))) path.add(station);
            roads.add(path);
            if(road.main) mainSegments=path.size()-1;
            for (int i=1;i<path.size();i++) segments.add(new Line2D.Double(path.get(i-1),path.get(i)));
        }
        List<Restaurant> order = new ArrayList<>(list.getAll());
        order.sort(Comparator.comparingInt(Restaurant::getMapY).thenComparing(Restaurant::getId));
        for (Restaurant r : order) {
            Point target = project(r.getMapX(),r.getMapY());
            Point best = null;
            double min = Double.MAX_VALUE;
            // 가까운 빈 필지를 먼저 찾는다. 좌표 원본과 방문 기록은 변경하지 않는다.
            for (int radius=0;radius<1600;radius+=6) {
                if (radius*radius>min) break;
                for (int dx=-radius;dx<=radius;dx+=6)
                    for(int dy=-radius;dy<=radius;dy+=Math.abs(dx)==radius?6:2*radius) {
                        Point p = new Point(target.x+dx,target.y+dy);
                        if (p.x<91 || p.x>912 || p.y<70 || p.y>1510 || p.distance(station)<98 || p.distance(gate)<108) continue;
                        if (Math.abs(stream.y(p.x)-p.y)<64) continue;
                        double cost = target.distanceSq(p);
                        if (cost>=min || occupied(p,56,52)) continue;
                        for (int j=0;j<segments.size();j++) {
                            int clearance=j<mainSegments ? 51:40;
                            if (segments.get(j).ptSegDistSq(p)<clearance*clearance) {
                                cost=Double.MAX_VALUE;
                                break;
                            }
                        }
                        if (cost<min) {min=cost;best=p;}
                    }
            }
            shops.put(r,Objects.requireNonNull(best));
        }
        streets=new StreetSurface(roads);
        planDistrict(segments);
        if (!roads.isEmpty()) {
            List<Point> main=roads.get(0);
            double gap=57;
            for(int j=1;j<main.size();j++) {
                Point a=main.get(j-1), b=main.get(j);
                double d=a.distance(b);
                while(gap<d) {
                    double side=lamps.size()%2==0?27:-27;
                    lamps.add(new Point((int)(a.x+((b.x-a.x)*gap-(b.y-a.y)*side)/d),
                                        (int)(a.y+((b.y-a.y)*gap+(b.x-a.x)*side)/d)));
                    gap+=88;
                }
                gap-=d;
            }
        }
    }

    // 큰 시설부터 자리를 정해 두어 단계가 올라가도 기존 건물이 이동하지 않는다.
    private void planDistrict(List<Line2D> segments) {
        Random rnd = new Random(1214);
        MapObject[] blocks={MapObject.HOUSE,MapObject.TREE,MapObject.VILLA,MapObject.BUS_STOP,
            MapObject.BOOKSHOP,MapObject.STORE,MapObject.PARK,MapObject.POPLAR,
            MapObject.APARTMENT,MapObject.APARTMENT,MapObject.BIKES,MapObject.SHADE_TREE,
            MapObject.THEATER,MapObject.BANK,MapObject.GYM,MapObject.SCULPTURE};
        for(int i=0;i<2400;i++){
            MapObject item=blocks[i%blocks.length];
            int need=switch(item){
                case HOUSE, VILLA, BUS_STOP, TREE -> 5;
                case BOOKSHOP, STORE, PARK -> 15;
                case POPLAR -> 20;
                case APARTMENT, BIKES, SHADE_TREE -> MapMilestone.LANTERNS.getNeed();
                default -> MapMilestone.PLAZA.getNeed();
            };
            int size=switch(item){
                case TREE, POPLAR, SHADE_TREE, BIKES -> 48;
                case APARTMENT, THEATER, BANK, GYM -> 110;
                default -> 77;
            };
            if(i<100 && size<100)continue;
            int r=size/2;
            Point p=new Point(70+rnd.nextInt(860),70+rnd.nextInt(1460));
            if (Math.abs(stream.y(p.x)-p.y)<r+36 || occupied(p,r+28,r+28)
                    || p.distance(station)<r+98 || p.distance(gate)<r+118) continue;
            if (p.distance(275,1010)<r+160 || p.distance(558,1140)<r+52 || p.distance(810,1160)<r+100
                    || p.distance(810,1340)<r+78 || p.distance(250,1390)<r+95) continue;
            if (segments.stream().anyMatch(line->line.ptSegDist(p)<r+33)) continue;
            if (sites.stream().anyMatch(site->site.point.distance(p)<r+site.size/2+5)) continue;
            if (sites.size()<3) {item=MapObject.VILLA;need=0;}
            sites.add(new Site(p,size,item,need));
        }
    }

    private boolean occupied(Point p,int w,int h) {
        for(Point q:shops.values()) if(Math.abs(q.x-p.x)<w && Math.abs(q.y-p.y)<h) return true;
        return false;
    }

    private final Map<Restaurant,ShopFront> fronts = new HashMap<>();
    private ShopFront front(Restaurant r) {
        return fronts.computeIfAbsent(r, ShopFront::pick);
    }

    private static void glow(Graphics2D g,double x,double y,double radius,float strength) {
        NeighborhoodMapPanel.glow(g,x,y,radius,GOLD,strength);
    }

    BufferedImage paint(Set<String> lit) {
        BufferedImage img=new BufferedImage(2000,3200,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=img.createGraphics();
        g.scale(2,2);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setPaint(new GradientPaint(0,0,new Color(16,22,31),550,1520,new Color(6,10,16)));
        g.fillRect(0,0,1000,1600);
        if(terrain!=null) g.drawImage(terrain,0,0,1000,1600,null);
        // 밤의 가장자리는 어둡게 두고 큰길 주변의 지면은 밝게 남긴다.
        g.setPaint(new RadialGradientPaint(517,760,975,new float[]{0,.68f,1},
                new Color[]{new Color(6,13,24,12),new Color(6,13,24,32),new Color(4,9,17,126)}));
        g.fillRect(0,0,1000,1600);
        int n=lit.size();
        stream.draw(g,n);
        streets.draw(g,n);
        for(Site site:sites) {
            if(n<site.threshold) continue;
            Point p=site.point;
            int w=site.size;
            g.setColor(new Color(3,10,18,106));
            g.fillOval(p.x-w/2-3,p.y+w/5,w,w/4);
            if(n>=15 && w>60)glow(g,p.x,p.y+w*.35,w*.57,.26f);
            site.item.draw(g,p.x,p.y,w);
        }
        if(n>=5 && !occupied(new Point(558,1140),76,76))
            MapObject.BUS_STOP.draw(g,558,1140,94);
        if(n>=15){
            if(!occupied(new Point(250,1390),123,123)) MapObject.LIBRARY.draw(g,250,1390,190);
            if(!occupied(new Point(810,1160),128,110)) MapObject.FIELD.draw(g,810,1160,198);
            if(!occupied(new Point(181,1113),85,85)) MapObject.PARK.draw(g,181,1113,118);
        }
        if(MapMilestone.LANTERNS.reached(n)){
            for(int x:new int[]{133,335,507}){
                glow(g,x,stream.y(x)+26,42,.36f);
            }
            for(int x:new int[]{76,580}){
                MapObject.BRIDGE.draw(g,x,stream.y(x),76);
                glow(g,x,stream.y(x),49,.42f);
            }
            if(!occupied(new Point(810,1340),103,103)) MapObject.FOUNTAIN.draw(g,810,1340,150);
            if(!occupied(new Point(362,1126),75,75)) MapObject.STAIRS.draw(g,362,1126,90);
        }
        if(MapMilestone.PLAZA.reached(n) && !occupied(new Point(275,975),145,123)){
            g.setPaint(new GradientPaint(275,989,new Color(100,115,127),275,1092,new Color(39,54,67)));
            g.fillOval(151,990,248,100);
            g.setStroke(new BasicStroke(1.6f));
            for(int inset=4;inset<43;inset+=8){
                g.setColor(inset==12?new Color(246,198,126,166):new Color(18,32,48,110));
                g.drawOval(151+inset*2,990+inset,248-inset*4,100-inset*2);
            }
            ornament(g,2,275,946,224);
            MapObject.SCULPTURE.draw(g,275,1043,65);
            MapObject.LAMP.draw(g,197,1020,49);
            MapObject.LAMP.draw(g,353,1020,49);
        }
        g.setColor(new Color(3,8,16,40));g.fillRect(0,0,1000,1600);
        entrance(g,gate,true);
        entrance(g,station,false);
        if(n>=5) for(Point p:lamps){
            if(p.distance(gate)<112 || p.distance(station)<100) continue;
            int x=p.x,y=p.y;
            glow(g,x,y-19,38,.45f);
            MapObject.LAMP.draw(g,x,y-15,38);
            if(n>=10) MapObject.FLOWERS.draw(g,x,y,32);
            if(n>=15 && !occupied(p,48,28)){
                MapObject.BENCH.draw(g,x+19,y-7,39);
            }
        }
        if(MapMilestone.PLAZA.reached(n)){
            for(Point p:List.of(gate,station))glow(g,p.x,p.y,155,.26f);
            for(Point p:lamps)glow(g,p.x,p.y,65,.36f);
        }
        if(n>=80)glow(g,275,1050,180,.20f);
        g.dispose();return img;
    }

    private void entrance(Graphics2D g,Point p,boolean campus){
        int x=p.x,y=p.y;
        glow(g,x,y,90,.25f);
        if(landmarks!=null){
            int half=landmarks.getWidth()/2, u=campus?0:half, r=campus?106:90;
            g.drawImage(landmarks,x-r,y-r,x+r,y+r,u,0,u+half,landmarks.getHeight(),null);
            return;
        }
        g.setColor(new Color(17,24,34));
        g.fillRoundRect(x-63,y-22,126,57,12,12);
        for(int i=-1;i<=1;i+=2){
            g.setColor(new Color(159,166,173));
            g.fillRect(x+48*i-7,y-30,14,57);
            g.setColor(new Color(235,220,181));
            g.fillRect(x+48*i-8,y-30,16,5);
        }
        g.setColor(campus?new Color(101,120,143):new Color(63,146,201));
        g.fillRoundRect(x-62,y-43,124,23,5,5);
        g.setColor(new Color(255,232,181));
        g.fillRect(x-42,y-20,84,4);
        if(!campus){
            for(int i=0;i<5;i++)g.fillRect(x-23-i*2,y+i*5,46+i*4,2);
            g.setFont(new Font("SansSerif",Font.BOLD,19));g.drawString("2",x-6,y-24);
        }
    }

    private void ornament(Graphics2D g,int index,int x,int y,int size) {
        if (garden==null) return;
        int a=index%3*512,b=index/3*512;
        g.drawImage(garden,x-size/2,y-size/2,x+size/2,y+size/2,a,b,a+512,b+512,null);
    }

    // 전체 보기 기준 배율을 사용해 창 크기가 달라도 같은 단계에서 전환한다.
    static double detailAt(double zoom) {
        double f=Math.max(0,Math.min(1,(zoom-1.25)/2.75));
        return 1-(1-f)*(1-f);
    }

    // 좌표가 같은 가게는 확대하거나 다시 방문해도 같은 등 모양을 유지한다.
    static void shopLamp(Graphics2D g,Point p,boolean on,double opacity,double pulse){
        int seed=Integer.rotateLeft(p.x*73856093,11) ^ (p.y*19349663);
        int kind=Math.floorMod(seed,100);
        int warmth=(seed>>>8)%19;
        if(on) glow(g,p.x,p.y,24+10*pulse,(float)(opacity*(.58+.22*pulse)));
        g.setColor(on?new Color(255,210+warmth+(int)(25*pulse),119+warmth*2+(int)(70*pulse),(int)(255*opacity)):
                new Color(139,154,174,(int)(135*opacity)));
        double r=on?7+2*pulse:5;
        if(kind<40){
            g.fill(new Ellipse2D.Double(p.x-r,p.y-r,2*r,2*r));
        }else if(kind<75){
            g.fill(new RoundRectangle2D.Double(p.x-.82*r,p.y-1.2*r,1.64*r,2.4*r,3,3));
            g.setColor(new Color(255,252,216,(int)((on?185:0)*opacity)));
            g.fill(new Rectangle2D.Double(p.x-.39*r,p.y-.8*r,.55*r,1.6*r));
        }else{
            g.fill(new Rectangle2D.Double(p.x-1.55*r,p.y-.63*r,1.75*r,1.26*r));
            g.fill(new Rectangle2D.Double(p.x+.5*r,p.y-.63*r,r,1.26*r));
        }
    }

    void details(Graphics2D g,Set<String> lit,double zoom) {
        double detail=detailAt(zoom);
        for (Restaurant r:shops.keySet()) {
            Point p=at(r);
            if(!g.hitClip(p.x-60,p.y-60,120,120)) continue;
            boolean on=lit.contains(r.getId());
            if(detail<1) shopLamp(g,p,on,1-detail,0);
            if(detail>0){
                Graphics2D layer=(Graphics2D)g.create();
                layer.translate(p.x,p.y);
                layer.scale(.4+.6*detail,.4+.6*detail);
                layer.translate(-p.x,-p.y);
                layer.setComposite(AlphaComposite.SrcOver.derive((float)detail));
                house(layer,r,on);
                layer.dispose();
            }
        }
    }

    SpiritEffect reveal(SpiritStage stage,Set<String> lit){
        SpiritEffect effect=reveal(stage);
        if(stage==SpiritStage.SUN_WAVE) effect.reflectOn(this,lit.size());
        effect.schedule(shops.keySet().stream().filter(r->lit.contains(r.getId())).map(this::at).toList());
        return effect;
    }

    SpiritEffect reveal(SpiritStage stage){
        return new SpiritEffect(stage, roads.isEmpty()?List.of(gate,station):roads.get(0));
    }

    private void house(Graphics2D g,Restaurant r,boolean on) {
        Point p=at(r);int x=p.x,y=p.y;
        ShopFront style = front(r);
        BufferedImage sheet = style.cell < 12 ? local : world;
        g.setColor(new Color(5,12,20,120));g.fillOval(x-28,y+12,57,15);
        g.setColor(new Color(156,170,183,75));g.fillRoundRect(x-25,y+18,50,6,5,5);
        if(on)glow(g,x,y+6,47,.63f);
        if(sheet!=null){
            Composite old=g.getComposite();
            if(!on)g.setComposite(AlphaComposite.SrcOver.derive(.78f*((AlphaComposite)old).getAlpha()));
            style.draw(g,sheet,x,y,on);
            g.setComposite(old);
        }else{
            g.setColor(new Color(220,164,135));g.fillRoundRect(x-20,y-16,40,33,5,5);
        }
        if(on){
            glow(g,x-10,y+7,22,.45f);
            glow(g,x,y+22,27,.63f);
        }
    }

    // 정령과 가까운 시설만 반응한다. 지도 단계에서 아직 보이지 않는 시설은 건너뛴다.
    void reflectSun(Graphics2D target,Point2D.Double sun,double time,int count,double alpha){
        Graphics2D g=(Graphics2D)target.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float)alpha));
        stream.sunlight(g,sun,time,count);
        for(Site site:sites){
            if(site.threshold>count)continue;
            boolean tree;
            switch(site.item){
                case TREE,POPLAR,SHADE_TREE -> tree=true;
                case HOUSE,VILLA,STORE,BOOKSHOP,APARTMENT,THEATER,BANK,GYM -> tree=false;
                default -> {continue;}
            }
            Point p=site.point;
            double dx=p.x-sun.x,dy=p.y-sun.y;
            double dist=Math.hypot(dx,dy);
            if(dist>=270)continue;
            double power=(1+Math.cos(Math.PI*dist/270))*.5;
            double w=site.size;
            Graphics2D shadow=(Graphics2D)g.create();
            shadow.translate(p.x,p.y+w*.31);
            shadow.rotate(Math.atan2(dy*.55,dx));
            double len=w*Math.min(.88,dist/175);
            shadow.setPaint(new GradientPaint(0,0,new Color(1,6,16,(int)(185*power)),
                    (float)(len+1),0,new Color(1,6,16,0)));
            shadow.fill(new Ellipse2D.Double(-w*.09,-w*.14,len+w*.09,w*.28));
            shadow.dispose();
            if(tree)continue;
            double x=p.x-w*.16*Math.tanh(dx/70),y=p.y+w*.085;
            double shine=power*(.6+.4*Math.cos(time*12+p.x));
            glow(g,x,y,w*.33,(float)(shine*.88));
            g.setColor(new Color(255,246,195,(int)(225*shine)));
            g.fill(new RoundRectangle2D.Double(x-w*.07,y-w*.055,w*.14,w*.11,3,3));
        }
        g.dispose();
    }

    void water(Graphics2D g,Set<String> lit,double time){
        stream.ripple(g,time,lit.size());
    }

    void animate(Graphics2D g,Set<String> lit,double t,double zoom){
        animate(g,lit,t,zoom,lit.size());
    }

    void animate(Graphics2D g,Set<String> lit,double t,double zoom,int n){

        for(Restaurant r:shops.keySet()) if(lit.contains(r.getId())){
            Point p=at(r);
            double phase=t+p.x;
            glow(g,p.x-5*detailAt(zoom),p.y+6*detailAt(zoom),18,.24f+.09f*(float)Math.sin(phase*2));
            int chimney=front(r).chimney;
            if(zoom>=4 && chimney>=0) {
                for(int j=0;j<3;j++){
                    double f=(phase*.34+j/3.)%1, d=3+8*f;
                    g.setColor(new Color(255,238,235,(int)(94*(1-f))));
                    g.fill(new Ellipse2D.Double(p.x-28+chimney*56.0/362+Math.sin(phase+f*3)*4,p.y-28-23*f,d,d));
                }
            }
        }
        if(n>=5)for(Point p:lamps)if(p.distance(gate)>=112 && p.distance(station)>=100)glow(g,p.x,p.y-26,23,.3f+.12f*(float)Math.sin(2*t+p.y));
    }
}
