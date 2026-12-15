import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

// 이메일 인증번호: 6자리 번호를 만들어 '보내고', 사용자가 넣은 번호를 확인한다.
//  - 실제 메일은 보내지 않는다 (메일 서버 계정이 없으므로). 보낸 메일은 시연용 메일함(lastMail)에 남긴다
//  - 번호는 5분 동안만 유효하고, 5번 틀리면 다시 받아야 한다. 다시 받기는 30초 뒤에 할 수 있다
//  - 번호 자체는 저장하지 않고 해시만 기억한다
class EmailVerifier {
	static final Duration VALID = Duration.ofMinutes(5);
	static final Duration RESEND_AFTER = Duration.ofSeconds(30);
	static final int MAX_TRIES = 5;

	enum Result { OK, WRONG, EXPIRED, TOO_MANY, NOT_SENT }

	private static class Pending {
		String hash;
		Instant sentAt;
		int tries;
	}

	private final Map<String, Pending> pending = new HashMap<>();   // 이메일 → 보낸 번호
	private final SecureRandom random = new SecureRandom();
	private final Supplier<Instant> clock;
	private String lastMail;   // 시연용 메일함에 보여 줄 마지막 메일

	EmailVerifier() {
		this(() -> Instant.now());
	}

	EmailVerifier(Supplier<Instant> clock) {
		this.clock = clock;
	}

	// 인증번호를 만들어 보낸다. 30초 안에 다시 요청하면 남은 초를 담은 예외
	String send(String email) {
		String e = User.normalize(email);
		if (!User.isValidEmail(e)) throw new IllegalArgumentException("이메일 주소를 다시 확인해 주세요");
		Pending old = pending.get(e);
		Instant now = clock.get();
		if (old != null) {
			long wait = RESEND_AFTER.minus(Duration.between(old.sentAt, now)).getSeconds();
			if (wait > 0) throw new IllegalStateException(wait + "초 뒤에 다시 받을 수 있어요");
		}
		String code = String.format("%06d", random.nextInt(1_000_000));
		Pending p = new Pending();
		p.hash = hash(e, code);
		p.sentAt = now;
		pending.put(e, p);
		lastMail = "받는 사람: " + e + "\n[전지적 손님 시점] 인증번호 " + code + "\n5분 안에 입력해 주세요.";
		return code;
	}

	Result check(String email, String code) {
		String e = User.normalize(email);
		Pending p = pending.get(e);
		if (p == null) return Result.NOT_SENT;
		if (Duration.between(p.sentAt, clock.get()).compareTo(VALID) > 0) {
			pending.remove(e);
			return Result.EXPIRED;
		}
		if (p.tries >= MAX_TRIES) return Result.TOO_MANY;
		if (!p.hash.equals(hash(e, code == null ? "" : code.trim()))) {
			p.tries++;
			return p.tries >= MAX_TRIES ? Result.TOO_MANY : Result.WRONG;
		}
		pending.remove(e);   // 한 번 쓴 번호는 다시 못 쓴다
		return Result.OK;
	}

	// 남은 유효 시간(초). 보낸 번호가 없으면 0
	long secondsLeft(String email) {
		Pending p = pending.get(User.normalize(email));
		if (p == null) return 0;
		return Math.max(0, VALID.minus(Duration.between(p.sentAt, clock.get())).getSeconds());
	}

	int triesLeft(String email) {
		Pending p = pending.get(User.normalize(email));
		return p == null ? 0 : MAX_TRIES - p.tries;
	}

	String getLastMail() { return lastMail; }

	private static String hash(String email, String code) {
		try {
			byte[] h = MessageDigest.getInstance("SHA-256").digest((email + ":" + code).getBytes(StandardCharsets.UTF_8));
			StringBuilder b = new StringBuilder();
			for (byte x : h) b.append(String.format("%02x", x));
			return b.toString();
		} catch (java.security.NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
