#include <jni.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

int main(int argc, char** argv);
void gdx_teavm_android_resize(int32_t width, int32_t height);
void gdx_teavm_android_render(void);
void gdx_teavm_android_pause(void);
void gdx_teavm_android_resume(void);
void gdx_teavm_android_dispose(void);
void gdx_teavm_android_touch(int32_t type, int32_t pointer, int32_t x, int32_t y, float pressure);
void gdx_teavm_android_key(int32_t type, int32_t keycode);
void gdx_teavm_android_controller_connect(int32_t deviceId);
void gdx_teavm_android_controller_disconnect(int32_t deviceId);
void gdx_teavm_android_controller_button(int32_t deviceId, int32_t buttonCode, float value);
void gdx_teavm_android_controller_axis(int32_t deviceId, int32_t axisCode, float value);

static char* external_storage;

char* gdx_teavm_android_external_storage(void) {
    return external_storage;
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeStart(
        JNIEnv* env, jobject obj, jstring workingDirectory, jstring externalDirectory) {
    (void) obj;
    const char* workingDirectoryChars = (*env)->GetStringUTFChars(env, workingDirectory, 0);
    if(workingDirectoryChars != NULL) {
        chdir(workingDirectoryChars);
        (*env)->ReleaseStringUTFChars(env, workingDirectory, workingDirectoryChars);
    }
    free(external_storage);
    external_storage = NULL;
    if(externalDirectory != NULL) {
        const char* path = (*env)->GetStringUTFChars(env, externalDirectory, NULL);
        if(path == NULL) return;
        external_storage = strdup(path);
        (*env)->ReleaseStringUTFChars(env, externalDirectory, path);
    }
    char* argv[] = { "gdx-teavm-android" };
    main(1, argv);
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeResize(
        JNIEnv* env, jobject obj, jint width, jint height) {
    (void) env;
    (void) obj;
    gdx_teavm_android_resize((int32_t) width, (int32_t) height);
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeRender(
        JNIEnv* env, jobject obj) {
    (void) env;
    (void) obj;
    gdx_teavm_android_render();
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativePause(
        JNIEnv* env, jobject obj) {
    (void) env;
    (void) obj;
    gdx_teavm_android_pause();
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeResume(
        JNIEnv* env, jobject obj) {
    (void) env;
    (void) obj;
    gdx_teavm_android_resume();
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeDispose(
        JNIEnv* env, jobject obj) {
    (void) env;
    (void) obj;
    gdx_teavm_android_dispose();
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeTouch(
        JNIEnv* env, jobject obj, jint type, jint pointer, jint x, jint y, jfloat pressure) {
    (void) env;
    (void) obj;
    gdx_teavm_android_touch((int32_t) type, (int32_t) pointer, (int32_t) x, (int32_t) y, pressure);
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeKey(
        JNIEnv* env, jobject obj, jint type, jint keycode) {
    (void) env;
    (void) obj;
    gdx_teavm_android_key((int32_t) type, (int32_t) keycode);
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeControllerConnected(
        JNIEnv* env, jobject obj, jint deviceId) {
    (void) env;
    (void) obj;
    gdx_teavm_android_controller_connect((int32_t) deviceId);
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeControllerDisconnected(
        JNIEnv* env, jobject obj, jint deviceId) {
    (void) env;
    (void) obj;
    gdx_teavm_android_controller_disconnect((int32_t) deviceId);
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeControllerButton(
        JNIEnv* env, jobject obj, jint deviceId, jint buttonCode, jfloat value) {
    (void) env;
    (void) obj;
    gdx_teavm_android_controller_button((int32_t) deviceId, (int32_t) buttonCode, value);
}

JNIEXPORT void JNICALL Java_com_github_xpenatan_gdx_teavm_android_TeaAndroidView_nativeControllerAxis(
        JNIEnv* env, jobject obj, jint deviceId, jint axisCode, jfloat value) {
    (void) env;
    (void) obj;
    gdx_teavm_android_controller_axis((int32_t) deviceId, (int32_t) axisCode, value);
}
