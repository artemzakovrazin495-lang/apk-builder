#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif
#include <jni.h>
#include <android/native_window_jni.h>
#include <android/log.h>
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <sched.h>
#include <unistd.h>
#include <sys/syscall.h>
#include <time.h>
#include <climits>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <string>
#include <thread>
#include <atomic>
#include <vector>

#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "mtkrender", __VA_ARGS__)

static inline int64_t nowNs() {
    timespec ts; clock_gettime(CLOCK_MONOTONIC, &ts);
    return (int64_t)ts.tv_sec * 1000000000LL + ts.tv_nsec;
}
static inline pid_t myTid() { return (pid_t)syscall(SYS_gettid); }

// ---------- CPU топология ----------
static std::vector<long> readMaxFreqs() {
    long n = sysconf(_SC_NPROCESSORS_CONF);
    std::vector<long> f(n, 0);
    for (long i = 0; i < n; i++) {
        char p[96];
        snprintf(p, sizeof p, "/sys/devices/system/cpu/cpu%ld/cpufreq/cpuinfo_max_freq", i);
        if (FILE* fp = fopen(p, "r")) { long v = 0; if (fscanf(fp, "%ld", &v) == 1) f[i] = v; fclose(fp); }
    }
    return f;
}

// role: 0 = prime (макс. частота), 1 = performance (все быстрее минимального кластера), 2 = efficiency
static bool applyAffinity(pid_t tid, int role) {
    auto f = readMaxFreqs();
    int n = (int)f.size();
    long mn = LONG_MAX, mx = 0;
    for (long v : f) if (v > 0) { if (v < mn) mn = v; if (v > mx) mx = v; }
    bool known = mx > 0;
    cpu_set_t set; CPU_ZERO(&set);
    for (int i = 0; i < n; i++) {
        bool in;
        if (known && mx != mn) in = role == 0 ? f[i] == mx : role == 1 ? f[i] > mn : f[i] == mn;
        else if (!known)       in = role == 2 ? i < n / 2 : (role == 0 ? i == n - 1 : i >= n / 2);
        else                   in = true;   // все ядра одинаковые
        if (in) CPU_SET(i, &set);
    }
    return sched_setaffinity(tid, sizeof set, &set) == 0;
}

// ---------- Рендерер ----------
static const char* VS = R"(#version 300 es
uniform float t; uniform float aspect;
out vec3 c;
void main(){
  vec2 q = vec2(float(gl_VertexID & 1), float((gl_VertexID >> 1) & 1)) - 0.5;
  float i = float(gl_InstanceID);
  float a = t * 0.5 + i * 0.0137;
  float r = 0.15 + 0.8 * fract(i * 0.61803);
  vec2 p = vec2(cos(a * (1.0 + fract(i * 0.37))), sin(a * (1.0 + fract(i * 0.73)))) * r;
  mat2 R = mat2(cos(a), -sin(a), sin(a), cos(a));
  vec2 v = p + R * q * 0.03;
  gl_Position = vec4(v.x / aspect, v.y, 0.0, 1.0);
  c = 0.5 + 0.5 * cos(vec3(0.0, 2.0, 4.0) + i * 0.01 + t);
})";
static const char* FS = R"(#version 300 es
precision mediump float;
in vec3 c; out vec4 o;
void main(){ o = vec4(c, 1.0); })";

static GLuint compile(GLenum type, const char* src) {
    GLuint s = glCreateShader(type);
    glShaderSource(s, 1, &src, nullptr);
    glCompileShader(s);
    GLint ok = 0; glGetShaderiv(s, GL_COMPILE_STATUS, &ok);
    if (!ok) { char b[512]; glGetShaderInfoLog(s, 512, nullptr, b); LOG("shader: %s", b); }
    return s;
}

static ANativeWindow* gWin = nullptr;
static std::thread gThread;
static std::atomic<bool> gRun{false};
static std::atomic<int> gTid{0};
static std::atomic<int> gSwap{1};
static std::atomic<bool> gPace{false};
static std::atomic<int64_t> gFrameNs{0};

