import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

class MapScreen extends JPanel {
    static final Color NIGHT_TOP = new Color(11, 18, 29);
    private static final Color LIGHT = new Color(244, 247, 252);
    private static final Color DIM = new Color(177, 195, 216);
    private static final Color GOLD = new Color(255, 205, 126);
    private final AppFrame app;
    private final AppState state;
    private final NeighborhoodMapPanel map;
    private SpiritStage lastStage;
    private final JToggleButton motion;
    private MapMilestone selectedMark, hoveredMark;
    private JButton hoveredIcon;
    private final JPanel guide;
    private final JPanel content = new JPanel(new BorderLayout());
    private final Timer hintTimer=new Timer(4500,e->resetHint());
    private final JLabel count = Style.text("", 15, true, GOLD);
    private final JLabel nextLine = Style.text("", 12, false, DIM);
    private final JPanel card = surface(new BorderLayout());
    private final JPanel rows = new JPanel(new GridLayout(0,1));
    private static final int NAME_H = 28;
    private static final int ACTION_H = 40;
    private static final int ROW_H = NAME_H + 2 * ACTION_H;
    private final JPanel tools = surface(new GridLayout(3,1));
    private final JLayeredPane stage = new JLayeredPane() {
        @Override public void doLayout() {
            int w=getWidth(), h=getHeight();
            map.setBounds(0,0,w,h);
            int ch=Math.min(Math.max(1,h-152), 12+Math.min(3,rows.getComponentCount())*ROW_H);
            card.setBounds(12,h-ch-12,w-24,ch);
            tools.setBounds(w-52,h-(card.isVisible()?ch+24:16)-120,40,120);
            map.setOverlayBounds(tools.getBounds(),card.isVisible()?card.getBounds():null);
        }
    };

    MapScreen(AppFrame app, AppState state) {
        this(app,state,AppPath.file("user-data","map-motion.txt").toPath());
    }

    MapScreen(AppFrame app, AppState state, Path setting) {
        super(new BorderLayout());
        this.app=app;
        this.state=state;
        map=new NeighborhoodMapPanel(state);
        motion=motionSwitch(setting);
        hintTimer.setRepeats(false);
        setBackground(NIGHT_TOP);
        content.setOpaque(false);
        content.add(header(),BorderLayout.NORTH);
        content.add(stage,BorderLayout.CENTER);
        guide=buildGuide();
        guide.setVisible(false);
        JLayeredPane layers=new JLayeredPane(){
            @Override public void doLayout(){
                content.setBounds(0,0,getWidth(),getHeight());
                guide.setBounds(content.getBounds());
            }
        };
        layers.add(content,JLayeredPane.DEFAULT_LAYER);
        layers.add(guide,JLayeredPane.PALETTE_LAYER);
        add(layers,BorderLayout.CENTER);
        stage.add(map,JLayeredPane.DEFAULT_LAYER);
        stage.add(tools,JLayeredPane.PALETTE_LAYER);
        stage.add(card,JLayeredPane.PALETTE_LAYER);
        tools.add(icon("확대",()->map.zoomBy(1.4)));
        tools.add(icon("축소",()->map.zoomBy(1/1.4)));
        tools.add(icon("전체 보기",()->{ map.select(null); map.fitAll(); }));
        map.addPropertyChangeListener("revealing",e->tools.setVisible(!map.isAnimating()));
        buildCard();
        map.setOnSelect(() -> updateCard());
        state.addListener(() -> refresh());
        refresh();
    }

