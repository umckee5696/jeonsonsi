import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

// winter.png의 각 그림은 별과 눈밭까지 포함해 원본 픽셀 범위를 잡는다.
enum WinterTrees {
    FIRS(43,0,565,601),
    BRANCHES(650,0,1220,601),
    LIGHTS(42,630,564,1243),
    CHRISTMAS(660,602,1200,1252);

    private static final BufferedImage sheet=MapObject.read("winter");
    static final BufferedImage garden=MapObject.read("winter-garden");
    private static final Color GOLD=new Color(255,185,68);
    private final int left,top,right,bottom;

    WinterTrees(int left,int top,int right,int bottom){
        this.left=left;
        this.top=top;
        this.right=right;
        this.bottom=bottom;
    }

    static boolean available(){return sheet!=null && garden!=null;}

    // 눈밭이 지면에 닿는 위치를 기준으로 정렬한다.
    void draw(Graphics2D g,int x,int ground,int height){
        int width=height*(right-left)/(bottom-top);
        int start=x-width/2;
        g.setColor(new Color(12,23,43,92));
        g.fillOval(x-width/3,ground-height/13,width*2/3,height/9);
        if(this==CHRISTMAS || this==LIGHTS)
            NeighborhoodMapPanel.glow(g,x,ground-height*.36,height*.67,GOLD,this==CHRISTMAS?.54f:.28f);
        g.drawImage(sheet,start,ground-height,start+width,ground,left,top,right,bottom,null);
        if(this==CHRISTMAS)
            NeighborhoodMapPanel.glow(g,x,ground-height*.92,height*.22,GOLD,.42f);
    }
}
