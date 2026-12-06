package com.github.xpenatan.gdx.teavm.examples.suite;

import com.github.xpenatan.gdx.teavm.backends.android.AndroidApplication;
import com.github.xpenatan.gdx.teavm.backends.android.AndroidApplicationConfiguration;
import com.github.xpenatan.gdx.teavm.examples.shared.ExampleProof;

public final class AndroidSuiteLauncher {
    public static void main(String[] args) {
        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useGL30 = true;
        new AndroidApplication(ExampleProof.launch(GeneratedExamples.cases(), null, null), config);
    }
}
