import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 전손시 리뷰 작성 창
//  ① 모의 인증: 방문은 가게 50m 안, 배달은 주문 완료. 실패하면 아무것도 저장하지 않는다
//  ② 오늘 어땠어요?: 맨 위 '다 좋았어요', 불편 항목 여러 개, 맨 아래 '기억 안 나요'.
//     '다 좋았어요'나 '기억 안 나요'를 고르면 자유 후기 단계로 이동한다
//  ③ 고른 불편 항목마다 한 장씩 넘기며 얼마나 불편했는지 고른다. 골라야 다음으로 넘어간다
// 저장에 실패하면 입력을 그대로 두고 다시 누르게 한다.
// 제출 ID는 창을 열 때 한 번만 만들어서, 여러 번 눌러도 같은 제출이 두 번 저장되지 않는다
class ExperienceDialog extends JPanel {
	private static final Color ERROR = new Color(220, 60, 50);

	private final AppState state;
	private final Restaurant shop;
	private final UseMode mode;
	private final String submissionId = Experience.newId();
	private final JDialog sheet;
	private final AppFrame app;
	private boolean verified;
	private final JButton send = Chip.mainButton("완료하기");
	private final JLabel sendStatus = Style.text(" ", 12, true, ERROR);
	private final JButton back = Style.circleButton("back");
	private final ReviewPages pages = new ReviewPages();
	private boolean busy;                           // 저장하는 중

	private final JPanel head = new JPanel(new BorderLayout());
	private final JLabel verifyStatus = Style.text(" ", 12, true, ERROR);
	private final JButton verifyBtn = Chip.mainButton("확인하기");

	// ② 답 고르기
	private final Chip goodChip = new Chip("다 좋았어요");
	private final List<Chip> itemChips = new ArrayList<>();
	private final Chip forgotChip = new Chip("기억 안 나요");
	private final JTextArea textArea = new JTextArea(3, 20);
	private final JLabel answerStatus = Style.text(" ", 12, true, ERROR);
	private final JButton answerBtn = Chip.mainButton("다음");

	// ③ 정도 고르기 (항목마다 한 장)
	private final List<String> picked = new ArrayList<>();               // 고른 불편 항목 (화면 순서)
	private final Map<String, String> levels = new LinkedHashMap<>();    // 항목 → 고른 정도
	private int page = -1;                                                    // 지금 보는 항목 번호
	private final JPanel levelContent = column();
	private final JLabel levelStatus = Style.text(" ", 12, true, ERROR);

	private final JButton levelNext = Chip.mainButton("다음");

	private final JButton cancelBtn = new MotionButton("취소");

	ExperienceDialog(AppFrame owner, AppState state, Restaurant shop, UseMode mode) {
		super(new BorderLayout(0,8));
		app = owner;
		this.state = state;
		this.shop = shop;
		this.mode = mode;
		setBackground(Color.WHITE);
		setBorder(new EmptyBorder(6, 20, 16, 20));
		head.setOpaque(false);
		back.addActionListener(e -> previous());
		head.add(back,BorderLayout.WEST);
		JLabel title = Style.text(mode == UseMode.VISIT ? "방문 후기" : "배달 후기",17,true,Style.INK);
		title.setHorizontalAlignment(SwingConstants.CENTER);
		head.add(title);
		cancelBtn.setPreferredSize(back.getPreferredSize());
		cancelBtn.setMargin(new Insets(0,0,0,0));
		cancelBtn.setBorder(null);
		cancelBtn.setFont(Style.font(14, true));
		cancelBtn.setForeground(Style.SUB);
		cancelBtn.setBorderPainted(false);
		cancelBtn.setContentAreaFilled(false);
		cancelBtn.setFocusPainted(false);
		cancelBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		cancelBtn.addActionListener(e -> cancel());
		head.add(cancelBtn, BorderLayout.EAST);
		JPanel top = new JPanel(new BorderLayout(0,10));
		top.setOpaque(false);
		top.add(head);
		top.add(pages.progress, BorderLayout.SOUTH);
		add(top,BorderLayout.NORTH);
		pages.add(answerStep(),"answer");
		pages.add(levelStep(),"level");
		pages.add(commentStep(),"comment");
		add(pages);
		registerKeyboardAction(e -> previous(), KeyStroke.getKeyStroke("ESCAPE"), WHEN_IN_FOCUSED_WINDOW);

		sheet = new JDialog(owner,mode.getButton(),true);
		sheet.setUndecorated(true);
		sheet.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
		JPanel verify = verifyStep();
		verify.setBorder(new EmptyBorder(16,20,16,20));
		verify.setBackground(Color.WHITE);
		verify.setOpaque(true);
		sheet.setContentPane(verify);
		sheet.getRootPane().registerKeyboardAction(e -> sheet.dispose(), KeyStroke.getKeyStroke("ESCAPE"), WHEN_IN_FOCUSED_WINDOW);
	}

