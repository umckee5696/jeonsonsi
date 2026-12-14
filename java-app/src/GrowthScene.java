import java.awt.*;
import java.awt.geom.*;
import javax.swing.*;

// 경험치가 다 차고 나면 빛이 정령에게 모였다가 새 모습과 함께 풀린다.
final class GrowthScene extends JComponent {
	private SpiritStage before, after;
	private long started;
	private Runnable finished;
	private final Timer timer = new Timer(16, e -> {
		if (seconds() >= 2.8) finish();
		else repaint();
	});

	GrowthScene() {
		setVisible(false);
		addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mousePressed(java.awt.event.MouseEvent e) { finish(); }
		});
	}

	void play(SpiritStage old, SpiritStage next, Runnable done) {
		before = old;
		after = next;
		finished = done;
		started = System.nanoTime();
		setVisible(true);
		timer.restart();
	}

	void cancel() {
		timer.stop();
		finished = null;
		setVisible(false);
	}

	private void finish() {
		Runnable done = finished;
		cancel();
		if (done != null) done.run();
	}

	private double seconds() { return (System.nanoTime()-started)/1e9; }

	private static double smooth(double x) {
		x = Math.max(0, Math.min(1,x));
		return x*x*(3-2*x);
	}

	@Override protected void paintComponent(Graphics graphics) {
		double t = seconds(), reveal = smooth((t-.94)/.56);
		int w=getWidth(), h=getHeight(), cx=w/2, cy=(int)(h*.42);
		int size=Math.min(176, Math.min(w/2,h/3));
		Graphics2D g=(Graphics2D)graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setComposite(AlphaComposite.SrcOver.derive((float)(smooth(t/.26)*smooth((2.8-t)/.32))));
		g.setPaint(new RadialGradientPaint(cx,cy,h*.68f,new float[]{0,.48f,1},
				new Color[]{new Color(55,54,94),new Color(21,29,50),new Color(8,15,26)}));
		g.fillRect(0,0,w,h);
		g.translate(cx,cy);
		Color gold=new Color(255,205,131);
		double flash=Math.exp(-Math.pow((t-1.05)/.24,2));
		NeighborhoodMapPanel.glow(g,0,0,size*.94,gold,(float)(.12+.46*flash));
		double gather=smooth(t/1.04), scatter=1-Math.pow(1-smooth((t-1.02)/1.3),2);
		for (int i=0;i<26;i++) {
			double angle=i*2.4 + gather*.92 + scatter*.36;
			double radius=size*(.12+(.55+.26*Math.sin(i*7.3))*(1-gather+scatter));
			double x=Math.cos(angle)*radius, y=Math.sin(angle)*radius*1.15;
			double point=(1.8+1.2*Math.sin(i*13+t*5)+flash*2)*(1-.55*scatter);
			spark(g,x,y,point,i%3==0?Color.WHITE:gold);
		}
		double scale = t<1.05 ? 1-.48*gather : .52+.48*reveal+.12*Math.sin(reveal*Math.PI);
		int d=(int)(size*scale);
		SpiritImages.draw(g,t<1.05?before:after,-d/2.,-d/2.,d,.96);
		NeighborhoodMapPanel.glow(g,0,0,size*.52,new Color(255,244,213),(float)(flash*.96));
		if (t>1.05) {
			int y=(int)(size*.79 + 12*(1-reveal));
			center(g,"레벨 업",y,14,new Color(255,205,131,(int)(255*reveal)));
			center(g,after.getTitle()+" 정령",y+33,24,new Color(255,255,255,(int)(255*reveal)));
		}
		g.dispose();
	}

	private static void center(Graphics2D g,String text,int y,int size,Color color) {
		g.setFont(Style.font(size,true));
		g.setColor(color);
		g.drawString(text,-g.getFontMetrics().stringWidth(text)/2,y);
	}

	private static void spark(Graphics2D g,double x,double y,double r,Color color) {
		Path2D p=new Path2D.Double();
		p.moveTo(x,y-r*1.4);
		p.quadTo(x,y,x+r,y);
		p.quadTo(x,y,x,y+r*1.4);
		p.quadTo(x,y,x-r,y);
		p.quadTo(x,y,x,y-r*1.4);
		g.setColor(color);
		g.fill(p);
	}
}
