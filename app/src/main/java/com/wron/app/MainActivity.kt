package com.wron.app

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import com.ibm.icu.util.PersianCalendar

private val Cocoa = Color(0xFF4A2D22)
private val DeepCocoa = Color(0xFF321E18)
private val Cream = Color(0xFFFFF8E9)
private val Gold = Color(0xFFC49A45)
private val Green = Color(0xFF477A50)
private val Red = Color(0xFF9B3934)
private val Ink = Color(0xFF38271F)
private val LocalWronColors = staticCompositionLocalOf<Map<String, Color>> { emptyMap() }

@Composable
private fun tone(key: String, fallback: Color): Color = LocalWronColors.current[key] ?: fallback

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) { db.execSQL("ALTER TABLE notes ADD COLUMN reviewCount INTEGER NOT NULL DEFAULT 0") }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        val database = Room.databaseBuilder(applicationContext, WronDatabase::class.java, "wron.db").addMigrations(MIGRATION_1_2).build()
        val store = SettingsStore(applicationContext)
        setContent { WronApp(database.noteDao(), store) }
    }
}

@Composable
private fun WronApp(dao: NoteDao, store: SettingsStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notes by dao.observeAll().collectAsState(initial = emptyList())
    val settings by store.settings.collectAsState(initial = WronSettings())
    var page by remember { mutableStateOf("login") }
    var pin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Note?>(null) }
    var selected by remember { mutableStateOf<Note?>(null) }
    var dialog by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var focusId by remember { mutableStateOf<Long?>(null) }
    var notice by remember { mutableStateOf("") }
    var adminText by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var adminError by remember { mutableStateOf("") }
    var musicPlaying by remember { mutableStateOf(false) }
    var pendingNotification by remember { mutableStateOf<Note?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pendingNotification?.let { note -> if (granted) { postWronNotification(context, note); notice = "اعلان یادداشت ارسال شد." } else notice = "اجازه اعلان داده نشد." }
        pendingNotification = null
    }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            try {
                val root = JSONObject().put("format", "WRON_BACKUP_1")
                val items = JSONArray()
                dao.getAll().forEach { n -> items.put(JSONObject().put("id", n.id).put("title", n.title).put("description", n.description).put("createdAt", n.createdAt).put("updatedAt", n.updatedAt).put("edited", n.edited).put("reviewCount", n.reviewCount)) }
                root.put("notes", items).put("background", settings.background).put("card", settings.card).put("gold", settings.gold).put("volume", settings.volume)
                root.put("customColors", JSONObject().apply { settings.customColors.forEach { (key, value) -> put(key, value) } })
                val output = context.contentResolver.openOutputStream(uri) ?: throw IllegalStateException("فایل خروجی باز نشد")
                output.bufferedWriter().use { it.write(root.toString(2)) }
                notice = "فایل پشتیبان ذخیره شد."
            } catch (e: Exception) { notice = "ذخیره پشتیبان ناموفق بود: " + (e.localizedMessage ?: "خطا") }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: throw IllegalStateException("فایل خوانده نشد")
                val root = JSONObject(json)
                require(root.optString("format") == "WRON_BACKUP_1") { "فایل پشتیبان WRON معتبر نیست." }
                val array = root.getJSONArray("notes")
                val restored = mutableListOf<Note>()
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    restored += Note(id = item.optLong("id"), title = item.getString("title"), description = item.optString("description"), createdAt = item.optLong("createdAt", System.currentTimeMillis()), updatedAt = item.optLong("updatedAt", System.currentTimeMillis()), edited = item.optBoolean("edited"), reviewCount = item.optInt("reviewCount").coerceIn(0, 5))
                }
                dao.replaceAll(restored)
                store.saveColors(root.optLong("background", settings.background), root.optLong("card", settings.card), root.optLong("gold", settings.gold))
                store.saveVolume(root.optDouble("volume", settings.volume.toDouble()).toFloat())
                val customJson = root.optJSONObject("customColors") ?: JSONObject()
                val custom = mutableMapOf<String, Long>()
                customJson.keys().forEach { key -> custom[key] = customJson.getLong(key) }
                store.saveCustomColors(custom)
                notice = "اطلاعات با موفقیت بازیابی شد."
            } catch (e: Exception) { notice = "بازیابی انجام نشد: " + (e.localizedMessage ?: "فایل نامعتبر") }
        }
    }
    val player = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) { onDispose { player.release() } }
    LaunchedEffect(settings.musicUri) {
        if (settings.musicUri.isNotBlank()) {
            try {
                player.setMediaItem(MediaItem.fromUri(settings.musicUri))
                player.prepare()
                player.playWhenReady = true
                musicPlaying = true
            } catch (_: Exception) { musicPlaying = false }
        } else {
            player.stop()
            musicPlaying = false
        }
    }
    LaunchedEffect(settings.volume) { player.volume = settings.volume }
    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            scope.launch { store.saveMusic(uri.toString()) }
            notice = "موسیقی انتخاب شد."
        }
    }
    fun sendNoteNotification(note: Note) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pendingNotification = note
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else { postWronNotification(context, note); notice = "اعلان یادداشت ارسال شد." }
    }
    fun clickSound() {
        try { ToneGenerator(AudioManager.STREAM_SYSTEM, 35).startTone(ToneGenerator.TONE_PROP_BEEP, 65) } catch (_: Exception) { }
    }
    fun openAdmin() { adminText = ""; adminError = ""; dialog = "adminGate" }
    BackHandler(enabled = page != "login" && page != "home") { page = if (page == "search" || page == "settings") "home" else "settings" }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalWronColors provides settings.customColors.mapValues { Color(it.value) }) {
        val bg = Color(settings.background)
        val cardColor = Color(settings.card)
        val gold = Color(settings.gold)
        MaterialTheme(
            colorScheme = lightColorScheme(primary = gold, secondary = Cocoa, background = bg, surface = cardColor, onSurface = Ink)
        ) {
            Box(Modifier.fillMaxSize().background(bg)) {
                Column(
                    Modifier.fillMaxSize().padding(8.dp).border(1.5.dp, gold, RoundedCornerShape(22.dp)).padding(12.dp)
                ) {
                    when (page) {
                        "login" -> LoginScreen(pin, pinError, onDigit = { if (pin.length < 4) pin += it }, onDelete = { pin = pin.dropLast(1) }, onEnter = {
                            scope.launch {
                                val ok = if (settings.pinHash.isBlank()) pin == "1234"
                                else SecurePin.verify(pin, settings.pinSalt, settings.pinHash)
                                if (ok) {
                                    if (settings.pinHash.isBlank()) store.savePin("1234")
                                    page = "home"; pin = ""; pinError = ""
                                } else { pinError = "رمز واردشده صحیح نیست."; pin = "" }
                            }
                        }, gold = gold)
                        "home" -> HomeScreen(
                            notes = notes, bg = bg, cardColor = cardColor, gold = gold, focusId = focusId,
                            onAdd = { editing = null; page = "editor" },
                            onSearch = { search = ""; page = "search" },
                            onSettings = { page = "settings" },
                            onCard = { n -> clickSound(); selected = n; dialog = "noteActions" },
                            onReview = { updated -> scope.launch { dao.update(updated) } }
                        )
                        "editor" -> EditorScreen(editing, cardColor, gold, onBack = { page = "home" }, onSave = { title, description ->
                            scope.launch {
                                val existingId = editing?.id ?: -1L
                                if (dao.duplicateCount(title.trim(), existingId) > 0) {
                                    notice = "این عنوان قبلاً ثبت شده است."
                                } else {
                                    if (editing == null) dao.insert(Note(title = title.trim(), description = description.trim()))
                                    else dao.update(editing!!.copy(title = title.trim(), description = description.trim(), updatedAt = System.currentTimeMillis(), edited = true))
                                    notice = "یادداشت با موفقیت ذخیره شد."
                                    editing = null
                                    page = "home"
                                }
                            }
                        })
                        "search" -> SearchScreen(search, notes, gold, cardColor, onSearch = { search = it }, onBack = { page = "home" }, onPick = { n -> clickSound(); selected = n; dialog = "viewNote" })
                        "settings" -> SettingsScreen(gold, cardColor, settings.volume, onAdmin = { openAdmin() }, onPin = { currentPin = ""; newPin = ""; confirmPin = ""; adminError = ""; page = "changePin" }, onVolume = { page = "volume" }, onMusic = { musicPicker.launch(arrayOf("audio/*")) }, onRemoveMusic = { scope.launch { store.saveMusic("") }; notice = "موسیقی حذف شد." }, hasMusic = settings.musicUri.isNotBlank(), onBack = { page = "home" }, onExit = { (context as? Activity)?.finish() }, onBackup = { backupLauncher.launch("WRON-backup.json") }, onRestore = { dialog = "restoreWarning" })
                        "volume" -> VolumeScreen(settings.volume, gold, onChange = { value -> scope.launch { store.saveVolume(value) } }, onBack = { page = "settings" })
                        "changePin" -> ChangePinScreen(currentPin, newPin, confirmPin, adminError, gold, onCurrent = { currentPin = it.filter(Char::isDigit).take(4) }, onNew = { newPin = it.filter(Char::isDigit).take(4) }, onConfirm = { confirmPin = it.filter(Char::isDigit).take(4) }, onBack = { page = "settings" }, onSave = {
                            scope.launch {
                                val validCurrent = if (settings.pinHash.isBlank()) currentPin == "1234" else SecurePin.verify(currentPin, settings.pinSalt, settings.pinHash)
                                when {
                                    !validCurrent -> adminError = "رمز فعلی صحیح نیست."
                                    newPin.length != 4 -> adminError = "رمز جدید باید چهاررقمی باشد."
                                    newPin != confirmPin -> adminError = "رمزهای جدید با هم مطابقت ندارند."
                                    else -> { store.savePin(newPin); adminError = "رمز با موفقیت تغییر کرد."; currentPin = ""; newPin = ""; confirmPin = "" }
                                }
                            }
                        })
                        "admin" -> AdminScreen(gold, bg, cardColor, settings.customColors, onSaveAll = { b, c, g, colors -> scope.launch { try { store.saveAllColors(b, c, g, colors); notice = "تمام رنگ‌ها با موفقیت ذخیره شدند." } catch (e: Exception) { notice = "ذخیره رنگ‌ها ناموفق بود: ${e.localizedMessage ?: "خطا"}" } } }, onMusic = { musicPicker.launch(arrayOf("audio/*")) }, onBack = { page = "settings" })
                    }
                }
                if (notice.isNotBlank()) {
                    Surface(Modifier.align(Alignment.BottomCenter).padding(18.dp), color = Color.White, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, gold), shadowElevation = 8.dp) {
                        Row(Modifier.clickable { notice = "" }.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(notice, color = Green, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(10.dp)); Icon(Icons.Default.Close, null, tint = Green, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            when (dialog) {
                "noteActions" -> selected?.let { n ->
                    WronDialog("مدیریت یادداشت", gold, onDismiss = { dialog = "" }) {
                        Text(n.title, color = Cocoa, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(n.description, color = Ink, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { editing = n; dialog = ""; page = "editor" }, colors = ButtonDefaults.buttonColors(containerColor = tone("editButton", Gold)), modifier = Modifier.weight(1f)) { Text("ویرایش") }
                            Button(onClick = { dialog = "deleteConfirm" }, colors = ButtonDefaults.buttonColors(containerColor = tone("deleteButton", Red)), modifier = Modifier.weight(1f)) { Text("حذف") }
                        }
                        OutlinedButton(onClick = { sendNoteNotification(n); dialog = "" }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, gold)) {
                            Icon(Icons.Default.NotificationsActive, null, tint = gold); Spacer(Modifier.width(8.dp)); Text("فرستادن به‌عنوان اعلان", color = Cocoa)
                        }
                    }
                }
                "deleteConfirm" -> {
                    var confirmation by remember { mutableStateOf("") }
                    WronDialog("تأیید حذف", gold, onDismiss = { dialog = "" }) {
                        Text("برای حذف این یادداشت، عبارت WRON را وارد کنید.", color = Cocoa)
                        OutlinedTextField(confirmation, { confirmation = it }, label = { Text("عبارت تأیید") }, singleLine = true)
                        Button(onClick = {
                            if (confirmation == "WRON") {
                                selected?.let { n -> scope.launch { dao.delete(n); notice = "یادداشت حذف شد." } }
                                dialog = ""
                            } else notice = "عبارت تأیید صحیح نیست."
                        }, colors = ButtonDefaults.buttonColors(containerColor = Red), modifier = Modifier.fillMaxWidth()) { Text("تأیید حذف") }
                    }
                }
                "viewNote" -> selected?.let { n ->
                    WronDialog("مشاهده یادداشت", gold, onDismiss = { dialog = "" }) {
                        Text(n.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Cocoa)
                        Text(n.description, color = Ink, lineHeight = 24.sp)
                        Button(onClick = { focusId = n.id; dialog = ""; page = "home" }, colors = ButtonDefaults.buttonColors(containerColor = Gold), modifier = Modifier.fillMaxWidth()) { Text("مشاهده در صفحه اصلی") }
                    }
                }
                "restoreWarning" -> WronDialog("بازیابی اطلاعات", gold, onDismiss = { dialog = "" }) {
                    Text("با بازیابی فایل، یادداشت‌های فعلی برنامه با اطلاعات داخل فایل جایگزین می‌شوند. اگر یادداشت جدیدی داری، اول از آن‌ها پشتیبان بگیر.", color = Cocoa)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { dialog = "" }, modifier = Modifier.weight(1f)) { Text("انصراف") }
                        Button(onClick = { dialog = ""; restoreLauncher.launch(arrayOf("application/json", "text/json", "*/*")) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Gold)) { Text("انتخاب فایل") }
                    }
                }
                "adminGate" -> WronDialog("ورود به پنل مدیریت", gold, onDismiss = { dialog = "" }) {
                    Text("رمز مدیریتی را وارد کنید.", color = Cocoa)
                    OutlinedTextField(adminText, { adminText = it }, label = { Text("رمز مدیریت") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                    if (adminError.isNotBlank()) Text(adminError, color = Red)
                    Button(onClick = { if (adminText == "WRON") { dialog = ""; page = "admin" } else adminError = "رمز مدیریت اشتباه است." }, colors = ButtonDefaults.buttonColors(containerColor = Gold), modifier = Modifier.fillMaxWidth()) { Text("ورود") }
                }
            }
        }
    }
}

@Composable
private fun FrameTitle(title: String, gold: Color, onBack: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.Default.ArrowForward, "بازگشت", tint = Cocoa) }
        Text(title, modifier = Modifier.weight(1f), color = tone("pageTitle", Green), fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        if (onBack != null) Spacer(Modifier.width(48.dp))
    }
}

