// The bridge between ListenEngine.kt and TinyASR's C interface (include/tinyasr.h). Built by tools/build_native.sh.
// Text goes to Kotlin as UTF-8 bytes: JNI's own strings use another form of UTF-8.
#define _GNU_SOURCE
#include <jni.h>
#include <sched.h>
#include <stdio.h>
#include <string.h>
#include <time.h>
#include "tinyasr.h"

#define FN(name) JNICALL Java_org_navgurukul_aidabba_engine_TinyAsr_##name

// The engine spends spare time on improving its text, judged by this clock. On a slow phone it falls further and
// further behind and its memory grows without limit (TinyASR issue 72), so the clock it sees never moves more than one
// second between two looks. One session runs at a time (ListenService), so one clock is enough.
static double clock_real, clock_seen;

static double capped_clock(void) {
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    double now = (double) t.tv_sec + (double) t.tv_nsec / 1e9;
    double step = now - clock_real;
    clock_real = now;
    clock_seen += step > 1.0 ? 1.0 : (step < 0.0 ? 0.0 : step);
    return clock_seen;
}

static void fail(JNIEnv *env, const char *why) {
    jclass c = (*env)->FindClass(env, "java/lang/IllegalStateException");
    if (c != NULL) (*env)->ThrowNew(env, c, why);
}

static jbyteArray bytes(JNIEnv *env, const char *s) {
    if (s == NULL) s = "[]";
    jsize n = (jsize) strlen(s);
    jbyteArray out = (*env)->NewByteArray(env, n);
    if (out != NULL) (*env)->SetByteArrayRegion(env, out, 0, n, (const jbyte *) s);
    return out;
}

JNIEXPORT jlong FN(load)(JNIEnv *env, jobject self, jstring model, jstring vad) {
    (void) self;
    const char *m = (*env)->GetStringUTFChars(env, model, NULL);
    const char *v = m == NULL ? NULL : (*env)->GetStringUTFChars(env, vad, NULL);
    char err[256] = "The listening model could not be opened";
    tinyasr_models *h = (m != NULL && v != NULL) ? tinyasr_load_file(m, v, err, sizeof err) : NULL;
    if (m != NULL) (*env)->ReleaseStringUTFChars(env, model, m);
    if (v != NULL) (*env)->ReleaseStringUTFChars(env, vad, v);
    if (h == NULL && !(*env)->ExceptionCheck(env)) fail(env, err);
    return (jlong) (intptr_t) h;
}

// Keeps the calling thread on the phone's fast cores and returns how many there are (0: not known, nothing changed).
JNIEXPORT jint FN(useFastCores)(JNIEnv *env, jobject self) {
    (void) env; (void) self;
    int cap[CPU_SETSIZE], n = 0, max = 0, fast = 0;
    for (; n < CPU_SETSIZE; n++) {
        char path[64];
        snprintf(path, sizeof path, "/sys/devices/system/cpu/cpu%d/cpu_capacity", n);
        FILE *f = fopen(path, "r");
        if (f == NULL) break;
        if (fscanf(f, "%d", &cap[n]) != 1) cap[n] = 0;
        fclose(f);
        if (cap[n] > max) max = cap[n];
    }
    cpu_set_t set;
    CPU_ZERO(&set);
    for (int i = 0; i < n; i++) if (max > 0 && cap[i] * 10 >= max * 9) { CPU_SET(i, &set); fast++; }
    if (fast > 0) sched_setaffinity(0, sizeof set, &set);
    return fast;
}

JNIEXPORT void FN(threads)(JNIEnv *env, jobject self, jlong model, jint n) {
    (void) env; (void) self;
    tinyasr_set_threads((tinyasr_models *) (intptr_t) model, (uint32_t) n);
}

JNIEXPORT jlong FN(start)(JNIEnv *env, jobject self, jlong model, jstring lang, jboolean low_cpu) {
    (void) self;
    const char *l = (*env)->GetStringUTFChars(env, lang, NULL);
    if (l == NULL) return 0;
    char err[256] = "Listening could not start";
    clock_real = clock_seen = 0.0;
    capped_clock();
    tinyasr_session *s = tinyasr_session_new((const tinyasr_models *) (intptr_t) model, l, capped_clock, 0, low_cpu, err, sizeof err);
    (*env)->ReleaseStringUTFChars(env, lang, l);
    if (s == NULL) fail(env, err);
    return (jlong) (intptr_t) s;
}

JNIEXPORT jbyteArray FN(push)(JNIEnv *env, jobject self, jlong session, jfloatArray samples) {
    (void) self;
    jsize n = (*env)->GetArrayLength(env, samples);
    jfloat *p = (*env)->GetFloatArrayElements(env, samples, NULL);
    if (p == NULL) return NULL;
    const char *events = tinyasr_session_push((tinyasr_session *) (intptr_t) session, p, (size_t) n);
    (*env)->ReleaseFloatArrayElements(env, samples, p, JNI_ABORT);
    return bytes(env, events);
}

JNIEXPORT jbyteArray FN(finish)(JNIEnv *env, jobject self, jlong session) {
    (void) self;
    return bytes(env, tinyasr_session_finish((tinyasr_session *) (intptr_t) session));
}

JNIEXPORT void FN(end)(JNIEnv *env, jobject self, jlong session) {
    (void) env; (void) self;
    tinyasr_session_free((tinyasr_session *) (intptr_t) session);
}

JNIEXPORT void FN(free)(JNIEnv *env, jobject self, jlong model) {
    (void) env; (void) self;
    tinyasr_free((tinyasr_models *) (intptr_t) model);
}
