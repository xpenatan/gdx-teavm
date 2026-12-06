package com.github.xpenatan.gdx.teavm.examples.shared;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.TimeUtils;
import java.nio.ByteBuffer;
import java.util.function.Supplier;

/** Runs a requested catalog case through the normal suite lifecycle and captures its rendered frames. */
public final class ExampleProof extends ApplicationAdapter implements ExampleSuite.Result {
    static final int WIDTH = 640;
    static final int HEIGHT = 360;
    private static final int FRAME_COUNT = 16;
    private static final int FRAME_STRIDE = 4;

    private final ExampleCase[] cases;
    private final Supplier<FileHandle> directory;
    private ExampleSuite suite;
    private FileHandle output;
    private ProofGraphics graphics;
    private FrameBuffer target;
    private ByteBuffer pixels;
    private byte[] bytes;
    private int readyFrames;
    private int recorded;
    private int fpsSamples;
    private long lastSample;
    private boolean done;

    public static boolean isCapturing() {
        return Gdx.graphics instanceof ProofGraphics;
    }

    /** Only the CI driver creates request.txt in the app's writable storage. */
    public static ApplicationListener launch(ExampleCase[] cases, String id, ExampleSuite.Result result) {
        if (id != null || result != null) return new ExampleSuite(cases, id, result);
        return new ExampleProof(cases, () -> Gdx.files.local("suite-proof"));
    }

    public ExampleProof(ExampleCase[] cases, Supplier<FileHandle> directory) {
        this.cases = cases;
        this.directory = directory;
    }

    @Override public void create() {
        FileHandle dir = directory.get();
        FileHandle request = dir.child("request.txt");
        if (!request.exists()) {
            suite = new ExampleSuite(cases, null, null);
            suite.create();
            return;
        }
        output = dir;
        String id = request.readString("UTF-8").trim();
        try {
            graphics = new ProofGraphics(Gdx.graphics);
            target = new FrameBuffer(Pixmap.Format.RGBA8888, WIDTH, HEIGHT, true);
            bytes = new byte[WIDTH * HEIGHT * 4];
            pixels = BufferUtils.newByteBuffer(bytes.length);
            Gdx.input.setCursorPosition(0, 0);
            MathUtils.random.setSeed(1);
            suite = new ExampleSuite(cases, id, this);
            withTarget(suite::create);
        } catch (Throwable failure) {
            finish(id, false, failure.toString());
        }
    }

    private void withTarget(Runnable action) {
        Graphics host = Gdx.graphics;
        target.begin();
        Gdx.graphics = graphics;
        try {
            action.run();
        } finally {
            Gdx.graphics = host;
            target.end();
        }
    }

    @Override public void resize(int width, int height) {
        if (done) return;
        if (output == null) suite.resize(width, height);
        else withTarget(() -> suite.resize(WIDTH, HEIGHT));
    }

    @Override public void render() {
        if (done) return;
        if (output == null) suite.render();
        else withTarget(suite::render);
    }

    @Override public boolean afterFrame(boolean ready) {
        if (!ready) return false;
        if (recorded < FRAME_COUNT) {
            if (readyFrames++ % FRAME_STRIDE == 0) {
                pixels.clear();
                Gdx.gl.glReadPixels(0, 0, WIDTH, HEIGHT, GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, pixels);
                pixels.position(0);
                pixels.get(bytes);
                output.child("frames.rgba").writeBytes(bytes, recorded != 0);
                recorded++;
                if (recorded == FRAME_COUNT) lastSample = TimeUtils.nanoTime();
            }
        } else if (TimeUtils.nanoTime() - lastSample >= 1_000_000_000L) {
            // Read the host counter after capture so framebuffer readback doesn't dominate the measurement.
            int fps = graphics.host.getFramesPerSecond();
            output.child("fps.log").writeString("FPSLogger: fps: " + fps + "\n", fpsSamples != 0, "UTF-8");
            fpsSamples++;
            lastSample = TimeUtils.nanoTime();
        }
        return fpsSamples == 2;
    }

    @Override public void finish(String id, boolean passed, String detail) {
        done = true;
        String result = (passed ? "PASS " : "FAIL ") + id;
        if (!passed) result += " " + detail;
        output.child("result.txt").writeString(result + "\n", false, "UTF-8");
        Gdx.app.log("ExampleProof", result);
        Gdx.app.exit();
    }

    @Override public void pause() { if (suite != null && !done) suite.pause(); }
    @Override public void resume() { if (suite != null && !done) suite.resume(); }
    @Override public void dispose() {
        if (suite != null) suite.dispose();
        if (target != null) target.dispose();
    }
}
