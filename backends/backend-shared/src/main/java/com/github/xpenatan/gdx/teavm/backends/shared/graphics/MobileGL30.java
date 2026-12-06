package com.github.xpenatan.gdx.teavm.backends.shared.graphics;

import com.badlogic.gdx.graphics.GL30;
import com.github.xpenatan.gdx.teavm.backends.shared.utils.BufferAddressUtils;
import com.github.xpenatan.gdx.teavm.backends.shared.utils.NativeBufferAccess;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.Consumer;
import org.teavm.backend.c.runtime.Memory;
import org.teavm.interop.Address;

/** OpenGL ES 3 entry points shared by the Android and iOS native renderers. */
public interface MobileGL30 extends GL30 {
    private static Address arrayRange(int[] array, int offset, int count) {
        Objects.checkFromIndexSize(offset, count, array.length);
        return Address.ofData(array).add(offset * Integer.BYTES);
    }

    private static int remainingBytes(Buffer buffer) {
        if (buffer instanceof ByteBuffer) return buffer.remaining();
        if (buffer instanceof ShortBuffer || buffer instanceof CharBuffer) return buffer.remaining() * 2;
        if (buffer instanceof IntBuffer || buffer instanceof FloatBuffer) return buffer.remaining() * 4;
        if (buffer instanceof LongBuffer || buffer instanceof DoubleBuffer) return buffer.remaining() * 8;
        throw new IllegalArgumentException("Expected an NIO buffer");
    }

    // GLES expects an array of pointers to NUL-terminated UTF-8 strings.
    private static void withNames(String[] names, Consumer<Address> call) {
        int tableSize = Math.multiplyExact(names.length, Address.sizeOf());
        int size = tableSize;
        byte[][] encoded = new byte[names.length][];
        for (int i = 0; i < names.length; i++) {
            encoded[i] = names[i].getBytes(StandardCharsets.UTF_8);
            size = Math.addExact(size, encoded[i].length + 1);
        }
        Address table = Memory.malloc(Math.max(1, size));
        if (table == Address.fromInt(0)) throw new OutOfMemoryError();
        try {
            Address string = table.add(tableSize);
            for (int i = 0; i < encoded.length; i++) {
                byte[] bytes = encoded[i];
                table.add(i * Address.sizeOf()).putAddress(string);
                Memory.memcpy(string, Address.ofData(bytes), bytes.length);
                string = string.add(bytes.length);
                string.putByte((byte)0);
                string = string.add(1);
            }
            call.accept(table);
        } finally {
            Memory.free(table);
        }
    }

    @Override
    default void glReadBuffer(int mode) {
        GLES30.glReadBuffer(mode);
    }

    @Override
    default void glDrawRangeElements(int mode, int start, int end, int count, int type, Buffer indices) {
        GLES30.glDrawRangeElements(mode, start, end, count, type, BufferAddressUtils.of(indices));
    }

    @Override
    default void glDrawRangeElements(int mode, int start, int end, int count, int type, int offset) {
        GLES30.glDrawRangeElements(mode, start, end, count, type, Address.fromInt(offset));
    }

