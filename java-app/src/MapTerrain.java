import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.util.Random;

// 가까이 볼 때만 원화의 돌 틈과 잎 가장자리를 살리고, 지도 좌표에 고정된 잔결을 더한다.
final class MapTerrain {
    private final BufferedImage original, close;
    private final TexturePaint grain;
    private final TerraceGarden garden=new TerraceGarden();

    static BufferedImage closeView(BufferedImage image) {
        float[] edges={0,-.22f,0, -.22f,1.88f,-.22f, 0,-.22f,0};
        return new ConvolveOp(new Kernel(3,3,edges),ConvolveOp.EDGE_NO_OP,null).filter(image,null);
    }

    MapTerrain(BufferedImage original) {
        this.original=original;
        close=original==null ? null : closeView(original);
        BufferedImage tile=new BufferedImage(512,512,BufferedImage.TYPE_INT_ARGB);
        Random random=new Random(1214);
        for(int y=0;y<512;y++)for(int x=0;x<512;x++){
            double v=random.nextGaussian();
            int alpha=(int)Math.min(32,Math.abs(v)*(v<0?12:4));
            tile.setRGB(x,y,(alpha<<24)|(v<0 ? 0x061025 : 0xe2efff));
        }
        grain=new TexturePaint(tile,new Rectangle(0,0,96,96));
    }

    void draw(Graphics2D g,double density) {
        if(original==null)return;
        g.drawImage(density>2 ? close : original,0,0,1000,1600,null);
        garden.draw(g);
        if(density>2){
            g.setPaint(grain);
            g.fillRect(0,0,1000,1600);
        }
    }
}
