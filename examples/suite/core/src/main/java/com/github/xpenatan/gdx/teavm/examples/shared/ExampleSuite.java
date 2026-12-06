package com.github.xpenatan.gdx.teavm.examples.shared;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;

/** Hosts one listener at a time inside the backend's existing application and render loop. */
public final class ExampleSuite extends ApplicationAdapter {
    public interface Result {
        void finish(String id, boolean passed, String detail);
        default boolean afterFrame(boolean ready) { return ready; }
    }

    private final ExampleCase[] cases;
    private final String initialId;
    private final Result result;
    private ExamplePicker picker;
    private ApplicationListener active;
    private ExampleCase selected;
    private boolean finished;
    private boolean ready;
    private int frames;
    private int logLevel;
    private String vertexPrefix, fragmentPrefix;

    public ExampleSuite(ExampleCase[] cases, String initialId, Result result) {
        this.cases = cases;
        this.initialId = initialId;
        this.result = result;
    }

    @Override
    public void create() {
        logLevel = Gdx.app.getLogLevel();
        vertexPrefix = ShaderProgram.prependVertexCode;
        fragmentPrefix = ShaderProgram.prependFragmentCode;
        if(initialId != null && !initialId.isEmpty()) {
            for(ExampleCase entry : cases) {
                if(entry.id.equals(initialId)) {
                    start(entry);
                    return;
                }
            }
            throw new IllegalArgumentException("Unknown example: " + initialId);
        }
        if(cases.length == 1) start(cases[0]);
        else showPicker();
    }

    private void showPicker() {
        Gdx.graphics.setContinuousRendering(true);
        if(Gdx.input.isCursorCatched()) Gdx.input.setCursorCatched(false);
        Gdx.gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, 0);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glColorMask(true, true, true, true);
        Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
        Gdx.app.setLogLevel(logLevel);
        ShaderProgram.prependVertexCode = vertexPrefix;
        ShaderProgram.prependFragmentCode = fragmentPrefix;
        if(picker == null) picker = new ExamplePicker(cases, this::start);
        picker.stage.getViewport().update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        Gdx.input.setInputProcessor(picker.stage);
        Gdx.app.log("Examples", "Picker ready");
    }

    private void start(ExampleCase entry) {
        if(active != null || finished) return;
        selected = entry;
        frames = 0;
        ready = false;
        Gdx.input.setInputProcessor(null);
        Gdx.app.log("Examples", "Starting " + entry.id);
        try {
            active = entry.factory.get();
            active.create();
            // A selection from the picker has already received the host's initial resize.
            if(picker != null) active.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        } catch(Throwable failure) {
            failCase(failure);
        }
    }

    @Override
    public void render() {
        if(finished) return;
        if(active == null) {
            picker.draw();
            return;
        }
        try {
            renderCase();
        } catch(Throwable failure) {
            failCase(failure);
        }
    }

    private void renderCase() {
        if(result == null && (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
            || Gdx.input.isKeyJustPressed(Input.Keys.BACK)
            || (Gdx.input.justTouched() && Gdx.input.getX() < 48 && Gdx.input.getY() < 48))) {
            closeCase();
            showPicker();
            return;
        }
        active.render();
        if(result == null) return;
        if(!ready && ++frames >= 5) ready = !(active instanceof ExampleCheck) || ((ExampleCheck)active).checkComplete();
        if(!result.afterFrame(ready)) {
            Gdx.graphics.requestRendering();
            return;
        }
        closeCase();
        finished = true;
        result.finish(selected.id, true, "");
    }

    private void failCase(Throwable failure) {
        Gdx.app.error("Examples", selected.id, failure);
        if(active != null) {
            try {
                closeCase();
            } catch(Throwable cleanupFailure) {
                Gdx.app.error("Examples", "Disposing " + selected.id, cleanupFailure);
            }
        }
        if(result != null) {
            finished = true;
            result.finish(selected.id, false, failure.toString());
        } else {
            showPicker();
            picker.showFailure(selected.id + " failed: " + failure);
        }
    }

    private void closeCase() {
        ApplicationListener listener = active;
        active = null;
        Gdx.input.setInputProcessor(null);
        try {
            listener.pause();
        } finally {
            listener.dispose();
        }
    }

    @Override public void resize(int width, int height) {
        if(active != null) {
            try {
                active.resize(width, height);
            } catch(Throwable failure) {
                failCase(failure);
            }
        } else if(picker != null) picker.stage.getViewport().update(width, height, true);
    }

    @Override public void pause() { if(active != null) active.pause(); }
    @Override public void resume() { if(active != null) active.resume(); }

    @Override public void dispose() {
        if(active != null) active.dispose();
        if(picker != null) picker.dispose();
    }
}
