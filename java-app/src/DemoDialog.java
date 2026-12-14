import java.awt.*;
import java.io.IOException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 발표용 숨은 시연 메뉴 (Ctrl+Shift+D). 시연 모드에서는 실제 기록 대신 임시 기록을 쓰고, 끝내면 실제 기록으로 돌아간다
class DemoDialog extends JDialog {
	private final AppFrame app;
	private final AppState state;
	private final JButton mode;
	private final JLabel status = Style.text(" ", 12, true, Style.BRAND);

	DemoDialog(AppFrame app, AppState state) {
		super(app, "시연 메뉴", true);
		this.app = app;
		this.state = state;

		JPanel root = new JPanel();
		root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
		root.setBackground(Color.WHITE);
		root.setBorder(new EmptyBorder(14, 16, 14, 16));

		root.add(Style.text("시연 메뉴", 17, true, Style.INK));
		root.add(Style.wrap("시연 모드에서는 임시 기록을 써요. 끝내면 원래 기록으로 돌아가고, 원래 파일은 바뀌지 않아요.", 11, false, Style.SUB));
		root.add(Box.createVerticalStrut(8));
		mode = button(state.isDemo() ? "시연 모드 끝내기" : "시연 모드 시작", () -> {
					if (state.isDemo()) { state.endDemo(); return "실제 기록으로 돌아왔어요"; }
					state.startDemo();
					return "빈 임시 기록으로 시작했어요";
				});
		root.add(row(mode));
		root.add(Box.createVerticalStrut(10));

		root.add(Style.text("인증과 날짜", 13, true, Style.INK));
		root.add(row(
				button("다음 인증 성공", () -> { demo(); state.setVerifyOk(true); return "다음 인증은 성공해요"; }),
				button("다음 인증 실패", () -> { demo(); state.setVerifyOk(false); return "다음 인증은 실패해요"; }),
				button("다음 날로", () -> { demo(); state.nextDay(); return "오늘: " + state.today(); })));
		root.add(Box.createVerticalStrut(10));

		root.add(Style.text("상태 불러오기 (한 번 더 다녀오면 다음 변화가 보여요)", 13, true, Style.INK));
		root.add(row(button("배달 1회", () -> { demo(); state.loadDeliveryOnce(); return "가장 가까운 가게에 배달 1회"; })));
		int[] presets = {4, 9, 14, 19, 24, 39, 79};   // 지도가 바뀌는 곳(5·10·15·20·25·40·80) 바로 앞
		JPanel grid = new JPanel(new GridLayout(2, 4, 6, 6));
		grid.setOpaque(false);
		grid.setAlignmentX(LEFT_ALIGNMENT);
		for (int n : presets)
			grid.add(button(n + "곳", () -> { demo(); state.loadPreset(n); return "가게 " + n + "곳에 불이 켜진 상태 (경험치 " + n * ProgressService.XP_PER_REVIEW + ")"; }));
		root.add(grid);
		root.add(Box.createVerticalStrut(10));

		root.add(Style.text("정령 효과 미리 보기 (저장하지 않아요)", 13, true, Style.INK));
		JPanel fx = new JPanel(new GridLayout(2, 4, 6, 6));
		fx.setOpaque(false);
		fx.setAlignmentX(LEFT_ALIGNMENT);
		for (SpiritStage s : SpiritStage.values())
			fx.add(button(s.getTitle(), () -> { app.previewEffect(s); return null; }));
		root.add(fx);
		root.add(Box.createVerticalStrut(10));
		root.add(status);
		root.add(Box.createVerticalStrut(6));
		root.add(row(button("닫기", () -> { dispose(); return null; })));

		setContentPane(root);
		pack();
		setSize(Math.max(getWidth(), 340), getHeight());
		setLocationRelativeTo(app);
	}

	// 시연 모드가 아니면 먼저 켠다 (실제 기록을 건드리지 않게)
	private void demo() throws IOException {
		state.startDemo();
	}

	private interface Action {
		String run() throws IOException;
	}

	private JButton button(String text, Action a) {
		JButton b = new MotionButton(text);
		b.setFont(Style.font(12, true));
		b.setFocusPainted(false);
		b.addActionListener(e -> {
			try {
				String msg = a.run();
				mode.setText(state.isDemo() ? "시연 모드 끝내기" : "시연 모드 시작");
				if (msg != null) status.setText(msg);
			} catch (IOException ex) {
				status.setText("시연 기록을 만들지 못했어요: " + ex.getMessage());
			}
		});
		return b;
	}

	private static JPanel row(JComponent... cs) {
		JPanel p = new JPanel(new GridLayout(1, cs.length, 6, 0));
		p.setOpaque(false);
		p.setAlignmentX(LEFT_ALIGNMENT);
		for (JComponent c : cs) p.add(c);
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
		return p;
	}
}