	boolean verifyVisit() {
		startCheck();
		sheet.setVisible(true);
		checkTimer.stop();
		return verified;
	}

	void cancel() {
		if (!busy) {
			pages.stop();
			app.finishExperience(shop,null);
		}
	}

	void previous() {
		if (busy || pages.moving()) return;
		if (page < 0) cancel();
		else if (page == 0) {
			page = -1;
			pages.turn("answer", false, 0, () -> {});
		} else changeLevel(page-1,false);
	}

	private JPanel stepPanel(JPanel content, JLabel status, JButton button) {
		ScrollPanel sc = new ScrollPanel();
		sc.setLayout(new BorderLayout());
		sc.setBackground(Color.WHITE);
		sc.add(content, BorderLayout.NORTH);
		JScrollPane sp = Style.scroll(sc);
		sp.getViewport().setBackground(Color.WHITE);
		JPanel step = new JPanel(new BorderLayout(0,6));
		step.setBackground(Color.WHITE);
		step.add(sp);
		JPanel bottom = new JPanel(new BorderLayout(0,6));
		bottom.setOpaque(false);
		bottom.add(status, BorderLayout.NORTH);
		button.setFont(Style.font(15, true));
		button.setPreferredSize(new Dimension(120, 50));
		button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
		bottom.add(button);
		step.add(bottom,BorderLayout.SOUTH);
		return step;
	}

	// 오류 안내는 폭에 맞춰 줄을 바꾼다
	private static void say(JLabel l, String text) {
		l.setText(text.isBlank() ? " " : "<html><div style='width:200px'>" + text + "</div></html>");
	}

	// ---------- ① 모의 인증 ----------

	private void resizeSheet() {
		Container frame = app.getContentPane();
		Point at = frame.getLocationOnScreen();
		int h = Math.min(frame.getHeight()-100, sheet.getContentPane().getPreferredSize().height);
		sheet.setBounds(at.x+12,at.y+frame.getHeight()-60-h,frame.getWidth()-24,h);
		sheet.validate();
	}

	private JPanel verifyStep() {
		boolean visit = mode == UseMode.VISIT;
		JPanel panel = new JPanel(new BorderLayout(0, 18));
		panel.setOpaque(false);
		JPanel summary = new JPanel(new BorderLayout(12, 0));
		summary.setOpaque(false);
		DishIcon dish = DishIcon.forRestaurant(shop);
		if (dish != null) summary.add(new JLabel(dish.icon(50)), BorderLayout.WEST);
		JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
		titles.setOpaque(false);
		titles.add(Style.text(visit ? "방문 후기" : "배달 후기", 12, true, Style.BRAND.darker()));
		JLabel name = Style.text(shop.getName(), 16, true, Style.INK);
		for (int size = 15; size >= 12 && name.getPreferredSize().width > 234; size--)
			name.setFont(Style.font(size, true));
		titles.add(name);
		summary.add(titles);
		panel.add(summary, BorderLayout.NORTH);

		JPanel message = new JPanel(new BorderLayout(0, 8));
		message.setOpaque(false);
		message.add(Style.text(visit ? "가게 반경 50m 안에서 후기를 남길 수 있어요."
				: "배달이 완료된 주문에 후기를 남길 수 있어요.", 13, false, Style.SUB));
		verifyStatus.setVisible(false);
		message.add(verifyStatus, BorderLayout.SOUTH);
		panel.add(message);

		JPanel actions = new JPanel(new BorderLayout(8, 0));
		actions.setOpaque(false);
		JButton dismiss = Chip.subButton("취소");
		dismiss.setPreferredSize(new Dimension(66, 38));
		dismiss.addActionListener(e -> sheet.dispose());
		actions.add(dismiss, BorderLayout.EAST);
		verifyBtn.setText("다시 확인하기");
		verifyBtn.addActionListener(e -> startCheck());
		actions.add(checkLabel, BorderLayout.WEST);
		actions.add(verifyBtn);
		panel.add(actions, BorderLayout.SOUTH);
		return panel;
	}

	private final JLabel checkLabel = Style.text(" ", 13, true, Style.INK);
	private Timer checkTimer;

