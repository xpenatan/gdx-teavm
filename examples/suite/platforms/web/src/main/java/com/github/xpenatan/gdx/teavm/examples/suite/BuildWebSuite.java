package com.github.xpenatan.gdx.teavm.examples.suite;

import com.github.xpenatan.gdx.teavm.backends.shared.config.builder.TeaBuilder;
import com.github.xpenatan.gdx.teavm.backends.web.config.backend.WebBackend;

public final class BuildWebSuite {
    public static void main(String[] args) {
        WebBackend backend = new WebBackend().setStartJettyAfterBuild(args[0].equals("run"));
        SuiteBuilder.build(new TeaBuilder(backend), WebSuiteLauncher.class, args[1]);
    }
}
