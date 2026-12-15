import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.time.Month;
import java.util.EnumMap;
import java.util.Map;

// 나무의 밝고 어두운 결을 따라 그늘, 잎, 햇빛이 닿은 부분에 계절색을 입힌다.
enum MapSeason {
    SPRING("봄", 0x723e61,0xed92b6,0xffe1df),
    SUMMER("여름", 0x0e4038,0x38874c,0xb5db5f),
    AUTUMN("가을", 0x702331,0xdb5027,0xffb34a),
    WINTER("겨울", 0x244261,0xc6def1,0xffffff);

    final String label;
    private final int[] foliage;
    private static final int[] GINKGO=palette(0x884621,0xe6a623,0xffeb72);
    private final Map<MapObject,BufferedImage> trees=new EnumMap<>(MapObject.class);
    private static final BufferedImage garden=MapObject.read("garden");
    private final BufferedImage[] gardenTiles=new BufferedImage[6];
    private BufferedImage goldenTree,closeCastle;

    MapSeason(String label,int low,int mid,int high){
        this.label=label;
        foliage=palette(low,mid,high);
    }

    static MapSeason of(Month month){
        switch (month) {
            case MARCH:
            case APRIL:
            case MAY: return SPRING;
            case JUNE:
            case JULY:
            case AUGUST: return SUMMER;
            case SEPTEMBER:
            case OCTOBER:
            case NOVEMBER: return AUTUMN;
            default: return WINTER;
        }
    }

    boolean hasSnow(){return this==WINTER && WinterTrees.available();}

    void decoration(Graphics2D g,MapObject item,int x,int y,int size){
        if(hasSnow()){
            switch (item) {
                case FLOWERS:
                case PLANTER:
                case SHRUB:
                    ornament(g, 1, x, y, size);
                    return;
                case BENCH:
                case PARK:
                    ornament(g, 5, x, y, size);
                    return;
                case GAZEBO:
                    ornament(g, 3, x, y, size);
                    return;
                case FOUNTAIN:
                    ornament(g, 4, x, y, size);
                    return;
            }
        }
        item.draw(g,x,y,size);
    }

    // 좁은 화단에는 작은 나무를 앞뒤로 겹치고 넓은 산책로에는 양옆으로 더 이어 그린다.
    void grove(Graphics2D g,MapObject main,int x,int y,int size){
        if(hasSnow()){
            WinterTrees grove = WinterTrees.FIRS;
            if (main == MapObject.POPLAR) grove = WinterTrees.BRANCHES;
            else if (main == MapObject.TREE && size >= 60) grove = WinterTrees.LIGHTS;
            if(size>=60 && main==MapObject.SHADE_TREE)
                WinterTrees.BRANCHES.draw(g,x-size/3,y+size/5,size*4/5);
            grove.draw(g,x,y+size/2,size);
            return;
        }
        int side=((x+y)&1)==0 ? 1 : -1;
        MapObject other=main==MapObject.TREE ? MapObject.SHADE_TREE : MapObject.TREE;
        if(size<60){
            tree(g,other,x+side*size/4,y-size/6,size*3/4);
            tree(g,main,x-size*side/6,y,size*9/10);
            tree(g,MapObject.TREE,x+side*size/5,y+size/5,size*3/5);
        }else if(main==MapObject.POPLAR){
            tree(g,MapObject.TREE,x+size/7,y-size/2,size*4/5);
            tree(g,main,x-size/5,y-size/4,size);
            tree(g,MapObject.SHADE_TREE,x+size/5,y,size);
            tree(g,MapObject.TREE,x,y+size/4,size*3/4);
        }else{
            tree(g,other,x-side*size/2,y-size/6,size*3/4);
            tree(g,main,x+side*size/2,y-size/3,size*3/5);
            tree(g,other,x+side*size/3,y-size/8,size*4/5);
            tree(g,main,x,y,size);
            tree(g,other,x-side*size/3,y+size/6,size*2/3);
        }
    }