	private void startCheck() {
		boolean visit = mode == UseMode.VISIT;
		verifyStatus.setVisible(false);
		verifyBtn.setVisible(false);
		checkLabel.setVisible(true);
		String prompt = visit ? "현재 위치를 확인하고 있어요" : "주문 내역을 확인하고 있어요";
		checkLabel.setText(prompt);
		checkLabel.setIconTextGap(7);
		checkLabel.setIcon(new Icon() {
			private final java.awt.image.BufferedImage ring = makeRing();

			private java.awt.image.BufferedImage makeRing() {
				java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);
				int rgb = Style.BRAND.getRGB() & 0xffffff;
				for (int y = 0; y < 64; y++) {
					for (int x = 0; x < 64; x++) {
						double dx = x - 31.5, dy = y - 31.5;
						double angle = Math.atan2(-dy, dx);
						if (angle < 0) angle += 2 * Math.PI;
						double fade = Math.max(0, 1 - angle / Math.toRadians(315));
						double edge = Math.abs(Math.hypot(dx, dy) - 26);
						if (Math.hypot(dx - 26, dy) <= 4.5) fade = 1;
						int alpha = (int)Math.round(255 * fade * Math.max(0, Math.min(1, 5 - edge)));
						image.setRGB(x, y, (alpha << 24) | rgb);
					}
				}
				return image;
			}
			public int getIconWidth() { return 16; }
			public int getIconHeight() { return 16; }
			public void paintIcon(Component c, Graphics graphics, int x, int y) {
				Graphics2D g = (Graphics2D) graphics.create();
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.translate(x + 8, y + 8);
				g.rotate((System.nanoTime() % 900_000_000L) * (2 * Math.PI / 900_000_000L));
				g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
				g.drawImage(ring, -8, -8, 16, 16, null);
				g.dispose();
			}
		});
		resizeSheet();
		long start = System.nanoTime();
		checkTimer = new Timer(20, e -> {
			long ms = (System.nanoTime() - start) / 1_000_000;
			if (ms < 1400) {
				checkLabel.repaint();
				return;
			}
			checkTimer.stop();
			checkLabel.setIcon(null);
			if (!state.verify(shop, mode)) {
				checkLabel.setVisible(false);
				verifyStatus.setText(visit ? "가게에 더 가까이 가서 다시 시도해 주세요." : "완료된 배달 주문을 찾지 못했어요.");
				verifyStatus.setVisible(true);
				verifyBtn.setVisible(true);
				resizeSheet();
				return;
			}
			checkLabel.setForeground(new Color(24, 130, 83));
			checkLabel.setText(visit ? "방문이 확인됐어요" : "배달이 확인됐어요");
			checkTimer = new Timer(550, event -> {
				verified = true;
				sheet.dispose();
			});
			checkTimer.setRepeats(false);
			checkTimer.start();
		});
		checkTimer.start();
	}

	// ---------- ② 오늘 어땠어요? ----------

	private JPanel answerStep() {
		JPanel p = column();
		p.add(Box.createVerticalStrut(12));
		p.add(Style.text(shop.getName(), 13, false, Style.SUB));
		p.add(Box.createVerticalStrut(5));
		p.add(Style.text("오늘 어땠어요?", 20, true, Style.INK));
		p.add(Box.createVerticalStrut(10));
		// 맨 위: 다 좋았어요 (넓은 버튼)
		goodChip.setPreferredSize(new Dimension(240, 38));
		goodChip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
		goodChip.addActionListener(e -> { if (goodChip.isSelected()) { clearItems(); forgotChip.setSelected(false); } updateAnswer(); });
		p.add(goodChip);
		p.add(Box.createVerticalStrut(12));
		p.add(Style.text("아쉬운 점을 모두 골라 주세요", 13, false, Style.SUB));
		p.add(Box.createVerticalStrut(8));
		JPanel grid = new JPanel(new GridLayout(0, 2, 6, 6));
		grid.setOpaque(false);
		grid.setAlignmentX(LEFT_ALIGNMENT);
		for (String item : mode.getItems()) {
			Chip c = new Chip(item);
			c.addActionListener(e -> { goodChip.setSelected(false); forgotChip.setSelected(false); updateAnswer(); });
			itemChips.add(c);
			grid.add(c);
		}
		grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
		p.add(grid);
		p.add(Box.createVerticalStrut(8));
		// 맨 아래: 기억 안 나요
		forgotChip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
		forgotChip.addActionListener(e -> { if (forgotChip.isSelected()) { clearItems(); goodChip.setSelected(false); } updateAnswer(); });
		p.add(forgotChip);
		p.add(Box.createVerticalStrut(12));
		answerBtn.setEnabled(false);
		answerBtn.addActionListener(e -> {
			if (!pages.moving()) startLevels();
		});
		return stepPanel(p, answerStatus, answerBtn);
	}

	// 마지막 화면에서만 제출한다. 뒤로 가도 같은 입력창을 유지한다.
	private JPanel commentStep() {
		JPanel p = column();
		p.add(Box.createVerticalStrut(12));
		p.add(Style.text(shop.getName(), 13, false, Style.SUB));
		p.add(Box.createVerticalStrut(6));
		p.add(Style.text("마지막으로 남기고 싶은", 20, true, Style.INK));
		p.add(Style.text("말이 있나요?", 20, true, Style.INK));
		p.add(Box.createVerticalStrut(20));
		p.add(Style.text("자유 후기 (선택)", 13, true, Style.SUB));
		p.add(Box.createVerticalStrut(8));
		textArea.setFont(Style.font(13, false));
		textArea.setLineWrap(true);
		textArea.setWrapStyleWord(true);
		textArea.setBorder(new EmptyBorder(8, 10, 8, 10));
		textArea.setBackground(Style.BG);
		JScrollPane ta = new JScrollPane(textArea);
		ta.setBorder(null);
		ta.getVerticalScrollBar().setPreferredSize(new Dimension(0, 0));
		ta.setAlignmentX(LEFT_ALIGNMENT);
		ta.setPreferredSize(new Dimension(200, 180));
		ta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
		p.add(ta);
		send.addActionListener(e -> {
			if (!pages.moving()) submit(sendStatus);
		});
		return stepPanel(p, sendStatus, send);
	}

	private void showComment() {
		page = picked.size();
		say(sendStatus, "");
		pages.turn("comment", true, 1, () -> {});
	}

	private void clearItems() {
		for (Chip c : itemChips) c.setSelected(false);
	}

	private List<String> selectedItems() {
		List<String> out = new ArrayList<>();
		for (Chip c : itemChips) if (c.isSelected()) out.add(c.getText());
		return out;
	}

	private void updateAnswer() {
		boolean special = goodChip.isSelected() || forgotChip.isSelected();
		answerBtn.setEnabled(!busy && (special || !selectedItems().isEmpty()));
	}

	// ---------- ③ 항목마다 얼마나 불편했는지 ----------

	private JPanel levelStep() {
		levelNext.addActionListener(e -> {
			if (pages.moving()) return;
			if (!ComplaintLevels.isValid(picked.get(page), levels.get(picked.get(page)))) return;   // 골라야 넘어간다
			if (page + 1 < picked.size()) changeLevel(page + 1,true);
			else showComment();
		});
		return stepPanel(levelContent, levelStatus, levelNext);
	}

	private void startLevels() {
		picked.clear();
		picked.addAll(selectedItems());
		levels.keySet().retainAll(picked);   // 고르기를 취소한 항목의 정도는 지운다
		if (picked.isEmpty()) showComment();
		else changeLevel(0,true);
	}

	private void changeLevel(int i, boolean forward) {
		pages.turn("level", forward, (i+1.0)/(picked.size()+1), () -> showLevelPage(i));
	}

	private void showLevelPage(int i) {
		page = i;
		String item = picked.get(i);
		levelContent.removeAll();
		levelContent.add(Box.createVerticalStrut(12));
		levelContent.add(Style.text((i + 1) + " / " + picked.size(), 12, true, Style.BRAND));
		levelContent.add(Box.createVerticalStrut(4));
		JPanel title = Style.row();
		title.add(new IconTile(item, Style.BG, Style.BRAND, 36));
		title.add(Box.createHorizontalStrut(10));
		title.add(Style.text(item + topic(item) + " 어땠어요?", 19, true, Style.INK));
		levelContent.add(title);
		levelContent.add(Box.createVerticalStrut(14));
		ButtonGroup group = new ButtonGroup();
		for (String lv : ComplaintLevels.of(item)) {
			Chip c = new Chip(lv);
			c.setFont(Style.font(16, true));
			c.setPreferredSize(new Dimension(240, 60));
			c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
			c.setSelected(lv.equals(levels.get(item)));
			c.addActionListener(e -> { levels.put(item, lv); updateLevel(); });
			group.add(c);
			levelContent.add(c);
			levelContent.add(Box.createVerticalStrut(12));
		}
		say(levelStatus, "");
		updateLevel();
		levelContent.revalidate();
		levelContent.repaint();
	}

	// 받침이 있으면 '은', 없으면 '는' (웨이팅은, 가격은, 맛은, 서비스는)
	private static String topic(String word) {
		char c = word.charAt(word.length() - 1);
		if (c < 0xAC00 || c > 0xD7A3) return "은";
		return (c - 0xAC00) % 28 == 0 ? "는" : "은";
	}

	private void updateLevel() {
		levelNext.setEnabled(!busy && ComplaintLevels.isValid(picked.get(page), levels.get(picked.get(page))));
		back.setEnabled(!busy);
	}

	// ---------- 저장 ----------

	private List<String> answers() {
		List<String> out = new ArrayList<>();
		if (goodChip.isSelected()) out.add(Experience.GOOD);
		else if (forgotChip.isSelected()) out.add(Experience.FORGOT);
		else out.addAll(picked);
		return out;
	}

	// 저장은 작업 스레드에서 한다. 그동안 버튼·취소를 막아 두 번 저장되지 않게 한다
	private void submit(JLabel status) {
		if (busy || answers().isEmpty()) return;
		busy = true;
		send.setEnabled(false);
		textArea.setEditable(false);
		back.setEnabled(false);
		cancelBtn.setEnabled(false);
		say(status, "저장하는 중…");
		Experience e = new Experience(submissionId, shop.getId(), mode, state.today(), answers(), levels, textArea.getText());
		new SwingWorker<ProgressService.Change, Void>() {
			@Override protected ProgressService.Change doInBackground() throws Exception {
				return state.submit(e);
			}
			@Override protected void done() {
				busy = false;
				cancelBtn.setEnabled(true);
				try {
					app.finishExperience(shop,get());
				} catch (Exception ex) {
					Throwable c = ex.getCause() != null ? ex.getCause() : ex;
					say(status, c instanceof IllegalStateException ? c.getMessage()
							: "저장하지 못했어요. 입력은 그대로 있어요. 다시 눌러 주세요.");
					status.setToolTipText(c.getMessage());
					send.setEnabled(true);
					textArea.setEditable(true);
					back.setEnabled(true);
				}
			}
		}.execute();
	}

	private static JPanel column() {
		JPanel p = new JPanel();
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		p.setOpaque(false);
		return p;
	}

	// 고르는 칩: 고르면 주황 테두리와 연한 주황 바탕
	static class Chip extends JToggleButton {
		private final Hover hover = Hover.track(this, this);
		Chip(String text) {
			super(text);
			setFont(Style.font(13, true));
			setBorderPainted(false);
			setContentAreaFilled(false);
			setFocusPainted(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			setPreferredSize(new Dimension(120, 38));
			setAlignmentX(LEFT_ALIGNMENT);
		}

		@Override protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, getWidth(), getHeight());
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			boolean on = isSelected();
			g2.setColor(hover.tint(on ? Style.BRAND_SOFT : Color.WHITE));
			g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 12, 12);
			g2.setColor(on ? Style.BRAND : new Color(222, 226, 230));
			g2.setStroke(new BasicStroke(on ? 1.8f : 1.2f));
			g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
			g2.setFont(getFont());
			FontMetrics fm = g2.getFontMetrics();
			g2.setColor(on ? Style.BRAND : Style.INK);
			g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
			g2.dispose();
		}

		// 아래쪽의 큰 주황 버튼
		static JButton mainButton(String text) {
			return flatButton(text, true);
		}

		// 아래쪽의 연한 버튼 (이전)
		static JButton subButton(String text) {
			return flatButton(text, false);
		}

		private static JButton flatButton(String text, boolean primary) {
			JButton b = new MotionButton(text) {
				@Override protected void paintComponent(Graphics g) {
					Graphics2D g2 = (Graphics2D) g.create();
					g2.setColor(Color.WHITE);
					g2.fillRect(0, 0, getWidth(), getHeight());
					g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
					g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
					Color bg = !isEnabled() ? new Color(236, 238, 241) : primary ? Style.BRAND : Style.BRAND_SOFT;
					if (isEnabled() && getModel().isPressed()) bg = bg.darker();
					g2.setColor(bg);
					g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
					g2.setFont(getFont());
					FontMetrics fm = g2.getFontMetrics();
					g2.setColor(!isEnabled() ? new Color(160, 166, 172) : primary ? Color.WHITE : Style.BRAND);
					g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
					g2.dispose();
				}
			};
			b.setFont(Style.font(13, true));
			b.setPreferredSize(new Dimension(120, 38));
			b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
			b.setBorderPainted(false);
			b.setContentAreaFilled(false);
			b.setFocusPainted(false);
			b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			return b;
		}
	}
}
