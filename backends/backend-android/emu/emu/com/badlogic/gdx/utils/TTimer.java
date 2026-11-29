package emu.com.badlogic.gdx.utils;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.LifecycleListener;
import com.badlogic.gdx.utils.Array;

/** libGDX timer driven by the Android application's render queue. */
public class TTimer {
    private static Scheduler current;

    private final Array<Task> tasks = new Array<>(false, 8);
    private long stoppedAt = -1;

    public TTimer() {
        start();
    }

    public static TTimer instance() {
        Scheduler scheduler = scheduler();
        if(scheduler.instance == null) {
            scheduler.instance = new TTimer();
        }
        return scheduler.instance;
    }

    public static Task post(Task task) {
        return instance().postTask(task);
    }

    public static Task schedule(Task task, float delaySeconds) {
        return instance().scheduleTask(task, delaySeconds);
    }

    public static Task schedule(Task task, float delaySeconds, float intervalSeconds) {
        return instance().scheduleTask(task, delaySeconds, intervalSeconds);
    }

    public static Task schedule(Task task, float delaySeconds, float intervalSeconds, int repeatCount) {
        return instance().scheduleTask(task, delaySeconds, intervalSeconds, repeatCount);
    }

    public Task postTask(Task task) {
        return scheduleTask(task, 0, 0, 0);
    }

    public Task scheduleTask(Task task, float delaySeconds) {
        return scheduleTask(task, delaySeconds, 0, 0);
    }

    public Task scheduleTask(Task task, float delaySeconds, float intervalSeconds) {
        return scheduleTask(task, delaySeconds, intervalSeconds, -1);
    }

    public Task scheduleTask(Task task, float delaySeconds, float intervalSeconds, int repeatCount) {
        if(task.timer != null) {
            throw new IllegalArgumentException("The same task may not be scheduled twice.");
        }
        Scheduler scheduler = scheduler();
        long time = stoppedAt < 0 ? scheduler.timeMillis() : stoppedAt;
        task.executeTimeMillis = time + (long)(delaySeconds * 1000);
        task.intervalMillis = (long)(intervalSeconds * 1000);
        task.repeatCount = repeatCount;
        task.timer = this;
        tasks.add(task);
        if(stoppedAt < 0) {
            scheduler.wake();
        }
        return task;
    }

    public void stop() {
        Scheduler scheduler = scheduler();
        if(scheduler.timers.removeValue(this, true)) {
            stoppedAt = scheduler.timeMillis();
        }
    }

    public void start() {
        Scheduler scheduler = scheduler();
        if(scheduler.timers.contains(this, true)) {
            return;
        }
        scheduler.timers.add(this);
        if(stoppedAt >= 0) {
            delay(scheduler.timeMillis() - stoppedAt);
            stoppedAt = -1;
        }
        if(!isEmpty()) {
            scheduler.wake();
        }
    }

    public void clear() {
        for(int i = 0; i < tasks.size; i++) {
            tasks.get(i).reset();
        }
        tasks.clear();
    }

    public boolean isEmpty() {
        return tasks.isEmpty();
    }

    public void delay(long delayMillis) {
        for(int i = 0; i < tasks.size; i++) {
            tasks.get(i).executeTimeMillis += delayMillis;
        }
    }

    private void collectDue(long time, Array<Task> due) {
        for(int i = 0; i < tasks.size; i++) {
            Task task = tasks.get(i);
            if(task.executeTimeMillis > time) {
                continue;
            }
            if(task.repeatCount == 0) {
                task.timer = null;
                tasks.removeIndex(i--);
            } else {
                task.executeTimeMillis = time + task.intervalMillis;
                if(task.repeatCount > 0) {
                    task.repeatCount--;
                }
            }
            due.add(task);
        }
    }

    private static Scheduler scheduler() {
        Application app = Gdx.app;
        if(app == null) {
            throw new IllegalStateException("Gdx.app not available.");
        }
        if(current == null || current.app != app) {
            if(current != null) {
                current.app.removeLifecycleListener(current);
                current.dispose();
            }
            current = new Scheduler(app);
        }
        return current;
    }

    public abstract static class Task implements Runnable {
        private long executeTimeMillis;
        private long intervalMillis;
        private int repeatCount;
        private TTimer timer;

        public Task() {
            if(Gdx.app == null) {
                throw new IllegalStateException("Gdx.app not available.");
            }
        }

        @Override
        public abstract void run();

        public void cancel() {
            if(timer != null) {
                timer.tasks.removeValue(this, true);
            }
            reset();
        }

        public boolean isScheduled() {
            return timer != null;
        }

        public long getExecuteTimeMillis() {
            return executeTimeMillis;
        }

        private void reset() {
            timer = null;
            executeTimeMillis = 0;
        }
    }

    private static final class Scheduler implements LifecycleListener, Runnable {
        private final Application app;
        private final Array<TTimer> timers = new Array<>();
        private final Array<Task> due = new Array<>();
        private TTimer instance;
        private boolean queued;
        private long pausedAt = -1;

        private Scheduler(Application app) {
            this.app = app;
            app.addLifecycleListener(this);
        }

        private void wake() {
            if(!queued && pausedAt < 0) {
                queued = true;
                app.postRunnable(this);
            }
        }

        @Override
        public void run() {
            queued = false;
            if(current != this || pausedAt >= 0) {
                return;
            }
            long time = timeMillis();
            for(int i = 0; i < timers.size; i++) {
                TTimer timer = timers.get(i);
                timer.collectDue(time, due);
                if(!timer.isEmpty()) {
                    wake();
                }
            }
            try {
                for(int i = 0; i < due.size; i++) {
                    due.get(i).run();
                }
            } finally {
                due.clear();
            }
        }

        @Override
        public void pause() {
            pausedAt = timeMillis();
        }

        @Override
        public void resume() {
            if(pausedAt >= 0) {
                long delay = System.nanoTime() / 1_000_000 - pausedAt;
                pausedAt = -1;
                for(int i = 0; i < timers.size; i++) {
                    TTimer timer = timers.get(i);
                    timer.delay(delay);
                    if(!timer.isEmpty()) {
                        wake();
                    }
                }
            }
        }

        @Override
        public void dispose() {
            for(int i = 0; i < timers.size; i++) {
                timers.get(i).clear();
            }
            timers.clear();
            due.clear();
            current = null;
        }

        private long timeMillis() {
            return pausedAt >= 0 ? pausedAt : System.nanoTime() / 1_000_000;
        }
    }
}
