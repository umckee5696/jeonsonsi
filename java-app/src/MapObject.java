import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;

// 각 그림판은 왼쪽 위부터 가로 4칸, 세로 3칸이다.
enum MapObject {
    HALL, LIBRARY, FIELD, VILLA, APARTMENT, HOUSE, STORE, BOOKSHOP, PHARMACY, BANK, THEATER, GYM,
    BUS_STOP, CROSSING, SIGNAL, PARKING, BIKES, MAILBOX, LAMP, BENCH, STAIRS, SCULPTURE, FOUNTAIN, GAZEBO,
    TREE, POPLAR, SHADE_TREE, SHRUB, FLOWERS, PLANTER, PARK, IVY, BRIDGE, PIER, WATER_STAIRS, BIKE_SIGN;

    private static final BufferedImage[] sheets = {read("campus"),read("street"),read("green")};

    private static BufferedImage read(String name) {
        try { return ImageIO.read(AppPath.file("map",name+".png")); }
        catch(IOException e) { return null; }
    }

    void draw(Graphics2D g,int x,int y,int size) {
        BufferedImage sheet=sheets[ordinal()/12];
        if(sheet==null) return;
        int w=sheet.getWidth()/4,h=sheet.getHeight()/3;
        int u=ordinal()%4*w,v=ordinal()%12/4*h;
        int left=x-size/2,top=y-size/2;
        g.drawImage(sheet,left,top,left+size,top+size,u,v,u+w,v+h,null);
    }
}
