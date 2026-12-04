package com.github.xpenatan.gdx.teavm.examples.shared;

import com.badlogic.gdx.ApplicationListener;
import java.util.function.Supplier;

/** A catalog entry. Construct the listener only after the backend has initialized libGDX. */
public final class ExampleCase {
    public final String id;
    public final String name;
    public final Supplier<ApplicationListener> factory;

    public ExampleCase(String id, String name, Supplier<ApplicationListener> factory) {
        this.id = id;
        this.name = name;
        this.factory = factory;
    }
}
