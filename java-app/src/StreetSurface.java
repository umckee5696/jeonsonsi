import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

// 도로 전체에 같은 순서로 재질을 입혀 골목 입구를 경계석이 막지 않도록 한다.
final class StreetSurface {
    private static final Paint PAVING=texture(true), ASPHALT=texture(false);
    private final List<Path2D> paths;

    StreetSurface(List<List<Point>> roads) {
        paths=roads.stream().filter(r->r.size()>1).map(StreetSurface::curve).toList();
    }

    private static Path2D curve(List<Point> points) {
        Path2D path=new Path2D.Double();
        path.moveTo(points.get(0).x,points.get(0).y);
        for(int i=1;i<points.size()-1;i++){
            Point a=points.get(i-1), b=points.get(i), c=points.get(i+1);
            double radius=Math.min(26,Math.min(a.distance(b),b.distance(c))*.48);
            if(radius==0)continue;
            double before=radius/a.distance(b), after=radius/b.distance(c);
            path.lineTo(b.x+(a.x-b.x)*before,b.y+(a.y-b.y)*before);
            path.quadTo(b.x,b.y,b.x+(c.x-b.x)*after,b.y+(c.y-b.y)*after);
        }
        Point end=points.get(points.size()-1);
        path.lineTo(end.x,end.y);
        return path;
    }

    private static Paint texture(boolean stone) {
        BufferedImage tile=new BufferedImage(192,192,BufferedImage.TYPE_INT_RGB);
        Random rng=new Random(42);
        for(int y=0;y<192;y++)for(int x=0;x<192;x++){
            int v=rng.nextInt(11)-5;
            if(stone){
                int dx=(x+12*((y/12)%2))%24;
                v+=dx==0 || y%12==0 ? -24 : dx==1 || y%12==1 ? 16 : 0;
            }
            int base=(stone?95:52)+v;
            tile.setRGB(x,y,(base<<16)|((base+9)<<8)|(base+21));
        }
        return new TexturePaint(tile,new Rectangle(0,0,96,96));
    }

    private void layer(Graphics2D g,int main,int side,Paint paint){
        g.setPaint(paint);
        for(int i=paths.size()-1;i>=0;i--){
            g.setStroke(new BasicStroke(i==0?main:side,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            g.draw(paths.get(i));
        }
    }

    void draw(Graphics2D target,int count){
        if(paths.isEmpty())return;
        Graphics2D g=(Graphics2D)target.create();
        g.translate(-2,5);
        for(int i=12;i>=0;i-=3)layer(g,66+i,33+i,new Color(1,6,14,47));
        layer(g,66,33,new Color(22,29,39));
        g.translate(2,-5);
        layer(g,66,33,new Color(110,124,139));
        layer(g,64,31,PAVING);
        layer(g,47,19,new Color(35,44,56));
        layer(g,45,18,new Color(132,146,158));
        layer(g,42,16,new Color(17,24,33));
        layer(g,39,14,ASPHALT);
        // 노면의 그림자와 보도 안쪽 반사광
        g.translate(-1,1.5);
        layer(g,36,12,new Color(12,22,37,74));
        g.translate(1,-1.5);
        Path2D main=paths.get(0);
        Area alleys=new Area();
        for(int i=1;i<paths.size();i++)
            alleys.add(new Area(new BasicStroke(35,1,1).createStrokedShape(paths.get(i))));
        alleys.subtract(new Area(new BasicStroke(65,1,1).createStrokedShape(main)));
        g.setColor(new Color(12,26,43,98));
        g.fill(alleys);
        g.setStroke(new BasicStroke(33,1,1));
        g.setColor(new Color(163,174,186,34));g.draw(main);
        g.setStroke(new BasicStroke(1.2f,1,1,1,new float[]{10,12},0));
        g.setColor(new Color(227,202,153,155));g.draw(main);
        if(MapMilestone.LANTERNS.reached(count)){
            Area rim=new Area(new BasicStroke(45,1,1).createStrokedShape(main));
            for(int i=1;i<paths.size();i++)
                rim.add(new Area(new BasicStroke(18,1,1).createStrokedShape(paths.get(i))));
            g.clip(new BasicStroke(64,1,1).createStrokedShape(main));
            for(int w:new int[]{12,6,2}){
                g.setStroke(new BasicStroke(w));
                g.setColor(new Color(255,185,98,w==2?119:24));g.draw(rim);
            }
            g.setClip(target.getClip());
            if(MapMilestone.PLAZA.reached(count)){
                g.clip(alleys);
                g.setColor(new Color(255,204,127,108));g.setStroke(new BasicStroke(1));
                g.draw(rim);
                g.setClip(target.getClip());
            }
        }
        for(int y:new int[]{932,1320}){
            int x=y==932?654:651;
            g.setColor(new Color(224,228,225,166));
            for(int i=-3;i<=3;i++)g.fillRect(x+5*i-1,y,3,13);
        }
        g.dispose();
    }
}
