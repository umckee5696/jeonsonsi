import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// 회원 목록 파일 (user-data/users.txt): 회원 ID|이메일|가입일
// 데이터베이스 대신 파일로 저장한다. 저장은 임시 파일에 쓴 뒤 바꿔치기한다
class UserFile {
	private final File file;
	private final List<User> users = new ArrayList<>();

	UserFile(File file) throws IOException {
		this.file = file;
		if (!file.exists()) return;
		try (BufferedReader in = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
			String line;
			while ((line = in.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) continue;
				String[] p = line.split("\\|");
				users.add(new User(p[0], p[1], LocalDate.parse(p[2])));
			}
		}
	}

	User findByEmail(String email) {
		String e = User.normalize(email);
		for (User u : users) if (u.getEmail().equals(e)) return u;
		return null;
	}

	User findById(String id) {
		for (User u : users) if (u.getId().equals(id)) return u;
		return null;
	}

	int size() { return users.size(); }

	// 새 회원을 더하고 파일에 저장한다
	User add(String email, LocalDate today) throws IOException {
		User u = new User(User.idFor(email), User.normalize(email), today);
		users.add(u);
		try {
			save();
		} catch (IOException e) {
			users.remove(u);   // 저장하지 못하면 가입도 없던 일로 한다
			throw e;
		}
		return u;
	}

	private void save() throws IOException {
		File dir = file.getAbsoluteFile().getParentFile();
		if (dir != null && !dir.exists() && !dir.mkdirs()) throw new IOException("저장 폴더를 만들지 못했어요: " + dir);
		File tmp = new File(dir, file.getName() + ".tmp");
		try (FileWriter out = new FileWriter(tmp, StandardCharsets.UTF_8)) {
			out.write("# 회원 ID|이메일|가입일 (비밀번호는 받지 않고 이메일 인증번호로 로그인한다)\n");
			for (User u : users) out.write(u.getId() + "|" + u.getEmail() + "|" + u.getJoined() + "\n");
		}
		try {
			Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException ex) {
			Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
