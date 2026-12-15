import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

// 큰길만 그린다. 강변과 공원은 배경에 그려진 길을 그대로 사용한다.
final class StreetSurface {
    private static final Paint PAVING=texture(true), ASPHALT=texture(false);
    private final Path2D main;

    StreetSurface(List<Point> road) {
        main=curve(road,44);
    }

    private static Path2D curve(List<Point> points,int rounding) {
        Path2D path=new Path2D.Double();
        path.moveTo(points.get(0).x,points.get(0).y);
        for(int i=1;i<points.size()-1;i++){
            Point a=points.get(i-1), b=points.get(i), c=points.get(i+1);
            double radius=Math.min(rounding,Math.min(a.distance(b),b.distance(c))*.48);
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

    private static void stroke(Graphics2D g,Shape path,float width,Paint paint){
        g.setPaint(paint);
        g.setStroke(new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(path);
    }

    void draw(Graphics2D target,int count){
        Graphics2D g=(Graphics2D)target.create();
        g.translate(-2,5);
        for(int i=12;i>=0;i-=3)stroke(g,main,66+i,new Color(1,6,14,32));
        g.translate(2,-5);
        stroke(g,main,65,PAVING);
        stroke(g,main,48,new Color(62,74,88));
        stroke(g,main,45,new Color(113,126,136));
        stroke(g,main,42,ASPHALT);
        stroke(g,main,38,new Color(12,22,37,43));
        g.setStroke(new BasicStroke(1.2f,1,1,1,new float[]{10,12},0));
        g.setColor(new Color(227,202,153,155));
        g.draw(main);
        if(MapMilestone.LANTERNS.reached(count)){
            Shape rim=new BasicStroke(45,1,1).createStrokedShape(main);
            stroke(g,rim,12,new Color(255,185,98,21));
        }
        for(int y:new int[]{932,1320}){
            int x=y==932?640:651;
            double angle=y==932?Math.atan2(35,143):0;
            g.rotate(angle,x,y);
            g.setColor(new Color(224,228,225,166));
            for(int i=-3;i<=3;i++)g.fillRect(x+5*i-1,y,3,13);
            g.rotate(-angle,x,y);
        }
        g.dispose();
    }
}
