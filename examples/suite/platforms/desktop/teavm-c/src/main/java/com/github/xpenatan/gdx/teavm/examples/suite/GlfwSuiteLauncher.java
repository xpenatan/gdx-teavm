package com.github.xpenatan.gdx.teavm.examples.suite;

import com.badlogic.gdx.Gdx;
import com.github.xpenatan.gdx.teavm.backends.glfw.GLFWApplication;
import com.github.xpenatan.gdx.teavm.backends.glfw.GLFWApplicationConfiguration;
import com.github.xpenatan.gdx.teavm.examples.shared.ExampleSuite;

public final class GlfwSuiteLauncher {
    public static void main(String[] args) {
        boolean check = args.length == 2 && args[0].equals("--check");
        String id = check ? args[1] : args.length == 1 ? args[0] : null;
        GLFWApplicationConfiguration config = new GLFWApplicationConfiguration();
        config.setTitle("gdx-teavm examples");
        config.setWindowedMode(960, 640);
        config.setInitialVisible(!check);
        config.setOpenGLEmulation(GLFWApplicationConfiguration.GLEmulation.GL30, 3, 3);
        config.setGraphicsFactory(GlfwSuiteShaders::createGraphics, GLFWApplicationConfiguration.ClientApi.OPENGL);
        String[] outcome = new String[1];
        ExampleSuite suite = new ExampleSuite(GeneratedExamples.cases(), id, check ? (caseId, passed, detail) -> {
            outcome[0] = "GDX-EXAMPLE " + (passed ? "PASS " : "FAIL ") + caseId + (passed ? "" : " " + detail);
            Gdx.app.exit();
        } : null);
        new GLFWApplication(suite, config) {
            @Override protected void onError(Throwable error) {
                super.onError(error);
                if(check) outcome[0] = "GDX-EXAMPLE FAIL " + id + " " + error;
            }
        };
        if(check && outcome[0] != null) System.out.println(outcome[0]);
    }
}