@Composable
private fun LoginScreen(pin: String, error: String, onDigit: (String) -> Unit, onDelete: () -> Unit, onEnter: () -> Unit, gold: Color) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("♛", fontSize = 54.sp, color = gold)
        Text("WRON", fontSize = 38.sp, fontWeight = FontWeight.Black, color = gold, letterSpacing = 5.sp)
        Text("رمز ورود را وارد کنید", color = Cocoa, fontSize = 17.sp, modifier = Modifier.padding(top = 12.dp, bottom = 22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(bottom = 14.dp)) {
            repeat(4) { i -> Box(Modifier.size(15.dp).clip(CircleShape).background(if (i < pin.length) gold else Color.Transparent).border(1.5.dp, gold, CircleShape)) }
        }
        if (error.isNotBlank()) Text(error, color = Red, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
        val keys = listOf("1","2","3","4","5","6","7","8","9","⌫","0","")
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column {
                for (row in 0..3) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (col in 0..2) {
                            val key = keys[row * 3 + col]
                            Box(Modifier.weight(1f).padding(vertical = 5.dp).height(54.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).border(1.dp, gold, RoundedCornerShape(16.dp)).clickable(enabled = key.isNotEmpty()) { if (key == "⌫") onDelete() else onDigit(key) }, contentAlignment = Alignment.Center) {
                                Text(key, color = Cocoa, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        Button(onClick = onEnter, enabled = pin.length == 4, colors = ButtonDefaults.buttonColors(containerColor = gold, disabledContainerColor = gold.copy(alpha = .35f)), modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp), shape = RoundedCornerShape(15.dp)) { Text("ورود", color = Color.White, fontSize = 18.sp) }
        Text("رمز اولیه: ۱۲۳۴", color = Cocoa.copy(alpha = .55f), fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun HomeScreen(notes: List<Note>, bg: Color, cardColor: Color, gold: Color, focusId: Long?, onAdd: () -> Unit, onSearch: () -> Unit, onSettings: () -> Unit, onCard: (Note) -> Unit, onReview: (Note) -> Unit) {
    val listState = rememberLazyListState()
    var dateRefresh by remember { mutableStateOf(persianDateToday()) }
    var timeRefresh by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            timeRefresh = System.currentTimeMillis()
            dateRefresh = persianDateToday()
        }
    }
    LaunchedEffect(focusId, notes) {
        if (focusId != null) {
            val index = notes.indexOfFirst { it.id == focusId }
            if (index >= 0) listState.animateScrollToItem(index)
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(70.dp).background(tone("topBar", Color.Transparent)), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "تنظیمات", tint = tone("settingsIcon", Cocoa), modifier = Modifier.size(25.dp)) }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("WRON", color = tone("brand", gold), fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                Text(dateRefresh, color = tone("date", Cocoa.copy(alpha = .78f)), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f)); Spacer(Modifier.width(48.dp))
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onAdd, modifier = Modifier.weight(1f).height(48.dp), border = BorderStroke(1.4.dp, gold), colors = ButtonDefaults.outlinedButtonColors(containerColor = tone("addButton", Color.White))) {
                Icon(Icons.Default.Add, null, tint = tone("addIcon", gold)); Spacer(Modifier.width(4.dp)); Text("افزودن", color = tone("addText", Cocoa), fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onSearch, modifier = Modifier.weight(1f).height(48.dp), border = BorderStroke(1.4.dp, gold), colors = ButtonDefaults.outlinedButtonColors(containerColor = tone("searchButton", Color.White))) {
                Icon(Icons.Default.Search, null, tint = tone("searchIcon", gold)); Spacer(Modifier.width(4.dp)); Text("جست‌وجو", color = tone("searchText", Cocoa))
            }
        }
        if (notes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("✧", color = gold, fontSize = 38.sp)
                    Text("هنوز یادداشتی ثبت نشده است", color = Cocoa, fontSize = 17.sp)
                    Text("با دکمه افزودن، اولین یادداشتت را بساز", color = Cocoa.copy(alpha = .65f), fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 5.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(notes, key = { it.id }) { note ->
                    NoteCard(note, cardColor, gold, onClick = { onCard(note) }, onReview = onReview, timeRefresh = timeRefresh)
                }
            }
        }
    }
}

@Composable
private fun NoteCard(note: Note, cardColor: Color, gold: Color, onClick: () -> Unit, onReview: (Note) -> Unit, timeRefresh: Long) {
    var resetStar by remember(note.id) { mutableStateOf<Int?>(null) }
    var resetCode by remember(note.id) { mutableStateOf("") }
    Surface(
        modifier = Modifier.fillMaxWidth().height(204.dp).clickable(onClick = onClick),
        color = cardColor,
        shape = RoundedCornerShape(19.dp),
        border = BorderStroke(1.4.dp, gold),
        shadowElevation = 5.dp
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 17.dp, vertical = 13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(note.title, modifier = Modifier.weight(1f), color = tone("cardTitle", Cocoa), fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(relativeTime(note.createdAt, timeRefresh), color = tone("date", Cocoa.copy(alpha = .55f)), fontSize = 9.sp, modifier = Modifier.padding(start = 5.dp))
                if (note.edited) {
                    Surface(color = Color(0xFFE5F0E2), shape = RoundedCornerShape(20.dp)) {
                        Text("ویرایش شده", color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(note.description, color = tone("cardDescription", Ink), fontSize = 14.sp, lineHeight = 21.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            Divider(color = tone("divider", gold).copy(alpha = .55f), thickness = .7.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                (0..4).forEach { index ->
                    Text(if (index < note.reviewCount) "★" else "☆", color = if (index < note.reviewCount) tone("reviewStar", gold) else tone("reviewEmptyStar", Cocoa.copy(alpha = .35f)), fontSize = 21.sp,
                        modifier = Modifier.padding(horizontal = 5.dp).clickable {
                            if (index < note.reviewCount) resetStar = index else if (index == note.reviewCount) onReview(note.copy(reviewCount = index + 1))
                        })
                }
            }
        }
    }
    if (resetStar != null) {
        AlertDialog(onDismissRequest = { resetStar = null; resetCode = "" }, title = { Text("خاموش‌کردن ستاره مرور") },
            text = { Column { Text("برای خاموش‌کردن این ستاره، عبارت WRON را وارد کنید."); OutlinedTextField(value = resetCode, onValueChange = { resetCode = it }, singleLine = true, label = { Text("عبارت تأیید") }) } },
            confirmButton = { TextButton(onClick = { if (resetCode == "WRON") { onReview(note.copy(reviewCount = resetStar ?: 0)); resetStar = null; resetCode = "" } }) { Text("تأیید") } },
            dismissButton = { TextButton(onClick = { resetStar = null; resetCode = "" }) { Text("انصراف") } })
    }
}

@Composable
private fun EditorScreen(note: Note?, cardColor: Color, gold: Color, onBack: () -> Unit, onSave: (String, String) -> Unit) {
    var title by remember(note?.id) { mutableStateOf(note?.title ?: "") }
    var description by remember(note?.id) { mutableStateOf(note?.description ?: "") }
    Column(Modifier.fillMaxSize().background(Cocoa, RoundedCornerShape(18.dp)).border(1.dp, gold, RoundedCornerShape(18.dp)).padding(14.dp)) {
        FrameTitle(if (note == null) "افزودن یادداشت" else "ویرایش یادداشت", gold, onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).clip(RoundedCornerShape(18.dp)).background(cardColor).padding(16.dp)) {
            Text("عنوان یادداشت", color = Cocoa, fontWeight = FontWeight.Bold)
            OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), placeholder = { Text("عنوان را وارد کنید") }, singleLine = true, shape = RoundedCornerShape(13.dp), colors = fieldColors(gold))
            Spacer(Modifier.height(18.dp))
            Text("توضیحات", color = Cocoa, fontWeight = FontWeight.Bold)
            OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp).padding(top = 6.dp), placeholder = { Text("توضیحات یادداشت را بنویسید...") }, minLines = 8, shape = RoundedCornerShape(13.dp), colors = fieldColors(gold))
            Text("${description.length} نویسه", color = Cocoa.copy(alpha = .55f), fontSize = 11.sp, modifier = Modifier.align(Alignment.End).padding(top = 5.dp))
            Button(onClick = { if (title.isNotBlank()) onSave(title, description) }, enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = tone("saveButton", gold)), shape = RoundedCornerShape(14.dp)) { Text("ثبت", color = tone("saveText", Color.White), fontSize = 17.sp) }
        }
    }
}

