package emu.com.badlogic.gdx.utils.async;

import emu.com.badlogic.gdx.assets.AssetLoadingTask;
import org.teavm.jso.browser.TimerHandler;
import org.teavm.jso.browser.Window;

public class AsyncResult<T> implements TimerHandler {
    private AssetLoadingTask loadingTask;
    private boolean isDone;
    private int count;

    AsyncResult(AsyncTask<T> task) {
        loadingTask = (AssetLoadingTask)task;
        Window.setTimeout(this, 0);
    }

    public boolean isDone() {
        count++;
        if(count > 2) {
            // finishLoading() can poll without yielding to the browser timer.
            tick();
        }
        return isDone;
    }

    public T get() {
        return null;
    }

    @Override
    public void onTimer() {
        tick();
    }

    private void tick() {
        if(isDone) return;
        isDone = true;
        try {
            loadingTask.call();
        } catch(Exception e) {
            throw new RuntimeException(e);
        }
    }
}
