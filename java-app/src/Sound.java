import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

// 짧은 효과음 하나: sounds 폴더의 wav 파일을 Clip으로 미리 열어 두고, 부를 때마다 처음부터 재생한다.
// 소리 장치가 없거나 파일이 없으면 소리 없이 넘어간다
class Sound {
	private Clip clip;

	Sound(String file) {
		try {
			AudioInputStream in = AudioSystem.getAudioInputStream(AppPath.file("sounds", file));
			clip = AudioSystem.getClip();
			clip.open(in);
		} catch (Exception e) {
			clip = null;
		}
	}

	void play() {
		if (clip == null) return;
		clip.stop();
		clip.setFramePosition(0);
		clip.start();
	}
}