@Composable
private fun SearchScreen(query: String, notes: List<Note>, gold: Color, cardColor: Color, onSearch: (String) -> Unit, onBack: () -> Unit, onPick: (Note) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        FrameTitle("جست‌وجوی یادداشت", gold, onBack)
        OutlinedTextField(query, onSearch, modifier = Modifier.fillMaxWidth(), leadingIcon = { Icon(Icons.Default.Search, null, tint = gold) }, placeholder = { Text("جست‌وجو بر اساس عنوان...") }, singleLine = true, shape = RoundedCornerShape(14.dp), colors = fieldColors(gold))
        val filtered = notes.filter { it.title.contains(query.trim(), ignoreCase = true) }
        if (filtered.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(if (query.isBlank()) "هنوز یادداشتی وجود ندارد." else "نتیجه‌ای پیدا نشد.", color = Cocoa) }
        else LazyColumn(Modifier.fillMaxSize().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(filtered, key = { it.id }) { note ->
                Surface(Modifier.fillMaxWidth().clickable { onPick(note) }, color = cardColor, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, gold), shadowElevation = 2.dp) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Description, null, tint = gold)
                        Spacer(Modifier.width(12.dp))
                        Text(note.title, color = Cocoa, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ChevronLeft, null, tint = gold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(gold: Color, cardColor: Color, volume: Float, onAdmin: () -> Unit, onPin: () -> Unit, onVolume: () -> Unit, onMusic: () -> Unit, onRemoveMusic: () -> Unit, hasMusic: Boolean, onBack: () -> Unit, onExit: () -> Unit, onBackup: () -> Unit, onRestore: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        FrameTitle("تنظیمات", gold, onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            item { SettingTile("پنل مدیریت", "شخصی‌سازی رنگ‌ها و موسیقی", Icons.Default.AdminPanelSettings, cardColor, gold, onAdmin) }
            item { SettingTile("تنظیم رمز ورود", "تغییر رمز چهاررقمی", Icons.Default.Lock, cardColor, gold, onPin) }
            item { SettingTile("تنظیم میزان صدا", "${(volume * 100).toInt()} درصد", Icons.Default.VolumeUp, cardColor, gold, onVolume) }
            item { SettingTile("مدیریت موسیقی", if (hasMusic) "موسیقی انتخاب شده است" else "انتخاب موسیقی دلخواه", Icons.Default.MusicNote, cardColor, gold, onMusic) }
            item { SettingTile("ذخیره اطلاعات", "ساخت فایل پشتیبان روی گوشی", Icons.Default.Save, cardColor, gold, onBackup) }
            item { SettingTile("افزودن اطلاعات", "بازیابی از فایل پشتیبان WRON", Icons.Default.Restore, cardColor, gold, onRestore) }
            if (hasMusic) item { SettingTile("حذف موسیقی", "توقف و پاک کردن موسیقی انتخاب‌شده", Icons.Default.Delete, cardColor, gold, onRemoveMusic, Red) }
            item { SettingTile("خروج از برنامه", "بستن برنامه", Icons.Default.ExitToApp, cardColor, gold, onExit, Red) }
        }
    }
}

@Composable
private fun SettingTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, cardColor: Color, gold: Color, onClick: () -> Unit, tint: Color = Cocoa) {
    Surface(Modifier.fillMaxWidth().heightIn(min = 76.dp).clickable(onClick = onClick), color = cardColor, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, gold), shadowElevation = 3.dp) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = gold.copy(alpha = .12f), shape = RoundedCornerShape(12.dp)) { Icon(icon, null, tint = tint, modifier = Modifier.padding(11.dp).size(24.dp)) }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = tone("settingsTitle", tint), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(subtitle, color = tone("settingsSubtitle", Cocoa.copy(alpha = .62f)), fontSize = 11.sp)
            }
            Icon(Icons.Default.ChevronLeft, null, tint = gold)
        }
    }
}

