import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import javax.swing.*;

public class MapPreview {
    private final int[] counts = {0, MapMilestone.STREET_LIGHTS.getNeed(), MapMilestone.TREES.getNeed(),
        MapMilestone.LANTERNS.getNeed(), MapMilestone.PLAZA.getNeed()};
    private final AppState state;
    private final ArrayList<Restaurant> order;
    private final NeighborhoodMapPanel map;
    private final JLabel stage = new JLabel();
    private final JLabel count = new JLabel();
    private int index;

    MapPreview(RestaurantList list, MapLayout layout) {
        state = new AppState(list, layout, java.util.List.of(), new VoteFile());
        state.setRealData(true);
        order = new ArrayList<>(list.getAll());
        Collections.shuffle(order, new Random(1214));
        map = new NeighborhoodMapPanel(state);
        move(0);
    }

    void move(int step) {
        map.finishAnim();
        index = Math.floorMod(index + step, counts.length);
        var lit = state.progress().getLitShops();
        lit.clear();
        for (var r : order.subList(0, counts[index])) lit.add(r.getId());
        stage.setText((index+1) + " / 5단계");
        count.setText("점등 " + lit.size() + " / " + order.size() + "곳");
        map.repaint();
    }

    private JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    void showWindow(SpiritStage initial) {
        JFrame frame = new JFrame("전손시 · 등굣길 시연");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel controls = new JPanel(new GridLayout(3,1));
        JPanel steps = new JPanel(), zoom = new JPanel();
        steps.setBackground(NeighborhoodMapPanel.NIGHT);
        zoom.setBackground(NeighborhoodMapPanel.NIGHT);
        stage.setForeground(new Color(255,211,141));
        count.setForeground(Color.WHITE);
        steps.add(button("〈", () -> move(-1)));
        steps.add(stage);
        steps.add(button("〉", () -> move(1)));
        zoom.add(count);
        zoom.add(button("−", () -> map.zoomBy(1/1.4)));
        zoom.add(button("+", () -> map.zoomBy(1.4)));
        zoom.add(button("전체", () -> {map.finishAnim(); map.fitAll();}));
        controls.add(steps);
        controls.add(zoom);
        JPanel effects = new JPanel();
        effects.setBackground(NeighborhoodMapPanel.NIGHT);
        JComboBox<String> spirits = new JComboBox<>();
        for (SpiritStage spirit : SpiritStage.values()) spirits.addItem(spirit.getTitle());
        spirits.setSelectedIndex(initial.ordinal());
        effects.add(spirits);
        effects.add(button("도시 밝히기", () ->
            map.revealCity(SpiritStage.values()[spirits.getSelectedIndex()],null)));
        controls.add(effects);
        frame.add(controls,BorderLayout.NORTH);
        frame.add(map);
        int h = Math.min(940, GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height-42);
        frame.setSize(Math.max(390,h*5/8),h);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        frame.toFront();
        map.revealCity(initial,null);
        System.out.println(frame.isShowing()+" "+stage.getText()+" "+count.getText());
    }

    public static void main(String[] args) throws Exception {
        var list = new ReviewFile(new File("real-data/reviews.txt")).read();
        var layout = MapLayout.read(new File("real-data/layout.txt"));
        SwingUtilities.invokeAndWait(() -> {
            var preview = new MapPreview(list, layout);
            if (GraphicsEnvironment.isHeadless()) {
                for(int i=0;i<5;i++){
                    var before = java.util.Set.copyOf(preview.state.progress().getLitShops());
                    for(SpiritStage spirit : SpiritStage.values()){
                        preview.map.revealCity(spirit,null);
                        preview.map.finishAnim();
                        if(preview.map.isAnimating() || !before.equals(preview.state.progress().getLitShops()))
                            throw new AssertionError(spirit+" 점등 상태 변경");
                    }
                    preview.move(1);
                }
                System.out.println("지도 5단계 × 정령 8단계 점등 상태 유지 통과");
                for (int step : new int[]{1,-1}) for(int i=0;i<5;i++){
                    preview.move(step);
                    int n = preview.state.progress().getLitCount();
                    if (MapMilestone.stage(n)!=preview.index+1) throw new AssertionError();
                    System.out.println(preview.stage.getText()+" "+n);
                }
            } else {
                if(args.length>0 && args[0].equals("--full")) preview.move(4);
                preview.showWindow(args.length>1 ? SpiritStage.valueOf(args[1]) : SpiritStage.CANDLE);
            }
        });
    }
}
