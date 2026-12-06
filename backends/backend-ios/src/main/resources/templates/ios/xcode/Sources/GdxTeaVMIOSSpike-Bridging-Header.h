#include "../../c/src/ios_bridge.h"

#if defined(__OBJC__) && __has_include(<MetalANGLEKit/MGLContext.h>)
#import <MetalANGLEKit/MGLContext.h>

// MetalANGLEKit raises an Objective-C exception when EGL cannot create the requested context.
static inline MGLContext *gdx_teavm_ios_angle_context(void) {
    @try {
        return [[MGLContext alloc] initWithAPI:kMGLRenderingAPIOpenGLES3];
    } @catch (NSException *exception) {
        if (![exception.name isEqualToString:@"MGLSurfaceException"]) @throw;
        return [[MGLContext alloc] initWithAPI:kMGLRenderingAPIOpenGLES2];
    }
}
#endif