@Composable
private fun VolumeScreen(volume: Float, gold: Color, onChange: (Float) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        FrameTitle("تنظیم میزان صدا", gold, onBack)
        Surface(Modifier.fillMaxWidth().padding(top = 18.dp), color = Color.White, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, gold)) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.VolumeUp, null, tint = gold, modifier = Modifier.size(42.dp))
                Text("میزان صدای برنامه", color = Cocoa, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("${(volume * 100).toInt()}٪", color = gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Slider(value = volume, onValueChange = onChange, colors = SliderDefaults.colors(thumbColor = gold, activeTrackColor = gold))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("بی‌صدا", color = Cocoa); Text("بلند", color = Cocoa) }
            }
        }
    }
}

@Composable
private fun ChangePinScreen(current: String, newPin: String, confirm: String, error: String, gold: Color, onCurrent: (String) -> Unit, onNew: (String) -> Unit, onConfirm: (String) -> Unit, onBack: () -> Unit, onSave: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        FrameTitle("تنظیم رمز ورود", gold, onBack)
        Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, gold)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PinField("رمز فعلی", current, onCurrent)
                PinField("رمز جدید چهاررقمی", newPin, onNew)
                PinField("تکرار رمز جدید", confirm, onConfirm)
                if (error.isNotBlank()) Text(error, color = if (error.contains("موفقیت")) Green else Red)
                Button(onClick = onSave, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = gold)) { Text("ذخیره رمز جدید") }
            }
        }
    }
}

