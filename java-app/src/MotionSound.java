import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.*;

// 지도 연출에 한 번씩 붙는 효과음. 파일과 오디오 장치는 Swing 스레드 밖에서 연다.
final class MotionSound {
    private static final ExecutorService player = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "spirit-audio");
        thread.setDaemon(true);
        return thread;
    });

    // 화면마다 재생 요청을 구별한다. 이전 화면의 종료가 새 효과음을 끄지 않도록 한다.
    private static volatile MotionSound current;

    static String file(SpiritStage stage) {
        return stage.name().toLowerCase(Locale.ROOT).replace('_', '-') + ".wav";
    }

    void play(String file, long started) {
        if (GraphicsEnvironment.isHeadless()) return;
        current = this;
        player.execute(() -> {
            if (current != this) return;
            try (AudioInputStream in = AudioSystem.getAudioInputStream(AppPath.file("sounds", file))) {
                AudioFormat format = in.getFormat();
                if (format.getChannels() != 2 || format.getSampleSizeInBits() != 16 || format.isBigEndian()
                        || !AudioFormat.Encoding.PCM_SIGNED.equals(format.getEncoding())) return;
                try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                    int chunk = (int) (format.getFrameRate() / 100) * format.getFrameSize();
                    line.open(format, 3 * chunk);
                    if (current != this) return;
                    // 장치를 여는 동안 지나간 시간만큼 건너뛰어 빛이 퍼지는 시점을 맞춘다.
                    long offset = (long) ((System.nanoTime() - started) / 1e9 * format.getFrameRate());
                    if (offset >= in.getFrameLength()) return;
                    in.skipNBytes(offset * format.getFrameSize());
                    line.start();
                    stream(in, line, chunk);
                    line.drain();
                }
            } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                     | IllegalArgumentException | SecurityException ignored) {
                // 음원이나 출력 장치가 없는 환경에서도 시각 연출은 끝까지 진행한다.
            }
        });
    }

    void stop() {
        if (current == this) current = null;
    }

    // PCM 16비트 스테레오를 10ms씩 출력하고, 도중에 취소하면 약 40ms에 걸쳐 줄인다.
    private void stream(AudioInputStream in, SourceDataLine line, int chunk) throws IOException {
        byte[] buffer = new byte[chunk];
        int fade = -1;
        boolean first = true;
        int count;
        while ((count = in.read(buffer)) > 0) {
            if (fade < 0 && current != this) fade = 4;
            if (first || fade > 0) {
                for (int i = 0; i < count; i += 2) {
                    double t = (double) i / chunk;
                    double gain = fade > 0 ? (fade - t) / 4 : t;
                    int sample = (buffer[i] & 255) | (buffer[i+1] << 8);
                    int out = (int) (sample * gain);
                    buffer[i] = (byte) out;
                    buffer[i+1] = (byte) (out >> 8);
                }
            }
            line.write(buffer, 0, count);
            first = false;
            if (fade > 0 && --fade == 0) return;
        }
    }
}
