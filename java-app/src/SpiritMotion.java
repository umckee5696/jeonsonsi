import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import javax.swing.*;

final class SpiritMotion {

	static void animate(JComponent view) {
		Timer timer = new Timer(42, e -> view.repaint());
		view.addHierarchyListener(e -> {
			if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) return;
			if (view.isShowing()) timer.start();
			else timer.stop();
		});
	}

	static void draw(Graphics2D graphics, SpiritStage stage, int x, int size, double fraction) {
		double seconds = System.nanoTime() / 1e9;
		// 작은 프로필도 배경과 몸체가 고정된 원화로 그린다.
		if (stage == SpiritStage.SUN_WAVE || stage == SpiritStage.GALAXY_GLOW) {
			drawCore(graphics, stage, x, size, seconds);
			return;
		}
		Graphics2D g = (Graphics2D) graphics.create();
		g.clip(new Ellipse2D.Double(x, 0, size, size));
		NeighborhoodMapPanel.glow(g, x + size*.5, size*.5, size*.44,
				stage == SpiritStage.GALAXY || stage == SpiritStage.MOON ? new Color(174,158,255) : new Color(255,194,95), .21f);
		double d = size * fraction;
		g.translate(x + (size-d)/2, (size-d)/2 + d * SpiritImages.OPTICAL_DROP);
		g.scale(d/512, d/512);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		drawStage(g, stage, seconds);
		g.dispose();
	}

	private static void drawCore(Graphics2D graphics, SpiritStage stage, int x, int size, double t) {
		Graphics2D g = (Graphics2D)graphics.create();
		g.translate(x, 0);
		g.scale(size / 512.0, size / 512.0);
		g.clip(new Ellipse2D.Double(0, 0, 512, 512));
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		boolean sun = stage == SpiritStage.SUN_WAVE;
		NeighborhoodMapPanel.glow(g,256,256,246,sun ? new Color(255,174,71) : new Color(166,148,255),.28f);
		if (sun) {
			Graphics2D rays = (Graphics2D)g.create();
			rays.translate(253,247);
			rays.rotate(t*Math.PI/12);
			for (int i=0;i<24;i++) {
				double tip = (i%2==0 ? 181 : 160) + 4*Math.sin(t*3+i);
				Path2D ray = new Path2D.Double();
				ray.moveTo(-4,130);
				ray.quadTo(0,121,4,130);
				ray.lineTo(0,tip);
				ray.closePath();
				rays.setColor(new Color(255,233,148));
				rays.fill(ray);
				light(rays,0,140,22,.46);
				rays.rotate(Math.PI/12);
			}
			rays.dispose();
		} else orbit(g,t,false);
		Graphics2D body = (Graphics2D)g.create();
		body.translate(0, sun ? 0 : 10);
		drawStage(body, sun ? SpiritStage.SUN : SpiritStage.GALAXY, t);
		body.dispose();
		if (!sun) orbit(g,t,true);
		g.dispose();
	}

	private static void orbit(Graphics2D graphics, double t, boolean front) {
		Graphics2D g = (Graphics2D)graphics.create();
		g.translate(255,292);
		g.rotate(-.17);
		g.setStroke(new BasicStroke(1.7f));
		g.setColor(new Color(255,218,144,front ? 155 : 90));
		g.draw(new Arc2D.Double(-178,-53,356,106,front ? 180 : 0,180,Arc2D.OPEN));
		for (int i=0;i<3;i++) {
			double angle = t*Math.PI/4 + i*2*Math.PI/3;
			if ((Math.sin(angle)>=0) != front) continue;
			double sx=178*Math.cos(angle), sy=53*Math.sin(angle);
			light(g,sx,sy,32,.74);
			Path2D star = new Path2D.Double();
			for(int k=0;k<10;k++) {
				double a=k*Math.PI/5-1.57+.2*Math.sin(angle), r=(k%2==0 ? 16 : 8);
				double px=sx+r*Math.cos(a), py=sy+r*Math.sin(a);
				if(k==0) star.moveTo(px,py); else star.lineTo(px,py);
			}
			star.closePath();
			g.setColor(new Color(255,220,126));
			g.fill(star);
			g.setColor(new Color(255,251,213));
			g.draw(star);
			gleam(g,sx,sy,9,angle);
		}
		g.dispose();
	}

	// 머리 끝의 색과 투명도를 함께 옮긴다. 얼굴에 닿기 전에 변위를 0으로 줄인다.
	private static final java.util.EnumMap<SpiritStage, TipMotion> tips = new java.util.EnumMap<>(SpiritStage.class);

	private static final class TipMotion {
		final BufferedImage source, frame;
		final int side, bottom, center, radius;
		final double top, speed, amplitude;
		final boolean sun, moon;
		// 달빛 머리 오른쪽 별은 원본 위치에 한 번만 그린다.
		private static final Rectangle MOON_STAR = new Rectangle(303,110,40,43);
		BufferedImage crest, bent;

		TipMotion(SpiritStage stage) {
			sun = stage == SpiritStage.SUN;
			moon = stage == SpiritStage.MOON;
			Image original = SpiritImages.of(stage);
			side = original.getWidth(null);
			source = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB_PRE);
			frame = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB_PRE);
			load(original);
			if (sun) separateCrest();
			// 끝 높이, 고정되는 높이, 중심, 반폭, 진폭, 속도 (512 기준)
			double[] spec = tipSettings(stage);
			double k = side/512.0;
			top=spec[0]*k;
			bottom=(int)(spec[1]*k);
			center=(int)(spec[2]*k);
			radius=(int)(spec[3]*k);
			amplitude=spec[4]*k;
			speed=spec[5];
		}

		private static double[] tipSettings(SpiritStage stage) {
			switch (stage) {
				case CANDLE: return new double[]{105,225,256,135,21,3.6};
				case LANTERN: return new double[]{54,157,274,109,17,2.85};
				case STAR: return new double[]{95,187,256,76,16,3.05};
				case MOON: return new double[]{113,177,268,86,17,2.85};
				case SUN: return new double[]{134,207,258,94,14,2.95};
				case GALAXY: return new double[]{77,185,270,108,18,2.85};
				default: throw new IllegalArgumentException(stage.name());
			}
		}

		void load(Image image) {
			Graphics2D g=source.createGraphics();
			if (moon) {
				// 초승달 안쪽의 작은 점은 머리 변형에 걸리면 세로 잔선으로 늘어난다.
				Area sprite=new Area(new Rectangle(0,0,side,side));
				sprite.subtract(new Area(new Rectangle(226,142,8,9)));
				sprite.subtract(new Area(MOON_STAR));
				g.setClip(sprite);
			}
			g.drawImage(image,0,0,null);
			g.dispose();
			System.arraycopy(data(source),0,data(frame),0,side*side);
		}

		// 머리 끝만 별도 레이어로 떼고, 원래 자리는 고정된 배경으로 채운다.
		void separateCrest() {
			double k=side/512.0;
			Path2D edge=new Path2D.Double();
			edge.moveTo(180,211);
			edge.quadTo(197,194,216,184);
			edge.curveTo(238,172,260,168,260,149);
			edge.curveTo(260,142,250,134,255,133);
			edge.curveTo(274,133,294,150,298,169);
			edge.curveTo(303,193,309,195,327,211);
			edge.closePath();
			crest=new BufferedImage(side,side,BufferedImage.TYPE_INT_ARGB_PRE);
			bent=new BufferedImage(side,side,BufferedImage.TYPE_INT_ARGB_PRE);
			Graphics2D g=crest.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
			g.scale(k,k);
			g.setColor(Color.WHITE);
			g.fill(edge);
			if (sun) {
				// 밑동은 좌우 윤곽까지 한 장으로 움직여 이전 위치의 테두리를 가린다.
				g.setPaint(new GradientPaint(0,158,new Color(255,255,255,0),0,173,Color.WHITE));
				g.fillRect(150,158,210,54);
			}
			g.setComposite(AlphaComposite.SrcIn);
			g.drawImage(source,0,0,512,512,null);
			g.dispose();
			Graphics2D base=frame.createGraphics();
			base.scale(k,k);
			base.clipRect(188,134,140,40);
			base.setPaint(new GradientPaint(250,133,new Color(255,182,47),250,184,new Color(255,222,132)));
			base.fill(edge);
			base.setStroke(new BasicStroke(7));
			base.draw(edge);
			base.dispose();
		}

		// 원판 앞에 나온 끝은 조금 높이고, 밑동은 몸체와 동일한 좌표에 유지한다.
		void drawCrest(Graphics2D g) {
			g.drawImage(bent,0,0,512,512,null);
		}

		private BufferedImage floating;
		private byte[] weights;

		BufferedImage floatBody(double bob) {
			double k=side/512.0;
			if(floating==null){
				floating=new BufferedImage(side,side,BufferedImage.TYPE_INT_ARGB_PRE);
				weights=new byte[side*side];
				for(int y=0;y<side;y++){
					double py=y/k;
					double width=sun?108:moon?86:98;
					double vertical=smooth((py-(sun?146:moon?82:67))/(sun?32:24))*smooth((475-py)/45);
					if(!sun && !moon) vertical*=smooth((py-80)/20);
					if(sun)width-=47*smooth((237-py)/62);
					if(moon)width-=30*smooth((204-py)/45);
					for(int x=0;x<side;x++){
						double lateral=smooth((width-Math.abs(x/k-256))/23);
						if(moon && py<180) {
							double join=smooth((180-py)/28);
							lateral=lateral*(1-join)+moonMask(x/k,py)*join;
						}
						weights[y*side+x]=(byte)Math.round(127*vertical*lateral);
					}
				}
			}
			int[] src=data(frame), dst=data(floating);
			double dy=bob*k/127;
			for(int i=0;i<src.length;i++){
				int weight=weights[i];
				if(weight==0){dst[i]=src[i];continue;}
				double shift=weight*dy;
				int offset=(int)Math.floor(shift);
				int b=(int)Math.round((shift-offset)*256),a=256-b;
				int j=i-offset*side;
				int p=src[j],q=src[j-side];
				int rb=((p&0xff00ff)*a+(q&0xff00ff)*b)>>>8;
				int ag=(p>>>8&0xff00ff)*a+(q>>>8&0xff00ff)*b;
				dst[i]=(rb&0xff00ff)|(ag&0xff00ff00);
			}
			return floating;
		}

		private static int[] data(BufferedImage img) {
			return ((DataBufferInt)img.getRaster().getDataBuffer()).getData();
		}

		private static double smooth(double u) {
			u=Math.max(0,Math.min(1,u));
			return u*u*(3-2*u);
		}

		private static int mix(int p,int q,int a,int b) {
			int rb=((p&0xff00ff)*a+(q&0xff00ff)*b)>>>8;
			int ag=(p>>>8&0xff00ff)*a+(q>>>8&0xff00ff)*b;
			return (rb&0xff00ff)|(ag&0xff00ff00);
		}

		// 달빛은 원본 한 장에서 머리만 휘어 같은 윤곽이 두 번 그려지지 않게 한다.
		private static double moonMask(double x,double y) {
			double left=247-48*smooth((y-132)/32);
			// 별은 별도 배경에 있으므로 앞쪽 불꽃은 별 너머까지 같은 속도로 움직인다.
			double right=340;
			return smooth((x-left)/12)*smooth((right-x)/13);
		}

		BufferedImage sway(double t) {
			int[] src=data(crest==null ? source : crest), dst=data(crest==null ? frame : bent);
			double k=side/512.0;
			double lift=(sun?15:moon?6:0)*k;
			for(int y=(int)Math.max(0,top-side*.07-lift);y<bottom;y++) {
				double u=Math.min(1,(bottom-y)/(bottom-top+lift));
				double weight=smooth(u)*smooth((y-top+lift)/(side*.035)+1);
				// 밑동을 몸체에 부드럽게 합성해 마지막 픽셀 행이 선으로 남지 않게 한다.
				int opacity=crest==null ? 256 : (int)Math.round(256*smooth((bottom-y)/(side*.033)));
				double sy=y+lift*smooth(u);
				int row=(int)sy;
				int blend=(int)Math.round((sy-row)*256);
				double dx=weight*amplitude*(Math.sin(speed*t-1.2*u)+.27*Math.sin(speed*1.75*t-1.8*u));
				for(int x=center-radius;x<=center+radius;x++) {
					double mask=moon ? moonMask(x/k,y/k) : smooth((1-Math.abs(x-center)/(double)radius)*2);
					double shift=dx*mask;
					if(moon) {
						double sampleY=y+lift*smooth(u)*mask;
						row=(int)sampleY;
						blend=(int)Math.round((sampleY-row)*256);
					}
					int left=(int)Math.floor(shift);
					int b=(int)Math.round((shift-left)*256), a=256-b;
					int i=y*side+x;
					int j=row*side+x-left;
					int pixel=mix(src[j],src[j-1],a,b);
					if(blend!=0) pixel=mix(pixel,mix(src[j+side],src[j+side-1],a,b),256-blend,blend);
					int alpha=opacity;
					if(sun) {
						double span=64+22*smooth((y*512.0/side-163)/26);
						alpha=(int)Math.round(opacity*smooth((span-Math.abs(x*512.0/side-254))/13));
					}
					dst[i]=alpha==256 ? pixel : mix(pixel,0,alpha,256-alpha);
				}
			}
			return frame;
		}
	}

	// 좌표는 원본 정령 그림을 512칸으로 환산한 위치다.
	private static void drawStage(Graphics2D g, SpiritStage stage, double t) {
		Image image = SpiritImages.of(stage);
		if (image == null) return;
		TipMotion tip=tips.computeIfAbsent(stage, key -> new TipMotion(key));
		image=tip.sway(t);
		double bob=5.5*Math.sin(t*(1.42+.046*stage.ordinal())+.6*stage.ordinal());
		if (tip.crest!=null || tip.moon || stage==SpiritStage.STAR) {
			if (tip.moon) {
				Rectangle r=TipMotion.MOON_STAR;
				g.drawImage(SpiritImages.of(stage),r.x,r.y,r.x+r.width,r.y+r.height,
						r.x,r.y,r.x+r.width,r.y+r.height,null);
			}
			g.drawImage(tip.floatBody(bob),0,0,512,512,null);
			g.translate(0,bob);
			if(tip.crest!=null)tip.drawCrest(g);
		} else {
			g.translate(0,bob);
			if (stage == SpiritStage.LANTERN) {
				Graphics2D tassel = (Graphics2D)g.create();
				tassel.rotate(.41*Math.sin(3*t-.8), 255, 395);
				tassel.clipRect(210, 397, 90, 90);
				tassel.drawImage(image,0,0,512,512,null);
				tassel.dispose();
				Graphics2D top = (Graphics2D)g.create();
				top.clipRect(0,0,512,399);
				top.drawImage(image,0,0,512,512,null);
				top.dispose();
			} else g.drawImage(image,0,0,512,512,null);
		}

		switch (stage) {
			case CANDLE:
				light(g,250,275,114,.47+.17*Math.sin(5*t));
				break;
			case LANTERN:
				light(g,256,290+22*Math.sin(3*t),126,.44+.24*Math.sin(3*t));
				break;
			case STAR: {
				double a = t*1.8;
				gleam(g,254,299,36+12*Math.sin(3*t),a);
				gleam(g,166,147,15+12*Math.sin(a),0);
				gleam(g,362,356,15-12*Math.sin(a),0);
				break;
			}
			case MOON: {
				light(g,238,300,70,.35+.22*Math.cos(t*2));
				for(int i=0;i<3;i++){
					double a=t*.95+i*2.094;
					double x=128*Math.cos(a), y=38*Math.sin(a);
					if(y>0 || Math.abs(x)>99)
						gleam(g,256+x,265+y-.34*x,11+5*Math.sin(t*3+i),a*.3);
				}
				break;
			}
			case SUN: {
				g.translate(254,320);
				g.clip(new Ellipse2D.Double(-48,-48,96,96));
				for(int i=0;i<5;i++){
					double a=t*(.9+i*.13)+i*1.257;
					double r=28+10*Math.sin(2*t+i);
					light(g,r*Math.cos(a),r*Math.sin(a),24,.65);
				}
				gleam(g,0,0,24+9*Math.sin(3*t),t*.6);
				break;
			}
			case GALAXY: {
				g.translate(251,300);
				g.rotate(-.27);
				g.scale(1,.48);
				g.rotate(-t*1.5);
				for(int i=0;i<3;i++){
					g.rotate(2*Math.PI/3);
					Path2D arm=new Path2D.Double();
					arm.moveTo(0,0);
					arm.curveTo(35,-40,73,11,26,67);
					g.setPaint(new GradientPaint(0,0,new Color(255,253,226,225),26,67,new Color(255,188,246,0)));
					g.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					g.draw(arm);
					gleam(g,48,10,10,0);
				}
				break;
			}
			default: break;
		}
	}

	private static void light(Graphics2D g,double x,double y,double radius,double alpha) {
		NeighborhoodMapPanel.glow(g,x,y,radius,new Color(255,250,178),(float)alpha);
	}

	private static void gleam(Graphics2D g,double x,double y,double r,double angle) {
		Graphics2D star=(Graphics2D)g.create();
		star.translate(x,y);
		star.rotate(angle);
		light(star,0,0,r*1.7,.65);
		Path2D shape=new Path2D.Double();
		shape.moveTo(0,-r);
		shape.quadTo(1,-1,r,0);
		shape.quadTo(1,1,0,r);
		shape.quadTo(-1,1,-r,0);
		shape.quadTo(-1,-1,0,-r);
		star.setColor(new Color(255,255,248,235));
		star.fill(shape);
		star.dispose();
	}
}