@Composable
private fun PinField(label: String, value: String, onValue: (String) -> Unit) {
    OutlinedTextField(value, onValue, modifier = Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(12.dp))
}

@Composable
private fun AdminScreen(
    gold: Color, bg: Color, card: Color, customColors: Map<String, Long>,
    onSaveAll: (Long, Long, Long, Map<String, Long>) -> Unit,
    onMusic: () -> Unit, onBack: () -> Unit
) {
    var chosenBg by remember { mutableLongStateOf(bg.value.toLong()) }
    var chosenCard by remember { mutableLongStateOf(card.value.toLong()) }
    var chosenGold by remember { mutableLongStateOf(gold.value.toLong()) }
    var chosenCustomColors by remember(customColors) { mutableStateOf(customColors) }
    var selectedKey by remember { mutableStateOf("background") }
    var menuExpanded by remember { mutableStateOf(false) }
    var resetAllDialog by remember { mutableStateOf(false) }

    val fields = listOf(
        "پس‌زمینه صفحات" to "background", "پس‌زمینه کارت‌ها" to "card", "حاشیه‌ها و خطوط" to "gold",
        "عنوان کارت‌ها" to "cardTitle", "توضیحات کارت‌ها" to "cardDescription", "تاریخ" to "date",
        "نوشته WRON" to "brand", "آیکون تنظیمات" to "settingsIcon", "نوار بالایی" to "topBar",
        "خط جداکننده" to "divider", "عنوان صفحات" to "pageTitle", "عنوان تنظیمات" to "settingsTitle",
        "توضیحات تنظیمات" to "settingsSubtitle", "پس‌زمینه دکمه افزودن" to "addButton", "متن دکمه افزودن" to "addText",
        "آیکون افزودن" to "addIcon", "پس‌زمینه دکمه جست‌وجو" to "searchButton", "متن دکمه جست‌وجو" to "searchText",
        "آیکون جست‌وجو" to "searchIcon", "دکمه ویرایش" to "editButton", "دکمه حذف" to "deleteButton",
        "دکمه ثبت" to "saveButton", "متن دکمه ثبت" to "saveText", "ستاره‌های روشن" to "reviewStar",
        "ستاره‌های خاموش" to "reviewEmptyStar", "متن عمومی" to "bodyText"
    )
    fun current(key: String): Long = when (key) {
        "background" -> chosenBg
        "card" -> chosenCard
        "gold" -> chosenGold
        else -> chosenCustomColors[key] ?: defaultTone(key)
    }
    fun select(key: String, value: Long) {
        when (key) {
            "background" -> chosenBg = value
            "card" -> chosenCard = value
            "gold" -> chosenGold = value
            else -> chosenCustomColors = chosenCustomColors + (key to value)
        }
    }
    val palette = remember {
        List(100) { index ->
            val hue = (index % 10) * 36f
            val saturation = (38f + (index / 10) * 6.5f).coerceAtMost(96f)
            val value = (100f - (index / 10) * 5.3f).coerceAtLeast(47f)
            android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value)).let { Color(it).value.toLong() }
        }
    }
    val label = fields.first { it.second == selectedKey }.first
    val selectedColor = Color(current(selectedKey))
    val luminance = .299f * selectedColor.red + .587f * selectedColor.green + .114f * selectedColor.blue
    val previewText = if (luminance > .58f) Color(0xFF211A14) else Color.White

    Column(Modifier.fillMaxSize()) {
        FrameTitle("پنل مدیریت رنگ‌ها", gold, onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 14.dp)) {
            Text("۱) بخشی را که می‌خواهی تغییر بده انتخاب کن", color = Cocoa, fontWeight = FontWeight.Bold)
            Box(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                OutlinedButton(onClick = { menuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(label, color = Cocoa, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                    Icon(Icons.Default.ArrowDropDown, null, tint = gold)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    fields.forEach { (name, key) ->
                        DropdownMenuItem(text = { Text(name) }, onClick = { selectedKey = key; menuExpanded = false })
                    }
                }
            }

            Text("۲) رنگ را ببین و انتخاب کن", color = Cocoa, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            Surface(Modifier.fillMaxWidth().height(116.dp), color = selectedColor, shape = RoundedCornerShape(16.dp), border = BorderStroke(2.dp, gold)) {
                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, color = previewText, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(composeColorHex(current(selectedKey)), color = previewText, fontWeight = FontWeight.Black, fontSize = 23.sp)
                    Text("نمونه رنگ واقعی", color = previewText, fontSize = 11.sp)
                }
            }
            Text("رنگ انتخابی فقط برای همین بخش اعمال می‌شود.", color = Cocoa.copy(alpha = .7f), fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
            Text("۱۰۰ رنگ — کد HEX زیر هر رنگ", color = Cocoa, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))

            palette.chunked(4).forEachIndexed { rowIndex, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    row.forEachIndexed { columnIndex, value ->
                        val index = rowIndex * 4 + columnIndex
                        val chosen = value == current(selectedKey)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(9.dp))
                                    .background(Color(value))
                                    .border(if (chosen) 4.dp else 1.dp, if (chosen) Color(0xFF111111) else Color.Gray.copy(alpha = .5f), RoundedCornerShape(9.dp))
                                    .clickable { select(selectedKey, value) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (chosen) Icon(Icons.Default.Check, null, tint = if (value == 0L) Color.Black else Color.White, modifier = Modifier.size(24.dp))
                            }
                            Text(composeColorHex(value), fontSize = 8.sp, color = Cocoa, maxLines = 1)
                            Text("رنگ ${index + 1}", fontSize = 8.sp, color = Cocoa.copy(alpha = .7f))
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(7.dp))
            }

            OutlinedButton(onClick = {
                val resetValue = when (selectedKey) {
                    "background" -> Cream.value.toLong()
                    "card" -> Color(0xFFFFFDF7).value.toLong()
                    "gold" -> Gold.value.toLong()
                    else -> defaultTone(selectedKey)
                }
                select(selectedKey, resetValue)
                val nextBg = if (selectedKey == "background") resetValue else chosenBg
                val nextCard = if (selectedKey == "card") resetValue else chosenCard
                val nextGold = if (selectedKey == "gold") resetValue else chosenGold
                val nextCustom = if (selectedKey !in listOf("background", "card", "gold")) chosenCustomColors + (selectedKey to resetValue) else chosenCustomColors
                onSaveAll(nextBg, nextCard, nextGold, nextCustom)
            }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Icon(Icons.Default.RestartAlt, null)
                Spacer(Modifier.width(6.dp))
                Text("ریست و ذخیره همین بخش")
            }

            Text("پیش‌نمایش کارت برنامه", color = Cocoa, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp, bottom = 7.dp))
            Surface(Modifier.fillMaxWidth().height(116.dp), color = Color(chosenCard), shape = RoundedCornerShape(16.dp), border = BorderStroke(2.dp, Color(chosenGold))) {
                Column(Modifier.padding(14.dp)) {
                    Text("WRON", color = Color(chosenCustomColors["brand"] ?: chosenGold), fontWeight = FontWeight.Black, fontSize = 20.sp)
                    Text("نمونه عنوان یادداشت", color = Color(chosenCustomColors["cardTitle"] ?: defaultTone("cardTitle")), fontWeight = FontWeight.Bold)
                    Text("این متن نمونه توضیحات کارت است.", color = Color(chosenCustomColors["cardDescription"] ?: defaultTone("cardDescription")), fontSize = 12.sp)
                }
            }
            Button(onClick = { onSaveAll(chosenBg, chosenCard, chosenGold, chosenCustomColors) },
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(chosenGold))) {
                Icon(Icons.Default.Save, null)
                Spacer(Modifier.width(8.dp))
                Text("ذخیره واقعی همه رنگ‌ها")
            }
            OutlinedButton(onClick = { resetAllDialog = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Icon(Icons.Default.RestartAlt, null)
                Spacer(Modifier.width(8.dp))
                Text("ریست کامل همه رنگ‌ها")
            }
            SettingTile("انتخاب موسیقی", "انتخاب فایل صوتی از گوشی", Icons.Default.MusicNote, Color.White, Color(chosenGold), onMusic)
        }
    }
    if (resetAllDialog) {
        AlertDialog(
            onDismissRequest = { resetAllDialog = false },
            title = { Text("ریست کامل رنگ‌ها") },
            text = { Text("تمام رنگ‌های شخصی‌سازی‌شده پاک و رنگ‌های پیش‌فرض WRON ذخیره شوند؟") },
            confirmButton = {
                TextButton(onClick = {
                    val defaults = listOf(
                        "cardTitle", "cardDescription", "bodyText", "date", "brand", "settingsIcon", "topBar", "divider",
                        "pageTitle", "settingsTitle", "settingsSubtitle", "addButton", "addText", "addIcon", "searchButton",
                        "searchText", "searchIcon", "editButton", "deleteButton", "saveButton", "saveText", "reviewStar", "reviewEmptyStar"
                    ).associateWith { defaultTone(it) }
                    chosenBg = Cream.value.toLong()
                    chosenCard = Color(0xFFFFFDF7).value.toLong()
                    chosenGold = Gold.value.toLong()
                    chosenCustomColors = emptyMap()
                    onSaveAll(chosenBg, chosenCard, chosenGold, defaults)
                    resetAllDialog = false
                }) { Text("بله، ریست کن") }
            },
            dismissButton = { TextButton(onClick = { resetAllDialog = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun ColorChooser(title: String, colors: List<Long>, selected: Long, onSelect: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(title, color = Cocoa, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            colors.forEach { value ->
                Box(Modifier.size(43.dp).clip(CircleShape).background(Color(value)).border(if (value == selected) 3.dp else 1.dp, if (value == selected) Green else Gold, CircleShape).clickable { onSelect(value) })
            }
        }
    }
}

@Composable
private fun WronDialog(title: String, gold: Color, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth(.88f).border(1.5.dp, gold, RoundedCornerShape(22.dp)), color = Cream, shape = RoundedCornerShape(22.dp), shadowElevation = 12.dp) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, modifier = Modifier.fillMaxWidth(), color = Green, fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Divider(color = gold.copy(alpha = .5f))
                content()
            }
        }
    }
}

