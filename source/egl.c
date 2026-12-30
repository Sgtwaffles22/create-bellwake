#include <jni.h>
#include <EGL/egl.h>
JNIEXPORT jint JNICALL Java_bellwake_ProjectorTest_openGL(JNIEnv *env,jclass clazz){
    EGLDisplay d=eglGetDisplay(EGL_DEFAULT_DISPLAY);
    EGLint major,minor,n;
    if(!eglInitialize(d,&major,&minor))return 1;
    eglBindAPI(EGL_OPENGL_API);
    EGLConfig config;
    EGLint attr[]={EGL_SURFACE_TYPE,EGL_PBUFFER_BIT,EGL_RENDERABLE_TYPE,EGL_OPENGL_BIT,EGL_RED_SIZE,8,EGL_GREEN_SIZE,8,EGL_BLUE_SIZE,8,EGL_NONE};
    if(!eglChooseConfig(d,attr,&config,1,&n)||n<1)return 2;
    EGLint sz[]={EGL_WIDTH,16,EGL_HEIGHT,16,EGL_NONE};
    EGLSurface surf=eglCreatePbufferSurface(d,config,sz);
    EGLint ver[]={EGL_CONTEXT_MAJOR_VERSION,3,EGL_CONTEXT_MINOR_VERSION,2,EGL_CONTEXT_OPENGL_PROFILE_MASK,EGL_CONTEXT_OPENGL_CORE_PROFILE_BIT,EGL_NONE};
    EGLContext ctx=eglCreateContext(d,config,EGL_NO_CONTEXT,ver);
    if(!eglMakeCurrent(d,surf,surf,ctx))return 3;
    return 0;
}
