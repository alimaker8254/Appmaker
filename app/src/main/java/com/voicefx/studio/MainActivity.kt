package com.voicefx.studio

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.pow

class MainActivity : Activity() {
    private val purple = Color.rgb(181, 92, 255)
    private val bg = Color.rgb(12, 10, 20)
    private val panel = Color.rgb(29, 23, 43)
    private val worker = Executors.newSingleThreadExecutor()
    private var selectedFile: File? = null
    private var player: MediaPlayer? = null
    private var pitch = 0f
    private var speed = 1f
    private lateinit var fileLabel: TextView
    private lateinit var pitchLabel: TextView
    private lateinit var speedLabel: TextView
    private lateinit var playButton: Button
    private lateinit var exportButtons: List<Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(TextView(this).apply {
            text = "VOICEFX  STUDIO"
            textSize = 25f
            setTextColor(purple)
            letterSpacing = .12f
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(4))
        })
        content.addView(TextView(this).apply {
            text = "Shape your sound"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(24))
        })
        val choose = button("＋   انتخاب آهنگ")
        choose.setOnClickListener { chooseAudio() }
        content.addView(choose, matchWrap())
        fileLabel = TextView(this).apply {
            text = "هنوز فایلی انتخاب نشده"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(dp(14), dp(16), dp(14), dp(16))
            setBackgroundColor(panel)
        }
        content.addView(fileLabel, marginTop(12))

        content.addView(sectionTitle("تنظیم زیر و بمی صدا"))
        pitchLabel = valueLabel("۰ نیم‌پرده")
        content.addView(pitchLabel)
        val pitchSeek = SeekBar(this).apply {
            max = 24
            progress = 12
            progressTintList = android.content.res.ColorStateList.valueOf(purple)
            thumbTintList = android.content.res.ColorStateList.valueOf(purple)
        }
        pitchSeek.setOnSeekBarChangeListener(listener { v ->
            pitch = (v - 12) / 1f
            pitchLabel.text = when {
                pitch < 0 -> "بم‌تر: ${pitch.toInt()} نیم‌پرده"
                pitch > 0 -> "زیرتر: +${pitch.toInt()} نیم‌پرده"
                else -> "صدای طبیعی: ۰ نیم‌پرده"
            }
            updatePreviewParams()
        })
        content.addView(pitchSeek, matchWrap())

        content.addView(sectionTitle("سرعت پخش"))
        speedLabel = valueLabel("۱٫۰۰×  سرعت عادی")
        content.addView(speedLabel)
        val speedSeek = SeekBar(this).apply {
            max = 30
            progress = 10
            progressTintList = android.content.res.ColorStateList.valueOf(purple)
            thumbTintList = android.content.res.ColorStateList.valueOf(purple)
        }
        speedSeek.setOnSeekBarChangeListener(listener { v ->
            speed = .5f + v / 20f
            speedLabel.text = String.format(java.util.Locale.US, "%.2f×", speed)
            updatePreviewParams()
        })
        content.addView(speedSeek, matchWrap())

        playButton = button("▶   پخش پیش‌نمایش")
        playButton.setOnClickListener { togglePreview() }
        content.addView(playButton, marginTop(22))

        content.addView(sectionTitle("خروجی گرفتن"))
        content.addView(TextView(this).apply {
            text = "فرمت دلخواه را انتخاب کن؛ فایل پردازش‌شده در پوشه Music ذخیره می‌شود."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, dp(12))
        })
        val mp3 = button("ذخیره به MP3")
        val wav = button("ذخیره به WAV")
        val m4a = button("ذخیره به M4A")
        exportButtons = listOf(mp3, wav, m4a)
        mp3.setOnClickListener { export("mp3") }
        wav.setOnClickListener { export("wav") }
        m4a.setOnClickListener { export("m4a") }
        exportButtons.forEach { content.addView(it, marginTop(8)) }

        content.addView(TextView(this).apply {
            text = "پردازش صدا روی دستگاه انجام می‌شود • VoiceFX Studio 1.0"
            textSize = 10f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(28), 0, dp(8))
        })
        setContentView(root)
    }

    private fun chooseAudio() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
        }
        startActivityForResult(intent, 41)
    }

    @Deprecated("Deprecated by platform, retained for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return
            worker.execute {
                try {
                    val file = File(cacheDir, "voicefx_input_${System.currentTimeMillis()}.audio")
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(file).use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("فایل قابل خواندن نیست")
                    runOnUiThread {
                        selectedFile = file
                        fileLabel.text = "✓  ${queryName(uri)}"
                        player?.release()
                        player = null
                        playButton.text = "▶   پخش پیش‌نمایش"
                    }
                } catch (e: Exception) {
                    runOnUiThread { toast("خطا در باز کردن فایل: ${e.localizedMessage}") }
                }
            }
        }
    }

    private fun queryName(uri: Uri): String {
        var name = "فایل صوتی انتخاب‌شده"
        contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (i >= 0) name = c.getString(i) ?: name
            }
        }
        return name
    }

    private fun togglePreview() {
        val file = selectedFile ?: return toast("ابتدا یک آهنگ انتخاب کن")
        try {
            if (player?.isPlaying == true) {
                player?.pause()
                playButton.text = "▶   ادامه پخش"
            } else {
                if (player == null) {
                    player = MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        setOnPreparedListener {
                            updatePreviewParams()
                            start()
                            playButton.text = "Ⅱ   توقف موقت"
                        }
                        setOnCompletionListener { playButton.text = "▶   پخش دوباره" }
                        prepareAsync()
                    }
                    playButton.text = "در حال آماده‌سازی…"
                } else {
                    player?.start()
                    updatePreviewParams()
                    playButton.text = "Ⅱ   توقف موقت"
                }
            }
        } catch (e: Exception) {
            toast("پخش این فایل ممکن نشد: ${e.localizedMessage}")
        }
    }

    private fun updatePreviewParams() {
        try {
            if (Build.VERSION.SDK_INT >= 23 && player != null) {
                player?.playbackParams = PlaybackParams()
                    .setSpeed(speed)
                    .setPitch(2f.pow(pitch / 12f))
            }
        } catch (_: Exception) { }
    }

    private fun export(format: String) {
        val input = selectedFile ?: return toast("ابتدا یک آهنگ انتخاب کن")
        setBusy(true)
        worker.execute {
            val output = File(cacheDir, "VoiceFX_${System.currentTimeMillis()}.$format")
            val ratio = 2.0.pow(pitch.toDouble() / 12.0)
            val filters = "asetrate=44100*${ratio},aresample=44100,atempo=${speed / ratio}"
            val codec = when (format) {
                "mp3" -> "-c:a libmp3lame -q:a 2"
                "wav" -> "-c:a pcm_s16le"
                else -> "-c:a aac -b:a 192k -f ipod"
            }
            val command = "-y -i ${quote(input.absolutePath)} -vn -af ${quote(filters)} $codec ${quote(output.absolutePath)}"
            FFmpegKit.executeAsync(command) { session ->
                val success = ReturnCode.isSuccess(session.returnCode) && output.exists() && output.length() > 0
                if (success) {
                    try {
                        val mime = when (format) {
                            "mp3" -> "audio/mpeg"
                            "wav" -> "audio/wav"
                            else -> "audio/mp4"
                        }
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, output.name)
                            put(MediaStore.MediaColumns.MIME_TYPE, mime)
                            if (Build.VERSION.SDK_INT >= 29) {
                                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/VoiceFX Studio")
                                put(MediaStore.MediaColumns.IS_PENDING, 1)
                            }
                        }
                        val collection = if (Build.VERSION.SDK_INT >= 29)
                            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                        else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                        val uri = contentResolver.insert(collection, values)
                            ?: throw IllegalStateException("امکان ذخیره فایل وجود ندارد")
                        contentResolver.openOutputStream(uri)?.use { out -> output.inputStream().use { it.copyTo(out) } }
                            ?: throw IllegalStateException("نوشتن فایل ناموفق بود")
                        if (Build.VERSION.SDK_INT >= 29) {
                            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                            contentResolver.update(uri, done, null, null)
                        }
                        runOnUiThread {
                            setBusy(false)
                            toast("فایل $format با موفقیت در Music/VoiceFX Studio ذخیره شد")
                        }
                    } catch (e: Exception) {
                        runOnUiThread { setBusy(false); toast("خطا در ذخیره: ${e.localizedMessage}") }
                    }
                } else {
                    runOnUiThread {
                        setBusy(false)
                        toast("پردازش ناموفق بود. ممکن است کدک این فایل پشتیبانی نشود.")
                    }
                }
            }
        }
    }

    private fun quote(s: String) = "'" + s.replace("'", "'\\''") + "'"
    private fun setBusy(busy: Boolean) {
        exportButtons.forEach { it.isEnabled = !busy; it.alpha = if (busy) .5f else 1f }
    }
    private fun listener(change: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) { change(progress) }
        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    }
    private fun sectionTitle(s: String) = TextView(this).apply {
        text = s
        textSize = 16f
        setTextColor(Color.WHITE)
        setPadding(0, dp(26), 0, dp(6))
    }
    private fun valueLabel(s: String) = TextView(this).apply {
        text = s
        textSize = 13f
        setTextColor(purple)
        setPadding(0, dp(4), 0, dp(4))
    }
    private fun button(s: String) = Button(this).apply {
        text = s
        textSize = 14f
        isAllCaps = false
        setTextColor(Color.WHITE)
        backgroundTintList = android.content.res.ColorStateList.valueOf(if (s.startsWith("＋")) purple else panel)
        minHeight = dp(52)
    }
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)
    private fun marginTop(v: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(v) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        player?.release()
        worker.shutdown()
        super.onDestroy()
    }
}
