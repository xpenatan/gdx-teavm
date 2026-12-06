package com.github.xpenatan.gdx.teavm.backends.shared.utils;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import org.teavm.interop.Address;

/** Implemented against the native target's java.nio classes by GdxTeaVMNativeSubstitutionPolicy. */
public final class NativeBufferAccess {
    private NativeBufferAccess() {
    }

    public static native Address base(Buffer buffer);

    /** The caller owns the storage and determines when the view expires. */
    public static native ByteBuffer wrap(Address pointer, int length, boolean readOnly);
}