    @Override
    default void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, int offset) {
        GLES30.glTexImage2D(target, level, internalformat, width, height, border, format, type, Address.fromInt(offset));
    }

    @Override
    default void glTexImage3D(int target, int level, int internalformat, int width, int height, int depth, int border, int format, int type, Buffer pixels) {
        GLES30.glTexImage3D(target, level, internalformat, width, height, depth, border, format, type, BufferAddressUtils.of(pixels));
    }

    @Override
    default void glTexImage3D(int target, int level, int internalformat, int width, int height, int depth, int border, int format, int type, int offset) {
        GLES30.glTexImage3D(target, level, internalformat, width, height, depth, border, format, type, Address.fromInt(offset));
    }

    @Override
    default void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, int offset) {
        GLES30.glTexSubImage2D(target, level, xoffset, yoffset, width, height, format, type, Address.fromInt(offset));
    }

    @Override
    default void glTexSubImage3D(int target, int level, int xoffset, int yoffset, int zoffset, int width, int height, int depth, int format, int type, Buffer pixels) {
        GLES30.glTexSubImage3D(target, level, xoffset, yoffset, zoffset, width, height, depth, format, type, BufferAddressUtils.of(pixels));
    }

    @Override
    default void glTexSubImage3D(int target, int level, int xoffset, int yoffset, int zoffset, int width, int height, int depth, int format, int type, int offset) {
        GLES30.glTexSubImage3D(target, level, xoffset, yoffset, zoffset, width, height, depth, format, type, Address.fromInt(offset));
    }

    @Override
    default void glCopyTexSubImage3D(int target, int level, int xoffset, int yoffset, int zoffset, int x, int y, int width, int height) {
        GLES30.glCopyTexSubImage3D(target, level, xoffset, yoffset, zoffset, x, y, width, height);
    }

    @Override
    default void glGenQueries(int n, int[] ids, int offset) {
        GLES30.glGenQueries(n, arrayRange(ids, offset, n));
    }

    @Override
    default void glGenQueries(int n, IntBuffer ids) {
        GLES30.glGenQueries(n, BufferAddressUtils.of(ids));
    }

    @Override
    default void glDeleteQueries(int n, int[] ids, int offset) {
        GLES30.glDeleteQueries(n, arrayRange(ids, offset, n));
    }

    @Override
    default void glDeleteQueries(int n, IntBuffer ids) {
        GLES30.glDeleteQueries(n, BufferAddressUtils.of(ids));
    }

    @Override
    default boolean glIsQuery(int id) {
        return GLES30.glIsQuery(id);
    }

    @Override
    default void glBeginQuery(int target, int id) {
        GLES30.glBeginQuery(target, id);
    }

    @Override
    default void glEndQuery(int target) {
        GLES30.glEndQuery(target);
    }

    @Override
    default void glGetQueryiv(int target, int pname, IntBuffer params) {
        GLES30.glGetQueryiv(target, pname, BufferAddressUtils.of(params));
    }

    @Override
    default void glGetQueryObjectuiv(int id, int pname, IntBuffer params) {
        GLES30.glGetQueryObjectuiv(id, pname, BufferAddressUtils.of(params));
    }

    @Override
    default boolean glUnmapBuffer(int target) {
        return GLES30.glUnmapBuffer(target);
    }

    @Override
    default Buffer glGetBufferPointerv(int target, int pname) {
        long[] storage = new long[1];
        GLES30.glGetBufferPointerv(target, pname, Address.ofData(storage));
        Address pointer = Address.ofData(storage).getAddress();
        if (pointer == Address.fromInt(0)) return null;
        GLES30.glGetBufferParameteri64v(target, GL_BUFFER_MAP_LENGTH, Address.ofData(storage));
        int length = Math.toIntExact(storage[0]);
        GLES30.glGetBufferParameteri64v(target, GL_BUFFER_ACCESS_FLAGS, Address.ofData(storage));
        return NativeBufferAccess.wrap(pointer, length, (storage[0] & GL_MAP_WRITE_BIT) == 0);
    }

    @Override
    default void glDrawBuffers(int n, IntBuffer bufs) {
        GLES30.glDrawBuffers(n, BufferAddressUtils.of(bufs));
    }

    @Override
    default void glUniformMatrix2x3fv(int location, int count, boolean transpose, FloatBuffer value) {
        GLES30.glUniformMatrix2x3fv(location, count, transpose, BufferAddressUtils.of(value));
    }

    @Override
    default void glUniformMatrix3x2fv(int location, int count, boolean transpose, FloatBuffer value) {
        GLES30.glUniformMatrix3x2fv(location, count, transpose, BufferAddressUtils.of(value));
    }

    @Override
    default void glUniformMatrix2x4fv(int location, int count, boolean transpose, FloatBuffer value) {
        GLES30.glUniformMatrix2x4fv(location, count, transpose, BufferAddressUtils.of(value));
    }

    @Override
    default void glUniformMatrix4x2fv(int location, int count, boolean transpose, FloatBuffer value) {
        GLES30.glUniformMatrix4x2fv(location, count, transpose, BufferAddressUtils.of(value));
    }

    @Override
    default void glUniformMatrix3x4fv(int location, int count, boolean transpose, FloatBuffer value) {
        GLES30.glUniformMatrix3x4fv(location, count, transpose, BufferAddressUtils.of(value));
    }

    @Override
    default void glUniformMatrix4x3fv(int location, int count, boolean transpose, FloatBuffer value) {
        GLES30.glUniformMatrix4x3fv(location, count, transpose, BufferAddressUtils.of(value));
    }

    @Override
    default void glBlitFramebuffer(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter) {
        GLES30.glBlitFramebuffer(srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
    }

    @Override
    default void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) {
        GLES30.glRenderbufferStorageMultisample(target, samples, internalformat, width, height);
    }

    @Override
    default void glFramebufferTextureLayer(int target, int attachment, int texture, int level, int layer) {
        GLES30.glFramebufferTextureLayer(target, attachment, texture, level, layer);
    }

    @Override
    default Buffer glMapBufferRange(int target, int offset, int length, int access) {
        Address pointer = GLES30.glMapBufferRange(target, offset, length, access);
        return NativeBufferAccess.wrap(pointer, length, (access & GL_MAP_WRITE_BIT) == 0);
    }

    @Override
    default void glFlushMappedBufferRange(int target, int offset, int length) {
        GLES30.glFlushMappedBufferRange(target, offset, length);
    }

    @Override
    default void glBindVertexArray(int array) {
        GLES30.glBindVertexArray(array);
    }

    @Override
    default void glDeleteVertexArrays(int n, int[] arrays, int offset) {
        GLES30.glDeleteVertexArrays(n, arrayRange(arrays, offset, n));
    }

    @Override
    default void glDeleteVertexArrays(int n, IntBuffer arrays) {
        GLES30.glDeleteVertexArrays(n, BufferAddressUtils.of(arrays));
    }

    @Override
    default void glGenVertexArrays(int n, int[] arrays, int offset) {
        GLES30.glGenVertexArrays(n, arrayRange(arrays, offset, n));
    }

    @Override
    default void glGenVertexArrays(int n, IntBuffer arrays) {
        GLES30.glGenVertexArrays(n, BufferAddressUtils.of(arrays));
    }

    @Override
    default boolean glIsVertexArray(int array) {
        return GLES30.glIsVertexArray(array);
    }

    @Override
    default void glBeginTransformFeedback(int primitiveMode) {
        GLES30.glBeginTransformFeedback(primitiveMode);
    }

    @Override
    default void glEndTransformFeedback() {
        GLES30.glEndTransformFeedback();
    }

    @Override
    default void glBindBufferRange(int target, int index, int buffer, int offset, int size) {
        GLES30.glBindBufferRange(target, index, buffer, offset, size);
    }

    @Override
    default void glBindBufferBase(int target, int index, int buffer) {
        GLES30.glBindBufferBase(target, index, buffer);
    }

    @Override
    default void glTransformFeedbackVaryings(int program, String[] varyings, int bufferMode) {
        withNames(varyings, names -> GLES30.glTransformFeedbackVaryings(program, varyings.length, names, bufferMode));
    }

    @Override
    default void glVertexAttribIPointer(int index, int size, int type, int stride, int offset) {
        GLES30.glVertexAttribIPointer(index, size, type, stride, Address.fromInt(offset));
    }

    @Override
    default void glGetVertexAttribIiv(int index, int pname, IntBuffer params) {
        GLES30.glGetVertexAttribIiv(index, pname, BufferAddressUtils.of(params));
    }

    @Override
    default void glGetVertexAttribIuiv(int index, int pname, IntBuffer params) {
        GLES30.glGetVertexAttribIuiv(index, pname, BufferAddressUtils.of(params));
    }

    @Override
    default void glVertexAttribI4i(int index, int x, int y, int z, int w) {
        GLES30.glVertexAttribI4i(index, x, y, z, w);
    }

    @Override
    default void glVertexAttribI4ui(int index, int x, int y, int z, int w) {
        GLES30.glVertexAttribI4ui(index, x, y, z, w);
    }

    @Override
    default void glGetUniformuiv(int program, int location, IntBuffer params) {
        GLES30.glGetUniformuiv(program, location, BufferAddressUtils.of(params));
    }

    @Override
    default int glGetFragDataLocation(int program, String name) {
        return GLES30.glGetFragDataLocation(program, name);
    }

    @Override
    default void glUniform1uiv(int location, int count, IntBuffer value) {
        GLES30.glUniform1uiv(location, count, BufferAddressUtils.of(value));
    }

    @Override
    default void glUniform3uiv(int location, int count, IntBuffer value) {
        GLES30.glUniform3uiv(location, count, BufferAddressUtils.of(value));
    }

    @Override
    default void glUniform4uiv(int location, int count, IntBuffer value) {
        GLES30.glUniform4uiv(location, count, BufferAddressUtils.of(value));
    }

    @Override
    default void glClearBufferiv(int buffer, int drawbuffer, IntBuffer value) {
        GLES30.glClearBufferiv(buffer, drawbuffer, BufferAddressUtils.of(value));
    }

    @Override
    default void glClearBufferuiv(int buffer, int drawbuffer, IntBuffer value) {
        GLES30.glClearBufferuiv(buffer, drawbuffer, BufferAddressUtils.of(value));
    }

    @Override
    default void glClearBufferfv(int buffer, int drawbuffer, FloatBuffer value) {
        GLES30.glClearBufferfv(buffer, drawbuffer, BufferAddressUtils.of(value));
    }

    @Override
    default void glClearBufferfi(int buffer, int drawbuffer, float depth, int stencil) {
        GLES30.glClearBufferfi(buffer, drawbuffer, depth, stencil);
    }

    @Override
    default String glGetStringi(int name, int index) {
        return GLES30.glGetStringi(name, index);
    }

    @Override
    default void glCopyBufferSubData(int readTarget, int writeTarget, int readOffset, int writeOffset, int size) {
        GLES30.glCopyBufferSubData(readTarget, writeTarget, readOffset, writeOffset, size);
    }

    @Override
    default void glGetUniformIndices(int program, String[] uniformNames, IntBuffer uniformIndices) {
        withNames(uniformNames, names -> GLES30.glGetUniformIndices(program, uniformNames.length, names,
                BufferAddressUtils.of(uniformIndices)));
    }

    @Override
    default void glGetActiveUniformsiv(int program, int uniformCount, IntBuffer uniformIndices, int pname, IntBuffer params) {
        GLES30.glGetActiveUniformsiv(program, uniformCount, BufferAddressUtils.of(uniformIndices), pname, BufferAddressUtils.of(params));
    }

    @Override
    default int glGetUniformBlockIndex(int program, String uniformBlockName) {
        return GLES30.glGetUniformBlockIndex(program, uniformBlockName);
    }

    @Override
    default void glGetActiveUniformBlockiv(int program, int uniformBlockIndex, int pname, IntBuffer params) {
        GLES30.glGetActiveUniformBlockiv(program, uniformBlockIndex, pname, BufferAddressUtils.of(params));
    }

    @Override
    default void glGetActiveUniformBlockName(int program, int uniformBlockIndex, Buffer length, Buffer uniformBlockName) {
        GLES30.glGetActiveUniformBlockName(program, uniformBlockIndex, remainingBytes(uniformBlockName),
                BufferAddressUtils.of(length), BufferAddressUtils.of(uniformBlockName));
    }

    @Override
    default String glGetActiveUniformBlockName(int program, int uniformBlockIndex) {
        int[] length = new int[1];
        GLES30.glGetActiveUniformBlockiv(program, uniformBlockIndex, GL_UNIFORM_BLOCK_NAME_LENGTH, Address.ofData(length));
        if (length[0] == 0) return "";
        byte[] name = new byte[length[0]];
        GLES30.glGetActiveUniformBlockName(program, uniformBlockIndex, name.length, Address.ofData(length), Address.ofData(name));
        return new String(name, 0, length[0], StandardCharsets.UTF_8);
    }

    @Override
    default void glUniformBlockBinding(int program, int uniformBlockIndex, int uniformBlockBinding) {
        GLES30.glUniformBlockBinding(program, uniformBlockIndex, uniformBlockBinding);
    }

    @Override
    default void glDrawArraysInstanced(int mode, int first, int count, int instanceCount) {
        GLES30.glDrawArraysInstanced(mode, first, count, instanceCount);
    }

    @Override
    default void glDrawElementsInstanced(int mode, int count, int type, int indicesOffset, int instanceCount) {
        GLES30.glDrawElementsInstanced(mode, count, type, Address.fromInt(indicesOffset), instanceCount);
    }

    @Override
    default void glGetInteger64v(int pname, LongBuffer params) {
        GLES30.glGetInteger64v(pname, BufferAddressUtils.of(params));
    }

    @Override
    default void glGetBufferParameteri64v(int target, int pname, LongBuffer params) {
        GLES30.glGetBufferParameteri64v(target, pname, BufferAddressUtils.of(params));
    }

    @Override
    default void glGenSamplers(int count, int[] samplers, int offset) {
        GLES30.glGenSamplers(count, arrayRange(samplers, offset, count));
    }

    @Override
    default void glGenSamplers(int count, IntBuffer samplers) {
        GLES30.glGenSamplers(count, BufferAddressUtils.of(samplers));
    }

    @Override
    default void glDeleteSamplers(int count, int[] samplers, int offset) {
        GLES30.glDeleteSamplers(count, arrayRange(samplers, offset, count));
    }

    @Override
    default void glDeleteSamplers(int count, IntBuffer samplers) {
        GLES30.glDeleteSamplers(count, BufferAddressUtils.of(samplers));
    }

    @Override
    default boolean glIsSampler(int sampler) {
        return GLES30.glIsSampler(sampler);
    }

    @Override
    default void glBindSampler(int unit, int sampler) {
        GLES30.glBindSampler(unit, sampler);
    }

    @Override
    default void glSamplerParameteri(int sampler, int pname, int param) {
        GLES30.glSamplerParameteri(sampler, pname, param);
    }

    @Override
    default void glSamplerParameteriv(int sampler, int pname, IntBuffer param) {
        GLES30.glSamplerParameteriv(sampler, pname, BufferAddressUtils.of(param));
    }

    @Override
    default void glSamplerParameterf(int sampler, int pname, float param) {
        GLES30.glSamplerParameterf(sampler, pname, param);
    }

    @Override
    default void glSamplerParameterfv(int sampler, int pname, FloatBuffer param) {
        GLES30.glSamplerParameterfv(sampler, pname, BufferAddressUtils.of(param));
    }

    @Override
    default void glGetSamplerParameteriv(int sampler, int pname, IntBuffer params) {
        GLES30.glGetSamplerParameteriv(sampler, pname, BufferAddressUtils.of(params));
    }

    @Override
    default void glGetSamplerParameterfv(int sampler, int pname, FloatBuffer params) {
        GLES30.glGetSamplerParameterfv(sampler, pname, BufferAddressUtils.of(params));
    }

    @Override
    default void glVertexAttribDivisor(int index, int divisor) {
        GLES30.glVertexAttribDivisor(index, divisor);
    }

    @Override
    default void glBindTransformFeedback(int target, int id) {
        GLES30.glBindTransformFeedback(target, id);
    }

    @Override
    default void glDeleteTransformFeedbacks(int n, int[] ids, int offset) {
        GLES30.glDeleteTransformFeedbacks(n, arrayRange(ids, offset, n));
    }

    @Override
    default void glDeleteTransformFeedbacks(int n, IntBuffer ids) {
        GLES30.glDeleteTransformFeedbacks(n, BufferAddressUtils.of(ids));
    }

    @Override
    default void glGenTransformFeedbacks(int n, int[] ids, int offset) {
        GLES30.glGenTransformFeedbacks(n, arrayRange(ids, offset, n));
    }

    @Override
    default void glGenTransformFeedbacks(int n, IntBuffer ids) {
        GLES30.glGenTransformFeedbacks(n, BufferAddressUtils.of(ids));
    }

    @Override
    default boolean glIsTransformFeedback(int id) {
        return GLES30.glIsTransformFeedback(id);
    }

    @Override
    default void glPauseTransformFeedback() {
        GLES30.glPauseTransformFeedback();
    }

    @Override
    default void glResumeTransformFeedback() {
        GLES30.glResumeTransformFeedback();
    }

    @Override
    default void glProgramParameteri(int program, int pname, int value) {
        GLES30.glProgramParameteri(program, pname, value);
    }

    @Override
    default void glInvalidateFramebuffer(int target, int numAttachments, IntBuffer attachments) {
        GLES30.glInvalidateFramebuffer(target, numAttachments, BufferAddressUtils.of(attachments));
    }

    @Override
    default void glInvalidateSubFramebuffer(int target, int numAttachments, IntBuffer attachments, int x, int y, int width, int height) {
        GLES30.glInvalidateSubFramebuffer(target, numAttachments, BufferAddressUtils.of(attachments), x, y, width, height);
    }
}
