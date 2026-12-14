import java.awt.*;
import java.awt.geom.*;

// 왼쪽에서 오른쪽으로 이어지는 물길. 기준 높이와 기울기는 지도마다 지정한다.
final class MapStream {
    private final Path2D path=new Path2D.Double();
    private final int start;
    private final double slope;

    MapStream(int start,double slope,int width) {
        this.start=start;
        this.slope=slope;
        path.moveTo(-20,heightAt(-20));
        for(int x=-16;x<=width+20;x+=4)path.lineTo(x,heightAt(x));
    }

    private double heightAt(int x){return start+slope*x+16*Math.sin(x/95.0);}
    int y(int x){return (int)heightAt(x);}

    void draw(Graphics2D g,int count){
        Graphics2D layer=(Graphics2D)g.create();
        // 양쪽 둔덕, 석재 보행로, 물가의 얕은 부분 순으로 겹친다.
        int[] widths={90,79,65,61,46,40,36,28};
        int[] colors={0x172b36,0x29434a,0x697c85,0x536675,0x263844,0x457685,0x23566b,0x163e56};
        for(int i=0;i<widths.length;i++){
            layer.setStroke(new BasicStroke(widths[i],1,1));
            layer.setColor(new Color(colors[i]));
            layer.draw(path);
        }
        if(count>=5)for(int x=46;x<990;x+=134)
            NeighborhoodMapPanel.glow(layer,x,y(x)-22,28,new Color(255,197,106),.46f);
        layer.dispose();
    }

    // 물길을 따라 짧은 빛 조각의 폭과 밝기가 서로 다른 주기로 변한다.
    void sunlight(Graphics2D g,Point2D.Double sun,double time,int count){
        boolean bridges=MapMilestone.LANTERNS.reached(count);
        for(int i=0;i<135;i++){
            int x=10+i*7;
            if(bridges && (Math.abs(x-76)<41 || Math.abs(x-580)<41))continue;
            double proximity=1-sun.distance(x,y(x))/305;
            if(proximity<=0)continue;
            double phase=i*2.39+time*1.9;
            double offset=11*Math.sin(phase);
            double shine=proximity*proximity*(.5+.5*Math.cos(phase*3+time*7));
            int len=3+(int)(21*shine);
            if(i%3==0)NeighborhoodMapPanel.glow(g,x,y(x)+offset,19,new Color(255,192,75),(float)(.68*shine));
            g.setStroke(new BasicStroke((float)(1+4*shine),1,1));
            g.setColor(new Color(255,232,161,(int)(255*shine)));
            g.draw(new Line2D.Double(x-len,y(x-len)+offset,x+len,y(x+len)+offset));
        }
    }

    void ripple(Graphics2D g,double t,int count){
        for(int x=15;x<990;x+=31){
            double f=Math.sin(t*1.6+x);
            g.setColor(MapMilestone.LANTERNS.reached(count) && x%3==0?new Color(255,201,120,135):new Color(132,208,233,95));
            g.draw(new Line2D.Double(x+f*4,y(x)+f*9,x+12+f*5,y(x+12)+f*9));
        }
    }
}
