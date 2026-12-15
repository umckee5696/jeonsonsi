import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 방문·배달 후기 작성 화면
// ① 답 고르기 → ② 선택한 항목별 세부 응답 → ③ 자유 후기(선택)와 제출
// '다 좋았어요'나 '기억 안 나요'를 고르면 세부 응답을 건너뛴다.
// 저장에 실패하면 입력을 그대로 두고 다시 누르게 한다.
// 제출 ID는 창을 열 때 한 번만 만들어서, 여러 번 눌러도 같은 제출이 두 번 저장되지 않는다
class ExperienceDialog extends JPanel {
	private static final Color ERROR = new Color(220, 60, 50);

	private final AppState state;
	private final Restaurant shop;
	private final UseMode mode;
	private final String submissionId = Experience.newId();
	private final AppFrame app;
	private final JButton send = Chip.mainButton("완료하기");
	private final JLabel sendStatus = Style.text(" ", 12, true, ERROR);
	private final JButton back = Style.circleButton("back");
	private final ReviewPages pages = new ReviewPages();
	private boolean busy;                           // 저장하는 중

	private final JPanel head = new JPanel(new BorderLayout());

	// ① 답 고르기
	private final Chip goodChip = new Chip("다 좋았어요");
	private final List<Chip> itemChips = new ArrayList<>();
	private final Chip forgotChip = new Chip("기억 안 나요");
	private final JTextArea textArea = new JTextArea(3, 20);
	private final JLabel answerStatus = Style.text(" ", 12, true, ERROR);
	private final JButton answerBtn = Chip.mainButton("다음");

	// ② 정도 고르기 (항목마다 한 장)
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

	// ---------- ① 답 고르기 ----------

	private JPanel answerStep() {
		JPanel p = column();
		p.add(Box.createVerticalStrut(12));
		p.add(Style.text(shop.getName(), 13, false, Style.SUB));
		p.add(Box.createVerticalStrut(5));
		p.add(Style.text(mode == UseMode.DELIVERY ? "이번 배달은 어땠나요?" : "이번 방문은 어땠나요?", 20, true, Style.INK));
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

	// ---------- ② 항목별 세부 응답 ----------

	private JPanel levelStep() {
		levelNext.addActionListener(e -> {
			if (pages.moving()) return;
			if (!ComplaintLevels.isValid(mode,picked.get(page), levels.get(picked.get(page)))) return;   // 골라야 넘어간다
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
		String question = mode == UseMode.DELIVERY ? ComplaintLevels.deliveryQuestion(item)
				: item.equals("웨이팅") ? "얼마나 기다렸나요?"
				: item + topic(item) + " 어땠어요?";
		title.add(Style.text(question, 19, true, Style.INK));
		levelContent.add(title);
		levelContent.add(Box.createVerticalStrut(14));
		ButtonGroup group = new ButtonGroup();
		for (String lv : ComplaintLevels.of(mode,item)) {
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
		levelNext.setEnabled(!busy && ComplaintLevels.isValid(mode,picked.get(page), levels.get(picked.get(page))));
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
		if (busy) return;
		List<String> selected = answers();
		if (selected.isEmpty()) return;
		busy = true;
		send.setEnabled(false);
		textArea.setEditable(false);
		back.setEnabled(false);
		cancelBtn.setEnabled(false);
		say(status, "저장하는 중…");

		// 입력값은 화면 스레드에서 읽고 파일 저장은 작업 스레드에 맡긴다.
		Experience review = new Experience(submissionId, shop.getId(), mode, state.today(),
				selected, levels, textArea.getText());
		new SwingWorker<ProgressService.Change, Void>() {
			@Override protected ProgressService.Change doInBackground() throws Exception {
				return state.submit(review);
			}
			@Override protected void done() {
				busy = false;
				cancelBtn.setEnabled(true);
				try {
					// done()은 화면 스레드에서 호출된다. 저장 결과에 따라 점등과 성장 화면을 연다.
					ProgressService.Change change = get();
					app.finishExperience(shop, change);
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