    void tree(Graphics2D g,MapObject item,int x,int y,int size){
        BufferedImage tree=trees.computeIfAbsent(item,key->{
            BufferedImage src=key.tile();
            if(src==null || this==SUMMER || (this==SPRING && key==MapObject.POPLAR))return src;
            return tint(src,Leaves.GREEN,key!=MapObject.TREE);
        });
        if(tree!=null)g.drawImage(tree,x-size/2,y-size/2,size,size,null);
    }

    // 축제의 벚나무, 소나무와 정자 뒤의 꽃가지도 바꾼다. 그림판 원본은 보존한다.
    void ornament(Graphics2D g,int index,int x,int y,int size){
        if(index==2 && size*g.getTransform().getScaleX()>512){
            BufferedImage sheet=hasSnow() ? WinterTrees.garden : garden;
            if(sheet==null)return;
            if(closeCastle==null)closeCastle=MapTerrain.closeView(sheet.getSubimage(1024,0,512,512));
            g.drawImage(closeCastle,x-size/2,y-size/2,size,size,null);
            return;
        }
        if(hasSnow()){
            if(index==0){
                WinterTrees tree=x>300 ? WinterTrees.LIGHTS : WinterTrees.FIRS;
                tree.draw(g,x,y+size/2,size);
            }else{
                int u=index%3*512,v=index/3*512;
                int left=x-size/2,top=y-size/2;
                g.drawImage(WinterTrees.garden,left,top,left+size,top+size,u,v,u+512,v+512,null);
            }
            return;
        }
        if(garden==null)return;
        if(gardenTiles[index]==null){
            BufferedImage tile = garden.getSubimage(index % 3 * 512, index / 3 * 512, 512, 512);
            if (this != SPRING) {
                if (index == 0 || index == 3) tile = tint(tile, Leaves.PINK, false);
                else if (index == 1) tile = tint(tile, Leaves.PURPLE, true);
            }
            gardenTiles[index] = tile;
        }
        BufferedImage tile=gardenTiles[index];
        if(index==0){
            boolean yellow=x>300;
            if(this==AUTUMN && yellow){
                if(goldenTree==null)goldenTree=tint(garden.getSubimage(0,0,512,512),Leaves.PINK,true);
                tile=goldenTree;
            }
            int side=yellow ? 1 : -1;
            tree(g,yellow ? MapObject.TREE : MapObject.SHADE_TREE,x+side*size/3,y-size/5,size*3/4);
        }
        g.drawImage(tile,x-size/2,y-size/2,size,size,null);
    }

    private enum Leaves { GREEN, PINK, PURPLE }

    private BufferedImage tint(BufferedImage src,Leaves leaves,boolean yellow){
        int w=src.getWidth(),h=src.getHeight();
        int[] pixels=src.getRGB(0,0,w,h,null,0,w);
        int[] colors=this==AUTUMN && yellow ? GINKGO : foliage;
        for(int i=0;i<pixels.length;i++){
            int pixel=pixels[i];
            if((pixel>>>24)==0)continue;
            int r=(pixel>>16)&255,g=(pixel>>8)&255,b=pixel&255;
            // 꽃잎과 잎사귀만 골라 나무줄기와 돌, 지붕은 원래 색으로 둔다.
            int light = -1;
            switch (leaves) {
                case GREEN:
                    if (g > b+5 && g >= r*.78 && i/w < h*.88) light = g;
                    break;
                case PINK:
                    if (i/w < h*.65 && b > g+6 && r > g+17) light = Math.max(0, (r+2*g+b)/4-53);
                    break;
                case PURPLE:
                    if (i/w < h*.57 && b > g+7 && b > r+4) light = (r+2*g+b)/4;
                    break;
            }
            if(light<0)continue;
            pixels[i]=(pixel&0xff000000)|colors[light];
        }
        BufferedImage result = new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0,0,w,h,pixels,0,w);
        return result;
    }

    private static int[] palette(int low,int mid,int high){
        int[] table=new int[256];
        for(int i=0;i<table.length;i++){
            int a=i<112 ? low : mid,b=i<112 ? mid : high;
            double t=i<112 ? i/112.0 : (i-112)/143.0;
            for(int shift=0;shift<=16;shift+=8){
                int start=(a>>shift)&255,end=(b>>shift)&255;
                table[i]|=(int)Math.round(start+(end-start)*t)<<shift;
            }
        }
        return table;
    }
}
