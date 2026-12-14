import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;

// 회원 한 명: 이메일로 가입한다 (비밀번호 없이 이메일 인증번호로 로그인).
// ID는 이메일에서 만든 짧은 해시라 폴더 이름으로 써도 안전하다
class User {
	private final String id;
	private final String email;
	private final LocalDate joined;

	User(String id, String email, LocalDate joined) {
		this.id = id;
		this.email = email;
		this.joined = joined;
	}

	String getId() { return id; }
	String getEmail() { return email; }
	LocalDate getJoined() { return joined; }

	// 앞뒤 공백을 빼고 소문자로 맞춘다 (같은 주소를 같은 사람으로 보기 위해)
	static String normalize(String email) {
		return email == null ? "" : email.trim().toLowerCase();
	}

	// 아이디@도메인.끝 모양인지 본다
	static boolean isValidEmail(String email) {
		return normalize(email).matches("[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}");
	}

	// 이메일로 회원 ID를 만든다: U + SHA-256 앞 12글자
	static String idFor(String email) {
		try {
			byte[] h = MessageDigest.getInstance("SHA-256").digest(normalize(email).getBytes(StandardCharsets.UTF_8));
			StringBuilder b = new StringBuilder("U");
			for (int i = 0; i < 6; i++) b.append(String.format("%02x", h[i]));
			return b.toString();
		} catch (java.security.NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	// 화면에 보여 줄 주소: 앞 두 글자만 남기고 가린다 (li****@gmail.com)
	String maskedEmail() {
		int at = email.indexOf('@');
		String name = email.substring(0, at);
		String shown = name.length() <= 2 ? name : name.substring(0, 2);
		return shown + "*".repeat(Math.max(2, name.length() - shown.length())) + email.substring(at);
	}
}
