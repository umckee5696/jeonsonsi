import java.io.File;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.SwingUtilities;

class WalkSceneTest {
    public static void main(String[] args) throws Exception {
        checkSounds();
        for(var season:MapSeason.values()){
            if(season.hasSnow()!=(season==MapSeason.WINTER))
                throw new AssertionError("겨울 나무 그림 누락 또는 계절 오류");
        }
        for(int index:new int[]{2,3,4,5}){
            var image=new BufferedImage(128,128,BufferedImage.TYPE_INT_ARGB);
            var brush=image.createGraphics();
            MapSeason.WINTER.ornament(brush,index,64,64,128);
            brush.dispose();
            int blossoms=0,solid=0;
            for(int rgb:image.getRGB(0,0,128,128,null,0,128)){
                if((rgb>>>24)<180)continue;
                solid++;
                int r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;
                if(r>150 && r>g+40 && b>g+20)blossoms++;
            }
            if(solid<1000 || blossoms>20)throw new AssertionError("겨울 장식 누락 또는 분홍 꽃 잔존 "+index);
        }
        var maru=new BufferedImage(420,500,BufferedImage.TYPE_INT_ARGB);
        var maruPen=maru.createGraphics();
        var stream=new MapStream();
        stream.winterMaru(maruPen);
        maruPen.dispose();
        if((maru.getRGB(MapStream.MARU_X,MapStream.MARU_Y)>>>24)<200)
            throw new AssertionError("분수마루 트리 누락");
        for(int x=0;x<maru.getWidth();x++)for(int y=stream.y(x)-18;y<maru.getHeight();y++)
            if((maru.getRGB(x,y)>>>24)>0)throw new AssertionError("분수마루 트리가 물길과 겹침");
        for(int start:new int[]{3,6,9,12}){
            MapSeason expected=MapSeason.values()[start/3-1];
            for(int offset=0;offset<3;offset++){
                var month=java.time.Month.of(start).plus(offset);
                if(MapSeason.of(month)!=expected)throw new AssertionError("월별 계절 오류 "+month);
            }
        }
        var grove=new BufferedImage(200,160,BufferedImage.TYPE_INT_ARGB);
        var pen=grove.createGraphics();
        MapSeason.AUTUMN.grove(pen,MapObject.TREE,100,80,90);
        pen.dispose();
        int red=0,yellow=0;
        for(int rgb:grove.getRGB(0,0,200,160,null,0,200)){
            if((rgb>>>24)<200 || ((rgb>>16)&255)<180)continue;
            int green=(rgb>>8)&255;
            if(green<115)red++;
            if(green>145)yellow++;
        }
        if(red<100 || yellow<100)throw new AssertionError("가을 나무 무리에 단풍이나 은행잎 누락");
        if (WalkScene.detailAt(1)!=0 || WalkScene.detailAt(2)<=0 ||
            WalkScene.detailAt(2)>=1 || WalkScene.detailAt(4)!=1)
            throw new AssertionError("확대 단계 오류");
        var road=List.of(new Point(500,1400),new Point(500,300),new Point(100,300));
        var effect=new SpiritEffect(SpiritStage.STAR,road);
        var first=new Point(510,1200);
        var near=new Point(520,600);
        var far=new Point(610,600);
        var last=new Point(150,300);
        var lights=effect.schedule(List.of(last,far,first,near));
        if(!lights.stream().map(SpiritEffect.Light::shop).toList().equals(List.of(first,near,far,last)))
            throw new AssertionError("등굣길 점등 순서 오류");
        for(int i=1;i<lights.size();i++)
            if(lights.get(i).start()<=lights.get(i-1).start()) throw new AssertionError("점등 간격 오류");
        int[] levels={0,5,15,25,40,80};
        for (int i=0;i<levels.length;i++) {
            if (MapMilestone.stage(levels[i])!=i+1 ||
                (i>0 && MapMilestone.stage(levels[i]-1)!=i)) throw new AssertionError("단계 경계 오류");
        }
        if(MapMilestone.stage(100)!=6 || MapMilestone.nextFor(79)!=MapMilestone.FESTIVAL ||
                MapMilestone.nextFor(80)!=null) throw new AssertionError("축제 단계 오류");
        for (String dir : new String[]{"", "real-data/"}) {
            File file = new File(dir + "reviews.txt");
            if (!file.exists()) continue;
            RestaurantList list = new ReviewFile(file).read();
            MapLayout layout = MapLayout.read(new File(dir.isEmpty()?"map/layout.txt":dir+"layout.txt"));
            checkFestival(list,layout);
            var settings=java.nio.file.Files.createTempDirectory("map-motion").resolve("setting");
            SwingUtilities.invokeAndWait(()->checkMotion(list,layout,settings));
            SwingUtilities.invokeAndWait(() -> check(list, layout));
        }
    }

