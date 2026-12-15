import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// 로그인 화면: 이메일을 넣고 인증번호를 받아 6자리를 넣으면 로그인한다 (처음이면 그 자리에서 가입).
// 비밀번호는 받지 않는다. 실제 메일 대신 화면 안의 '시연용 메일함'에 인증번호를 보여 준다.
// 로그인하지 않아도 '둘러보기'로 모든 정보를 볼 수 있다
class LoginScreen extends JPanel {
	private static final Color ERROR = new Color(220, 60, 50);

	private final AppFrame app;
	private final AppState state;
	private final AccountService accounts;
	private final JTextField emailField = new JTextField();
	private final JTextField codeField = new JTextField();
	private final JButton sendBtn = ExperienceDialog.Chip.subButton("인증번호 받기");
	private final JButton loginBtn = ExperienceDialog.Chip.mainButton("로그인");
	private final JLabel status = Style.text(" ", 12, true, ERROR);
	private final JLabel timeLine = Style.text(" ", 12, false, Style.SUB);
	private final JTextArea mailbox = new JTextArea();
	private final JPanel codeBox = new JPanel();
	private final Timer countdown = new Timer(1000, e -> updateTime());
	private String sentTo;            // 인증번호를 보낸 주소

	LoginScreen(AppFrame app, AppState state, AccountService accounts) {
		this.app = app;
		this.state = state;
		this.accounts = accounts;
		setLayout(new BorderLayout());
		setBackground(Color.WHITE);

		JPanel bar = new JPanel(new BorderLayout());
		bar.setBackground(Color.WHITE);
		bar.setBorder(new EmptyBorder(6, 16, 0, 16));
		JButton back = Style.circleButton("back");
		back.setToolTipText("뒤로");
		back.addActionListener(e -> app.browseAsGuest());
		bar.add(back, BorderLayout.WEST);
		add(bar, BorderLayout.NORTH);

		JPanel box = new ScrollPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(Color.WHITE);
		box.setBorder(new EmptyBorder(4, 24, 20, 24));

		// 머리: 촛불 정령과 앱 이름
		JComponent logo = new JComponent() {
			@Override protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
				int s = 84;
				g2.setPaint(new GradientPaint(0, 0, new Color(52, 50, 96), 0, s, new Color(28, 32, 64)));
				g2.fillOval(0, 0, s, s);
				SpiritImages.draw(g2, SpiritStage.CANDLE, 0, 0, s, 0.76);
				g2.dispose();
			}
		};
		logo.setPreferredSize(new Dimension(84, 84));
		logo.setMaximumSize(new Dimension(84, 84));
		logo.setAlignmentX(LEFT_ALIGNMENT);
		box.add(logo);
		box.add(Box.createVerticalStrut(14));
		box.add(Style.text(AppFrame.TITLE, 24, true, Style.INK));
		box.add(Box.createVerticalStrut(4));
		box.add(Style.wrap("이메일 인증으로 시작해요. 비밀번호는 필요 없어요.", 14, false, Style.SUB));
		box.add(Box.createVerticalStrut(22));

		// 이메일 + 인증번호 받기
		box.add(Style.text("이메일", 13, true, Style.INK));
		box.add(Box.createVerticalStrut(6));
		box.add(field(emailField, "example@email.com"));
		box.add(Box.createVerticalStrut(8));
		sendBtn.setAlignmentX(LEFT_ALIGNMENT);
		sendBtn.addActionListener(e -> send());
		emailField.addActionListener(e -> send());
		box.add(sendBtn);

		// 인증번호를 보낸 뒤에 보이는 칸: 시연용 메일함 + 6자리 + 남은 시간
		codeBox.setLayout(new BoxLayout(codeBox, BoxLayout.Y_AXIS));
		codeBox.setOpaque(false);
		codeBox.setAlignmentX(LEFT_ALIGNMENT);
		codeBox.add(Box.createVerticalStrut(18));
		RoundPanel mail = new RoundPanel(Style.BG, 14, false);
		mail.setLayout(new BorderLayout());
		mail.setBorder(new EmptyBorder(10, 12, 10, 12));
		JLabel mailTitle = Style.text("시연용 메일함 · 실제 메일은 보내지 않아요", 11, true, Style.BRAND);
		mail.add(mailTitle, BorderLayout.NORTH);
		mailbox.setEditable(false);
		mailbox.setOpaque(false);
		mailbox.setFont(Style.font(13, false));
		mailbox.setForeground(Style.INK);
		mailbox.setLineWrap(true);
		mailbox.setWrapStyleWord(true);
		mailbox.setBorder(new EmptyBorder(6, 0, 0, 0));
		mail.add(mailbox, BorderLayout.CENTER);
		codeBox.add(mail);
		codeBox.add(Box.createVerticalStrut(14));
		codeBox.add(Style.text("인증번호 6자리", 13, true, Style.INK));
		codeBox.add(Box.createVerticalStrut(6));
		codeBox.add(field(codeField, "000000"));
		codeBox.add(Box.createVerticalStrut(6));
		codeBox.add(timeLine);
		codeBox.add(Box.createVerticalStrut(12));
		loginBtn.setAlignmentX(LEFT_ALIGNMENT);
		loginBtn.addActionListener(e -> login());
		codeField.addActionListener(e -> login());
		codeBox.add(loginBtn);
		codeBox.setVisible(false);
		box.add(codeBox);
		box.add(Box.createVerticalStrut(10));
		box.add(status);

