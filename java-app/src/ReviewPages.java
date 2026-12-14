import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

// 질문 본문만 이동한다. 하단 버튼과 헤더는 같은 자리에 둔다.
final class ReviewPages extends JPanel {
	private BufferedImage old;
	private double fraction, from, to, eased;
	private int direction;
	private long began;
	private final Timer clock = new Timer(15, e -> tick());
	final JComponent progress = new JComponent() {
		@Override public Dimension getPreferredSize() { return new Dimension(1,4); }
		@Override protected void paintComponent(Graphics g) {
			Graphics2D ctx = (Graphics2D)g.create();
			ctx.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
			ctx.setColor(new Color(237,239,243));
			ctx.fillRoundRect(0,0,getWidth(),4,4,4);
			ctx.setColor(Style.BRAND);
			ctx.fillRoundRect(0,0,(int)Math.round(getWidth()*fraction),4,4,4);
			ctx.dispose();
		}
	};

	ReviewPages() {
		super(new CardLayout());
		setBackground(Color.WHITE);
	}

	private JScrollPane body() {
		for (Component child : getComponents())
			if (child.isVisible()) return (JScrollPane)((Container)child).getComponent(0);
		throw new IllegalStateException();
	}

	boolean moving() { return clock.isRunning(); }

	void turn(String card, boolean forward, double value, Runnable change) {
		JScrollPane before = body();
		int w = before.getWidth(), h = before.getHeight();
		if (w>0 && h>0) {
			old = new BufferedImage(w*2,h*2,BufferedImage.TYPE_INT_RGB);
			Graphics2D g = old.createGraphics();
			g.scale(2,2);
			before.printAll(g);
			g.dispose();
		}
		change.run();
		((CardLayout)getLayout()).show(this,card);
		if ("level".equals(card)) body().getViewport().setViewPosition(new Point());
		validate();
		direction = forward ? 1 : -1;
		from = fraction;
		to = value;
		eased = 0;
		began = System.nanoTime();
		clock.restart();
		repaint();
	}

	private void tick() {
		double t = Math.min(1,(System.nanoTime()-began)/240000000.0);
		eased = t*t*(3-2*t);
		fraction = from+(to-from)*eased;
		if (t>=1) stop();
		progress.repaint();
		repaint();
	}

	void stop() {
		clock.stop();
		old = null;
	}

	@Override protected void paintChildren(Graphics g) {
		if (old == null) { super.paintChildren(g); return; }
		int w=getWidth(), h=body().getHeight();
		int offset=direction*(int)Math.round(w*eased);
		Graphics footer=g.create();
		footer.clipRect(0,h,w,getHeight()-h);
		super.paintChildren(footer);
		footer.dispose();
		Graphics area=g.create(0,0,w,h);
		area.drawImage(old,-offset,0,w,h,null);
		area.translate(direction*w-offset,0);
		super.paintChildren(area);
		area.dispose();
	}

	@Override public boolean isPaintingOrigin() { return moving(); }
}
