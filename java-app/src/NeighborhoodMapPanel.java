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
//  - 전체 보기에는 축소본을 쓰고, 확대 시에는 현재 화면 근처만 원본에서 다시 그린다.
//  - 정지 배경을 재사용하고 가게, 물결, 글씨와 점등 연출을 그 위에 얹는다.
class NeighborhoodMapPanel extends JComponent {
	static final Color NIGHT = new Color(8, 12, 19);


	private final AppState state;
	private final MapLayout layout;
	private final WalkScene scene;
	private final Timer ambient = new Timer(50, e -> { if (!isAnimating()) repaint(); });
	private BufferedImage[] levels;
	private BufferedImage closeUp;
	private Rectangle closeBounds;
	private double closeDensity;
	private Set<String> baseLit = new HashSet<>();   // base를 그릴 때 불이 켜져 있던 가게
	private MapSeason baseSeason, previewSeason;

	MapSeason previewSeason() { return previewSeason; }

	MapSeason currentSeason() {
		return previewSeason != null ? previewSeason : MapSeason.of(state.today().getMonth());
	}

	void previewSeason(MapSeason season) {
		previewSeason = season;
		repaint();
	}


	private double camX, camY, scale = -1;   // 화면 가운데에 오는 지도 좌표와 배율
	private Restaurant selected;
	private final Timer zoomTimer=new Timer(16,e->stepZoom());
	private Point zoomPivot, zoomCenter;
	private double zoomTarget;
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
	private MotionSound music;
	private RevealLayers layers;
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
				if (!isAnimating() && !zoomTimer.isRunning()) hover(shopsAt(e.getPoint()));
			}
			@Override public void mouseExited(MouseEvent e) { hover(List.of()); }
			@Override public void mousePressed(MouseEvent e) {
				hover(List.of());
				if (isAnimating()) { pressAt = null; finishAnim(); return; }   // 연출 중에 누르면 바로 끝낸다
				zoomTimer.stop();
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
				zoomAt(e.getPoint(), Math.pow(1.15, -e.getPreciseWheelRotation()),null);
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
		state.addListener(() -> repaint());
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
		zoomTimer.stop();
		hover(List.of());
		scale = fitScale();
		camX = layout.width / 2.0;
		camY = layout.height / 2.0;
		repaint();
	}

	void zoomBy(double k) {
		Point center=k>1 && selected!=null ? scene.position(selected,scale/fitScale()):null;
		zoomAt(new Point(getWidth()/2,getHeight()/2),k,center);
	}

	private void zoomAt(Point p, double k,Point center) {
		zoomCenter=center;
		hover(List.of());
		if (isAnimating()) finishAnim();
		if (scale < 0) fitAll();
		zoomPivot=p;
		double start=zoomTimer.isRunning()?zoomTarget:scale;
		zoomTarget=Math.max(fitScale(),Math.min(Math.max(4.0,fitScale()*8),start*k));
		if(isShowing()) zoomTimer.start();
		else stepZoom();
	}

	private void stepZoom(){
		Point p=zoomPivot;
		double next=scale+(zoomTarget-scale)*.33;
		if(!isShowing() || Math.abs(zoomTarget-next)<.002){
			next=zoomTarget;
			zoomTimer.stop();
		}
		double wx = camX + (p.x - getWidth() / 2.0) / scale, wy = camY + (p.y - getHeight() / 2.0) / scale;
		scale=next;
		if (choices.size()>1 && !WalkScene.grouped(scale/fitScale())) select(null);
		camX = zoomCenter==null ? wx - (p.x - getWidth() / 2.0) / scale : zoomCenter.x;
		camY = zoomCenter==null ? wy - (p.y - getHeight() / 2.0) / scale : zoomCenter.y;
		clampCamera();
		repaint();
	}

	// 가게를 가운데에 두고 알아보기 좋게 확대한다
	void focus(Restaurant r) {
		zoomTimer.stop();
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

	// 겹치는 클릭 여백에 이웃 가게가 섞이지 않게 가장 가까운 건물 하나만 고른다.
	private List<Restaurant> shopsAt(Point p) {
		double zoom=scale/fitScale();
		boolean overview=WalkScene.grouped(zoom);
		double nearest=Double.POSITIVE_INFINITY;
		List<Restaurant> hits=List.of();
		for(ShopBlock block:scene.blocks()){
			for(Restaurant r:block.members()){
				Point q=scene.position(r,zoom);
				double d=p.distance(sx(q.x),sy(q.y));
				double radius=Math.max(15,scale*(overview?34*block.scale():35));
				if(d<radius && d<nearest){
					nearest=d;
					hits=overview?block.members():List.of(r);
				}
				if(overview)break;
			}
		}
		return hits;
	}

	private void paintNames(Graphics2D g) {
		if (hovered.isEmpty()) return;
		Point q = scene.position(hovered.get(0),scale/fitScale());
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
			g.setColor(baseLit.contains(hovered.get(i).getId()) ? new Color(255,205,126) : Color.WHITE);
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
		animEnd = onEnd;
		animStart = System.nanoTime();
		music = new MotionSound();
		music.play(MotionSound.file(stage), animStart);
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
		if(active) {
			music.stop();
			reveal.stopFinale();
		}
		reveal = null;
		layers = null;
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
		MapSeason season = currentSeason();
		if (levels != null && lit.equals(baseLit) && season == baseSeason) return;
		layers = null;
		baseLit = lit;
		baseSeason = season;
		closeUp = null;
		levels = reducedLevels(scene.paint(lit, season));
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

	private void paintGround(Graphics2D g) {
		double device = g.getTransform().getScaleX();
		double density = scale * device;
		int left = (int)Math.round(-sx(0)*device), top = (int)Math.round(-sy(0)*device);
		int w = (int)Math.ceil(getWidth()*device), h = (int)Math.ceil(getHeight()*device);
		if (density > levels[0].getWidth()/(double)layout.width && !zoomTimer.isRunning()) {
			// 화면 주변 여백까지 한 번 그려 두면 짧은 드래그와 물결 애니메이션에 재사용할 수 있다.
			if (closeUp == null || closeDensity != density || !closeBounds.contains(left, top, w, h)) {
				Rectangle next = new Rectangle(left, top, w, h);
				next.grow(72,72);
				if (closeUp != null && closeDensity == density &&
						closeUp.getWidth() == next.width && closeUp.getHeight() == next.height) {
					scene.paintGround(closeUp, baseLit, baseSeason, density, next, closeBounds);
				} else {
					closeUp = scene.paintRegion(baseLit, baseSeason, density, next);
				}
				closeBounds = next;
				closeDensity = density;
			}
			Graphics2D pixels = (Graphics2D)g.create();
			pixels.clip(new Rectangle2D.Double(sx(0),sy(0),layout.width*scale,layout.height*scale));
			pixels.scale(1/device,1/device);
			pixels.drawImage(closeUp,closeBounds.x-left,closeBounds.y-top,null);
			pixels.dispose();
			return;
		}
		BufferedImage surface = forWidth(levels, layout.width * density);
		AffineTransform placement = AffineTransform.getTranslateInstance(sx(0), sy(0));
		placement.scale(layout.width * scale / surface.getWidth(), layout.height * scale / surface.getHeight());
		g.drawImage(surface, placement, null);
	}

	private Graphics2D worldGraphics(Graphics2D g) {
		Graphics2D world = (Graphics2D) g.create();
		world.translate(sx(0), sy(0));
		world.scale(scale, scale);
		world.clipRect(0, 0, layout.width, layout.height);
		if (world.getTransform().getScaleX() > 2)
			world.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		return world;
	}

	// 연출 중 카메라는 고정된다. 바닥과 가게를 화면의 실제 픽셀 크기로 한 번만 그려 둔다.
	// 물결은 가게 뒤, 점등과 정령은 가게 앞에 그대로 합성한다.
	private final class RevealLayers {
		final double device;
		final int width = getWidth(), height = getHeight();
		final BufferedImage ground, shops, frame;

		RevealLayers(double device, RenderingHints hints) {
			this.device = device;
			int w = (int)Math.ceil(width * device), h = (int)Math.ceil(height * device);
			ground = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
			shops = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
			frame = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
			Graphics2D g = ground.createGraphics();
			g.setRenderingHints(hints);
			g.scale(device, device);
			g.setColor(NIGHT);
			g.fillRect(0, 0, width, height);
			paintGround(g);
			g.dispose();
			g = shops.createGraphics();
			g.setRenderingHints(hints);
			g.scale(device, device);
			Graphics2D world = worldGraphics(g);
			scene.details(world, Set.of(), 1);
			world.dispose();
			g.dispose();
		}

		void paint(Graphics2D target) {
			Graphics2D g = frame.createGraphics();
			g.setRenderingHints(target.getRenderingHints());
			g.drawImage(ground, 0, 0, null);
			g.scale(device, device);
			Graphics2D world = worldGraphics(g);
			double now = System.nanoTime() / 1e9;
			scene.water(world, baseLit, now);
			g.scale(1/device, 1/device);
			g.drawImage(shops, 0, 0, null);
			scene.animate(world, Set.of(), now, 1, baseLit.size());
			reveal.paint(world, progress());
			world.dispose();
			g.dispose();
			target.scale(1/device, 1/device);
			target.drawImage(frame, 0, 0, null);
		}
	}

	@Override
	protected void paintComponent(Graphics g) {
		if (scale < 0) fitAll();
		ensureBase();
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		if (isAnimating()) {
			double device = g2.getTransform().getScaleX();
			if (layers == null || layers.width != getWidth() || layers.height != getHeight() || layers.device != device) {
				reveal.prepareFinale(scale * device);
				layers = new RevealLayers(device, g2.getRenderingHints());
			}
			layers.paint(g2);
			g2.dispose();
			return;
		}
		g2.setColor(NIGHT);
		g2.fillRect(0, 0, getWidth(), getHeight());
		paintGround(g2);
		Graphics2D world = worldGraphics(g2);
		double zoom = scale / fitScale();
		scene.water(world, baseLit, System.nanoTime() / 1e9);
		scene.details(world, baseLit, zoom);
		scene.animate(world, baseLit, System.nanoTime() / 1e9, zoom, baseLit.size());
		world.dispose();

		java.util.List<Rectangle> placed = new java.util.ArrayList<>();
		if (toolBounds != null) placed.add(toolBounds);
        if (cardBounds != null) placed.add(cardBounds);
        if (selected != null) {
            Point anchor=scene.position(selected,zoom);
            double x = sx(anchor.x), y = sy(anchor.y);
			double t = Math.min(1, (System.nanoTime() - selectionStart) / 1.6e9);
			int alpha = (int)(228 - 134 * Math.pow(Math.sin(2 * Math.PI * t), 2));
			g2.setColor(new Color(255, 255, 255, alpha));
			g2.setStroke(new BasicStroke(1.5f));
			double r = Math.max(14, (choices.size()>1?45:34) * scale);
			g2.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
			if (choices.size()==1) for (double offset : new double[]{-r-12, r+12, -r-36, r+36, -r-60}) {
				int before = placed.size();
				label(g2, selected.getName(), x, y + offset, 13, true, placed);
				if (placed.size() > before) break;
			}
		}
		label(g2, "한성대학교 정문", sx(scene.gate.x), sy(scene.gate.y+125), 12, true, placed);
		label(g2, "한성대입구역 2번 출구", sx(scene.station.x), sy(scene.station.y-(WalkScene.grouped(zoom)?167:111)), 12, true, placed);
		if (zoom >= 2) {
			label(g2, "분수마루", sx(MapStream.MARU_X), sy(MapStream.MARU_Y+34), 11, true, placed);
			label(g2, "성북천", sx(814), sy(scene.streamY(814)), 11, false, placed);
		}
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