		// 발표용: 시연 계정으로 바로 로그인
		box.add(Box.createVerticalStrut(20));
		JButton demo = ExperienceDialog.Chip.subButton("시연용 계정으로 바로 로그인");
		demo.setAlignmentX(LEFT_ALIGNMENT);
		demo.addActionListener(e -> demoLogin());
		box.add(demo);
		box.add(Box.createVerticalStrut(4));
		box.add(Style.wrap("인증번호 없이 " + AccountService.DEMO_EMAIL + " 계정으로 들어가요.", 11, false, Style.SUB));

		// 둘러보기
		box.add(Box.createVerticalStrut(20));
		JLabel guest = Style.text("로그인 없이 둘러보기 ›", 14, true, Style.SUB);
		guest.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		guest.addMouseListener(new MouseAdapter() {
			@Override public void mouseClicked(MouseEvent e) { app.browseAsGuest(); }
		});
		box.add(guest);
		box.add(Box.createVerticalStrut(4));
		box.add(Style.wrap("둘러보기에서도 아쉬운 점을 확인할 수 있어요. 리뷰와 투표는 로그인한 뒤 남길 수 있어요.", 11, false, Style.SUB));

		JScrollPane sp = Style.scroll(box);
		sp.getViewport().setBackground(Color.WHITE);
		add(sp, BorderLayout.CENTER);
	}

	// 둥근 입력 칸
	private JComponent field(JTextField f, String hint) {
		RoundPanel wrap = new RoundPanel(Style.BG, 14, false);
		wrap.setLayout(new BorderLayout());
		wrap.setBorder(new EmptyBorder(11, 14, 11, 14));
		f.setBorder(null);
		f.setOpaque(false);
		f.setFont(Style.font(15, false));
		f.setToolTipText(hint);
		wrap.add(f, BorderLayout.CENTER);
		return wrap;
	}

	// 화면에 들어올 때마다 입력을 비운다
	void reset() {
		countdown.stop();
		sentTo = null;
		codeField.setText("");
		codeBox.setVisible(false);
		say("");
		revalidate();
		repaint();
	}

	private void say(String text) {
		status.setText(text.isBlank() ? " " : "<html><div style='width:230px'>" + text + "</div></html>");
	}

	private void send() {
		String email = User.normalize(emailField.getText());
		try {
			accounts.getVerifier().send(email);
		} catch (RuntimeException e) {
			say(e.getMessage());
			return;
		}
		sentTo = email;
		mailbox.setText(accounts.getVerifier().getLastMail());
		codeField.setText("");
		codeBox.setVisible(true);
		sendBtn.setText("인증번호 다시 받기");
		say(accounts.isNewEmail(email) ? "처음 오셨네요. 인증하면 바로 가입돼요." : "");
		status.setForeground(accounts.isNewEmail(email) ? Style.SUB : ERROR);
		updateTime();
		countdown.restart();
		revalidate();
		repaint();
		SwingUtilities.invokeLater(() -> codeField.requestFocusInWindow());
	}

	private void updateTime() {
		if (sentTo == null) return;
		long s = accounts.getVerifier().secondsLeft(sentTo);
		timeLine.setText(s > 0 ? String.format("남은 시간 %d:%02d · 남은 기회 %d번", s / 60, s % 60, accounts.getVerifier().triesLeft(sentTo))
				: "유효 시간이 지났어요. 인증번호를 다시 받아 주세요");
		if (s == 0) countdown.stop();
	}

	private void demoLogin() {
		try {
			User u = accounts.demoLogin(state.today());
			state.signIn(u, accounts.recordsOf(u), accounts.votesOf(u));
			countdown.stop();
			app.afterLogin("시연용 계정으로 로그인했어요");
		} catch (Exception e) {
			say("시연용 계정으로 로그인하지 못했어요. 다시 시도해 주세요");
		}
	}

	private void login() {
		if (sentTo == null) {
			say("먼저 인증번호를 받아 주세요");
			return;
		}
		status.setForeground(ERROR);
		boolean isNew = accounts.isNewEmail(sentTo);
		try {
			User u = accounts.login(sentTo, codeField.getText(), state.today());
			state.signIn(u, accounts.recordsOf(u), accounts.votesOf(u));
			countdown.stop();
			app.afterLogin(isNew ? "가입했어요. 반가워요!" : "다시 오셨네요. 반가워요!");
		} catch (IllegalStateException e) {
			say(e.getMessage());
			updateTime();
		} catch (java.io.IOException e) {
			say("로그인 정보를 저장하지 못했어요. 다시 시도해 주세요");
		}
	}
}