@Composable
private fun fieldColors(gold: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = gold,
    unfocusedBorderColor = gold.copy(alpha = .65f),
    focusedLabelColor = gold,
    cursorColor = gold,
    focusedTextColor = Ink,
    unfocusedTextColor = Ink
)


private fun persianDateToday(): String {
    val c = PersianCalendar()
    return toPersianDigits(String.format(Locale.US, "%04d/%02d/%02d", c.get(PersianCalendar.YEAR), c.get(PersianCalendar.MONTH) + 1, c.get(PersianCalendar.DAY_OF_MONTH)))
}
private fun toPersianDigits(value: String): String {
    val digits = charArrayOf('۰','۱','۲','۳','۴','۵','۶','۷','۸','۹')
    return value.map { if (it in '0'..'9') digits[it - '0'] else it }.joinToString("")
}

private fun relativeTime(timestamp: Long, now: Long = System.currentTimeMillis()): String {
    val seconds = ((now - timestamp).coerceAtLeast(0L)) / 1000L
    val value: Long
    val unit: String
    when {
        seconds < 60 -> { value = seconds; unit = "ثانیه" }
        seconds < 3600 -> { value = seconds / 60; unit = "دقیقه" }
        seconds < 86400 -> { value = seconds / 3600; unit = "ساعت" }
        else -> { value = seconds / 86400; unit = "روز" }
    }
    return toPersianDigits("$value $unit پیش")
}

