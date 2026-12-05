# Local AI integration plan

## Target device and constraints
- Test device: Samsung Galaxy A16 4G, 6 GB RAM, Android 15.
- Initial model candidate: Qwen2.5-1.5B-Instruct GGUF, Q4_K_M (approximately 1.12 GB on disk).
- A 6–7 GB storage budget is not a reason to choose a larger model: runtime RAM, thermal behavior, and token speed are the limiting factors.

## Upstream implementation
Use the official `ggml-org/llama.cpp` Android sample as the native inference reference. Its current Android sample uses a separate `lib` module, CMake/NDK native compilation, and the `AiChat` / `InferenceEngine` Kotlin API. The upstream sample currently targets a newer Android API level than this app, so dependency and minSdk compatibility must be resolved deliberately rather than copying its Gradle files blindly.

Reference:
- https://github.com/ggml-org/llama.cpp/tree/master/examples/llama.android
- https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md

## Integration milestones
1. Pin an upstream llama.cpp revision and inspect the complete Android sample and its license.
2. Port the native library module and required Gradle version-catalog/dependency configuration; keep the app's existing WebView UI and local notes intact.
3. Add a Kotlin bridge with explicit model states: missing, downloading, validating, loading, ready, generating, and error.
4. Download the GGUF model over HTTPS into app-private storage, verify its expected size/checksum, support cancellation, and allow deletion.
5. Expose only safe, narrow bridge methods to the WebView; never expose filesystem paths or arbitrary native calls to JavaScript.
6. Implement local summarization and flashcard generation with streamed output and a conservative context size (start at 2048; test 4096 only if memory allows).
7. Build the APK in CI, then test installation, model loading, Persian prompts, sustained generation, memory pressure, and thermal behavior on the target phone.

## Privacy and correctness requirements
- No API key, paid inference endpoint, or remote text-processing fallback.
- Do not silently upload notes or prompts.
- Do not claim that the model works until a real device test passes.
- Model download is optional and user-initiated; explain its storage requirement before downloading.
