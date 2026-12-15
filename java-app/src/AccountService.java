import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

// 로그인 담당: 회원 목록, 이메일 인증, 로그인 유지(session.txt), 회원마다 기록 폴더를 맡는다.
//   user-data/users.txt                    회원 목록
//   user-data/session.txt                  마지막으로 로그인한 회원 ID (로그아웃하면 지운다)
//   user-data/users/회원 ID/...            회원마다 리뷰 기록과 투표 (가상 자료)
//   user-data/users/회원 ID/hansung/...    실제 한성대 자료를 쓸 때의 기록 (가상 식당 기록과 섞지 않는다)
class AccountService {
	private final File base;
	private final UserFile users;
	private final EmailVerifier verifier;
	private final String dataset;   // 기록 하위 폴더 (가상 자료면 null)

	AccountService(File base, EmailVerifier verifier) throws IOException {
		this(base, verifier, null);
	}

	AccountService(File base, EmailVerifier verifier, String dataset) throws IOException {
		this.base = base;
		this.dataset = dataset;
		this.users = new UserFile(new File(base, "users.txt"));
		this.verifier = verifier;
	}

	EmailVerifier getVerifier() { return verifier; }

	// 인증번호가 맞으면 로그인한다. 처음 보는 이메일이면 그 자리에서 가입시킨다
	User login(String email, String code, LocalDate today) throws IOException {
		EmailVerifier.Result r = verifier.check(email, code);
		switch (r) {
			case OK: break;
			case WRONG: throw new IllegalStateException("인증번호가 맞지 않아요 (남은 기회 " + verifier.triesLeft(email) + "번)");
			case EXPIRED: throw new IllegalStateException("인증번호 유효 시간이 지났어요. 다시 받아 주세요");
			case TOO_MANY: throw new IllegalStateException("5번 틀렸어요. 인증번호를 다시 받아 주세요");
			default: throw new IllegalStateException("먼저 인증번호를 받아 주세요");
		}
		User u = users.findByEmail(email);
		if (u == null) u = users.add(email, today);
		if (!u.getEmail().equals(DEMO_EMAIL) && dataset == null) claimLegacy(u);   // 예전 기록은 가상 식당 기록이라 가상 자료에서만 옮긴다   // 예전 기록은 시연 계정이 아니라 실제 회원에게 옮긴다
		Files.writeString(new File(base, "session.txt").toPath(), u.getId(), StandardCharsets.UTF_8);
		return u;
	}

	// 로그인이 생기기 전에 user-data 바로 아래에 저장된 기록(my-experiences.txt, my-votes.txt)이 있으면
	// 처음 로그인하는 회원의 폴더로 옮긴다. 그 회원에게 이미 기록이 있으면 옮기지 않는다
	private void claimLegacy(User u) throws IOException {
		File dir = folderOf(u);
		for (String name : new String[] {"my-experiences.txt", "my-votes.txt"}) {
			File old = new File(base, name), now = new File(dir, name);
			if (!old.exists() || now.exists()) continue;
			if (!dir.exists() && !dir.mkdirs()) throw new IOException("저장 폴더를 만들지 못했어요: " + dir);
			Files.move(old.toPath(), now.toPath());
		}
	}

	static final String DEMO_EMAIL = "demo@jeonsonsi.app";

	// 발표용: 시연 계정으로 바로 로그인한다. 인증번호를 받고 넣는 과정을 대신 해 줄 뿐, 같은 로그인 규칙을 거친다
	User demoLogin(LocalDate today) throws IOException {
		try {
			return login(DEMO_EMAIL, verifier.send(DEMO_EMAIL), today);
		} catch (IllegalStateException e) {
			// 30초 안에 다시 누른 경우: 이미 가입된 시연 계정이면 그대로 로그인 상태로 만든다
			User u = users.findByEmail(DEMO_EMAIL);
			if (u == null) throw e;
			Files.writeString(new File(base, "session.txt").toPath(), u.getId(), StandardCharsets.UTF_8);
			return u;
		}
	}

	boolean isNewEmail(String email) {
		return users.findByEmail(email) == null;
	}

	// 지난번에 로그인한 회원 (로그아웃했거나 없으면 null)
	User remembered() {
		try {
			File f = new File(base, "session.txt");
			if (!f.exists()) return null;
			String id = Files.readString(f.toPath(), StandardCharsets.UTF_8).trim();
			return users.findById(id);
		} catch (IOException e) {
			return null;
		}
	}

	void forget() {
		new File(base, "session.txt").delete();
	}

	private Path schoolFile(User user) {
		return base.toPath().resolve("users").resolve(user.getId()).resolve("school.txt");
	}

	boolean hasSchool(User user) {
		if (user == null) return false;
		try {
			return Files.readString(schoolFile(user)).trim().equals("hansung");
		} catch (IOException e) {
			return false;
		}
	}

	void selectHansung(User user) throws IOException {
		Path file = schoolFile(user);
		Files.createDirectories(file.getParent());
		Files.writeString(file, "hansung");
	}

	File folderOf(User u) {
		File f = new File(new File(base, "users"), u.getId());
		return dataset == null ? f : new File(f, dataset);
	}

	ExperienceFile recordsOf(User u) {
		return new ExperienceFile(new File(folderOf(u), "my-experiences.txt"));
	}

	File votesOf(User u) {
		return new File(folderOf(u), "my-votes.txt");
	}
}
