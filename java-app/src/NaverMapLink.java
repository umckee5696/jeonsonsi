import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.util.regex.*;

final class NaverMapLink {
	private static final Pattern PLACE = Pattern.compile("/place/([0-9]+)(?:/|$)");

	static URI appUri(URI web) {
		Matcher m = PLACE.matcher(web.getPath());
		if (!"map.naver.com".equals(web.getHost()) || !m.find()) return null;
		return URI.create("nmap://place?id=" + m.group(1) + "&appname=app.jeonsonsi");
	}

	interface Opener { void open(URI uri) throws IOException; }

	static void open(URI web, Opener opener) throws IOException {
		URI app = appUri(web);
		if (app != null) {
			try {
				opener.open(app);
				return;
			} catch (IOException | UnsupportedOperationException | IllegalArgumentException unavailable) {
				// 전용 앱이 없는 환경에서는 같은 가게의 웹 주소를 연다.
			}
		}
		opener.open(web);
	}

	static void browse(String link) throws IOException {
		URI web = URI.create(link);
		Desktop desktop = Desktop.getDesktop();
		open(web, uri -> desktop.browse(uri));
	}
}
