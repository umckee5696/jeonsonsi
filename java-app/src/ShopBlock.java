import java.awt.*;
import java.awt.geom.Line2D;
import java.util.*;
import java.util.List;

// 전체 보기의 상가. 각 가게의 좌표와 점등 기록은 그대로 두고 표시만 묶는다.
record ShopBlock(Point center,List<Restaurant> members,double scale) {
    private static final int MAX_DISTANCE=112;

    // 가장 가까운 두 묶음부터 합친다. 양 끝 가게가 멀어지거나 큰길을 건너는 묶음은 만들지 않는다.
    static List<ShopBlock> group(Map<Restaurant, Point> shops, List<Line2D> main) {
        List<List<Restaurant>> groups = new ArrayList<>();
        for (Restaurant shop : shops.keySet()) {
            List<Restaurant> group = new ArrayList<>();
            group.add(shop);
            groups.add(group);
        }
        while (groups.size() > 1) {
            int left = -1;
            int right = -1;
            double best = MAX_DISTANCE * MAX_DISTANCE + 1;
            for (int i = 0; i < groups.size(); i++) {
                List<Restaurant> a = groups.get(i);
                for (int j = i + 1; j < groups.size(); j++) {
                    List<Restaurant> b = groups.get(j);
                    if (a.size() + b.size() > 4) continue;
                    double distance = diameterSq(a, b, shops, main, best);
                    if (distance < best) {
                        best = distance;
                        left = i;
                        right = j;
                    }
                }
            }
            if (left < 0) break;
            groups.get(left).addAll(groups.remove(right));
        }

        // 왼쪽 가게부터 창문을 배정하고, 가게들의 평균 좌표를 건물 중심으로 쓴다.
        List<Point> centers = new ArrayList<>();
        for (List<Restaurant> group : groups) {
            group.sort((a, b) -> Integer.compare(shops.get(a).x, shops.get(b).x));
            int x = 0;
            int y = 0;
            for (Restaurant shop : group) {
                x += shops.get(shop).x;
                y += shops.get(shop).y;
            }
            centers.add(new Point(x / group.size(), y / group.size()));
        }

        List<ShopBlock> blocks = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            Point center = centers.get(i);
            double width = 50 + 7 * groups.get(i).size();
            for (Point other : centers) {
                if (other != center) width = Math.min(width, center.distance(other) * .92);
            }
            blocks.add(new ShopBlock(center, List.copyOf(groups.get(i)), width / 56));
        }
        return List.copyOf(blocks);
    }

    private static double diameterSq(List<Restaurant> a, List<Restaurant> b,
            Map<Restaurant, Point> shops, List<Line2D> main, double limit) {
        double farthest = 0;
        for (Restaurant first : a) {
            for (Restaurant second : b) {
                Point p = shops.get(first);
                Point q = shops.get(second);
                farthest = Math.max(farthest, p.distanceSq(q));
                if (farthest >= limit) return limit;
                for (Line2D road : main) {
                    if (road.intersectsLine(p.x, p.y, q.x, q.y)) return limit;
                }
            }
        }
        return farthest;
    }

    // 한 가게에 창 한 칸. 세 곳 이상일 때는 큰 창을 둘로 나눈다.
    Rectangle window(int index){
        ShopFront front=ShopFront.pick(members.get(0));
        int leftCount=(members.size()+1)/2;
        boolean left=index<leftCount;
        int count=left?leftCount:members.size()-leftCount;
        double x=left?front.first:front.second;
        double w=front.w;
        if(count==2){
            w=(w-12)/2;
            if(index%2==1)x+=w+12;
        }
        double sx=scale*56/362,sy=scale*52/362;
        return new Rectangle(center.x+(int)Math.round(sx*(x-181)),
                center.y+(int)Math.round(sy*front.top-29*scale),
                (int)Math.round(w*sx),(int)Math.round(front.h*sy));
    }

    static void light(Graphics2D target,Rectangle window,float opacity,float pulse){
        Graphics2D g=(Graphics2D)target.create();
        g.setComposite(AlphaComposite.SrcOver.derive(opacity));
        double x=window.getCenterX(),y=window.getCenterY();
        NeighborhoodMapPanel.glow(g,x,y,22+12*pulse,new Color(255,165,65),.44f+.27f*pulse);
        g.setPaint(new GradientPaint(0,window.y,new Color(255,253,207),
                0,window.y+window.height,new Color(255,173,55)));
        g.fillRoundRect(window.x,window.y,window.width,window.height,2,2);
        g.dispose();
    }
}
