package org.teavm.classlib.java.nio;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.teavm.interop.Address;

/** TeaVM classlib implementation of the native buffer accessors. */
public final class NativeBufferAccess {
    private NativeBufferAccess() {
    }

    public static Address base(Buffer buffer) {
        return TNativeBufferUtil.getAddress((TBuffer)(Object)buffer);
    }

    public static ByteBuffer wrap(Address pointer, int length, boolean readOnly) {
        if (pointer == Address.fromInt(0)) return null;
        // Only allocateDirect registers with TeaVM's buffer deallocator. GL owns this pointer.
        TByteBufferNative view = new TByteBufferNative(null, null, 0, null, pointer, length, readOnly);
        view.limit(length);
        return ((ByteBuffer)(Object)view).order(ByteOrder.nativeOrder());
    }
}
