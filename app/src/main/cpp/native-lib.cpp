#include <jni.h>
#include <android/log.h>
#include <llama.h>
#include <algorithm>
#include <mutex>
#include <string>
#include <vector>

#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "MindKeepAI", __VA_ARGS__)

static std::mutex g_mutex;
static llama_model *g_model = nullptr;
static llama_context *g_context = nullptr;

static void release_locked() {
    if (g_context) { llama_free(g_context); g_context = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_mindkeep_app_MainActivity_nativeLoadModel(JNIEnv *env, jobject, jstring jpath) {
    std::lock_guard<std::mutex> lock(g_mutex);
    const char *path = env->GetStringUTFChars(jpath, nullptr);
    if (!path) return JNI_FALSE;
    release_locked();
    llama_backend_init();

    llama_model_params mp = llama_model_default_params();
    mp.n_gpu_layers = 0;
    g_model = llama_model_load_from_file(path, mp);
    env->ReleaseStringUTFChars(jpath, path);
    if (!g_model) {
        LOGE("Could not load GGUF model");
        return JNI_FALSE;
    }

    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = 2048;
    cp.n_batch = 1024;
    cp.n_ubatch = 128;
    cp.n_threads = 4;
    cp.n_threads_batch = 4;
    g_context = llama_init_from_model(g_model, cp);
    if (!g_context) {
        LOGE("Could not create inference context");
        release_locked();
        return JNI_FALSE;
    }
    return JNI_TRUE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_mindkeep_app_MainActivity_nativeGenerate(JNIEnv *env, jobject, jstring jprompt, jint maxTokens) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_model || !g_context || !jprompt) return env->NewStringUTF("مدل هنوز بارگذاری نشده است.");
    const char *raw = env->GetStringUTFChars(jprompt, nullptr);
    if (!raw) return env->NewStringUTF("خواندن متن ورودی ناموفق بود.");
    std::string prompt(raw);
    env->ReleaseStringUTFChars(jprompt, raw);

    const llama_vocab *vocab = llama_model_get_vocab(g_model);
    const int32_t needed = -llama_tokenize(vocab, prompt.c_str(), (int32_t)prompt.size(), nullptr, 0, true, true);
    if (needed <= 0 || needed > 900) return env->NewStringUTF("متن ورودی بیش از حد طولانی است؛ لطفاً کوتاه‌ترش کن.");
    std::vector<llama_token> tokens((size_t)needed);
    const int32_t tokenCount = llama_tokenize(vocab, prompt.c_str(), (int32_t)prompt.size(), tokens.data(), needed, true, true);
    if (tokenCount < 1) return env->NewStringUTF("تبدیل متن به ورودی مدل ناموفق بود.");

    llama_memory_clear(llama_get_memory(g_context), true);
    llama_batch_ext *batch = llama_batch_ext_init(g_context);
    if (!batch) return env->NewStringUTF("ساخت batch ناموفق بود.");
    for (int32_t i = 0; i < tokenCount; ++i) {
        int32_t idx = llama_batch_ext_add_token(batch, 0, tokens[(size_t)i]);
        llama_pos pos = i;
        if (idx < 0 || !llama_batch_ext_set_pos(batch, idx, &pos)) {
            llama_batch_ext_free(batch);
            return env->NewStringUTF("آماده‌سازی ورودی مدل ناموفق بود.");
        }
    }
    llama_batch_ext_set_output_logits(batch, tokenCount - 1, true);
    if (llama_process(g_context, LLAMA_PROCESS_TYPE_DECODE, batch) != 0) {
        llama_batch_ext_free(batch);
        return env->NewStringUTF("پردازش متن ورودی ناموفق بود.");
    }

    llama_sampler_chain_params sp = llama_sampler_chain_default_params();
    llama_sampler *sampler = llama_sampler_chain_init(sp);
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    std::string output;
    const int limit = std::max(1, std::min((int)maxTokens, 220));
    int32_t position = tokenCount;
    for (int i = 0; i < limit; ++i) {
        llama_token id = llama_sampler_sample(sampler, g_context, -1);
        if (llama_vocab_is_eog(vocab, id)) break;
        char piece[512];
        int32_t n = llama_token_to_piece(vocab, id, piece, sizeof(piece), 0, true);
        if (n > 0) output.append(piece, (size_t)n);

        llama_batch_ext_clear(batch);
        int32_t idx = llama_batch_ext_add_token(batch, 0, id);
        llama_pos pos = position++;
        if (idx < 0 || !llama_batch_ext_set_pos(batch, idx, &pos)) break;
        llama_batch_ext_set_output_logits(batch, idx, true);
        if (llama_process(g_context, LLAMA_PROCESS_TYPE_DECODE, batch) != 0) break;
    }

    llama_sampler_free(sampler);
    llama_batch_ext_free(batch);
    return env->NewStringUTF(output.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_mindkeep_app_MainActivity_nativeUnloadModel(JNIEnv *, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    release_locked();
}
