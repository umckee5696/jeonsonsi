import javax.swing.SwingUtilities;

// 시작용 클래스: 화면 기능을 불러오기 전에 배율을 정해야 하므로 창(AppFrame)과 분리했다
public class Main {
	public static void main(String[] args) {
		// 맥 레티나 화면에서 창이 실제 휴대폰 크기(약 6~7cm 폭)로 보이도록 화면 배율을 키운다
		System.setProperty("sun.java2d.uiScale", "2.4");
		SwingUtilities.invokeLater(AppFrame::new);
	}
}