    private JToggleButton motionSwitch(Path setting) {
        JToggleButton toggle=new JToggleButton("모션"){
            @Override protected void paintComponent(Graphics graphics){
                Graphics2D g=(Graphics2D)graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g.setFont(Style.font(12,true));
                g.setColor(isSelected() ? LIGHT : DIM);
                FontMetrics fm=g.getFontMetrics();
                int cy=getHeight()/2;
                g.drawString(getText(),4,cy+(fm.getAscent()-fm.getDescent())/2);
                g.setColor(isSelected() ? GOLD : new Color(76,93,113));
                g.fillRoundRect(32,cy-9,32,18,18,18);
                g.setColor(isSelected() ? NIGHT_TOP : LIGHT);
                g.fillOval(isSelected()?48:34,cy-7,14,14);
                if(isFocusOwner() || getModel().isRollover()){
                    g.setColor(DIM);
                    g.drawRoundRect(30,cy-11,36,22,22,22);
                }
                g.dispose();
            }
        };
        toggle.setPreferredSize(new Dimension(68,40));
        toggle.setOpaque(false);
        toggle.setContentAreaFilled(false);
        toggle.setBorderPainted(false);
        toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggle.getAccessibleContext().setAccessibleName("지도 정령 모션 자동 재생");
        toggle.setSelected(true);
        try {
            if(Files.exists(setting))toggle.setSelected(!Files.readString(setting).trim().equals("off"));
        } catch(IOException ignored){ /* 읽을 수 없으면 기본값 유지 */ }
        toggle.addActionListener(e->{
            if(!toggle.isSelected())map.finishAnim();
            try {
                Files.createDirectories(setting.getParent());
                Files.writeString(setting,toggle.isSelected()?"on":"off");
            } catch(IOException ex){
                app.showToast("모션 설정을 이번 실행에만 적용했어요");
            }
        });
        return toggle;
    }

