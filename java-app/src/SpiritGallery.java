import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import javax.swing.*;

final class SpiritGallery extends JPanel {
	private int index, highest;
	private final JButton previous = control("이전 정령", -1);
	private final JButton next = control("다음 정령", 1);
	private final JButton close = control("닫기", 0);
	private final JLabel title = Style.text("", 22, true, Color.WHITE);
	private final JLabel number = Style.text("", 13, true, new Color(255,205,126));
	private final JComponent portrait = new JComponent() {
		@Override protected void paintComponent(Graphics g) {
			Graphics2D ctx = (Graphics2D) g.create();
			ctx.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			ctx.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			SpiritMotion.draw(ctx, SpiritStage.values()[index], 0, getWidth(), .96);
			ctx.dispose();
		}
	};

	private BufferedImage sky;

	private BufferedImage nightSky(int w, int h) {
		BufferedImage image = new BufferedImage(w*2,h*2,BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.scale(2,2);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
		g.setPaint(new LinearGradientPaint(0,0,0,h,new float[]{0,.43f,.78f,1},
				new Color[]{new Color(9,17,43),new Color(29,43,87),new Color(21,28,61),new Color(10,17,39)}));
		g.fillRect(0,0,w,h);
		NeighborhoodMapPanel.glow(g,w*.5,h*.45,w*.58,new Color(113,119,212),.32f);
		NeighborhoodMapPanel.glow(g,w*.95,h*.19,w*.48,new Color(63,144,185),.19f);
		NeighborhoodMapPanel.glow(g,w*.08,h*.69,w*.54,new Color(139,81,183),.16f);
		Random rng = new Random(428);
		for(int i=0;i<195;i++) {
			double x=rng.nextDouble()*w, y=rng.nextDouble()*h;
			if (Math.hypot(x-w*.5,y-h*.5+34)<w*.28 || (y>h*.64 && y<h*.79 && Math.abs(x-w*.5)<w*.33)) continue;
			double r=.28+.68*Math.pow(rng.nextDouble(),3);
			g.setColor(new Color(206,224,255,45+rng.nextInt(135)));
			g.fill(new Ellipse2D.Double(x-r,y-r,2*r,2*r));
		}
		g.dispose();
		return image;
	}

	@Override protected void paintComponent(Graphics graphics) {
		int w=getWidth(), h=getHeight();
		if(w<=0 || h<=0)return;
		if(sky==null || sky.getWidth()!=2*w || sky.getHeight()!=2*h) sky=nightSky(w,h);
		Graphics2D g=(Graphics2D)graphics.create();
		g.drawImage(sky,0,0,w,h,null);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
		double t=System.nanoTime()/1e9;
		for(int i=0;i<SPARKS.length;i++){
			double x=w*SPARKS[i][0], y=h*SPARKS[i][1];
			double pulse=.5+.5*Math.sin(t*(1.1+i*.09)+i*4.1);
			double r=SPARKS[i][2]*(.63+.37*pulse);
			NeighborhoodMapPanel.glow(g,x,y,r*3,new Color(153,206,255),(float)(.12+.21*pulse));
			Path2D star=new Path2D.Double();
			star.moveTo(x,y-r);
			star.quadTo(x,y,x+r*.72,y);
			star.quadTo(x,y,x,y+r);
			star.quadTo(x,y,x-r*.72,y);
			star.quadTo(x,y,x,y-r);
			g.setColor(new Color(236,245,255,100+(int)(140*pulse)));
			g.fill(star);
		}
		g.dispose();
	}

	private static final double[][] SPARKS={{.17,.14,4},{.42,.08,2.6},{.72,.21,5},
			{.09,.33,2.8},{.9,.55,4},{.21,.6,3.5},{.82,.81,3},{.33,.89,4.6},{.61,.95,2.4}};

	SpiritGallery() {
		setLayout(null);
		setBackground(MapScreen.NIGHT_TOP);
		setVisible(false);
		addMouseListener(new MouseAdapter() {});
		SpiritMotion.animate(this);
		title.setHorizontalAlignment(SwingConstants.CENTER);
		number.setHorizontalAlignment(SwingConstants.CENTER);
		add(portrait);
		add(previous);
		add(next);
		add(close);
		add(title);
		add(number);
		bind("LEFT",previous);
		bind("RIGHT",next);
		bind("ESCAPE",close);
	}

	private void bind(String key, JButton button) {
		getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
		getActionMap().put(key,new AbstractAction() {
			@Override public void actionPerformed(ActionEvent e) {
				if (isShowing() && button.isEnabled()) button.doClick(0);
			}
		});
	}

	void open(SpiritStage selected, SpiritStage current) {
		highest = current.ordinal();
		display(selected.ordinal());
		setVisible(true);
		close.requestFocusInWindow();
	}

	private void display(int position) {
		index = Math.max(0,Math.min(highest,position));
		title.setText(SpiritStage.values()[index].getTitle()+" 정령");
		number.setText((index+1)+" / "+(highest+1));
		previous.setEnabled(index>0);
		next.setEnabled(index<highest);
		portrait.repaint();
	}

	@Override public void doLayout() {
		int w = getWidth(), size = Math.min(w-104, getHeight()-190), cy = getHeight()/2-34;
		portrait.setBounds((w-size)/2,cy-size/2,size,size);
		previous.setBounds(6,cy-21,42,42);
		next.setBounds(w-48,cy-21,42,42);
		close.setBounds(w-52,10,42,42);
		title.setBounds(0,cy+size/2+18,w,32);
		number.setBounds(0,cy+size/2+54,w,20);
	}

	private JButton control(String name, int step) {
		JButton b = new MotionButton() {
			@Override protected void paintComponent(Graphics graphics) {
				Graphics2D g=(Graphics2D)graphics.create();
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.setColor(new Color(255,255,255,18));
				g.fillOval(2,2,38,38);
				g.setColor(isEnabled()?Color.WHITE:new Color(99,110,129));
				g.setStroke(new BasicStroke(2f,1,1));
				if(step==0) {
					g.drawLine(15,15,27,27);
					g.drawLine(27,15,15,27);
				} else {
					g.drawPolyline(new int[]{21-3*step,21+4*step,21-3*step},new int[]{14,21,28},3);
				}
				g.dispose();
			}
		};
		b.setContentAreaFilled(false);
		b.setBorderPainted(false);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		b.getAccessibleContext().setAccessibleName(name);
		b.addActionListener(e -> {
			if(step==0) setVisible(false);
			else display(index+step);
		});
		return b;
	}
}
