import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import javax.swing.*;

// 정령의 지도: 정문~역 큰길의 밤 약도 위에 식당을 놓고, 내가 다녀온 가게에 불을 켠다.
// 불을 켤 때마다 그 가게 둘레가 물들고, 이정표마다 장식이 더해져 거리 그림이 점점 달라진다.
//  - 바탕(길·건물·장식·불)은 지도 크기의 그림 한 장에 미리 그려 두고, 기록이 바뀔 때만 다시 그린다
//  - 화면에는 그 그림을 확대·이동해서 그리고, 글씨와 불 켜기 연출만 매번 그린다
class NeighborhoodMapPanel extends JComponent {
	static final Color NIGHT = new Color(8, 12, 19);


	private final AppState state;
	private final MapLayout layout;
	private final WalkScene scene;
	private final Timer ambient = new Timer(50, e -> repaint());
	private BufferedImage[] levels;
	private BufferedImage base;              // 미리 그린 지도
	private Set<String> baseLit = new HashSet<>();   // base를 그릴 때 불이 켜져 있던 가게
	private int baseLitCount = -1;


	private double camX, camY, scale = -1;   // 화면 가운데에 오는 지도 좌표와 배율
	private Restaurant selected;
	private List<Restaurant> hovered = List.of(), choices = List.of();
	List<Restaurant> choices() { return choices; }
	List<Restaurant> hovered() { return hovered; }

