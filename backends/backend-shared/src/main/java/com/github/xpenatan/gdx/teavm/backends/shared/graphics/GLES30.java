package com.github.xpenatan.gdx.teavm.backends.shared.graphics;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.teavm.interop.Address;
import org.teavm.interop.Import;
import org.teavm.interop.c.Include;

@Include("gdx_teavm_gles3.h")
public class GLES30 {
    protected GLES30() {
    }

    @Import(name = "glReadBuffer")
    public static native void glReadBuffer(int mode);

    @Import(name = "glDrawRangeElements")
    public static native void glDrawRangeElements(int mode, int start, int end, int count, int type, Address indices);

    @Import(name = "glDrawRangeElements")
    public static native void glDrawRangeElements(int mode, int start, int end, int count, int type, int offset);

    @Import(name = "glTexImage2D")
    public static native void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, int offset);

    @Import(name = "glTexImage2D")
    public static native void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, Address offset);

    @Import(name = "glTexImage3D")
    public static native void glTexImage3D(int target, int level, int internalformat, int width, int height, int depth, int border, int format, int type, Address pixels);

    @Import(name = "glTexImage3D")
    public static native void glTexImage3D(int target, int level, int internalformat, int width, int height, int depth, int border, int format, int type, int offset);

    @Import(name = "glTexSubImage2D")
    public static native void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, int offset);

    @Import(name = "glTexSubImage2D")
    public static native void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, Address offset);

    @Import(name = "glTexSubImage3D")
    public static native void glTexSubImage3D(int target, int level, int xoffset, int yoffset, int zoffset, int width, int height, int depth, int format, int type, Address pixels);

    @Import(name = "glTexSubImage3D")
    public static native void glTexSubImage3D(int target, int level, int xoffset, int yoffset, int zoffset, int width, int height, int depth, int format, int type, int offset);

    @Import(name = "glCopyTexSubImage3D")
    public static native void glCopyTexSubImage3D(int target, int level, int xoffset, int yoffset, int zoffset, int x, int y, int width, int height);

    @Import(name = "glGenQueries")
    public static native void glGenQueries(int n, Address ids);

    @Import(name = "glDeleteQueries")
    public static native void glDeleteQueries(int n, Address ids);

    @Import(name = "glIsQuery")
    public static native boolean glIsQuery(int id);

    @Import(name = "glBeginQuery")
    public static native void glBeginQuery(int target, int id);

    @Import(name = "glEndQuery")
    public static native void glEndQuery(int target);

    @Import(name = "glGetQueryiv")
    public static native void glGetQueryiv(int target, int pname, Address params);

    @Import(name = "glGetQueryObjectuiv")
    public static native void glGetQueryObjectuiv(int id, int pname, Address params);

    @Import(name = "glUnmapBuffer")
    public static native boolean glUnmapBuffer(int target);

    @Import(name = "glGetBufferPointerv")
    public static native void glGetBufferPointerv(int target, int pname, Address params);

    @Import(name = "glDrawBuffers")
    public static native void glDrawBuffers(int n, Address bufs);

    @Import(name = "glUniformMatrix2x3fv")
    public static native void glUniformMatrix2x3fv(int location, int count, boolean transpose, Address value);

    @Import(name = "glUniformMatrix3x2fv")
    public static native void glUniformMatrix3x2fv(int location, int count, boolean transpose, Address value);

    @Import(name = "glUniformMatrix2x4fv")
    public static native void glUniformMatrix2x4fv(int location, int count, boolean transpose, Address value);

    @Import(name = "glUniformMatrix4x2fv")
    public static native void glUniformMatrix4x2fv(int location, int count, boolean transpose, Address value);

    @Import(name = "glUniformMatrix3x4fv")
    public static native void glUniformMatrix3x4fv(int location, int count, boolean transpose, Address value);

    @Import(name = "glUniformMatrix4x3fv")
    public static native void glUniformMatrix4x3fv(int location, int count, boolean transpose, Address value);

    @Import(name = "glBlitFramebuffer")
    public static native void glBlitFramebuffer(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter);

    @Import(name = "glRenderbufferStorageMultisample")
    public static native void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height);

    @Import(name = "glFramebufferTextureLayer")
    public static native void glFramebufferTextureLayer(int target, int attachment, int texture, int level, int layer);

    @Import(name = "glMapBufferRange")
    public static native Address glMapBufferRange(int target, int offset, int length, int access);

    @Import(name = "glFlushMappedBufferRange")
    public static native void glFlushMappedBufferRange(int target, int offset, int length);

    @Import(name = "glBindVertexArray")
    public static native void glBindVertexArray(int array);

    @Import(name = "glDeleteVertexArrays")
    public static native void glDeleteVertexArrays(int n, IntBuffer arrays);

    @Import(name = "glDeleteVertexArrays")
    public static native void glDeleteVertexArrays(int n, Address arrays);

    @Import(name = "glGenVertexArrays")
    public static native void glGenVertexArrays(int n, IntBuffer arrays);

    @Import(name = "glGenVertexArrays")
    public static native void glGenVertexArrays(int n, Address arrays);

    @Import(name = "glIsVertexArray")
    public static native boolean glIsVertexArray(int array);

    @Import(name = "glBeginTransformFeedback")
    public static native void glBeginTransformFeedback(int primitiveMode);

    @Import(name = "glEndTransformFeedback")
    public static native void glEndTransformFeedback();

    @Import(name = "glBindBufferRange")
    public static native void glBindBufferRange(int target, int index, int buffer, int offset, int size);

    @Import(name = "glBindBufferBase")
    public static native void glBindBufferBase(int target, int index, int buffer);

    @Import(name = "glTransformFeedbackVaryings")
    public static native void glTransformFeedbackVaryings(int program, int count, String[] varyings, int bufferMode);

    @Import(name = "glTransformFeedbackVaryings")
    public static native void glTransformFeedbackVaryings(int program, int count, Address varyings, int bufferMode);

    @Import(name = "glVertexAttribIPointer")
    public static native void glVertexAttribIPointer(int index, int size, int type, int stride, int offset);

    @Import(name = "glVertexAttribIPointer")
    public static native void glVertexAttribIPointer(int index, int size, int type, int stride, Address offset);

    @Import(name = "glGetVertexAttribIiv")
    public static native void glGetVertexAttribIiv(int index, int pname, Address params);

    @Import(name = "glGetVertexAttribIuiv")
    public static native void glGetVertexAttribIuiv(int index, int pname, Address params);

    @Import(name = "glVertexAttribI4i")
    public static native void glVertexAttribI4i(int index, int x, int y, int z, int w);

    @Import(name = "glVertexAttribI4ui")
    public static native void glVertexAttribI4ui(int index, int x, int y, int z, int w);

    @Import(name = "glGetUniformuiv")
    public static native void glGetUniformuiv(int program, int location, Address params);

    @Import(name = "glGetFragDataLocation")
    public static native int glGetFragDataLocation(int program, String name);

    @Import(name = "glUniform1uiv")
    public static native void glUniform1uiv(int location, int count, Address value);

    @Import(name = "glUniform3uiv")
    public static native void glUniform3uiv(int location, int count, Address value);

    @Import(name = "glUniform4uiv")
    public static native void glUniform4uiv(int location, int count, Address value);

    @Import(name = "glClearBufferiv")
    public static native void glClearBufferiv(int buffer, int drawbuffer, Address value);

    @Import(name = "glClearBufferuiv")
    public static native void glClearBufferuiv(int buffer, int drawbuffer, Address value);

    @Import(name = "glClearBufferfv")
    public static native void glClearBufferfv(int buffer, int drawbuffer, Address value);

    @Import(name = "glClearBufferfi")
    public static native void glClearBufferfi(int buffer, int drawbuffer, float depth, int stencil);

    @Import(name = "glGetStringi")
    public static native String glGetStringi(int name, int index);

    @Import(name = "glCopyBufferSubData")
    public static native void glCopyBufferSubData(int readTarget, int writeTarget, int readOffset, int writeOffset, int size);

    @Import(name = "glGetUniformIndices")
    public static native void glGetUniformIndices(int program, int uniformCount, String[] uniformNames, Address uniformIndices);

    @Import(name = "glGetUniformIndices")
    public static native void glGetUniformIndices(int program, int uniformCount, Address uniformNames, Address uniformIndices);

    @Import(name = "glGetActiveUniformsiv")
    public static native void glGetActiveUniformsiv(int program, int uniformCount, Address uniformIndices, int pname, Address params);

    @Import(name = "glGetUniformBlockIndex")
    public static native int glGetUniformBlockIndex(int program, String uniformBlockName);

    @Import(name = "glGetActiveUniformBlockiv")
    public static native void glGetActiveUniformBlockiv(int program, int uniformBlockIndex, int pname, Address params);

    @Import(name = "glGetActiveUniformBlockName")
    public static native void glGetActiveUniformBlockName(int program, int uniformBlockIndex, int bufSize, Address length, Address uniformBlockName);

    @Import(name = "glUniformBlockBinding")
    public static native void glUniformBlockBinding(int program, int uniformBlockIndex, int uniformBlockBinding);

    @Import(name = "glDrawArraysInstanced")
    public static native void glDrawArraysInstanced(int mode, int first, int count, int instanceCount);

    @Import(name = "glDrawElementsInstanced")
    public static native void glDrawElementsInstanced(int mode, int count, int type, Address indicesOffset, int instanceCount);

    @Import(name = "glGetInteger64v")
    public static native void glGetInteger64v(int pname, Address params);

    @Import(name = "glGetBufferParameteri64v")
    public static native void glGetBufferParameteri64v(int target, int pname, Address params);

    @Import(name = "glGenSamplers")
    public static native void glGenSamplers(int count, Address samplers);

    @Import(name = "glDeleteSamplers")
    public static native void glDeleteSamplers(int count, Address samplers);

    @Import(name = "glIsSampler")
    public static native boolean glIsSampler(int sampler);

    @Import(name = "glBindSampler")
    public static native void glBindSampler(int unit, int sampler);

    @Import(name = "glSamplerParameteri")
    public static native void glSamplerParameteri(int sampler, int pname, int param);

    @Import(name = "glSamplerParameteriv")
    public static native void glSamplerParameteriv(int sampler, int pname, IntBuffer param);

    @Import(name = "glSamplerParameteriv")
    public static native void glSamplerParameteriv(int sampler, int pname, Address param);

    @Import(name = "glSamplerParameterf")
    public static native void glSamplerParameterf(int sampler, int pname, float param);

    @Import(name = "glSamplerParameterfv")
    public static native void glSamplerParameterfv(int sampler, int pname, FloatBuffer param);

    @Import(name = "glSamplerParameterfv")
    public static native void glSamplerParameterfv(int sampler, int pname, Address param);

    @Import(name = "glGetSamplerParameteriv")
    public static native void glGetSamplerParameteriv(int sampler, int pname, IntBuffer params);

    @Import(name = "glGetSamplerParameteriv")
    public static native void glGetSamplerParameteriv(int sampler, int pname, Address params);

    @Import(name = "glGetSamplerParameterfv")
    public static native void glGetSamplerParameterfv(int sampler, int pname, FloatBuffer params);

    @Import(name = "glGetSamplerParameterfv")
    public static native void glGetSamplerParameterfv(int sampler, int pname, Address params);

    @Import(name = "glVertexAttribDivisor")
    public static native void glVertexAttribDivisor(int index, int divisor);

    @Import(name = "glBindTransformFeedback")
    public static native void glBindTransformFeedback(int target, int id);

    @Import(name = "glDeleteTransformFeedbacks")
    public static native void glDeleteTransformFeedbacks(int n, IntBuffer ids);

    @Import(name = "glDeleteTransformFeedbacks")
    public static native void glDeleteTransformFeedbacks(int n, Address ids);

    @Import(name = "glGenTransformFeedbacks")
    public static native void glGenTransformFeedbacks(int n, IntBuffer ids);

    @Import(name = "glGenTransformFeedbacks")
    public static native void glGenTransformFeedbacks(int n, Address ids);

    @Import(name = "glIsTransformFeedback")
    public static native boolean glIsTransformFeedback(int id);

    @Import(name = "glPauseTransformFeedback")
    public static native void glPauseTransformFeedback();

    @Import(name = "glResumeTransformFeedback")
    public static native void glResumeTransformFeedback();

    @Import(name = "glProgramParameteri")
    public static native void glProgramParameteri(int program, int pname, int value);

    @Import(name = "glInvalidateFramebuffer")
    public static native void glInvalidateFramebuffer(int target, int numAttachments, IntBuffer attachments);

    @Import(name = "glInvalidateFramebuffer")
    public static native void glInvalidateFramebuffer(int target, int numAttachments, Address attachments);

    @Import(name = "glInvalidateSubFramebuffer")
    public static native void glInvalidateSubFramebuffer(int target, int numAttachments, IntBuffer attachments, int x, int y, int width, int height);

    @Import(name = "glInvalidateSubFramebuffer")
    public static native void glInvalidateSubFramebuffer(int target, int numAttachments, Address attachments, int x, int y, int width, int height);
}