    // 장치가 없는 환경에서도 제출본의 음원 누락, 중복, 재생 길이 오류를 확인한다.
    private static void checkSounds() throws Exception {
        var tracks=new java.util.HashSet<String>();
        for(SpiritStage stage:SpiritStage.values())
            checkTrack(MotionSound.file(stage),NeighborhoodMapPanel.ANIM_MS,tracks);
        System.out.println("정령 8종 음원 형식·길이·신호·중복 검사 통과");
    }

    private static void checkTrack(String file,int millis,java.util.Set<String> tracks) throws Exception {
        try(var in=javax.sound.sampled.AudioSystem.getAudioInputStream(AppPath.file("sounds",file))){
            var format=in.getFormat();
            if(!format.getEncoding().equals(javax.sound.sampled.AudioFormat.Encoding.PCM_SIGNED)
                    || format.getChannels()!=2 || format.isBigEndian() || format.getSampleSizeInBits()!=16
                    || format.getSampleRate()!=44100 || in.getFrameLength()!=44100L*millis/1000)
                throw new AssertionError("모션 음원 형식 또는 길이 오류 "+file);
            byte[] pcm=in.readAllBytes();
            int peak=0;
            for(int i=0;i<pcm.length;i+=2)
                peak=Math.max(peak,Math.abs((pcm[i]&255)|(pcm[i+1]<<8)));
            if(pcm.length!=in.getFrameLength()*format.getFrameSize() || peak<1000 || peak>=32767
                    || !tracks.add(java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(pcm))))
                throw new AssertionError("모션 음원 누락, 과부하 또는 중복 "+file);
        }
    }

    private static javax.swing.AbstractButton button(java.awt.Container panel,String name){
        for(var component:panel.getComponents()){
            if(component instanceof javax.swing.AbstractButton b &&
                    name.equals(b.getAccessibleContext().getAccessibleName()))return b;
            if(component instanceof java.awt.Container child){
                var match=button(child,name);
                if(match!=null)return match;
            }
        }
        return null;
    }

    private static void checkMotion(RestaurantList list,MapLayout layout,java.nio.file.Path settings){
        var state=new AppState(list,layout,List.of(),new VoteFile());
        var screen=new MapScreen(null,state,settings);
        screen.getMap().setSize(360,480);
        var toggle=button(screen,"지도 정령 모션 자동 재생");
        screen.enter(null);
        if(!toggle.isSelected() || !screen.getMap().isAnimating())throw new AssertionError("모션 기본값");
        toggle.doClick(0);
        if(screen.getMap().isAnimating())throw new AssertionError("재생 중 끄기");
        screen.leave();
        screen=new MapScreen(null,state,settings);
        screen.getMap().setSize(360,480);
        screen.enter(null);
        if(screen.getMap().isAnimating())throw new AssertionError("모션 설정 복원");
        button(screen,"모션 다시보기").doClick(0);
        if(!screen.getMap().isAnimating())throw new AssertionError("자동 재생 해제 상태에서 다시보기");
        screen.leave();
        button(screen,"지도 정령 모션 자동 재생").doClick(0);
        screen.enter(null);
        if(!screen.getMap().isAnimating())throw new AssertionError("모션 다시 켜기");
        screen.leave();
        System.out.println("지도 자동 모션 켜기·끄기, 설정 복원 및 수동 다시보기 통과");
    }

    static void checkFestival(RestaurantList list, MapLayout layout) throws Exception {
        AppState state = new AppState(list, layout, List.of(), new VoteFile());
        state.startDemo();
        try {
            state.loadPreset(79);
            var before=java.util.Set.copyOf(state.progress().getLitShops());
            String last=list.getAll().stream().map(Restaurant::getId)
                    .filter(id->!before.contains(id)).findFirst().orElseThrow();
            var change=state.submit(new Experience(Experience.newId(),last,UseMode.VISIT,
                    state.today(),List.of(Experience.GOOD),""));
            var lit=state.progress().getLitShops();
            if(change.milestone!=MapMilestone.FESTIVAL || !change.newlyLit ||
                    lit.size()!=80 || !lit.containsAll(before) || !lit.contains(last))
                throw new AssertionError("80번째 가게 점등 오류");
            var restored=new ExperienceFile(state.getStoreFile()).load();
            if(!new ProgressService(restored).getLitShops().equals(lit))
                throw new AssertionError("축제 점등 기록 복원 오류");
            state.demoMap(40);
            state.demoMap(80);
            if(state.progress().getLitCount()!=80 || state.progress().getXp()!=change.xpAfter)
                throw new AssertionError("6단계 시연 오류");
        } finally {
            state.endDemo();
        }
    }

    static void checkChoice(NeighborhoodMapPanel map,int x,int y,List<Restaurant> expected){
        map.dispatchEvent(new MouseEvent(map,MouseEvent.MOUSE_MOVED,0,0,x,y,0,false));
        if(!map.hovered().equals(expected) || !map.choices().isEmpty())
            throw new AssertionError("호버 목록 오류 "+expected.get(0).getName());
        for(int id:new int[]{MouseEvent.MOUSE_PRESSED,MouseEvent.MOUSE_RELEASED})
            map.dispatchEvent(new MouseEvent(map,id,0,0,x,y,1,false));
        if(!map.hovered().isEmpty() || !map.choices().equals(expected) || map.getSelected()!=expected.get(0))
            throw new AssertionError("선택 목록 오류 "+expected.get(0).getName());
    }

    static void check(RestaurantList list, MapLayout layout) {
        WalkScene scene = new WalkScene(layout, list);
        MapStream stream = new MapStream();
        if (scene.station.y>=MapStream.MARU_Y || scene.station.distance(MapStream.MARU_X,MapStream.MARU_Y)<120
                || stream.y(MapStream.MARU_X)-MapStream.MARU_Y<77
                || stream.y(scene.station.x)-scene.station.y<160
                || stream.y(0)<400 || stream.y(999)<100
                || stream.y(405)<=MapStream.MARU_Y || stream.y(405)<=stream.y(592)
                || stream.y(932)>=stream.y(592))
            throw new AssertionError("분수마루와 성북천 물길 배치 오류");
        for(var bridge:List.of(MapStream.MAIN,MapStream.EAST)){
            if(stream.y(bridge.x())!=bridge.y() || bridge.north().y>=stream.y(bridge.north().x)
                    || bridge.south().y<=stream.y(bridge.south().x))throw new AssertionError("교량 위치 오류");
        }
        AppState state = new AppState(list, layout, List.of(), new VoteFile());
        NeighborhoodMapPanel map = new NeighborhoodMapPanel(state);
        map.setSize(360, 480);
        map.fitAll();
        for (Restaurant shop : list.getAll()) {
            map.fitAll();
            Point p = scene.at(shop);
            if(stream.near(p,32))throw new AssertionError("물길과 가게 겹침 "+shop.getName());
            for (Restaurant other : list.getAll()) {
                Point q = scene.at(other);
                if (other != shop && Math.abs(p.x-q.x)<56 && Math.abs(p.y-q.y)<52)
                    throw new AssertionError(shop.getName());
            }
            // 확대하면 묶음과 무관하게 해당 가게만 선택된다.
            map.focus(shop);
            map.select(null);
            // 지도 가장자리에선 카메라가 멈추므로 실제 화면 좌표를 기준으로 검사한다.
            double scale=Math.max(1.55,map.fitScale()*4);
            int px=(int)Math.round(Math.max(360-(layout.width-p.x)*scale,Math.min(180,p.x*scale)));
            int py=(int)Math.round(Math.max(480-(layout.height-p.y)*scale,Math.min(240,p.y*scale)));
            checkChoice(map,px,py,List.of(shop));
        }
        map.fitAll();
        var seen=new java.util.HashSet<String>();
        var panes=new java.util.HashSet<Point>();
        var partial=new java.util.HashSet<String>();
        if(list.size()==80 && (scene.blocks().size()<30 || scene.blocks().size()>40))
            throw new AssertionError("전체 보기 건물 수 "+scene.blocks().size());
        for(var block:scene.blocks()){
            var members=block.members();
            Point center=block.center();
            if(members.isEmpty() || members.size()>4 || stream.near(center,20))
                throw new AssertionError("상가 묶음 오류 "+block);
            for(int i=0;i<members.size();i++){
                Restaurant r=members.get(i);
                var window=block.window(i);
                if(!seen.add(r.getId()) || !panes.add(new Point(window.x+window.width/2,window.y+window.height/2)))
                    throw new AssertionError("가게나 창문 중복 "+r.getName());
                if(!scene.position(r,1).equals(center) || !scene.position(r,4).equals(scene.at(r)))
                    throw new AssertionError("확대 전후 위치 불일치");
                for(Restaurant other:members)if(scene.at(r).distance(scene.at(other))>112)
                    throw new AssertionError("멀리 있는 가게가 묶임");
                if(i%2==0)partial.add(r.getId());
            }
            map.select(null);
            int x=180+(int)Math.round((center.x-500)*map.fitScale());
            int y=240+(int)Math.round((center.y-800)*map.fitScale());
            checkChoice(map,x,y,members);
        }
        if(seen.size()!=list.size())throw new AssertionError("누락된 가게");
        var shops=new BufferedImage(1000,1600,BufferedImage.TYPE_INT_RGB);
        var pen=shops.createGraphics();
        scene.details(pen,partial,1);
        pen.dispose();
        int bright=0;
        for(var block:scene.blocks())for(int i=0;i<block.members().size();i++){
            var w=block.window(i);
            int rgb=shops.getRGB(w.x+w.width/2,w.y+w.height/2);
            boolean on=((rgb>>16)&255)>240 && ((rgb>>8)&255)>160;
            if(on)bright++;
            if(on!=partial.contains(block.members().get(i).getId()))throw new AssertionError("창문 점등 불일치");
        }
        if(bright!=partial.size())throw new AssertionError("점등 수 불일치");
        // 정령 연출 마지막 프레임과 정지 화면에서 같은 창문이 켜져야 한다.
        var frame=new BufferedImage(1000,1600,BufferedImage.TYPE_INT_RGB);
        var effectPen=frame.createGraphics();
        scene.details(effectPen,java.util.Set.of(),1);
        for(Point p:panes){
            var glass=new java.awt.Color(frame.getRGB(p.x,p.y));
            if(glass.getBlue()<100 || glass.getBlue()<=glass.getRed())
                throw new AssertionError("점등 전 창문에 푸른 반사광 누락 "+p);
        }
        scene.reveal(SpiritStage.CANDLE,partial).paint(effectPen,.99);
        effectPen.dispose();
        for(Point p:panes){
            if(frame.getRGB(p.x,p.y)!=shops.getRGB(p.x,p.y))
                throw new AssertionError("정령 연출과 상가 점등 불일치 "+p);
        }
        System.out.println(list.size()+"곳 상가 "+scene.blocks().size()+"개, 개별 창문 및 확대 전후 선택 통과");
        var canvas = new BufferedImage(360,480,BufferedImage.TYPE_INT_RGB);
        var g = canvas.createGraphics();
        // 축제는 80번째 가게만 새로 켜고, 예제의 나머지 가게에는 영향을 주지 않는다.
        var lit=state.progress().getLitShops();
        for(Restaurant r:list.getAll().subList(0,79))lit.add(r.getId());
        var before=java.util.Set.copyOf(lit);
        map.select(null);
        map.paint(g);
        var last=list.getAll().get(79);
        lit.add(last.getId());
        map.revealCity(SpiritStage.GALAXY,null);
        map.paint(g);
        map.finishAnim();
        map.paint(g);
        if(lit.size()!=80 || !lit.containsAll(before) || !lit.contains(last.getId()))
            throw new AssertionError("축제에서 가게 점등 상태 변경");
        // 레티나 최대 확대에서 대각선으로 이동해도 새로 그린 배경과 경계가 이어져야 한다.
        var start=new java.awt.Rectangle(2900,8000,400,440);
        var moved=new java.awt.Rectangle(start);
        moved.translate(87,-74);
        var region=scene.paintRegion(lit,MapSeason.WINTER,8,start);
        scene.paintGround(region,lit,MapSeason.WINTER,8,moved,start);
        var expected=scene.paintRegion(lit,MapSeason.WINTER,8,moved);
        for(int y=0;y<moved.height;y++)for(int x=0;x<moved.width;x++){
            int a=region.getRGB(x,y),b=expected.getRGB(x,y);
            // 자바 2D의 클리핑·보간 반올림 차이는 허용한다.
            for(int shift=0;shift<=16;shift+=8)
                if(Math.abs(((a>>shift)&255)-((b>>shift)&255))>24)
                    throw new AssertionError("확대 지도 이동 후 배경 불일치 "+x+","+y);
        }
        var lightsBeforeZoom=java.util.Set.copyOf(lit);
        map.zoomBy(20);
        var retina=new BufferedImage(720,960,BufferedImage.TYPE_INT_RGB);
        var retinaPen=retina.createGraphics();
        retinaPen.scale(2,2);
        map.paint(retinaPen);
        retinaPen.dispose();
        if(map.isAnimating() || !lightsBeforeZoom.equals(state.progress().getLitShops()))
            throw new AssertionError("확대 중 정령 모션 또는 점등 변경");
        map.fitAll();
        var effectAt80=scene.reveal(SpiritStage.GALAXY,lit);
        for(double phase:new double[]{.32,.65,.84,1})effectAt80.paint(g,phase);
        var festivalLights=java.util.Set.copyOf(lit);
        for(MapSeason season:MapSeason.values()){
            map.previewSeason(season);
            map.paint(g);
            if(map.currentSeason()!=season || !lit.equals(festivalLights))
                throw new AssertionError("계절 미리보기나 점등 상태 오류 "+season);
        }
        map.previewSeason(null);
        if(map.currentSeason()!=MapSeason.of(state.today().getMonth()))
            throw new AssertionError("자동 계절 복귀 오류");
        lit.clear();
        map.paint(g);
        map.fitAll();
        for (double factor : new double[]{1,2,2,1.5}) {
            map.zoomBy(factor);
            map.paint(g);
        }
        map.paint(g);
        for (SpiritStage stage : SpiritStage.values()) {
            if (SpiritImages.of(stage)==null) throw new AssertionError(stage+" 그림 누락");
            var effect=scene.reveal(stage);

            for(double phase:new double[]{0,.25,.5,.67,.74,.8,.9,1}){
                var fx=new BufferedImage(250,400,BufferedImage.TYPE_INT_ARGB);
                var layer=fx.createGraphics();
                layer.scale(.25,.25);
                effect.paint(layer,phase);
                layer.dispose();
                long sum=0;
                for(int pixel:((java.awt.image.DataBufferInt)fx.getRaster().getDataBuffer()).getData())
                    sum+=pixel>>>24;
                if(phase==0 && sum<240L*100000 || phase==1 && sum!=0)
                    throw new AssertionError(stage+" 시작/종료 오류");
                if(stage==SpiritStage.SUN || stage==SpiritStage.SUN_WAVE){
                    int sky=fx.getRGB(10,10);
                    int blue=(sky&255)-((sky>>16)&255);
                    if(phase<=.67 && blue>30) throw new AssertionError("도착 전 하늘색 오류");
                    if(phase==.8 && blue<70) throw new AssertionError("도착 후 하늘색 누락");
                    if(phase==.5 && (fx.getRGB(10,390)>>>24)<230)
                        throw new AssertionError("경로 밖 하단 조명 오류");
                }
                if(stage==SpiritStage.GALAXY && (phase==.8 || phase==.9) && (sum==0 || sum>255L*30000))
                    throw new AssertionError("은하 도착 효과 범위 오류");
                if(stage==SpiritStage.GALAXY_GLOW && (phase==.74 || phase==.8 || phase==.9)){
                    if(sum==0 || sum>255L*75000)
                        throw new AssertionError("빛나는 은하 효과 누락 또는 전체 화면 섬광");
                }
            }
            map.revealCity(stage,null);
            map.paint(g);
            map.finishAnim();
            if (map.isAnimating() || state.progress().getLitCount()!=0) throw new AssertionError();
        }
        var sun=new java.awt.geom.Point2D.Double(scene.station.x,scene.station.y);
        var noon=new BufferedImage(1000,1600,BufferedImage.TYPE_INT_ARGB);
        var reflection=noon.createGraphics();
        stream.sunlight(reflection,sun,2.4,80);
        boolean shine=false;
        for(int x=285;x<370;x++)for(int y=stream.y(x)-12;y<=stream.y(x)+12;y++)
            if((noon.getRGB(x,y)>>>24)!=0)shine=true;
        if(!shine)throw new AssertionError("분수마루 앞 윤슬 누락");
        var plaza=new java.awt.geom.Ellipse2D.Double(MapStream.MARU_X-60,MapStream.MARU_Y-39,120,78);
        // 수면 중앙은 5단계와 같고 양쪽에서 각 등불의 색으로만 윤슬이 일렁인다.
        var normal=streamSurface(stream,40);
        var festival=streamSurface(stream,80);
        for(int x:new int[]{368,391,421,432,480}){
            if(normal.getRGB(x,stream.y(x))!=festival.getRGB(x,stream.y(x)))
                throw new AssertionError("축제 때 성북천 가운데 물색 변경 "+x);
        }
        for(int x:new int[]{391,432}){
            int side=x==391?-1:1;
            int[] first=streamPatch(stream,x,side,1.2);
            int[] later=streamPatch(stream,x,side,2.1);
            if(java.util.Arrays.equals(first,later))throw new AssertionError("축제 반사광 정지");
            boolean found=false;
            for(int pixel:first){
                int red=(pixel>>16)&255, blue=pixel&255;
                if((pixel>>>24)>25 && side*(red-blue)>65)found=true;
            }
            if(!found)throw new AssertionError("둑의 등불 색과 반사광 불일치 "+x);
        }
        for(double time:new double[]{0,1.2,2.1,4.5})stream.ripple(reflection,time,80);
        int river=0;
        for(int y=0;y<1600;y++)for(int x=0;x<1000;x++){
            if((noon.getRGB(x,y)>>>24)==0)continue;
            if(plaza.contains(x,y) || Math.abs(y-stream.y(x))>23
                    || Math.abs(x-MapStream.MAIN.x())<22 || Math.abs(x-MapStream.EAST.x())<7)
                throw new AssertionError("성북천 밖 또는 다리 위 반사광 오류");
            river++;
        }
        if(river==0)throw new AssertionError("성북천 윤슬 누락");
        var deck=new BufferedImage(1000,550,BufferedImage.TYPE_INT_ARGB);
        var bridgePen=deck.createGraphics();
        stream.festival(bridgePen);
        bridgePen.dispose();
        int center=713;
        double angle=Math.atan2(stream.y(center+20)-stream.y(center-20),40);
        for(int i=-51;i<=51;i++){
            int x=center-(int)Math.round(i*Math.sin(angle));
            int y=stream.y(center)+(int)Math.round(i*Math.cos(angle));
            if((deck.getRGB(x,y)>>>24)<200 || (noon.getRGB(x,y)>>>24)!=0)
                throw new AssertionError("축제 보행교 끊김 또는 난간 안으로 물결 침범");
        }
        scene.reflectSun(reflection,new java.awt.geom.Point2D.Double(550,680),1.4,40,1);
        reflection.dispose();
        boolean[] ended={false};
        map.revealCity(SpiritStage.MOON,()->ended[0]=true);
        map.finishAnim();
        if (!ended[0] || map.isAnimating()) throw new AssertionError("연출 종료 오류");
        g.dispose();
        System.out.println(list.size()+"곳 배치·선택·확대 및 정령 미리 보기 통과");
    }
    private static BufferedImage streamSurface(MapStream stream,int count){
        var surface=new BufferedImage(1000,550,BufferedImage.TYPE_INT_RGB);
        var pen=surface.createGraphics();
        stream.draw(pen,count);
        pen.dispose();
        return surface;
    }

    private static int[] streamPatch(MapStream stream,int x,int side,double time){
        var patch=new BufferedImage(96,96,BufferedImage.TYPE_INT_ARGB);
        var pen=patch.createGraphics();
        pen.scale(8,8);
        pen.translate(6-x,6-stream.y(x)-side*10);
        stream.ripple(pen,time,80);
        pen.dispose();
        return patch.getRGB(0,0,96,96,null,0,96);
    }
}
