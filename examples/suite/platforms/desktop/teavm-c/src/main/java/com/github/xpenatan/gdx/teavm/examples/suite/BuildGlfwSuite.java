package com.github.xpenatan.gdx.teavm.examples.suite;

import com.github.xpenatan.gdx.teavm.backends.glfw.config.backend.TeaGLFWBackend;
import com.github.xpenatan.gdx.teavm.backends.shared.config.builder.TeaBuilder;

public final class BuildGlfwSuite {
    public static void main(String[] args) {
        String action = args[0];
        TeaGLFWBackend backend = new TeaGLFWBackend()
                .setBuildType(action.startsWith("release") ? TeaGLFWBackend.NativeBuildType.RELEASE : TeaGLFWBackend.NativeBuildType.DEBUG)
                .setBuildExecutableAfterBuild(!action.equals("generate"))
                .setRunExecutableAfterBuild(action.endsWith("_run"))
                .setRunExecutableWithConsoleLog(action.equals("debug_run") || action.equals("release_console_run"));
        TeaBuilder builder = new TeaBuilder(backend).setMinHeapSize(64 << 20).setMaxHeapSize(512 << 20)
                .setMinDirectBuffersSize(64 << 20);
        SuiteBuilder.build(builder, GlfwSuiteLauncher.class, args[1]);
    }
}