static void renderLoop(ANativeWindow* win) {
    gTid = myTid();
    applyAffinity(myTid(), 1);

    EGLDisplay dpy = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    eglInitialize(dpy, nullptr, nullptr);
    const EGLint cfgAttr[] = { EGL_RENDERABLE_TYPE, 0x0040 /*ES3*/, EGL_SURFACE_TYPE, EGL_WINDOW_BIT,
        EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8, EGL_NONE };
    EGLConfig cfg; EGLint nc = 0;
    eglChooseConfig(dpy, cfgAttr, &cfg, 1, &nc);
    if (nc < 1) { LOG("no EGL config"); gTid = -1; return; }
    const EGLint ctxAttr[] = { EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE };
    EGLContext ctx = eglCreateContext(dpy, cfg, EGL_NO_CONTEXT, ctxAttr);
    EGLSurface surf = eglCreateWindowSurface(dpy, cfg, win, nullptr);
    eglMakeCurrent(dpy, surf, surf, ctx);
    int curSwap = -1;

    // Принудительная синхронизация кадров: явное время показа (EGL_ANDROID_presentation_time).
    const char* ext = eglQueryString(dpy, EGL_EXTENSIONS);
    PFNEGLPRESENTATIONTIMEANDROIDPROC presTime = nullptr;
    if (ext && strstr(ext, "EGL_ANDROID_presentation_time"))
        presTime = (PFNEGLPRESENTATIONTIMEANDROIDPROC)eglGetProcAddress("eglPresentationTimeANDROID");
    int64_t nextPresent = 0;
    const int64_t kPeriod = 8333333;   // 120 Гц

    LOG("GL: %s | %s", glGetString(GL_RENDERER), glGetString(GL_VERSION));

    GLuint prog = glCreateProgram();
    glAttachShader(prog, compile(GL_VERTEX_SHADER, VS));
    glAttachShader(prog, compile(GL_FRAGMENT_SHADER, FS));
    glLinkProgram(prog);
    glUseProgram(prog);
    GLint uT = glGetUniformLocation(prog, "t"), uA = glGetUniformLocation(prog, "aspect");
    glDisable(GL_DEPTH_TEST);

    const int64_t t0 = nowNs();
    while (gRun.load()) {
        int64_t fs = nowNs();
        int s = gSwap.load();
        if (s != curSwap) { eglSwapInterval(dpy, s); curSwap = s; }

        EGLint w = 0, h = 0;
        eglQuerySurface(dpy, surf, EGL_WIDTH, &w);
        eglQuerySurface(dpy, surf, EGL_HEIGHT, &h);
        glViewport(0, 0, w, h);
        glClearColor(0.02f, 0.02f, 0.05f, 1.f);
        glClear(GL_COLOR_BUFFER_BIT);
        glUniform1f(uT, (nowNs() - t0) * 1e-9f);
        glUniform1f(uA, h > 0 ? (float)w / (float)h : 1.f);
        glDrawArraysInstanced(GL_TRIANGLE_STRIP, 0, 4, 4000);

        gFrameNs = nowNs() - fs;         // CPU-время подготовки кадра (для ADPF)
        if (gPace.load() && presTime) {
            int64_t now = nowNs();
            if (nextPresent < now || nextPresent > now + 3 * kPeriod) nextPresent = now + kPeriod;
            else nextPresent += kPeriod;
            presTime(dpy, surf, (EGLnsecsANDROID)nextPresent);
        }
        eglSwapBuffers(dpy, surf);       // блокируется по VSync при swapInterval=1
    }

    eglMakeCurrent(dpy, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    glDeleteProgram(prog);
    eglDestroySurface(dpy, surf);
    eglDestroyContext(dpy, ctx);
    eglTerminate(dpy);
}

extern "C" {

JNIEXPORT void JNICALL Java_com_example_mtkrender_Native_start(JNIEnv* env, jobject, jobject surface, jint swap) {
    if (gRun.load()) return;
    gWin = ANativeWindow_fromSurface(env, surface);
    gSwap = swap; gTid = 0; gRun = true;
    gThread = std::thread(renderLoop, gWin);
    for (int i = 0; i < 300 && gTid.load() == 0; i++) usleep(1000);   // ждём tid потока
}

JNIEXPORT void JNICALL Java_com_example_mtkrender_Native_stop(JNIEnv*, jobject) {
    gRun = false;
    if (gThread.joinable()) gThread.join();
    if (gWin) { ANativeWindow_release(gWin); gWin = nullptr; }
    gTid = 0;
}

JNIEXPORT void JNICALL Java_com_example_mtkrender_Native_setPacing(JNIEnv*, jobject, jboolean on) { gPace = (on == JNI_TRUE); }
JNIEXPORT void JNICALL Java_com_example_mtkrender_Native_setSwapInterval(JNIEnv*, jobject, jint s) { gSwap = s; }
JNIEXPORT jint JNICALL Java_com_example_mtkrender_Native_renderTid(JNIEnv*, jobject) { return gTid.load(); }
JNIEXPORT jlong JNICALL Java_com_example_mtkrender_Native_lastFrameNs(JNIEnv*, jobject) { return gFrameNs.load(); }

JNIEXPORT jboolean JNICALL Java_com_example_mtkrender_Native_setAffinity(JNIEnv*, jobject, jint tid, jboolean perf) {
    return applyAffinity((pid_t)tid, perf == JNI_TRUE ? 1 : 2) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_com_example_mtkrender_Native_setRole(JNIEnv*, jobject, jint tid, jint role) {
    return applyAffinity((pid_t)tid, role) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jstring JNICALL Java_com_example_mtkrender_Native_affinityMask(JNIEnv* env, jobject, jint tid) {
    cpu_set_t set; CPU_ZERO(&set);
    std::string s;
    if (sched_getaffinity((pid_t)tid, sizeof set, &set) == 0)
        for (int i = 0; i < CPU_SETSIZE && i < 32; i++) if (CPU_ISSET(i, &set)) s += std::to_string(i) + " ";
    return env->NewStringUTF(s.c_str());
}

// Запрос 120 Гц у системного compositor'а через публичный NDK API (без обхода Android).
JNIEXPORT void JNICALL Java_com_example_mtkrender_Native_setFrameRate(JNIEnv*, jobject, jfloat fps) {
    if (gWin) ANativeWindow_setFrameRateWithChangeStrategy(gWin, fps,
        ANATIVEWINDOW_FRAME_RATE_COMPATIBILITY_DEFAULT, ANATIVEWINDOW_CHANGE_FRAME_RATE_ONLY_IF_SEAMLESS);
}

JNIEXPORT jstring JNICALL Java_com_example_mtkrender_Native_cpuInfo(JNIEnv* env, jobject) {
    std::string s; auto f = readMaxFreqs();
    for (size_t i = 0; i < f.size(); i++) s += "cpu" + std::to_string(i) + ": " + std::to_string(f[i] / 1000) + " MHz\n";
    return env->NewStringUTF(s.c_str());
}

} // extern "C"