@Suppress("DEPRECATION")
private fun postWronNotification(context: android.content.Context, note: Note) {
    val manager = context.getSystemService(NotificationManager::class.java)
    val channelId = "wron_notes"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) manager.createNotificationChannel(NotificationChannel(channelId, "یادآوری یادداشت‌های WRON", NotificationManager.IMPORTANCE_DEFAULT))
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) android.app.Notification.Builder(context, channelId) else android.app.Notification.Builder(context)
    val notification = builder.setSmallIcon(R.drawable.ic_wron).setContentTitle(note.title).setContentText(note.description.take(90))
        .setStyle(android.app.Notification.BigTextStyle().bigText(note.description)).setAutoCancel(true).build()
    manager.notify(note.id.toInt(), notification)
}

private fun defaultTone(key: String): Long = when (key) {
    "cardTitle", "settingsTitle", "addText", "searchText", "bodyText" -> Cocoa.value.toLong()
    "cardDescription" -> Ink.value.toLong()
    "date", "settingsSubtitle" -> Cocoa.copy(alpha = .65f).value.toLong()
    "brand", "reviewStar", "addIcon", "searchIcon", "pageTitle", "saveButton" -> Gold.value.toLong()
    "settingsIcon" -> Cocoa.value.toLong()
    "topBar" -> Color.Transparent.value.toLong()
    "divider" -> Gold.value.toLong()
    "deleteButton" -> Red.value.toLong()
    "editButton" -> Gold.value.toLong()
    "saveText" -> Color.White.value.toLong()
    "addButton", "searchButton" -> Color.White.value.toLong()
    else -> Cocoa.value.toLong()
}

