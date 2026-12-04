package com.github.xpenatan.gdx.teavm.examples.shared;

/** Called after render in check mode. Return false while work is pending, or throw on failure. */
public interface ExampleCheck {
    boolean checkComplete();
}
