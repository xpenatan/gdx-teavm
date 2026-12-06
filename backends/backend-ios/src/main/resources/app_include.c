#include "teavm_optimizations.h"

#if defined(__APPLE__)
#include <signal.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <TargetConditionals.h>
#include <OpenGLES/ES3/gl.h>

int32_t gdx_teavm_ios_controller_count(void);
int64_t gdx_teavm_ios_controller_handle_at(int32_t index);
void gdx_teavm_ios_controller_release(int64_t handle);
int32_t gdx_teavm_ios_controller_connected(int64_t handle);
int32_t gdx_teavm_ios_controller_button(int64_t handle, int32_t button_code);
float gdx_teavm_ios_controller_axis(int64_t handle, int32_t axis_code);

static int teavm_ios_sigwaitinfo(const sigset_t* signals, siginfo_t* info) {
    int signal = 0;
    int result = sigwait(signals, &signal);
    if(result != 0) {
        return -1;
    }
    if(info != NULL) {
        memset(info, 0, sizeof(siginfo_t));
        info->si_signo = signal;
    }
    return signal;
}

#define sigwaitinfo teavm_ios_sigwaitinfo

static GLuint gdx_teavm_ios_stage_rgb(const void* pixels, int64_t bytes) {
#if TARGET_OS_SIMULATOR
    if (bytes > 0) {
        const char* renderer = (const char*)glGetString(GL_RENDERER);
        if (renderer == NULL || strstr(renderer, "ANGLE Metal Renderer") == NULL) return 0;
        GLint bound = 0;
        glGetIntegerv(GL_PIXEL_UNPACK_BUFFER_BINDING, &bound);
        if (bound == 0) {
            // ANGLE's client-memory RGB conversion writes each row directly to a Metal texture.
            // The simulator requires staged writes. A pixel unpack buffer selects that path
            // while keeping the original GL texture format and all pixel-store settings.
            GLuint buffer = 0;
            glGenBuffers(1, &buffer);
            glBindBuffer(GL_PIXEL_UNPACK_BUFFER, buffer);
            // The last RGB texel may end inside the final aligned word. Copy only client bytes.
            GLsizeiptr aligned = (GLsizeiptr)((bytes + 7) & ~(int64_t)7);
            glBufferData(GL_PIXEL_UNPACK_BUFFER, aligned, aligned == bytes ? pixels : NULL, GL_STREAM_DRAW);
            if (aligned != bytes) glBufferSubData(GL_PIXEL_UNPACK_BUFFER, 0, (GLsizeiptr)bytes, pixels);
            return buffer;
        }
    }
#endif
    return 0;
}

static void gdx_teavm_ios_glTexImage2D(GLenum target, GLint level, GLint internalFormat,
        GLsizei width, GLsizei height, GLint border, GLenum format, GLenum type, const void* pixels, int64_t bytes) {
    GLuint staged = gdx_teavm_ios_stage_rgb(pixels, bytes);
    glTexImage2D(target, level, internalFormat, width, height, border, format, type, staged ? NULL : pixels);
    if (staged) glDeleteBuffers(1, &staged);
}

static void gdx_teavm_ios_glTexSubImage2D(GLenum target, GLint level, GLint x, GLint y,
        GLsizei width, GLsizei height, GLenum format, GLenum type, const void* pixels, int64_t bytes) {
    GLuint staged = gdx_teavm_ios_stage_rgb(pixels, bytes);
    glTexSubImage2D(target, level, x, y, width, height, format, type, staged ? NULL : pixels);
    if (staged) glDeleteBuffers(1, &staged);
}

static void gdx_teavm_ios_glShaderSource(GLuint shader, GLsizei length, const int32_t* sourceData) {
    if(sourceData == NULL || length < 0) {
        return;
    }

    char* source = (char*) malloc((size_t) length + 1);
    if(source == NULL) {
        return;
    }

    for(GLsizei i = 0; i < length; i++) {
        source[i] = (char) (sourceData[i] & 0xff);
    }
    source[length] = '\0';

    const GLchar* strings[1] = { source };
    glShaderSource(shader, 1, strings, NULL);
    free(source);
}

static void gdx_teavm_ios_log(const char* message) {
    if(message != NULL) {
        fprintf(stderr, "%s\n", message);
        fflush(stderr);
    }
}
#endif

#define main gdx_teavm_ios_teavm_main
#include "all.c"
#undef main

#include "../external_cpp/gdx/gdx2d.c"
#include "../external_cpp/teavm_optimizations/teavm/teavm_fastmath.c"
#include "../external_cpp/teavm_optimizations/teavm/teavm_matrix4.c"

#include "ios_bridge.c"
