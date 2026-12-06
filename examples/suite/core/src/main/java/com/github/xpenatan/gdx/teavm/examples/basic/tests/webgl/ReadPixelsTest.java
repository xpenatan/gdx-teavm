package com.github.xpenatan.gdx.teavm.examples.basic.tests.webgl;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.BufferUtils;
import com.github.xpenatan.gdx.teavm.examples.shared.ExampleProof;
import java.nio.ByteBuffer;

/**
 * @author xpenatan
 */
public class ReadPixelsTest implements ApplicationListener {

    SpriteBatch batch;
    Texture badlogic;
    Color color = new Color();

    OrthographicCamera camera;

    @Override
    public void create() {
        Gdx.input.setCatchKey(Input.Keys.F1, true);

        batch = new SpriteBatch();
        badlogic = new Texture(Gdx.files.internal("custom/badlogic.jpg"));
        camera = new OrthographicCamera();
        camera.setToOrtho(false);
    }

    public void readPixel(int x, int y) {
        int width = Gdx.graphics.getBackBufferWidth();
        int height = Gdx.graphics.getBackBufferHeight();
        int pixelX = MathUtils.clamp(HdpiUtils.toBackBufferX(x), 0, width - 1);
        int pixelY = height - 1 - MathUtils.clamp(HdpiUtils.toBackBufferY(y), 0, height - 1);
        ByteBuffer pixelBuffer = BufferUtils.newByteBuffer(4);
        Gdx.gl.glReadPixels(pixelX, pixelY, 1, 1, GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, pixelBuffer);
        byte r = pixelBuffer.get(0);
        byte g = pixelBuffer.get(1);
        byte b = pixelBuffer.get(2);
        byte a = pixelBuffer.get(3);
        int rr = Byte.toUnsignedInt(r);
        int gg = Byte.toUnsignedInt(g);
        int bb = Byte.toUnsignedInt(b);
        int aa = Byte.toUnsignedInt(a);
        float red = rr / 255f;
        float green = gg / 255f;
        float blue = bb / 255f;
        float alpha = aa / 255f;
        color.set(red, green, blue, alpha);
    }

    @Override
    public void render() {
        camera.update();
        Gdx.gl.glClearColor(color.r, color.g, color.b, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.draw(badlogic, 0, 0);
        batch.end();

        if (ExampleProof.isCapturing()) {
            readPixel(Gdx.graphics.getWidth() / 4, Gdx.graphics.getHeight() / 2);
        } else {
            readPixel(Gdx.input.getX(), Gdx.input.getY());
        }
    }

    @Override
    public void dispose() {
        Gdx.input.setCatchKey(Input.Keys.F1, false);
        batch.dispose();
        badlogic.dispose();
    }

    @Override
    public void resume() {
    }

    @Override
    public void resize(int width, int height) {
    }

    @Override
    public void pause() {
    }
}
