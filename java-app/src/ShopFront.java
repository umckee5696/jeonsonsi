import java.awt.*;
import java.awt.image.BufferedImage;

// 칸 번호, 두 창의 시작점과 크기, 연기가 나오는 위치를 원본 그림의 픽셀로 지정한다.
enum ShopFront {
    OAK("한식",0, 52,132,215,69,82),
    CREAM("한식",1, 50,129,210,63,78),
    SAGE("한식",2, 50,133,225,66,77),
    HANOK("전통 한식",3, 66,142,218,62,70),
    BRICK("국밥·탕",4, 51,136,216,69,83,106),
    SOUP("국밥·탕",5, 51,132,214,66,79,279),
    STEEL("고기·구이",6, 46,130,214,70,82,268),
    GRILL("고기·구이",7, 54,136,220,68,82),
    COPPER("고기·구이",8, 58,141,204,65,85,70),
    ORANGE("분식",9, 51,132,205,65,79),
    PINK("분식",10, 50,132,202,66,77),
    LUNCH("김밥·도시락",11, 48,132,204,66,80),
    AWNING("치킨",12, 58,138,219,64,63),
    NEON("치킨",13, 45,130,203,69,81,109),
    DINER("버거",14, 52,135,196,69,71),
    PIZZA("피자",15, 57,135,217,62,67,292),
    LANTERN("중식",16, 74,149,194,60,78),
    RED("중식",17, 62,141,191,63,79),
    SUSHI("일식",18, 56,140,231,66,50),
    NOODLE("라멘·우동",19, 49,126,207,62,70),
    BISTRO("양식",20, 69,147,215,55,46),
    TERRACE("양식",21, 56,142,213,57,67),
    MINT("샌드위치",22, 58,139,207,64,66),
    SEA("해산물",23, 56,138,208,62,70);

    final String group;
    final int cell, first, second, top, w, h, chimney;
    private final Paint glass;

    ShopFront(String group,int cell,int first,int second,int top,int w,int h) {
        this(group,cell,first,second,top,w,h,-1);
    }
    ShopFront(String group,int cell,int first,int second,int top,int w,int h,int chimney) {
        this.group=group;
        this.cell=cell;
        this.first=first;
        this.second=second;
        this.top=top;
        this.w=w;
        this.h=h;
        this.chimney=chimney;
        // 처마 아래로 비치는 저녁 하늘. 방문한 가게의 금빛과 구분한다.
        glass=new LinearGradientPaint(0,top,0,top+h,new float[]{0,.55f,1},
                new Color[]{new Color(55,85,123),new Color(138,176,205),new Color(82,99,146)});
    }

    // 같은 메뉴도 가게별로 외관을 달리하되 정렬이나 방문 기록에 따라 바뀌지 않는다.
    static ShopFront pick(Restaurant r) {
        String name=r.getName(), type=r.getCategory();
        int seed=r.getId().hashCode();
        if (name.equals("엄마손맛") || name.startsWith("본죽") || name.equals("다다익선")) return SAGE;
        if (name.contains("연탄구이") || name.contains("곱창") || name.contains("안창살")) return GRILL;
        if (name.equals("만리성") || name.equals("북경중화요리") || name.equals("송림원")) return LANTERN;
        if (name.equals("나어릴적떡볶이")) return PINK;
        if (name.equals("이조삼계탕") || name.equals("할머니두부가게")) return HANOK;
        if (name.contains("맘스터치") || type.contains("햄버거")) return DINER;
        if (type.contains("샌드위치")) return MINT;
        if (type.contains("피자")) return PIZZA;
        if (type.contains("치킨")) return (seed&1)==0 ? AWNING : NEON;
        if (type.matches(".*(생선|해물|장어|횟집).*")) return SEA;
        if (type.matches(".*(라면|라멘|우동|소바).*")) return NOODLE;
        if (type.matches(".*(일식|초밥|돈가스).*")) return SUSHI;
        if (type.matches(".*(중식|마라).*")) return (seed&1)==0 ? LANTERN : RED;
        if (type.matches(".*(스페인|멕시코).*")) return TERRACE;
        if (type.matches(".*(양식|이탈리아).*")) return BISTRO;
        if (name.contains("김밥") || type.matches(".*(김밥|도시락).*")) return LUNCH;
        if (type.matches(".*(분식|떡볶이).*")) return (seed&1)==0 ? PINK : ORANGE;
        if (type.matches(".*(국밥|순대|삼계탕|곰탕|감자탕|설렁탕).*") || name.matches(".*(국밥|곰탕|뼈사부).*"))
            return (seed&1)==0 ? BRICK : SOUP;
        boolean grill = type.matches(".*(고기|구이|곱창|양꼬치|육류).*") || name.matches(".*(안창살|닭발).*");
        switch (Math.floorMod(seed, 3)) {
            case 0: return grill ? STEEL : CREAM;
            case 1: return grill ? GRILL : OAK;
            default: return grill ? COPPER : SAGE;
        }
    }

    void draw(Graphics2D g, BufferedImage sheet, int x, int y, boolean on) {
        int side=sheet.getWidth()/4;
        int u=cell%4*side,v=cell%12/4*side;
        Graphics2D front=(Graphics2D)g.create();
        front.translate(x-28,y-29);
        front.scale(56.0/side,52.0/side);
        front.drawImage(sheet,0,0,side,side,u,v,u+side,v+side,null);
        front.setPaint(on ? new GradientPaint(0,top,new Color(255,251,194),0,top+h,new Color(255,164,56)) : glass);
        front.fillRoundRect(first,top,w,h,6,6);
        front.fillRoundRect(second,top,w,h,6,6);
        front.dispose();
    }
}