	private void hover(List<Restaurant> hits) {
		if (hovered.equals(hits)) return;
		hovered = hits;
		setCursor(Cursor.getPredefinedCursor(hits.isEmpty() ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
		repaint();
	}
	private long selectionStart;
    private Rectangle toolBounds, cardBounds;

    void setOverlayBounds(Rectangle tools, Rectangle card) {
        toolBounds=tools;
        cardBounds=card;
    }
	private Point pressAt;
	private double pressCamX, pressCamY;
	private boolean dragged;
	private Runnable onSelect;

	// 불 켜기 연출
	private final Timer timer = new Timer(16, e -> tick());
	private SpiritEffect reveal;
	private long animStart;
	private Runnable animEnd;
	static final int ANIM_MS = 3500;

	NeighborhoodMapPanel(AppState state) {
		this.state = state;
		this.layout = state.getLayout();
		scene = new WalkScene(layout, state.getList());
		addHierarchyListener(e -> {
			if (isShowing()) ambient.start();
			else ambient.stop();
		});
		setOpaque(true);
		MouseAdapter m = new MouseAdapter() {
			@Override public void mouseMoved(MouseEvent e) {
				if (!isAnimating()) hover(shopsAt(e.getPoint()));
			}
			@Override public void mouseExited(MouseEvent e) { hover(List.of()); }
			@Override public void mousePressed(MouseEvent e) {
				hover(List.of());
				if (isAnimating()) { pressAt = null; finishAnim(); return; }   // 연출 중에 누르면 바로 끝낸다
				pressAt = e.getPoint();
				pressCamX = camX;
				pressCamY = camY;
				dragged = false;
			}
			@Override public void mouseDragged(MouseEvent e) {
				if (pressAt == null) return;
				int dx = e.getX() - pressAt.x, dy = e.getY() - pressAt.y;
				if (!dragged && Math.abs(dx) + Math.abs(dy) < 5) return;
				dragged = true;
				camX = pressCamX - dx / scale;
				camY = pressCamY - dy / scale;
				clampCamera();
				repaint();
			}
			@Override public void mouseReleased(MouseEvent e) {
				if (pressAt != null && !dragged) {
					choose(shopsAt(e.getPoint()));
				}
				pressAt = null;
			}
			@Override public void mouseWheelMoved(MouseWheelEvent e) {
				zoomAt(e.getPoint(), Math.pow(1.15, -e.getPreciseWheelRotation()));
			}
		};
		addMouseListener(m);
		addMouseMotionListener(m);
		addMouseWheelListener(m);
		addComponentListener(new java.awt.event.ComponentAdapter() {
			@Override public void componentResized(java.awt.event.ComponentEvent e) {
				if (isAnimating() || scale < 0 || scale < fitScale()) fitAll();
				clampCamera();
			}
		});
		state.addListener(this::repaint);
	}

	void setOnSelect(Runnable r) { onSelect = r; }

	Restaurant getSelected() { return selected; }

	void select(Restaurant r) {
		choose(r == null ? List.of() : List.of(r));
	}

	private void choose(List<Restaurant> hits) {
		hover(List.of());
		choices = hits;
		selected = hits.isEmpty() ? null : hits.get(0);
		selectionStart = System.nanoTime();
		if (onSelect != null) onSelect.run();
		repaint();
	}

	// ---------- 확대·이동 ----------

	double fitScale() {
		if (getWidth() == 0 || getHeight() == 0) return 0.3;
		return Math.min(getWidth() / (double) layout.width, getHeight() / (double) layout.height);
	}

	void fitAll() {
		hover(List.of());
		scale = fitScale();
		camX = layout.width / 2.0;
		camY = layout.height / 2.0;
		repaint();
	}

	void zoomBy(double k) {
		zoomAt(new Point(getWidth() / 2, getHeight() / 2), k);
		if (k > 1 && selected != null) {
			camX = scene.at(selected).x;
			camY = scene.at(selected).y;
			clampCamera();
		}
	}

	private void zoomAt(Point p, double k) {
		hover(List.of());
		if (isAnimating()) finishAnim();
		if (scale < 0) fitAll();
		double wx = camX + (p.x - getWidth() / 2.0) / scale, wy = camY + (p.y - getHeight() / 2.0) / scale;
		scale = Math.max(fitScale(), Math.min(Math.max(4.0, fitScale()*8), scale * k));
		camX = wx - (p.x - getWidth() / 2.0) / scale;
		camY = wy - (p.y - getHeight() / 2.0) / scale;
		clampCamera();
		repaint();
	}

	// 가게를 가운데에 두고 알아보기 좋게 확대한다
	void focus(Restaurant r) {
		if (scale < 0) fitAll();
		scale = Math.max(scale, Math.max(1.55, fitScale() * 4));
		camX = scene.at(r).x;
		camY = scene.at(r).y;
		clampCamera();
		select(r);
	}

	private void clampCamera() {
		double hw = getWidth() / 2.0 / scale, hh = getHeight() / 2.0 / scale;
		camX = hw * 2 >= layout.width ? layout.width / 2.0 : Math.max(hw, Math.min(layout.width - hw, camX));
		camY = hh * 2 >= layout.height ? layout.height / 2.0 : Math.max(hh, Math.min(layout.height - hh, camY));
	}

	private double sx(double x) { return (x - camX) * scale + getWidth() / 2.0; }
	private double sy(double y) { return (y - camY) * scale + getHeight() / 2.0; }

	private double distance(Point p, Restaurant shop) {
		Point q = scene.at(shop);
		return p.distance(sx(q.x), sy(q.y));
	}

	private List<Restaurant> shopsAt(Point p) {
		double radius = Math.max(15, Math.min(38, scale * 38));
		List<Restaurant> hits = new java.util.ArrayList<>();
		for (Restaurant shop : state.getList().getAll())
			if (distance(p, shop) < radius) hits.add(shop);
		hits.sort(java.util.Comparator.comparingDouble(shop -> distance(p, shop)));
		return hits;
	}

	private void paintNames(Graphics2D g) {
		if (hovered.isEmpty()) return;
		Point q = scene.at(hovered.get(0));
		g.setFont(Style.font(12, true));
		FontMetrics fm = g.getFontMetrics();
		int w = 0, h = hovered.size()*20+10;
		for (Restaurant shop : hovered) w = Math.max(w, fm.stringWidth(shop.getName())+24);
		w = Math.min(w, getWidth()-12);
		int x = Math.max(6, Math.min(getWidth()-w-6, (int)sx(q.x)-w/2));
		int y = (int)sy(q.y)-h-20;
		if (y < 6) y = (int)sy(q.y)+20;
		g.setColor(new Color(12,24,40,250));
		g.fillRoundRect(x,y,w,h,16,16);
		g.setColor(new Color(92,113,138));
		g.drawRoundRect(x,y,w,h,16,16);
		g.clipRect(x+6,y,w-12,h);
		for (int i=0; i<hovered.size(); i++) {
			g.setColor(i==0 ? new Color(255,205,126) : Color.WHITE);
			g.drawString(hovered.get(i).getName(),x+12,y+20+i*20);
		}
	}

	// ---------- 불 켜기 연출 ----------

	void revealCity(SpiritStage stage, Runnable onEnd) {
		finishAnim();
		select(null);
		fitAll();
		ensureBase();
		reveal = scene.reveal(stage,baseLit);
		reveal.prepareFinale(scale * (getGraphicsConfiguration()==null ? 1 : getGraphicsConfiguration().getDefaultTransform().getScaleX()));
		animEnd = onEnd;
		animStart = System.nanoTime();
		timer.start();
		firePropertyChange("revealing",false,true);
		repaint();
	}

	boolean isAnimating() { return reveal != null; }

	private double progress() {
		return (System.nanoTime()-animStart)/(ANIM_MS*1_000_000.0);
	}

	private void tick() {
		if (progress() >= 1) finishAnim();
		else repaint();
	}

	void finishAnim() {
		timer.stop();
		boolean active = isAnimating();
		if(active) reveal.stopFinale();
		reveal = null;
		if(active) firePropertyChange("revealing",true,false);
		Runnable end = animEnd;
		animEnd = null;
		repaint();
		if (end != null) end.run();
	}

	void cancelReveal() {
		animEnd = null;
		finishAnim();
	}

	private void ensureBase() {
		Set<String> lit = new HashSet<>(state.progress().getLitShops());
		if (base != null && lit.equals(baseLit) && lit.size() == baseLitCount) return;
		baseLit = lit;
		baseLitCount = lit.size();
		base = scene.paint(lit);
		levels = reducedLevels(base);
	}

	// 2×2 픽셀씩 평균을 내서 저배율에서도 얇은 보도 경계가 끊기지 않게 한다.
	static BufferedImage[] reducedLevels(BufferedImage original) {
		BufferedImage[] images = new BufferedImage[5];
		images[0] = original;
		for (int i = 1; i < images.length; i++) {
			BufferedImage src = images[i-1];
			BufferedImage dst = new BufferedImage(src.getWidth()/2, src.getHeight()/2, BufferedImage.TYPE_INT_RGB);
			Graphics2D layer = dst.createGraphics();
			layer.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			layer.drawImage(src, 0, 0, dst.getWidth(), dst.getHeight(), null);
			layer.dispose();
			images[i] = dst;
		}
		return images;
	}

	static BufferedImage forWidth(BufferedImage[] images, double pixels) {
		int i = 0;
		while (i+1 < images.length && images[i+1].getWidth() >= pixels*.85) i++;
		return images[i];
	}

	@Override
	protected void paintComponent(Graphics g) {
		if (scale < 0) fitAll();
		ensureBase();
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g2.setColor(NIGHT);
		g2.fillRect(0, 0, getWidth(), getHeight());
		BufferedImage surface = forWidth(levels, layout.width * scale * g2.getTransform().getScaleX());
		AffineTransform placement = AffineTransform.getTranslateInstance(sx(0), sy(0));
		placement.scale(layout.width * scale / surface.getWidth(), layout.height * scale / surface.getHeight());
		g2.drawImage(surface, placement, null);

		Graphics2D world = (Graphics2D) g2.create();
		world.translate(sx(0), sy(0));
		world.scale(scale, scale);
		world.clipRect(0, 0, layout.width, layout.height);
		double zoom = scale / fitScale();
		scene.water(world, baseLit, System.nanoTime() / 1e9);
		Set<String> visible = isAnimating() ? Set.of() : baseLit;
		scene.details(world, visible, zoom);
		scene.animate(world, visible, System.nanoTime() / 1e9, zoom, baseLit.size());
		if (isAnimating()) {
			reveal.paint(world,progress());
			world.dispose();
			g2.dispose();
			return;
		}
		world.dispose();

		java.util.List<Rectangle> placed = new java.util.ArrayList<>();
		if (toolBounds != null) placed.add(toolBounds);
        if (cardBounds != null) placed.add(cardBounds);
        if (selected != null) {
            double x = sx(scene.at(selected).x), y = sy(scene.at(selected).y);
			double t = Math.min(1, (System.nanoTime() - selectionStart) / 1.6e9);
			int alpha = (int)(228 - 134 * Math.pow(Math.sin(2 * Math.PI * t), 2));
			g2.setColor(new Color(255, 255, 255, alpha));
			g2.setStroke(new BasicStroke(1.5f));
			double r = Math.max(14, 34 * scale);
			g2.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
			for (double offset : new double[]{-r-12, r+12, -r-36, r+36, -r-60}) {
				int before = placed.size();
				label(g2, selected.getName(), x, y + offset, 13, true, placed);
				if (placed.size() > before) break;
			}
		}
		label(g2, "한성대학교 정문", sx(scene.gate.x), sy(scene.gate.y+125), 12, true, placed);
		label(g2, "한성대입구역 2번 출구", sx(scene.station.x), sy(scene.station.y-111), 12, true, placed);
		if (zoom > 5) {
			Composite original = g2.getComposite();
			g2.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1, zoom-5)));
			for (Restaurant r : state.getList().getAll()) {
				if (r == selected) continue;
				Point p = scene.at(r);
				label(g2, r.getName(), sx(p.x), sy(p.y+26), 11, false, placed);
			}
			g2.setComposite(original);
		}

