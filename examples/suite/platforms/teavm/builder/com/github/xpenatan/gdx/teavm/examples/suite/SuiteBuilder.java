package com.github.xpenatan.gdx.teavm.examples.suite;

import com.badlogic.gdx.Files.FileType;
import com.github.xpenatan.gdx.teavm.backends.shared.config.AssetFileHandle;
import com.github.xpenatan.gdx.teavm.backends.shared.config.builder.TeaBuilder;
import java.io.File;
import java.util.regex.Pattern;

/** Supplies the same selected assets and reflection roots as the plugin build. */
final class SuiteBuilder {
    static void build(TeaBuilder builder, Class<?> launcher, String output) {
        for(String path : System.getProperty("example.assets").split(Pattern.quote(File.pathSeparator))) {
            if(!path.isEmpty()) builder.addAssets(new AssetFileHandle(path));
        }
        for(String path : System.getProperty("example.classpathAssets").split(",")) {
            if(!path.isEmpty()) builder.addAssets(new AssetFileHandle(path, FileType.Classpath));
        }
        for(String type : System.getProperty("example.preserve").split(",")) {
            if(!type.isEmpty()) builder.addPreservedClass(type);
        }
        builder.setMainClass(launcher.getName()).setObfuscated(false).build(new File(output));
    }
}
