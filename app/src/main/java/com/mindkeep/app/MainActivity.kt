package com.mindkeep.app

import android.app.Activity
import android.os.Bundle
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import java.io.RandomAccessFile
import java.io.PrintWriter
import java.io.StringWriter
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    companion object {
        private const val MODEL_NAME = "qwen2.5-1.5b-instruct-q4_k_m.gguf"
        private const val MODEL_URL = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf"
        private const val EXPECTED_BYTES = 1_200_000_000L
    }
    private lateinit var webView: WebView
    @Volatile private var nativeLibraryAvailable = false
    @Volatile private var nativeLibraryError = "موتور هوش مصنوعی هنوز بارگذاری نشده است."
    private val worker = Executors.newSingleThreadExecutor()
    private val modelFile: File by lazy { File(File(filesDir, "models"), MODEL_NAME) }
    @Volatile private var modelLoaded = false
    private external fun nativeLoadModel(path: String): Boolean
    private external fun nativeGenerate(prompt: String, maxTokens: Int): String
    private external fun nativeUnloadModel()

    @Suppress("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashReporter()
        showPreviousCrashReport()
        window.statusBarColor = android.graphics.Color.rgb(35, 22, 47)
        window.navigationBarColor = android.graphics.Color.rgb(35, 22, 47)
        hideSystemBars()
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(LocalAiBridge(), "MindKeepAI")
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    private fun installCrashReporter() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val sw = StringWriter()
                error.printStackTrace(PrintWriter(sw))
                val report = "MindKeep crash report\\nAndroid: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\\nDevice: ${Build.MANUFACTURER} ${Build.MODEL}\\nThread: ${thread.name}\\n\\n${sw}"
                File(filesDir, "last_crash.txt").writeText(report, Charsets.UTF_8)
            } catch (_: Exception) { }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun showPreviousCrashReport() {
        val reportFile = File(filesDir, "last_crash.txt")
        if (!reportFile.isFile) return
        val report = try { reportFile.readText(Charsets.UTF_8) } catch (_: Exception) { return }
        android.app.AlertDialog.Builder(this)
            .setTitle("گزارش خطای مایندکیپ")
            .setMessage("برنامه در اجرای قبلی با خطا بسته شده است. برای پیدا کردن علت، گزارش زیر را ارسال کن.\\n\\n" + report.take(10000))
            .setPositiveButton("ارسال گزارش") { _, _ ->
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_SUBJECT, "MindKeep crash report")
                    putExtra(android.content.Intent.EXTRA_TEXT, report)
                }
                startActivity(android.content.Intent.createChooser(send, "ارسال گزارش خطا"))
            }
            .setNegativeButton("بعداً", null)
            .show()
    }

    @Synchronized
    private fun ensureNativeLibraryLoaded() {
        if (nativeLibraryAvailable) return
        try {
            System.loadLibrary("mindkeep_llama")
            nativeLibraryAvailable = true
            nativeLibraryError = ""
        } catch (e: LinkageError) {
            nativeLibraryError = "موتور هوش مصنوعی در این دستگاه بارگذاری نشد؛ سایر بخش‌های برنامه قابل استفاده‌اند."
            android.util.Log.e("MindKeep", nativeLibraryError, e)
            throw IllegalStateException(nativeLibraryError, e)
        } catch (e: Exception) {
            nativeLibraryError = "راه‌اندازی موتور هوش مصنوعی ناموفق بود؛ سایر بخش‌های برنامه قابل استفاده‌اند."
            android.util.Log.e("MindKeep", nativeLibraryError, e)
            throw IllegalStateException(nativeLibraryError, e)
        }
    }
    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { c ->
                c.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                c.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
    }
    private fun js(name: String, vararg args: String) {
        val encoded = args.joinToString(",") { JSONObject.quote(it) }
        runOnUiThread { if (::webView.isInitialized) webView.evaluateJavascript("$name($encoded)", null) }
    }
    private inner class LocalAiBridge {
        @JavascriptInterface fun hasModel(): Boolean = modelFile.isFile && modelFile.length() > 100_000_000L
        @JavascriptInterface fun isModelLoaded(): Boolean = modelLoaded
        @JavascriptInterface fun downloadModel() {
            worker.execute {
                var connection: HttpURLConnection? = null
                val part = File(modelFile.parentFile, "$MODEL_NAME.part")
                try {
                    modelFile.parentFile?.mkdirs()
                    if (modelFile.isFile && modelFile.length() > 100_000_000L) throw IllegalStateException("مدل قبلاً دانلود شده است؛ برای استفاده آن را بارگذاری کن.")

                    val offset = if (part.exists()) part.length() else 0L
                    if (filesDir.usableSpace < (EXPECTED_BYTES - offset).coerceAtLeast(0L) + 150_000_000L) throw IllegalStateException("فضای خالی کافی برای ادامه دانلود باقی نمانده است.")
                    js("window.onModelStatus", if (offset > 0) "ادامه دانلود از " + (offset / (1024*1024)) + " مگابایت قبلی…" else "شروع دانلود مدل…")
                    connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                        connectTimeout=30000; readTimeout=120000; instanceFollowRedirects=true
                        setRequestProperty("User-Agent","MindKeep-Android")
                        if(offset>0) setRequestProperty("Range","bytes="+offset+"-")
                    }
                    connection.connect()
                    val code=connection.responseCode
                    if(offset>0 && code==HttpURLConnection.HTTP_OK) throw IllegalStateException("سرور ادامه دانلود را نپذیرفت؛ فایل نیمه‌کاره حفظ شد.")
                    if(offset>0 && code!=HttpURLConnection.HTTP_PARTIAL) throw IllegalStateException("پاسخ سرور برای ادامه دانلود معتبر نیست (HTTP "+code+"). فایل قبلی حفظ شد.")
                    if(offset==0L && code !in 200..299) throw IllegalStateException("دانلود مدل شروع نشد (HTTP "+code+").")
                    val contentRange=connection.getHeaderField("Content-Range")
                    if(offset>0 && (contentRange==null || !contentRange.startsWith("bytes "+offset+"-"))) throw IllegalStateException("محدوده ادامه دانلود با فایل ذخیره‌شده هماهنگ نیست؛ فایل قبلی حفظ شد.")
                    val rangeTotal=contentRange?.substringAfterLast("/")?.toLongOrNull()
                    val total=rangeTotal ?: if(connection.contentLengthLong>0) offset+connection.contentLengthLong else -1L
                    RandomAccessFile(part,"rw").use { output ->
                        if(offset==0L) output.setLength(0)
                        output.seek(offset)
                        connection.inputStream.use { input ->
                            val buffer=ByteArray(256*1024); var lastProgress=-1
                            while(true) {
                                val count=input.read(buffer); if(count<0) break
                                output.write(buffer,0,count)
                                val current=output.filePointer
                                if(total>0) {
                                    val progress=((current*100)/total).toInt().coerceIn(0,100)
                                    if(progress!=lastProgress) { lastProgress=progress; js("window.onModelProgress",progress.toString()); js("window.onModelStatus","دریافت فایل: "+progress+"٪") }
                                } else js("window.onModelStatus","دریافت فایل؛ "+(current/(1024*1024))+" مگابایت ذخیره شد.")
                            }
                        }
                    }
                    RandomAccessFile(part,"rw").use { it.fd.sync() }
                    if(total>0 && part.length()!=total) throw IllegalStateException("ارتباط قطع شد؛ دفعه بعد از همین‌جا ادامه می‌یابد.")
                    if(part.length()<100_000_000L) throw IllegalStateException("فایل کامل نیست؛ بخش دانلود حفظ شد.")
                    part.inputStream().use { input -> val magic=ByteArray(4); if(input.read(magic)!=4 || String(magic)!="GGUF") throw IllegalStateException("فایل قالب GGUF معتبر ندارد؛ دانلود حفظ شد.") }
                    if(modelFile.exists()) modelFile.delete()
                    if(!part.renameTo(modelFile)) throw IllegalStateException("ذخیره فایل ناموفق بود؛ فایل موقت حفظ شد.")
                    js("window.onModelProgress","100")
                    js("window.onModelStatus","دانلود کامل شد. برای استفاده، مدل را بارگذاری کن.")
                    js("window.onModelFinished")
                } catch(e:Exception) {
                    val saved=if(part.exists()) " مقدار ذخیره‌شده: "+(part.length()/(1024*1024))+" مگابایت." else ""
                    js("window.onModelStatus",(e.message?:"ارتباط قطع شد؛ دفعه بعد ادامه می‌یابد.")+saved)
                    js("window.onModelFinished")
                } finally { connection?.disconnect() }
            }
        }

        @JavascriptInterface fun loadModel(){worker.execute{try{ensureNativeLibraryLoaded();if(!hasModel())throw IllegalStateException("ابتدا مدل را دانلود کن.");js("window.onModelStatus","در حال بارگذاری مدل؛ ممکن است کمی طول بکشد…");if(!nativeLoadModel(modelFile.absolutePath))throw IllegalStateException("بارگذاری مدل ناموفق بود. فضای آزاد و فایل مدل را بررسی کن.");modelLoaded=true;js("window.onModelStatus","مدل آماده استفاده است.");js("window.onModelReady")}catch(e:Exception){js("window.onModelStatus",e.message?:"خطا در بارگذاری مدل.")}}}
        @JavascriptInterface fun generate(action:String,topic:String,text:String){worker.execute{try{ensureNativeLibraryLoaded();if(!hasModel())throw IllegalStateException("مدل هنوز دانلود نشده است.");if(!modelLoaded)throw IllegalStateException("مدل دانلود شده اما هنوز بارگذاری نشده است. به صفحه مدل‌ها برو و «بارگذاری مدل» را انتخاب کن.")
            val task=when(action){"summarize"->"متن زیر را به فارسی روان و دقیق در چند نکته خلاصه کن. فقط خلاصه را برگردان.";"flashcard"->"از متن زیر یک سؤال آموزشی و پاسخ کوتاه به فارسی بساز. فقط یک JSON معتبر با کلیدهای question و answer برگردان." ;else->"به پرسش کاربر به فارسی روشن، دقیق و مفید پاسخ بده. اگر مطمئن نیستی، عدم اطمینان را بیان کن. اطلاعات مهم را با قطعیت بی‌پشتوانه بیان نکن."}
            val prompt="<|im_start|>system\nتو دستیار هوشمند مایندکیپ هستی. پاسخ‌ها را به فارسی ساده و دقیق بنویس.<|im_end|>\n<|im_start|>user\n$task\nموضوع: $topic\nمتن یا پرسش: $text<|im_end|>\n<|im_start|>assistant\n"
            js("window.onAiStatus","در حال تولید پاسخ روی گوشی…");val result=nativeGenerate(prompt,220);if(result.isBlank())throw IllegalStateException("مدل پاسخی تولید نکرد؛ دوباره تلاش کن.");js("window.onAiResult",action,result)
        }catch(e:Exception){js("window.onAiError",e.message?:"خطای اجرای مدل.")}}}
        @JavascriptInterface fun deleteModel(){worker.execute{if(nativeLibraryAvailable){try{nativeUnloadModel()}catch(e:Exception){android.util.Log.w("MindKeep","Native unload failed",e)}};modelLoaded=false;val deleted=!modelFile.exists()||modelFile.delete();js("window.onModelStatus",if(deleted)"فایل مدل حذف شد." else "حذف فایل مدل ناموفق بود.")}}
    }
    override fun onDestroy(){if(nativeLibraryAvailable){try{worker.execute{nativeUnloadModel()}}catch(e:Exception){android.util.Log.w("MindKeep","Native cleanup skipped",e)}};worker.shutdown();if(::webView.isInitialized){webView.removeJavascriptInterface("MindKeepAI");webView.destroy()};super.onDestroy()}
}