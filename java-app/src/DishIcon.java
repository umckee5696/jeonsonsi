import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.*;

// 그림판의 왼쪽 위부터 한 줄에 다섯 가지씩 배치한다.
enum DishIcon {
    RICE_BURGER("밥버거"), TTEOK("떡볶이"), CHICKEN_SOUP("삼계탕","백숙"), MEAL(), BLACK_NOODLES("짜장","중식","중화"),
    GRILL("삼겹살","안창살","돼지고기","곱창","막창","고기요리","연탄구이"), CUTLET("돈가스","돈까스"), ROLLS("김밥"), PIZZA("피자"), SOUP("국밥","곰탕","설렁탕","순대"),
    PASTA("파스타","이탈리아"), TOFU("두부","찌개"), TACO("멕시코","타코"), DUMPLINGS("만두"), CHICKEN("치킨","닭강정","통닭","후라이드"),
    RAMEN("라멘","라면","우동"), PORK("탕수육"), RIBS("갈비찜","김치찜"), MALA("마라"), TAKOYAKI("타코야끼","타코야키"),
    SUSHI("초밥","스시","생선회","일식"), EEL("장어"), SKEWERS("양꼬치"), BURGER("맘스터치","버거","롯데리아"), BIBIMBAP("비빔밥"),
    STEW("감자탕","뼈사부"), PAELLA("스페인","빠에야"), COLD_NOODLES("냉면","소바"), SANDWICH("샌드위치","써브웨이"), BENTO("도시락","컵밥");

    private final String[] keywords;
    DishIcon(String... keywords){ this.keywords=keywords; }

    static DishIcon forRestaurant(Restaurant r){
        String name=r.getName(), category=r.getCategory();
        if(name.contains("타코야"))return TAKOYAKI;
        if(name.contains("갈비") && !name.contains("찜"))return GRILL;
        for(String text:new String[]{name,category})
            for(DishIcon dish:values())
                for(String keyword:dish.keywords)
                    if(text.contains(keyword))return dish;
        if(category.contains("분식"))return TTEOK;
        if(category.contains("양식"))return PASTA;
        if(category.contains("카페"))return null;
        return MEAL;
    }

    private static final BufferedImage SHEET=load();
    private static BufferedImage load(){
        try { return ImageIO.read(AppPath.file("icons","food-atlas.png")); }
        catch(IOException e){ return null; }
    }

    // 접시마다 여백이 조금씩 달라 행별 경계값을 사용한다.
    private static final int[] Y={12,249,484,705,926,1153,1374};
    private static final int[][] X={
        {0,225,451,680,911,1145},{0,229,453,681,910,1145},
        {0,229,449,679,905,1145},{0,224,451,678,906,1145},
        {0,229,449,679,900,1145},{0,227,446,681,910,1145}
    };

    Icon icon(int size){
        if(SHEET==null)return null;
        int row=ordinal()/5,col=ordinal()%5;
        int x=X[row][col],y=Y[row],w=X[row][col+1]-x,h=Y[row+1]-y;
        BufferedImage dish=SHEET.getSubimage(x,y,w,h);
        return new Icon(){
            public int getIconWidth(){return size;}
            public int getIconHeight(){return size;}
            public void paintIcon(Component c,Graphics graphics,int left,int top){
                Graphics2D g=(Graphics2D)graphics.create();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                double scale=size/(double)Math.max(w,h);
                int width=(int)Math.round(w*scale),height=(int)Math.round(h*scale);
                g.drawImage(dish,left+(size-width)/2,top+(size-height)/2,width,height,null);
                g.dispose();
            }
        };
    }
}
