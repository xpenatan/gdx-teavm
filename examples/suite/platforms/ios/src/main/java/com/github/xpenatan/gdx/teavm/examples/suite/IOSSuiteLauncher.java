package com.github.xpenatan.gdx.teavm.examples.suite;

import com.github.xpenatan.gdx.teavm.backends.ios.IOSFiles;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.github.xpenatan.gdx.teavm.backends.ios.IOSApplication;
import com.github.xpenatan.gdx.teavm.backends.ios.IOSApplicationConfiguration;
import com.github.xpenatan.gdx.teavm.examples.shared.ExampleProof;

public final class IOSSuiteLauncher {
    public static void main(String[] args) {
        if(args.length > 0) IOSFiles.setPaths(args[0], args.length > 1 ? args[1] : args[0]);
        ShaderProgram.pedantic = false;
        IOSApplicationConfiguration config = new IOSApplicationConfiguration();
        config.useGL30 = true;
        new IOSApplication(ExampleProof.launch(GeneratedExamples.cases(), null, null), config);
    }
}
