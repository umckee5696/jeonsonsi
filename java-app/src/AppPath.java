import java.io.File;

// 자료 파일(reviews.txt, votes.txt)과 fonts·icons·sounds 폴더를 찾는 기준 위치.
// 이클립스에서는 bin 폴더의 바로 위(프로젝트 폴더), jar로 실행하면 jar가 있는 폴더를 기준으로 한다
class AppPath {
	private static File base = findBase();

	private static File findBase() {
		try {
			File here = new File(AppPath.class.getProtectionDomain().getCodeSource().getLocation().toURI());
			File folder = here.getParentFile();   // bin 폴더면 프로젝트 폴더, jar 파일이면 jar가 있는 폴더
			if (folder != null && new File(folder, "reviews.txt").exists())
				return folder;
		} catch (Exception e) {
			// 위치를 알 수 없으면 아래의 실행 폴더를 쓴다
		}
		return new File(System.getProperty("user.dir"));
	}

	// 기준 위치 안의 파일 (예: file("icons/items", "clock.png"))
	static File file(String folder, String name) {
		return new File(new File(base, folder), name);
	}

	static File file(String name) {
		return new File(base, name);
	}
}
