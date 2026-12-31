#include <jni.h>
#include <cinttypes>
#include "adb_pairing.h"

#define LOG_TAG "AdbPairClient"

#include "logging.h"

// ---------------------------------------------------------

// Only the JNI side: Java arrays in and out, and the log. The exchange is in pairing.rs.

static jlong PairingContext_Constructor(JNIEnv *env, jclass clazz, jboolean isClient, jbyteArray jPassword) {
    auto pswd_size = env->GetArrayLength(jPassword);
    auto pswd = env->GetByteArrayElements(jPassword, nullptr);

    Pairing *pairing = nullptr;
    int status = pairing_new(isClient, (uint8_t *) pswd, pswd_size, &pairing);

    env->ReleaseByteArrayElements(jPassword, pswd, 0);

    switch (status) {
        case PAIRING_NEW_OK:
            return (jlong) pairing;
        case PAIRING_NEW_NO_CONTEXT:
            LOGE("Unable to create a SPAKE2 context.");
            break;
        default:
            LOGE("Unable to generate the SPAKE2 public key.");
            break;
    }
    return 0;
}

static jbyteArray PairingContext_Msg(JNIEnv *env, jobject obj, jlong ptr) {
    size_t size;
    auto msg = pairing_message((Pairing *) ptr, &size);
    jbyteArray our_msg = env->NewByteArray(size);
    env->SetByteArrayRegion(our_msg, 0, size, (jbyte *) msg);
    return our_msg;
}

static jboolean PairingContext_InitCipher(JNIEnv *env, jobject obj, jlong ptr, jbyteArray jTheirMsg) {
    auto their_msg_size = env->GetArrayLength(jTheirMsg);
    auto their_msg = env->GetByteArrayElements(jTheirMsg, nullptr);

    int status = pairing_init_cipher((Pairing *) ptr, (uint8_t *) their_msg, their_msg_size);

    env->ReleaseByteArrayElements(jTheirMsg, their_msg, 0);

    switch (status) {
        case PAIRING_INIT_OK:
            return JNI_TRUE;
        case PAIRING_INIT_MESSAGE_TOO_LONG:
            LOGE("their_msg size [%d] greater then max size [%d].", their_msg_size, PAIRING_MAX_MESSAGE_SIZE);
            break;
        case PAIRING_INIT_BAD_PEER_KEY:
            LOGE("Unable to process their public key");
            break;
        case PAIRING_INIT_HKDF_FAILED:
            LOGE("HKDF");
            break;
        default:
            LOGE("EVP_AEAD_CTX_new");
            break;
    }
    return JNI_FALSE;
}

static jbyteArray PairingContext_Encrypt(JNIEnv *env, jobject obj, jlong ptr, jbyteArray jIn) {
    auto in = env->GetByteArrayElements(jIn, nullptr);
    auto in_size = env->GetArrayLength(jIn);

    auto out_size = (size_t) in_size + pairing_overhead();
    uint8_t out[out_size];

    size_t written_sz;
    bool ok = pairing_encrypt((Pairing *) ptr, (uint8_t *) in, in_size, out, out_size, &written_sz);

    env->ReleaseByteArrayElements(jIn, in, 0);

    if (!ok) {
        LOGE("Failed to encrypt (in_len=%d, out_len=%" PRIuPTR", out_len_needed=%d)", in_size, out_size, in_size);
        return nullptr;
    }

    jbyteArray jOut = env->NewByteArray(written_sz);
    env->SetByteArrayRegion(jOut, 0, written_sz, (jbyte *) out);
    return jOut;
}

static jbyteArray PairingContext_Decrypt(JNIEnv *env, jobject obj, jlong ptr, jbyteArray jIn) {
    auto in = env->GetByteArrayElements(jIn, nullptr);
    auto in_size = env->GetArrayLength(jIn);

    auto out_size = (size_t) in_size;
    uint8_t out[out_size];

    size_t written_sz;
    bool ok = pairing_decrypt((Pairing *) ptr, (uint8_t *) in, in_size, out, out_size, &written_sz);

    env->ReleaseByteArrayElements(jIn, in, 0);

    if (!ok) {
        LOGE("Failed to decrypt (in_len=%d, out_len=%" PRIuPTR", out_len_needed=%d)", in_size, out_size, in_size);
        return nullptr;
    }

    jbyteArray jOut = env->NewByteArray(written_sz);
    env->SetByteArrayRegion(jOut, 0, written_sz, (jbyte *) out);
    return jOut;
}

static void PairingContext_Destroy(JNIEnv *env, jobject obj, jlong ptr) {
    pairing_free((Pairing *) ptr);
}

// ---------------------------------------------------------

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved) {
    JNIEnv *env = nullptr;

    if (vm->GetEnv((void **) &env, JNI_VERSION_1_6) != JNI_OK)
        return -1;

    JNINativeMethod methods_PairingContext[] = {
            {"nativeConstructor", "(Z[B)J",  (void *) PairingContext_Constructor},
            {"nativeMsg",         "(J)[B",   (void *) PairingContext_Msg},
            {"nativeInitCipher",  "(J[B)Z",  (void *) PairingContext_InitCipher},
            {"nativeEncrypt",     "(J[B)[B", (void *) PairingContext_Encrypt},
            {"nativeDecrypt",     "(J[B)[B", (void *) PairingContext_Decrypt},
            {"nativeDestroy",     "(J)V",    (void *) PairingContext_Destroy},
    };

    env->RegisterNatives(env->FindClass("moe/shizuku/manager/adb/PairingContext"), methods_PairingContext,
                         sizeof(methods_PairingContext) / sizeof(JNINativeMethod));

    return JNI_VERSION_1_6;
}