    private JPanel header(){
        JPanel head=new JPanel(new BorderLayout());
        head.setOpaque(false);
        JPanel bar=new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(0,5,0,5));
        bar.add(icon("뒤로",()->app.goBack()),BorderLayout.WEST);
        JLabel title=Style.text("정령의 지도",17,true,LIGHT);
        title.setHorizontalAlignment(SwingConstants.LEFT);
        bar.add(title);
        JButton info=icon("지도 안내",null);
        info.addActionListener(e->{
            hoveredIcon=null;
            hoveredMark=null;
            updateHint();
            guide.setVisible(true);
            guide.requestFocusInWindow();
        });
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,0,0));
        actions.setOpaque(false);
        JButton replay=icon("모션 다시보기",()->{
            if(map.isAnimating())return;
            Restaurant focus=map.getSelected();
            reveal(lastStage==null?state.progress().getStage():lastStage,
                    focus==null?null:()->map.select(focus));
        });
        map.addPropertyChangeListener("revealing",e->replay.setEnabled(!map.isAnimating()));
        actions.add(motion);
        actions.add(replay);
        actions.add(info);
        bar.add(actions,BorderLayout.EAST);
        head.add(bar,BorderLayout.NORTH);

        JPanel summary=new JPanel(new BorderLayout(8,6));
        summary.setOpaque(false);
        summary.setBorder(new EmptyBorder(4,18,12,18));
        JPanel row=new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(Style.text("불 켜진 가게",14,true,LIGHT),BorderLayout.WEST);
        row.add(count,BorderLayout.EAST);
        summary.add(row,BorderLayout.NORTH);
        summary.add(new ProgressTrack());
        summary.add(nextLine,BorderLayout.SOUTH);
        head.add(summary);
        return head;
    }

    // 지도 단계가 바뀌는 지점과 마지막 야경 완성 지점을 실제 비율로 놓는다.
    private final class ProgressTrack extends JPanel {
        ProgressTrack(){
            super(null);
            setOpaque(false);
            setPreferredSize(new Dimension(10,30));
            for(MapMilestone m:MapMilestone.values()){
                int n=m.getNeed();
                if(n>state.getList().size())continue;
                if(!MapMilestone.STAGES.contains(n))continue;
                add(new Mark(m));
            }
        }
        int position(int n){
            return 10+(int)Math.round((getWidth()-20)*n/(double)Math.max(1,state.getList().size()));
        }
        @Override public void doLayout(){
            for(Component c:getComponents()){
                Mark mark=(Mark)c;
                mark.setBounds(position(mark.point.getNeed())-17,0,34,getHeight());
            }
        }
        @Override protected void paintComponent(Graphics g){
            int n=state.progress().getLitCount();
            g.setColor(new Color(58,74,94));
            g.fillRoundRect(10,5,getWidth()-20,4,4,4);
            g.setColor(GOLD);
            g.fillRoundRect(10,5,position(n)-10,4,4,4);
        }
    }

    private final class Mark extends JButton {
        final MapMilestone point;
        Mark(MapMilestone m){
            point=m;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            String tip=m.getNeed()+"곳 · "+m.getText();
            setRolloverEnabled(true);
            getModel().addChangeListener(e->{
                if(getModel().isRollover()) hoveredMark=point;
                else if(hoveredMark==point) hoveredMark=null;
                updateHint();
            });
            getAccessibleContext().setAccessibleName(tip);
            addActionListener(e->{
                if(selectedMark==point){resetHint();return;}
                selectedMark=point;
                hintTimer.restart();
                updateHint();
            });
        }
        @Override protected void paintComponent(Graphics graphics){
            Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            boolean reached=point.reached(state.progress().getLitCount());
            boolean active=selectedMark==point || isFocusOwner() || getModel().isRollover();
            Color ink=reached || active?GOLD:DIM;
            int x=getWidth()/2;
            g.setColor(NIGHT_TOP);
            g.fillOval(x-7,0,14,14);
            g.setColor(ink);
            if(point==MapMilestone.FESTIVAL){
                g.fillPolygon(new int[]{x,x+6,x,x-6},new int[]{1,7,13,7},4);
            }else{
                g.fillOval(x-5,2,10,10);
            }
            if(!reached){
                g.setColor(NIGHT_TOP);
                g.fillOval(x-3,4,6,6);
            }
            g.setColor(ink);
            g.setFont(Style.font(11,true));
            String number=String.valueOf(point.getNeed());
            g.drawString(number,x-g.getFontMetrics().stringWidth(number)/2,27);
            g.dispose();
        }
    }

    private void resetHint(){
        hintTimer.stop();
        selectedMark=null;
        updateHint();
    }

    private void updateHint(){
        int n=state.progress().getLitCount();
        MapMilestone preview=hoveredMark!=null?hoveredMark:selectedMark;
        MapMilestone m=preview!=null?preview:MapMilestone.nextFor(n);
        String change=m==null?"":m.getText();
        String line=m==null?"6단계 · 대학가 빛 축제로 야경을 완성했어요":(m.getNeed()-n)+"곳 더 밝히면 "+change;
        if(preview!=null){
            String label="지도 "+MapMilestone.stage(m.getNeed())+"단계";
            line=m.getNeed()+"곳 · "+label+"  "+change;
        }
        nextLine.setText(line);
        nextLine.setForeground(preview==null?DIM:GOLD);
        repaint();
    }

    private JPanel buildGuide(){
        JPanel shade=new JPanel(new GridBagLayout()){
            @Override protected void paintComponent(Graphics g){
                g.setColor(new Color(2,7,16,145));
                g.fillRect(0,0,getWidth(),getHeight());
            }
        };
        shade.setOpaque(false);
        shade.setFocusable(true);
        shade.setFocusCycleRoot(true);
        shade.addMouseListener(new java.awt.event.MouseAdapter(){
            @Override public void mousePressed(java.awt.event.MouseEvent e){closeGuide();}
        });
        shade.addMouseWheelListener(e->e.consume());
        shade.registerKeyboardAction(e->closeGuide(),KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        JPanel panel=surface(new BorderLayout(0,6),new Color(25,40,59));
        panel.setBorder(new EmptyBorder(6,17,15,12));
        panel.addMouseListener(new java.awt.event.MouseAdapter(){});
        JPanel top=new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Style.text("지도 안내",16,true,LIGHT));
        top.add(icon("닫기",() -> closeGuide()),BorderLayout.EAST);
        panel.add(top,BorderLayout.NORTH);
        JPanel rows=new JPanel(new GridLayout(4,1));
        rows.setOpaque(false);
        String[][] items={{"가게 정보","건물을 눌러 가게 목록 보기"},{"확대·이동","휠로 확대·축소, 드래그로 이동"},
                          {"성장 단계","진행선 숫자에 올리거나 눌러 보기"},{"불 켜기","같은 가게 방문 1회 또는 배달 2회"}};
        for(String[] item:items){
            JPanel row=new JPanel(new BorderLayout());
            row.setOpaque(false);
            JLabel label=Style.text(item[0],12,true,GOLD);
            label.setPreferredSize(new Dimension(70,31));
            row.add(label,BorderLayout.WEST);
            row.add(Style.text(item[1],12,false,LIGHT));
            rows.add(row);
        }
        panel.add(rows);
        JLabel note=Style.text(state.isRealData()?"실제 위치를 바탕으로 그린 약도예요.":"가상 식당을 표시한 시연용 약도예요.",11,false,DIM);
        note.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,new Color(62,79,101)),new EmptyBorder(10,0,0,0)));
        JPanel notes=new JPanel(new BorderLayout(0,3));
        notes.setOpaque(false);
        notes.add(note,BorderLayout.NORTH);
        notes.add(Style.text("© OpenStreetMap contributors · OpenFreeMap",10,false,DIM),BorderLayout.SOUTH);
        panel.add(notes,BorderLayout.SOUTH);
        GridBagConstraints c=new GridBagConstraints();
        c.weightx=1;
        c.fill=GridBagConstraints.HORIZONTAL;
        c.insets=new Insets(0,16,0,16);
        shade.add(panel,c);
        return shade;
    }

    boolean closeGuide(){
        if(!guide.isVisible())return false;
        guide.setVisible(false);
        return true;
    }

    @Override protected void paintChildren(Graphics graphics){
        super.paintChildren(graphics);
        JButton button=hoveredIcon;
        if(button==null || !button.isShowing() || guide.isVisible())return;
        Point p=SwingUtilities.convertPoint(button,0,0,this);
        Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(Style.font(11,true));
        String text=button.getAccessibleContext().getAccessibleName();
        FontMetrics fm=g.getFontMetrics();
        int w=fm.stringWidth(text)+22, h=26;
        boolean side=button.getParent()==tools;
        int x=side?p.x-w-8:p.x+(button.getWidth()-w)/2;
        int y=side?p.y+(button.getHeight()-h)/2:p.y+button.getHeight()+3;
        x=Math.max(8,Math.min(x,getWidth()-w-8));
        y=Math.max(8,Math.min(y,getHeight()-h-8));
        g.setColor(new Color(25,40,59));
        g.fillRoundRect(x,y,w,h,16,16);
        g.setColor(new Color(78,99,126));
        g.drawRoundRect(x,y,w,h,16,16);
        g.setColor(LIGHT);
        g.drawString(text,x+11,y+(h-fm.getHeight())/2+fm.getAscent());
        g.dispose();
    }

    private void buildCard(){
        card.setBorder(new EmptyBorder(6,15,6,8));
        rows.setOpaque(false);
        JScrollPane scroll = new JScrollPane(rows);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(ROW_H);
        card.add(scroll);
        card.addMouseListener(new java.awt.event.MouseAdapter(){});
    }

    private JPanel shopRow(Restaurant r, boolean first){
        JPanel row=new JPanel(new BorderLayout());
        row.setPreferredSize(new Dimension(220,ROW_H));
        row.setOpaque(false);
        JPanel top=new JPanel(new BorderLayout(4,0));
        top.setOpaque(false);
        if(!first) top.setBorder(BorderFactory.createMatteBorder(1,0,0,0,new Color(220,236,255,46)));
        top.add(Style.text(r.getName(), 15, true, LIGHT));
        if(first) top.add(icon("닫기",()->map.select(null)),BorderLayout.EAST);
        top.setPreferredSize(new Dimension(220,NAME_H));
        row.add(top,BorderLayout.NORTH);

        ProgressService p=state.progress();
        String info=r.getCategoryLabel()+" · "+r.getDistance()+"m";
        if(p.isLit(r.getId())) info+=" · 내가 밝힌 가게";
        else if(p.deliveryCount(r.getId())>0)
            info+=" · 배달 "+p.deliveryCount(r.getId())+"/"+ProgressService.DELIVERY_TO_LIGHT;
        JPanel actions=new JPanel(new GridLayout(2,1));
        actions.setOpaque(false);
        actions.add(cardLink(info,"상세 보기",()->app.openDetail(r)));
        actions.add(cardLink(reviewLine(r),"정령들의 후기",()->app.openVoices(r)));
        row.add(actions,BorderLayout.CENTER);
        return row;
    }

    private String reviewLine(Restaurant r){
        Experience latest=null;
        for(Experience e:state.getMine())
            if(e.getShopId().equals(r.getId()) && (latest==null || e.getDate().isAfter(latest.getDate()))) latest=e;
        if(latest!=null){
            String date=latest.getDate().getMonthValue()+"."+latest.getDate().getDayOfMonth();
            return date+" "+latest.getMode().getLabel()+" · "+latest.answerText();
        }
        ShopVoices v=state.voicesOf(r.getId());
        if(v.getValid()==0) return v.getWithText().isEmpty()?"아직 후기가 없어요":"후기 글 "+v.getWithText().size()+"건";
        return "다 좋았어요 "+v.getGood()+" · 아쉬웠어요 "+v.getBad();
    }

    // 설명과 오른쪽 링크 사이의 여백도 같은 버튼에 포함한다.
    private JButton cardLink(String summary,String title,Runnable action){
        MotionButton button=new MotionButton();
        button.setLayout(new BorderLayout(6,0));
        button.setContentAreaFilled(false);
        button.setBorder(new EmptyBorder(0,0,0,4));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getAccessibleContext().setAccessibleName(title+" · "+summary);
        button.add(Style.text(summary,12,false,DIM),BorderLayout.CENTER);
        JPanel link=new JPanel(new BorderLayout(3,0));
        link.setOpaque(false);
        link.add(Style.text(title,13,true,GOLD),BorderLayout.CENTER);
        link.add(new Chevron(Chevron.Dir.RIGHT,GOLD),BorderLayout.EAST);
        button.add(link,BorderLayout.EAST);
        // 세로로 끌어 목록을 넘긴 뒤 같은 줄에서 놓아도 화면이 열리지 않게 한다.
        java.awt.event.MouseAdapter drag=new java.awt.event.MouseAdapter(){
            private int startY;
            @Override public void mousePressed(java.awt.event.MouseEvent e){ startY=e.getYOnScreen(); }
            @Override public void mouseDragged(java.awt.event.MouseEvent e){
                if(Math.abs(e.getYOnScreen()-startY)<6) return;
                button.getModel().setArmed(false);
                button.getModel().setPressed(false);
            }
        };
        button.addMouseListener(drag);
        button.addMouseMotionListener(drag);
        button.addActionListener(e->action.run());
        return button;
    }

    private static JPanel surface(LayoutManager layout){
        return surface(layout,new Color(15,26,42,244));
    }

    private static JPanel surface(LayoutManager layout,Color fill){
        JPanel panel=new JPanel(layout){
            @Override protected void paintComponent(Graphics graphics){
                Graphics2D g=(Graphics2D)graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(fill);
                g.fillRoundRect(0,0,getWidth(),getHeight(),24,24);
                g.setColor(new Color(220,236,255,52));
                g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,24,24);
                g.dispose();
            }
        };
        panel.setOpaque(false);
        return panel;
    }

    private JButton icon(String name,Runnable action){
        JButton button=new MotionButton(){
            @Override protected void paintComponent(Graphics graphics){
                Graphics2D g=(Graphics2D)graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(getWidth()/2,getHeight()/2);
                if(getModel().isRollover() || isFocusOwner()){
                    g.setColor(new Color(255,255,255,24));
                    g.fillRoundRect(-16,-16,32,32,16,16);
                }
                g.setColor(getModel().isPressed()?GOLD:LIGHT);
                g.setStroke(new BasicStroke(1.7f,1,1));
                if(!isEnabled())g.setColor(DIM);
                switch (name) {
                    case "모션 다시보기":
                        g.drawArc(-8,-8,16,16,90,-300);
                        g.drawLine(0,-8,4,-12);
                        g.drawLine(0,-8,4,-4);
                        g.fillPolygon(new int[]{-2,-2,4},new int[]{-4,4,0},3);
                        break;
                    case "뒤로":
                        g.drawLine(3,-8,-5,0);
                        g.drawLine(-5,0,3,8);
                        break;
                    case "지도 안내":
                        g.drawOval(-9,-9,18,18);
                        g.drawLine(0,0,0,4);
                        g.fillOval(-1,-5,2,2);
                        break;
                    case "확대":
                        g.drawLine(-7,0,7,0);
                        g.drawLine(0,-7,0,7);
                        break;
                    case "축소":
                        g.drawLine(-7,0,7,0);
                        break;
                    case "전체 보기":
                        for (int i = 0; i < 4; i++) {
                            g.drawLine(-8,-3,-8,-8);
                            g.drawLine(-8,-8,-3,-8);
                            g.rotate(Math.PI/2);
                        }
                        break;
                    case "닫기":
                        g.drawLine(2,-5,12,5);
                        g.drawLine(2,5,12,-5);
                        break;
                }
                g.dispose();
            }
        };
        button.setPreferredSize(new Dimension(40,40));
        if(!name.equals("닫기"))button.addMouseListener(new java.awt.event.MouseAdapter(){
            @Override public void mouseEntered(java.awt.event.MouseEvent e){
                if(button.isEnabled())hoveredIcon=button;
                MapScreen.this.repaint();
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e){
                if(hoveredIcon==button)hoveredIcon=null;
                MapScreen.this.repaint();
            }
            @Override public void mousePressed(java.awt.event.MouseEvent e){mouseExited(e);}
        });
        button.getAccessibleContext().setAccessibleName(name);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        if(action!=null)button.addActionListener(e->action.run());
        return button;
    }

    private void refresh(){
        if (lastStage != state.progress().getStage() || state.isDemo()) map.cancelReveal();
        lastStage = state.progress().getStage();
        int n=state.progress().getLitCount();
        count.setText(n+" / "+state.getList().size()+"곳");
        resetHint();
        updateCard();
    }

    private void updateCard(){
        rows.removeAll();
        for (Restaurant shop : map.choices()) rows.add(shopRow(shop, rows.getComponentCount()==0));
        ((JViewport)rows.getParent()).setViewPosition(new Point());
        card.setVisible(!map.choices().isEmpty());
        rows.revalidate();
        stage.revalidate();
        stage.repaint();
    }

	void enter(Restaurant focus) {
		if (focus == null) {
			autoReveal(state.progress().getStage(), null);
			return;
		}
		resetHint();
		lastStage = state.progress().getStage();
		map.cancelReveal();
		map.fitAll();
		map.focus(focus);
	}

	// 자동 연출을 꺼도 점등 결과, 가게 선택과 경험치 안내는 그대로 실행한다.
	private void autoReveal(SpiritStage stage, Runnable end) {
		if (motion.isSelected()) {
			reveal(stage,end);
			return;
		}
		lastStage=stage;
		resetHint();
		map.cancelReveal();
		map.select(null);
		map.fitAll();
		if (end!=null) end.run();
	}

	private void reveal(SpiritStage stage, Runnable end) {
		lastStage=stage;
		resetHint();
		map.revealCity(stage,end);
	}

	void leave() {
        closeGuide();
        hoveredIcon=null;
        hoveredMark=null;
		resetHint();
		map.cancelReveal();
	}

	// 새로 불이 켜진 가게의 연출. 끝나면 정령 단계·지도 변화를 짧게 알려 준다
	void playLighting(Restaurant shop, ProgressService.Change change) {
		autoReveal(change.stageAfter, () -> {
			map.select(shop);
			app.showGain(change.xpAfter - ProgressService.XP_PER_REVIEW,
					shop.getName() + "에 불이 켜졌어요" + (change.milestone == null ? "" : "\n" + change.milestone.getText()));
			updateCard();
		});
	}

	NeighborhoodMapPanel getMap() { return map; }
}
