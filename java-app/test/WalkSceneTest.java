import java.io.File;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.SwingUtilities;

class WalkSceneTest {
    public static void main(String[] args) throws Exception {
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
        int[] levels={0,5,15,25,40};
        for (int i=0;i<levels.length;i++) {
            if (MapMilestone.stage(levels[i])!=i+1 ||
                (i>0 && MapMilestone.stage(levels[i]-1)!=i)) throw new AssertionError("단계 경계 오류");
        }
        for (String dir : new String[]{"", "real-data/"}) {
            File file = new File(dir + "reviews.txt");
            if (!file.exists()) continue;
            RestaurantList list = new ReviewFile(file).read();
            MapLayout layout = MapLayout.read(new File(dir.isEmpty()?"map/layout.txt":dir+"layout.txt"));
            SwingUtilities.invokeAndWait(() -> check(list, layout));
        }
    }

    static void check(RestaurantList list, MapLayout layout) {
        WalkScene scene = new WalkScene(layout, list);
        AppState state = new AppState(list, layout, List.of(), new VoteFile());
        NeighborhoodMapPanel map = new NeighborhoodMapPanel(state);
        map.setSize(360, 480);
        map.fitAll();
        for (Restaurant shop : list.getAll()) {
            map.fitAll();
            Point p = scene.at(shop);
            for (Restaurant other : list.getAll()) {
                Point q = scene.at(other);
                if (other != shop && Math.abs(p.x-q.x)<56 && Math.abs(p.y-q.y)<52)
                    throw new AssertionError(shop.getName());
            }
            int x = 180+(int)Math.round((p.x-500)*map.fitScale());
            int y = 240+(int)Math.round((p.y-800)*map.fitScale());
            for (int id : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED})
                map.dispatchEvent(new MouseEvent(map,id,0,0,x,y,1,false));
            if (map.getSelected()!=shop) throw new AssertionError("선택 오류 "+shop.getName());
        }
        var canvas = new BufferedImage(360,480,BufferedImage.TYPE_INT_RGB);
        var g = canvas.createGraphics();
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
        boolean[] ended={false};
        map.revealCity(SpiritStage.MOON,()->ended[0]=true);
        map.finishAnim();
        if (!ended[0] || map.isAnimating()) throw new AssertionError("연출 종료 오류");
        g.dispose();
        System.out.println(list.size()+"곳 배치·선택·확대 및 정령 미리 보기 통과");
    }
}
