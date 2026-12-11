// Резервная арена: предварительно "прогретая" (MAP_POPULATE) анонимная память + mlock
// в пределах RLIMIT_MEMLOCK, который выдаёт система приложению.
#include <jni.h>
#include <sys/mman.h>
#include <sys/resource.h>
#include <cerrno>
#include <cstdio>
#include <cstring>
#include <mutex>
#include <algorithm>

#ifndef MCL_ONFAULT
#define MCL_ONFAULT 4
#endif

static void* gBase = nullptr;
static size_t gSize = 0, gLocked = 0;
static std::mutex gMu;

extern "C" {

JNIEXPORT jstring JNICALL Java_com_example_mtkrender_MemArena_reserve(JNIEnv* env, jobject, jint mb) {
    std::lock_guard<std::mutex> g(gMu);
    char buf[160];
    if (gBase) {
        snprintf(buf, sizeof buf, "arena уже занята: %zu MB, locked %zu KB", gSize >> 20, gLocked >> 10);
        return env->NewStringUTF(buf);
    }
    size_t size = (size_t)std::max(1, (int)mb) << 20;
    void* p = mmap(nullptr, size, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS | MAP_POPULATE, -1, 0);
    if (p == MAP_FAILED) {
        snprintf(buf, sizeof buf, "mmap failed: %s", strerror(errno));
        return env->NewStringUTF(buf);
    }
    rlimit rl{};
    getrlimit(RLIMIT_MEMLOCK, &rl);
    size_t want = rl.rlim_cur == RLIM_INFINITY ? size : std::min<size_t>(size, rl.rlim_cur);
    want &= ~(size_t)4095;
    size_t locked = 0;
    int err = 0;
    if (want > 0) { if (mlock(p, want) == 0) locked = want; else err = errno; }
    gBase = p; gSize = size; gLocked = locked;
    snprintf(buf, sizeof buf, "arena %zu MB prefault ok, mlock %zu KB (limit %ld KB)%s%s",
             size >> 20, locked >> 10, rl.rlim_cur == RLIM_INFINITY ? -1L : (long)(rl.rlim_cur >> 10),
             err ? ", mlock err: " : "", err ? strerror(err) : "");
    return env->NewStringUTF(buf);
}

// mlockall без MCL_FUTURE: с лимитом RLIMIT_MEMLOCK будущие аллокации иначе начнут падать.
JNIEXPORT jstring JNICALL Java_com_example_mtkrender_MemArena_lockAll(JNIEnv* env, jobject) {
    char buf[128];
    if (mlockall(MCL_CURRENT | MCL_ONFAULT) == 0) snprintf(buf, sizeof buf, "mlockall(CURRENT|ONFAULT): ok");
    else snprintf(buf, sizeof buf, "mlockall отклонён ядром: %s", strerror(errno));
    return env->NewStringUTF(buf);
}

JNIEXPORT void JNICALL Java_com_example_mtkrender_MemArena_release(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> g(gMu);
    if (!gBase) return;
    if (gLocked) munlock(gBase, gLocked);
    munmap(gBase, gSize);
    gBase = nullptr; gSize = gLocked = 0;
}

}
