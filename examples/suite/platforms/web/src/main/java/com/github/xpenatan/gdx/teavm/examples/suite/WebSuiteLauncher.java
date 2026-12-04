package com.github.xpenatan.gdx.teavm.examples.suite;

import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import com.github.xpenatan.gdx.teavm.examples.shared.ExampleSuite;
import org.teavm.jso.JSBody;

public final class WebSuiteLauncher {
    public static void main(String[] args) {
        String id = parameter("example");
        boolean check = "1".equals(parameter("check"));
        WebApplicationConfiguration config = new WebApplicationConfiguration();
        config.width = 0;
        config.height = 0;
        config.useGL30 = true;
        if(GeneratedExamples.FREE_TYPE) config.preloadListener = loader -> loader.loadScript("freetype.js");
        ExampleSuite suite = new ExampleSuite(GeneratedExamples.cases(), id, check ? WebSuiteLauncher::report : null);
        new WebApplication(suite, config) {
            @Override protected void onError(Throwable error) {
                super.onError(error);
                if(check) report(id, false, error.toString());
            }
        };
    }

    @JSBody(params = "key", script = "return new URLSearchParams(location.search).get(key);")
    private static native String parameter(String key);

    @JSBody(params = {"id", "passed", "detail"}, script =
            "if (window.gdxExampleResult) window.gdxExampleResult(id, passed, detail);")
    private static native void report(String id, boolean passed, String detail);
}
