package de.jakob.lotm.dev.cine;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

final class CineEncoder {
    private static final byte[] END = new byte[0];

    private final Process process;
    private final Thread writer;
    private final ArrayBlockingQueue<byte[]> queue = new ArrayBlockingQueue<>(6);
    private final ArrayBlockingQueue<byte[]> pool = new ArrayBlockingQueue<>(8);
    private final int frameBytes;
    private volatile IOException error;

    CineEncoder(String ffmpeg, int width, int height, int fps, int crf, String preset, File out, File log) throws IOException {
        this.frameBytes = width * height * 4;
        out.getParentFile().mkdirs();
        ProcessBuilder builder = new ProcessBuilder(List.of(
                ffmpeg, "-y", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", width + "x" + height, "-r", String.valueOf(fps),
                "-i", "-", "-vf", "vflip", "-an", "-c:v", "libx264", "-preset", preset, "-crf", String.valueOf(crf),
                "-pix_fmt", "yuv420p", "-movflags", "+faststart", out.getAbsolutePath()));
        builder.redirectErrorStream(true);
        builder.redirectOutput(log);
        this.process = builder.start();
        this.writer = new Thread(this::write, "cine-encoder");
        this.writer.setDaemon(true);
        this.writer.start();
    }

    byte[] buffer() {
        byte[] buffer = pool.poll();
        return buffer != null ? buffer : new byte[frameBytes];
    }

    void submit(byte[] frame) throws IOException, InterruptedException {
        if (error != null) throw error;
        queue.put(frame);
    }

    int finish() throws IOException, InterruptedException {
        queue.put(END);
        writer.join(60_000);
        if (!process.waitFor(60, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("ffmpeg did not finish");
        }
        if (error != null) throw error;
        return process.exitValue();
    }

    void abort() {
        process.destroyForcibly();
        writer.interrupt();
    }

    private void write() {
        try (OutputStream stream = process.getOutputStream()) {
            while (true) {
                byte[] frame = queue.take();
                if (frame == END) break;
                stream.write(frame, 0, frameBytes);
                pool.offer(frame);
            }
            stream.flush();
        } catch (IOException e) {
            error = e;
            queue.clear();
        } catch (InterruptedException ignored) {
        }
    }
}
