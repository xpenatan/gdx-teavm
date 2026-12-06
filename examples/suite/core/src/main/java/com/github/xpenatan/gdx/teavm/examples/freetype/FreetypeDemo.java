package com.github.xpenatan.gdx.teavm.examples.freetype;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.BufferUtils;
import java.nio.ByteBuffer;
import com.github.xpenatan.gdx.teavm.examples.shared.ExampleFpsLogger;
import com.github.xpenatan.gdx.teavm.examples.shared.ExampleCheck;

/**
 * @author xpenatan
 */
public class FreetypeDemo implements ApplicationListener, ExampleCheck {
    @Override
    public boolean checkComplete() {
        if(ftFont.getData().getGlyph('A') == null) throw new IllegalStateException("FreeType did not generate the A glyph");
        float scaleX = (float)Gdx.graphics.getBackBufferWidth() / Gdx.graphics.getWidth();
        float scaleY = (float)Gdx.graphics.getBackBufferHeight() / Gdx.graphics.getHeight();
        int width = Math.max(1, (int)(100 * scaleX));
        int height = Math.max(1, (int)(18 * scaleY));
        ByteBuffer pixels = BufferUtils.newByteBuffer(width * height * 4);
        Gdx.gl.glReadPixels((int)(100 * scaleX), (int)(155 * scaleY), width, height,
                GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, pixels);
        for(int i = 0; i < pixels.capacity(); i += 4) {
            if((pixels.get(i) & 255) > 140 && (pixels.get(i + 1) & 255) < 80) return true;
        }
        throw new IllegalStateException("The reference bitmap font did not render its red text");
    }

    BitmapFont font;
    SpriteBatch batch;
    BitmapFont ftFont;
    ExampleFpsLogger fpsLogger;

    @Override
    public void create() {
        fpsLogger = new ExampleFpsLogger();
        boolean flip = false;
        batch = new SpriteBatch();
        if(flip) {
            OrthographicCamera cam = new OrthographicCamera();
            cam.setToOrtho(flip);
            cam.update();
            batch.setProjectionMatrix(cam.combined);
        }
        BitmapFont.BitmapFontData fontData = new BitmapFont.BitmapFontData(Gdx.files.internal("data/lsans-15.fnt"), flip);
        // The PNG is grayscale + alpha. Core OpenGL cannot upload GL_LUMINANCE_ALPHA.
        Texture page = new Texture(Gdx.files.internal(fontData.getImagePath(0)), Pixmap.Format.RGBA8888, false);
        font = new BitmapFont(fontData, new TextureRegion(page), true);
        font.setOwnsTexture(true);
        FileHandle fontFile = Gdx.files.internal("data/lsans.ttf");

        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(fontFile);

        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = 15;
        // Use this font's own hinting instructions across the JVM, web and native FreeType builds.
        parameter.hinting = FreeTypeFontGenerator.Hinting.Medium;
        parameter.flip = flip;
        parameter.genMipMaps = true;
        parameter.shadowOffsetX = 1;
        parameter.shadowOffsetY = -4;
        // parameter.shadowColor = Color.GREEN;
        // parameter.borderWidth = 1f;
        // parameter.borderColor = Color.PURPLE;

        ftFont = generator.generateFont(parameter);
        generator.dispose();
    }

    @Override
    public void resize(int width, int height) {

    }

    @Override
    public void render() {
        ScreenUtils.clear(0.2f, 0.2f, 0.2f, 1);

        batch.begin();
        font.setColor(Color.RED);
        font.draw(batch, "This is a test 1\nAnd another line\n()äöüß$%&/!12390#", 100, 172);
        ftFont.draw(batch, "This is a test 2\nAnd another line\n()äöüß$%&/!12390#", 100, 102);
// batch.disableBlending();
        batch.draw(ftFont.getRegion(), 350, 0);
// batch.enableBlending();
        batch.end();
        fpsLogger.log();
    }

    @Override
    public void pause() {

    }

    @Override
    public void resume() {

    }

    @Override
    public void dispose() {
        ftFont.dispose();
        font.dispose();
        batch.dispose();
    }
}
