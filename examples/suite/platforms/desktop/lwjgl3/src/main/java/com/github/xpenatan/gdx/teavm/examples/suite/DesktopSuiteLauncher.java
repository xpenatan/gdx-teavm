package com.github.xpenatan.gdx.teavm.examples.suite;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.github.xpenatan.gdx.teavm.examples.shared.ExampleProof;

public final class DesktopSuiteLauncher {

    private static final String LWJGL_JNI_FUNCTION_COUNT = "org.lwjgl.system.JNINativeInterfaceSize";
    // LWJGL 3.3.3 predates GraalVM/JDK 25, whose JNI table currently has 232 callable entries.
    private static final String GRAALVM_JNI_FUNCTION_COUNT = "232";
    private static final String EXIT_AFTER_SECONDS_ARGUMENT = "--exit-after-seconds=";

    public static void main(String[] args) {
        if(Runtime.version().feature() == 25 && System.getProperty(LWJGL_JNI_FUNCTION_COUNT) == null) {
            System.setProperty(LWJGL_JNI_FUNCTION_COUNT, GRAALVM_JNI_FUNCTION_COUNT);
        }

        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("gdx-teavm examples");
        config.setWindowedMode(960, 640);
        config.setOpenGLEmulation(Lwjgl3ApplicationConfiguration.GLEmulation.GL30, 3, 3);
        config.useVsync(false);
        config.setForegroundFPS(0);

        boolean check = args.length == 2 && args[0].equals("--check");
        String id = check ? args[1] : args.length == 1 && !args[0].startsWith("--") ? args[0] : null;
        config.setInitialVisible(!check);
        String[] outcome = new String[1];
        ApplicationListener listener = ExampleProof.launch(GeneratedExamples.cases(), id, check ? (caseId, passed, detail) -> {
            outcome[0] = "GDX-EXAMPLE " + (passed ? "PASS " : "FAIL ") + caseId + (passed ? "" : " " + detail);
            Gdx.app.exit();
        } : null);
        float exitAfterSeconds = getExitAfterSeconds(args);
        if(exitAfterSeconds > 0f) {
            listener = new AutoExitListener(listener, exitAfterSeconds);
        }

        new Lwjgl3Application(listener, config);
        if(check) System.out.println(outcome[0]);
    }

    private static float getExitAfterSeconds(String[] args) {
        for(String arg : args) {
            if(arg.startsWith(EXIT_AFTER_SECONDS_ARGUMENT)) {
                return Float.parseFloat(arg.substring(EXIT_AFTER_SECONDS_ARGUMENT.length()));
            }
        }
        return 0f;
    }

    private static class AutoExitListener implements ApplicationListener {
        private final ApplicationListener listener;
        private final float exitAfterSeconds;
        private float elapsedSeconds;

        private AutoExitListener(ApplicationListener listener, float exitAfterSeconds) {
            this.listener = listener;
            this.exitAfterSeconds = exitAfterSeconds;
        }

        @Override
        public void create() {
            listener.create();
        }

        @Override
        public void resize(int width, int height) {
            listener.resize(width, height);
        }

        @Override
        public void render() {
            listener.render();
            elapsedSeconds += Gdx.graphics.getDeltaTime();
            if(elapsedSeconds >= exitAfterSeconds) {
                Gdx.app.exit();
            }
        }

        @Override
        public void pause() {
            listener.pause();
        }

        @Override
        public void resume() {
            listener.resume();
        }

        @Override
        public void dispose() {
            listener.dispose();
        }
    }
}
