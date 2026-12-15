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
    private final List<ShopBlock> blocks;
    private final Map<Restaurant,ShopBlock> blockOf=new HashMap<>();
    private final Map<Restaurant,Rectangle> windows=new LinkedHashMap<>();
    private final MapStream stream=new MapStream();
    private record Site(Point point, int size, MapObject item, int threshold) {}
    private final List<Site> sites = new ArrayList<>();
    private final List<Point> lamps = new ArrayList<>();
    final Point gate = new Point(490,1410), station = new Point(205,284);
    private static final MapTerrain terrain = new MapTerrain(load("terraces.png"));
    private static final Color GOLD = new Color(255,192,99);
    private static final BufferedImage landmarks = load("landmarks.png"), local = load("local.png"), world = load("world.png");
    private static BufferedImage load(String name) {
        try { return ImageIO.read(AppPath.file("map",name)); }
        catch (java.io.IOException e) { return null; }
    }

    int streamY(int x){return stream.y(x);}
    Point at(Restaurant r) { return shops.get(r); }
    private Point project(int x, int y) {
        if (y<890) return new Point(655-(x-450), 875+(890-y)*7/10);
        // 역 근처의 도로와 가게에 같은 회전·확대 변환을 적용한다.
        double bend=Math.max(0, (1293-y)/403.0);
        return new Point((int)(590-1.32*(x-432)-.42*(y-1293)-81*bend),
                         (int)(360+.58*(x-432)-1.20*(y-1293)));
    }

    // 역 주변의 하천 양안은 길과 물길이 구분되도록 간격을 넓혀 그린다.
    // 삼선교로10길 구간은 도보 경로의 굴곡을 살리고, 예제 지도에는 같은 구간의 대표 지점을 사용한다.
    private void planRoads(MapLayout layout){
        List<Point> main=new ArrayList<>(List.of(gate,new Point(621,1410),new Point(651,1385),
                new Point(650,1270),new Point(619,1120),new Point(620,1018),new Point(655,875)));
        for(MapLayout.Road road:layout.roads){
            if(!road.main)continue;
            for(Point p:road.points){
                if(p.y<890 || p.y>1150)continue;
                Point q=project(p.x,p.y);
                if(q.x>=600 && q.x<=680 && q.y<main.get(main.size()-1).y)main.add(q);
            }
        }
        if(main.get(main.size()-1).y>800)main.addAll(List.of(new Point(637,737),new Point(622,592)));
        MapStream.Bridge bridge=MapStream.MAIN;
        main.addAll(List.of(new Point(613,537),bridge.south(),bridge.north(),
                new Point(496,356),new Point(437,383),new Point(393,383),
                new Point(349,363),new Point(270,301),station));
        roads.add(main);
        // 아래 구간은 가게와 장식을 배치할 때만 비워 둔다. 배경 위에 별도 길을 덧그리지 않는다.
        roads.add(List.of(new Point(-26,494),new Point(148,525),new Point(338,563),
                new Point(435,567),new Point(520,537),bridge.south()));
        roads.add(List.of(new Point(338,563),new Point(307,631),new Point(228,692),
                new Point(204,757),new Point(224,809),new Point(270,841)));
        roads.add(List.of(new Point(1030,27),new Point(912,103),new Point(952,267),
                new Point(890,328),new Point(765,361),new Point(696,410),bridge.south()));
    }

    WalkScene(MapLayout layout, RestaurantList list) {
        planRoads(layout);
        List<Line2D> segments = new ArrayList<>();
        int mainSegments=roads.get(0).size()-1;
        for(List<Point> path:roads){
            for (int i=1;i<path.size();i++) segments.add(new Line2D.Double(path.get(i-1),path.get(i)));
        }
        List<Restaurant> order = new ArrayList<>(list.getAll());
        order.sort((a, b) -> {
            int byY = Integer.compare(a.getMapY(), b.getMapY());
            if (byY != 0) return byY;
            return a.getId().compareTo(b.getId());
        });
        for (Restaurant r : order) {
            Point target = project(r.getMapX(),r.getMapY());
            boolean schoolSide=stream.originalSchoolSide(target);
            Point best = null;
            double min = Double.MAX_VALUE;
            // 가까운 빈 필지를 먼저 찾는다. 좌표 원본과 방문 기록은 변경하지 않는다.
            for (int radius=0;radius<1600;radius+=6) {
                if (radius*radius>min) break;
                for (int dx=-radius;dx<=radius;dx+=6)
                    for(int dy=-radius;dy<=radius;dy+=Math.abs(dx)==radius?6:2*radius) {
                        Point p = new Point(target.x+dx,target.y+dy);
                        if (p.x<91 || p.x>912 || p.y<70 || p.y>1510 || p.distance(station)<98 || p.distance(gate)<108) continue;
                        if ((p.y>=stream.y(p.x))!=schoolSide || stream.near(p,32)) continue;
                        double cost = target.distanceSq(p);
                        if (cost>=min || occupied(p,56,52)) continue;
                        for (int j=0;j<segments.size();j++) {
                            int clearance=j<mainSegments ? 51:37;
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
        blocks=ShopBlock.group(shops,segments.subList(0,mainSegments));
        for(ShopBlock block:blocks){
            for(int i=0;i<block.members().size();i++){
                Restaurant r=block.members().get(i);
                blockOf.put(r,block);
                windows.put(r,block.window(i));
            }
        }
        streets=new StreetSurface(roads.get(0));
        planDistrict(segments);
        // 첫 방문 전에도 산책로와 역 주변의 계절을 볼 수 있게 한다.
        pathGrove(50,244,62,MapObject.TREE);
        pathGrove(493,50,70,MapObject.SHADE_TREE);
        pathGrove(175,844,66,MapObject.SHADE_TREE);
        pathGrove(46,956,80,MapObject.POPLAR);
        pathGrove(376,1186,63,MapObject.TREE);
        pathGrove(948,1100,68,MapObject.POPLAR);
        pathGrove(936,1440,64,MapObject.TREE);
        if (!roads.isEmpty()) {
            List<Point> main=roads.get(0);
            double gap=57;
            for(int j=1;j<main.size();j++) {
                Point a=main.get(j-1), b=main.get(j);
                double d=a.distance(b);
                while(gap<d) {
                    double side=lamps.size()%2==0?-27:27;
                    Point lamp=new Point((int)(a.x+((b.x-a.x)*gap-(b.y-a.y)*side)/d),
                                         (int)(a.y+((b.y-a.y)*gap+(b.x-a.x)*side)/d));
                    if(lamp.distance(gate)>=112 && lamp.distance(station)>=100 &&
                            !stream.near(lamp,12)) lamps.add(lamp);
                    gap+=88;
                }
                gap-=d;
            }
        }
    }

    private static int firstVisibleAt(MapObject item) {
        switch (item) {
            case HOUSE:
            case VILLA:
            case TREE: return 5;
            case BOOKSHOP:
            case STORE:
            case PARK:
            case BUS_STOP: return 15;
            case POPLAR: return 20;
            case APARTMENT:
            case BIKES:
            case SHADE_TREE: return MapMilestone.LANTERNS.getNeed();
            default: return MapMilestone.PLAZA.getNeed();
        }
    }

    private static int siteSize(MapObject item) {
        switch (item) {
            case TREE:
            case POPLAR:
            case SHADE_TREE:
            case BIKES: return 48;
            case APARTMENT:
            case THEATER:
            case BANK:
            case GYM: return 110;
            default: return 77;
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
            int need = firstVisibleAt(item);
            int size = siteSize(item);
            if(i<100 && size<100)continue;
            int r=size/2;
            Point p=new Point(70+rnd.nextInt(860),70+rnd.nextInt(1460));
            if (stream.near(p,r) || occupied(p,r+28,r+28)
                    || p.distance(station)<r+98 || p.distance(gate)<r+118) continue;
            if (p.distance(275,1010)<r+160 || p.distance(526,1108)<r+52 || p.distance(810,1160)<r+100
                    || p.distance(810,1340)<r+78 || p.distance(250,1390)<r+95) continue;
            // 정문에서 오르는 돌계단은 나무와 시설이 가리지 않게 비워 둔다.
            if(Math.abs(p.x-275)<r+55 && Math.abs(p.y-1220)<r+60)continue;
            if (overlapsRoadOrSite(p, r, segments)) continue;
            if (sites.size()<3) {item=MapObject.VILLA;need=0;}
            sites.add(new Site(p,size,item,need));
        }
    }

    private boolean overlapsRoadOrSite(Point p, int radius, List<Line2D> segments) {
        for (Line2D road : segments) {
            if (road.ptSegDist(p) < radius + 33) return true;
        }
        for (Site site : sites) {
            if (site.point.distance(p) < radius + site.size / 2 + 5) return true;
        }
        return false;
    }

    private void pathGrove(int x,int y,int size,MapObject tree){
        Point p=new Point(x,y);
        int radius=size/2;
        if(occupied(p,size+24,radius+30) || stream.near(p,radius))return;
        for(Site site:sites)if(p.distance(site.point)<radius+site.size/2)return;
        sites.add(new Site(p,size,tree,0));
    }

    private boolean occupied(Point p,int w,int h) {
        for(Point q:shops.values()) if(Math.abs(q.x-p.x)<w && Math.abs(q.y-p.y)<h) return true;
        return false;
    }

    private final Map<Restaurant,ShopFront> fronts = new HashMap<>();
    private ShopFront front(Restaurant r) {
        return fronts.computeIfAbsent(r, shop -> ShopFront.pick(shop));
    }

    private static void glow(Graphics2D g,double x,double y,double radius,float strength) {
        NeighborhoodMapPanel.glow(g,x,y,radius,GOLD,strength);
    }

    BufferedImage paint(Set<String> lit,MapSeason season) {
        return paintRegion(lit,season,2,new Rectangle(0,0,2000,3200));
    }

    // 확대 지도 전체를 만들지 않고 출력 픽셀 기준으로 지정한 구역만 원본에서 그린다.
    BufferedImage paintRegion(Set<String> lit,MapSeason season,double density,Rectangle pixels) {
        BufferedImage img=new BufferedImage(pixels.width,pixels.height,BufferedImage.TYPE_INT_RGB);
        paintGround(img,lit,season,density,pixels,null);
        return img;
    }

    // 이동 전후 화면에 모두 보이는 부분은 복사하고 새로 드러난 가장자리만 그린다.
    void paintGround(BufferedImage img,Set<String> lit,MapSeason season,double density,
                     Rectangle pixels,Rectangle previous) {
        Graphics2D g=img.createGraphics();
        if(previous!=null && previous.intersects(pixels)){
            int dx=previous.x-pixels.x, dy=previous.y-pixels.y;
            g.copyArea(0,0,img.getWidth(),img.getHeight(),dx,dy);
            Area exposed=new Area(new Rectangle(img.getWidth(),img.getHeight()));
            exposed.subtract(new Area(new Rectangle(dx,dy,img.getWidth(),img.getHeight())));
            g.clip(exposed);
        }
        g.translate(-pixels.x,-pixels.y);
        g.scale(density,density);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setPaint(new GradientPaint(0,0,new Color(16,22,31),550,1520,new Color(6,10,16)));
        g.fillRect(0,0,1000,1600);
        terrain.draw(g,density);
        // 상가 주변은 해 질 녘의 푸른빛을 남기고 외곽만 살짝 어둡게 한다.
        g.setPaint(new RadialGradientPaint(517,615,1040,new float[]{0,.66f,1},
                new Color[]{new Color(134,155,215,46),new Color(107,134,198,29),new Color(18,32,58,60)}));
        g.fillRect(0,0,1000,1600);
        int n=lit.size();
        stream.draw(g,n);
        streets.draw(g,n);
        stream.landmarks(g,n,season);
        boolean festival=MapMilestone.FESTIVAL.reached(n);
        if(festival){
            MapFestival.illuminate(g);
            stream.festival(g);
        }
        for(Site site:sites) {
            if(n<site.threshold) continue;
            Point p=site.point;
            int w=site.size;
            if(site.item==MapObject.TREE || site.item==MapObject.SHADE_TREE || site.item==MapObject.POPLAR){
                season.grove(g,site.item,p.x,p.y,w);
                continue;
            }
            Graphics2D shadow=(Graphics2D)g.create();
            shadow.translate(p.x,p.y+w*.34);
            shadow.scale(1,.26);
            NeighborhoodMapPanel.glow(shadow,0,0,w*.58,new Color(1,6,13),.78f);
            shadow.dispose();
            if(n>=15 && w>60)glow(g,p.x,p.y+w*.35,w*.57,.26f);
            season.decoration(g,site.item,p.x,p.y,w);
        }
        if(MapMilestone.CAMPUS.reached(n)){
            campusLights(g);
            if(!occupied(new Point(526,1108),76,76)) MapObject.BUS_STOP.draw(g,526,1108,94);
        }
        if(MapMilestone.LANTERNS.reached(n)){
            if(!occupied(new Point(810,1340),103,103)){
                NeighborhoodMapPanel.glow(g,810,1340,122,new Color(74,213,238),.54f);
                season.decoration(g,MapObject.FOUNTAIN,810,1340,150);
            }
            if(!occupied(new Point(362,1126),75,75)) MapObject.STAIRS.draw(g,362,1126,90);
        }
        boolean plaza=MapMilestone.PLAZA.reached(n) && !occupied(new Point(275,975),145,123);
        if(plaza) castlePlaza(g,season,festival);
        if(MapMilestone.CAMPUS.reached(n) && !occupied(new Point(181,1113),85,85)){
            if(season.hasSnow())season.decoration(g,MapObject.PARK,171,1117,78);
            else season.decoration(g,MapObject.PARK,181,1113,118);
        }
        if(festival) festivalGarden(g,plaza,season);
        entrance(g,gate,true);
        entrance(g,station,false);
        // 분수마루는 역보다 앞에 있다. 트리의 왼쪽 가지가 입구 뒤에 가려지지 않게 한다.
        if(season.hasSnow())stream.winterMaru(g);
        if(festival)MapFestival.lights(g);
        if(MapMilestone.STREET_LIGHTS.reached(n)) for(Point p:lamps){
            int x=p.x,y=p.y;
            // 가로등 아래의 넓은 빛과 등 주변의 밝은 부분을 나눠 그린다.
            glow(g,x,y,62,.29f);
            glow(g,x,y-22,35,.54f);
            MapObject.LAMP.draw(g,x,y-15,38);
        }
        // 벤치와 화단은 차도 밖의 작은 공터에 둔다.
        if(n>=10){
            roadside(g,season,MapObject.FLOWERS,575,1446,49);
            roadside(g,season,MapObject.FLOWERS,721,1211,52);
            roadside(g,season,MapObject.SHRUB,558,1148,46);
            roadside(g,season,MapObject.PLANTER,707,1035,44);
        }
        if(n>=15){
            roadside(g,season,MapObject.MAILBOX,580,1360,40);
            roadside(g,season,MapObject.BENCH,572,1186,54);
            roadside(g,season,MapObject.BENCH,346,504,36);
        }
        if(n>=25){
            roadside(g,season,MapObject.BIKE_SIGN,712,1314,35);
            roadside(g,season,MapObject.SHRUB,558,917,44);
        }
        if(MapMilestone.PLAZA.reached(n)){
            for(Point p:List.of(gate,station))glow(g,p.x,p.y,155,.26f);
            for(Point p:lamps)glow(g,p.x,p.y,61,.17f);
        }
        g.dispose();
    }

    private void campusLights(Graphics2D g){
        if(!occupied(new Point(250,1390),123,123)){
            glow(g,279,1397,195,.42f);
            for(int x:new int[]{208,340}){
                glow(g,x,1294,82,.53f);
                MapObject.LAMP.draw(g,x,1284,54);
            }
            MapObject.LIBRARY.draw(g,250,1390,190);
            glow(g,250,1432,79,.47f);
        }
        if(!occupied(new Point(275,1210),86,78)){
            // 위쪽 계단참에서 정문 쪽으로 퍼지는 낮은 조명
            glow(g,274,1217,101,.32f);
            for(int x:new int[]{228,320}){
                glow(g,x,1170,49,.53f);
                MapObject.LAMP.draw(g,x,1164,44);
            }
        }
        if(!occupied(new Point(810,1160),128,110)){
            glow(g,810,1194,144,.38f);
            MapObject.HALL.draw(g,810,1160,188);
            glow(g,810,1211,55,.42f);
        }
    }

    private void roadside(Graphics2D g,MapSeason season,MapObject item,int x,int y,int size){
        if(!occupied(new Point(x,y),size/2+32,size/2+30))season.decoration(g,item,x,y,size);
    }

    // 바닥 조명부터 깔고, 뒤쪽 수목과 성곽을 앞쪽 조형물·가로등이 가리도록 한다.
    private void castlePlaza(Graphics2D g,MapSeason season,boolean festival){
        g.setPaint(new GradientPaint(275,989,new Color(100,115,127),275,1092,new Color(39,54,67)));
        g.fillOval(151,990,248,100);
        g.setStroke(new BasicStroke(1.6f));
        for(int inset=4;inset<43;inset+=8){
            g.setColor(inset==12?new Color(246,198,126,166):new Color(18,32,48,110));
            g.drawOval(151+inset*2,990+inset,248-inset*4,100-inset*2);
        }
        if(festival){
            NeighborhoodMapPanel.glow(g,271,1002,176,season.hasSnow()?GOLD:new Color(255,148,119),.35f);
            for(int width:new int[]{13,5,2}){
                g.setColor(new Color(255,209,143,width==2?218:50));
                g.setStroke(new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(154,987,242,102,200,140,Arc2D.OPEN));
            }
            season.ornament(g,0,157,967,102);
            season.ornament(g,0,386,966,85);
        }
        season.ornament(g,2,275,946,224);
        if(festival){
            if(season.hasSnow()){
                WinterTrees.FIRS.draw(g,143,1062,76);
                // 돌과 소나무를 오른쪽 숲 아래 한 무리로 둔다.
                g.setColor(new Color(7,16,31,86));
                g.fillOval(368,1047,55,11);
                season.ornament(g,1,395,1027,66);
            }else{
                season.ornament(g,5,130,1038,74);
                MapObject.PLANTER.draw(g,208,1064,50);
                MapObject.FLOWERS.draw(g,341,1064,57);
            }
        }
        MapObject.LAMP.draw(g,197,1020,49);
        MapObject.LAMP.draw(g,353,1020,49);
        MapObject.SCULPTURE.draw(g,275,1043,65);
    }

    // 축제 장식은 가게 점등과 별개로 바탕에 한 번만 그린다.
    private void festivalGarden(Graphics2D g,boolean plaza,MapSeason season){
        // 광장 자리에 가게가 있는 약도에서는 학교 앞 빈터에 분수 정원을 만든다.
        if(!plaza && !occupied(new Point(235,1448),106,106)){
            NeighborhoodMapPanel.glow(g,235,1448,167,new Color(255,172,128),.45f);
            season.ornament(g,4,235,1448,150);
            if(!occupied(new Point(176,1349),78,78))season.ornament(g,0,176,1349,95);
            if(!occupied(new Point(346,1406),68,68))season.ornament(g,5,346,1406,72);
        }
        else if(!occupied(new Point(364,1402),87,87))season.ornament(g,0,364,1402,113);
        if(!season.hasSnow() && !occupied(new Point(163,1164),78,76))season.ornament(g,0,163,1164,83);
        if(!occupied(new Point(806,940),86,87))season.ornament(g,1,806,940,107);
        if(!occupied(new Point(863,1271),78,76))season.ornament(g,0,863,1271,90);
        if(!occupied(new Point(265,760),81,80))season.ornament(g,3,265,760,82);
        if(!occupied(new Point(818,664),77,77))season.ornament(g,1,818,664,90);
        if(!occupied(new Point(807,1342),103,104))
            NeighborhoodMapPanel.glow(g,807,1342,105,new Color(106,219,245),.39f);
        glow(g,gate.x,gate.y-32,127,.34f);
        glow(g,station.x,station.y-22,116,.31f);
        roadside(g,season,MapObject.GAZEBO,420,521,57);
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

    // 전체 보기 기준 배율을 사용해 창 크기가 달라도 같은 단계에서 전환한다.
    static double detailAt(double zoom) {
        double f=Math.max(0,Math.min(1,(zoom-1.35)/1.1));
        return f*f*(3-2*f);
    }

    List<ShopBlock> blocks(){return blocks;}

    static boolean grouped(double zoom){return detailAt(zoom)<.5;}

    // 작은 개별 건물도 서로 겹치지 않는 간격부터 펼친다.
    private static double spread(double zoom){return .2+.8*detailAt(zoom);}

    // 화면의 건물, 선택 표시와 마우스 판정이 같은 좌표를 사용한다.
    Point position(Restaurant r,double zoom){
        Point center=blockOf.get(r).center(),p=at(r);
        if(grouped(zoom))return center;
        double detail=spread(zoom);
        if(detail>=1)return p;
        return new Point((int)Math.round(center.x+(p.x-center.x)*detail),
                         (int)Math.round(center.y+(p.y-center.y)*detail));
    }

    private static void shopShadow(Graphics2D g,int x,int y){
        g.setColor(new Color(10,20,40,90));
        g.fillOval(x-26,y+12,52,12);
    }

    private void overview(Graphics2D target,ShopBlock block,Set<String> lit){
        Point p=block.center();
        Graphics2D g=(Graphics2D)target.create();
        g.translate(p.x,p.y);
        g.scale(block.scale(),block.scale());
        shopShadow(g,0,0);
        ShopFront front=front(block.members().get(0));
        BufferedImage sheet=front.cell<12?local:world;
        if(sheet!=null){
            front.draw(g,sheet,0,0,false);
        }else{
            g.setColor(new Color(74,83,102));
            g.fillRoundRect(-24,-15,48,36,6,6);
        }
        g.dispose();
        for(Restaurant r:block.members())if(lit.contains(r.getId()))
            ShopBlock.light(target,windows.get(r),1,0);
    }

    void details(Graphics2D g,Set<String> lit,double zoom) {
        if(grouped(zoom)){
            for(ShopBlock block:blocks){
                Point p=block.center();
                if(g.hitClip(p.x-60,p.y-60,120,120))overview(g,block,lit);
            }
            return;
        }
        double size=spread(zoom);
        for(Restaurant r:shops.keySet()){
            Point p=at(r),shown=position(r,zoom);
            if(!g.hitClip(shown.x-60,shown.y-60,120,120))continue;
            Graphics2D layer=(Graphics2D)g.create();
            layer.translate(shown.x,shown.y);
            layer.scale(size,size);
            layer.translate(-p.x,-p.y);
            house(layer,r,lit.contains(r.getId()));
            layer.dispose();
        }
    }

    SpiritEffect reveal(SpiritStage stage,Set<String> lit){
        SpiritEffect effect=reveal(stage);
        if(MapMilestone.FESTIVAL.reached(lit.size())) effect.enableFestival();
        if(stage==SpiritStage.SUN_WAVE) effect.reflectOn(this,lit.size());
        List<Rectangle> litWindows = new ArrayList<>();
        for (Restaurant shop : windows.keySet()) {
            if (lit.contains(shop.getId())) litWindows.add(windows.get(shop));
        }
        effect.scheduleWindows(litWindows);
        return effect;
    }

    SpiritEffect reveal(SpiritStage stage){
        return new SpiritEffect(stage, roads.isEmpty()?List.of(gate,station):roads.get(0));
    }

    private void house(Graphics2D g,Restaurant r,boolean on) {
        Point p=at(r);int x=p.x,y=p.y;
        ShopFront style = front(r);
        BufferedImage sheet = style.cell < 12 ? local : world;
        shopShadow(g,x,y);
        g.setColor(new Color(156,170,183,75));g.fillRoundRect(x-25,y+18,50,6,5,5);
        if(on)glow(g,x,y+6,47,.63f);
        if(sheet!=null){
            style.draw(g,sheet,x,y,on);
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
            switch (site.item) {
                case TREE:
                case POPLAR:
                case SHADE_TREE:
                    tree = true;
                    break;
                case HOUSE:
                case VILLA:
                case STORE:
                case BOOKSHOP:
                case APARTMENT:
                case THEATER:
                case BANK:
                case GYM:
                    tree = false;
                    break;
                default:
                    continue;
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
            Point p=position(r,zoom);
            double phase=t+at(r).x;
            if(grouped(zoom)){
                Rectangle w=windows.get(r);
                glow(g,w.getCenterX(),w.getCenterY(),15,.12f+.06f*(float)Math.sin(phase*2));
            }else glow(g,p.x-5,p.y+6,18,.24f+.09f*(float)Math.sin(phase*2));
            int chimney=front(r).chimney;
            if(zoom>=4 && chimney>=0) {
                for(int j=0;j<3;j++){
                    double f=(phase*.34+j/3.)%1, d=3+8*f;
                    g.setColor(new Color(255,238,235,(int)(94*(1-f))));
                    g.fill(new Ellipse2D.Double(p.x-28+chimney*56.0/362+Math.sin(phase+f*3)*4,p.y-28-23*f,d,d));
                }
            }
        }
        if(n>=5)for(Point p:lamps)glow(g,p.x,p.y-26,23,.3f+.12f*(float)Math.sin(2*t+p.y));
    }
}