@Composable
private fun HexColorEditor(label: String, initial: Long, onApply: (Long) -> Unit) {
    var code by remember(initial) { mutableStateOf(composeColorHex(initial)) }
    var error by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(label, color = tone("settingsTitle", Cocoa), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(value = code, onValueChange = { code = it.uppercase(Locale.US).take(7); error = "" },
                modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("#C49A45") })
            if (error.isNotBlank()) Text(error, color = Red, fontSize = 10.sp)
        }
        Button(onClick = {
            try {
                val parsed = android.graphics.Color.parseColor(if (code.startsWith("#")) code else "#$code")
                val normalized = Color(
                    red = android.graphics.Color.red(parsed) / 255f,
                    green = android.graphics.Color.green(parsed) / 255f,
                    blue = android.graphics.Color.blue(parsed) / 255f,
                    alpha = android.graphics.Color.alpha(parsed) / 255f
                ).value.toLong()
                onApply(normalized); error = "اعمال شد"
            } catch (_: Exception) { error = "کد رنگ معتبر نیست." }
        }) { Text("اعمال") }
    }
}

private fun composeColorHex(value: Long): String {
    val color = Color(value)
    val argb = android.graphics.Color.argb((color.alpha * 255).toInt(), (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt())
    return String.format(Locale.US, "#%06X", argb and 0xFFFFFF)
}