		paintNames(g2);
		g2.dispose();
	}

	// 어두운 바탕 위에 잘 읽히는 글씨: 반투명 알약 위에 흰 글자. 다른 이름표와 겹치면 그리지 않는다
	private void label(Graphics2D g2, String text, double cx, double cy, int size, boolean strong, java.util.List<Rectangle> placed) {
		g2.setFont(Style.font(size, strong));
		FontMetrics fm = g2.getFontMetrics();
		int w = fm.stringWidth(text) + 12, h = fm.getHeight() + 2;
		int x = (int) Math.round(cx - w / 2.0), y = (int) Math.round(cy - h / 2.0);
		if (cx < 0 || cx > getWidth() || y < 0 || y+h > getHeight()) return;
		x = Math.max(2, Math.min(getWidth()-w-2,x));
		Rectangle box = new Rectangle(x - 2, y - 1, w + 4, h + 2);
		for (Rectangle p : placed) if (p.intersects(box)) return;
		placed.add(box);
		g2.setColor(new Color(7, 15, 26, strong ? 178 : 154));
		g2.fillRoundRect(x, y, w, h, 9, 9);
		g2.setColor(strong ? Color.WHITE : new Color(224, 222, 240));
		g2.drawString(text, x + 6, y + 1 + fm.getAscent());
	}

	static void glow(Graphics2D g2, double x, double y, double r, Color c, float alpha) {
		if (alpha <= 0 || r <= 0) return;
		int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
		g2.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[] {0f, 1f},
				new Color[] {new Color(c.getRed(), c.getGreen(), c.getBlue(), a), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
		g2.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
	}

}
