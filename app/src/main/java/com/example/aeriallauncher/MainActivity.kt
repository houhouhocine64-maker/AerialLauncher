package com.example.aeriallauncher

import android.Manifest
import android.app.Activity
import android.app.Dialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

class MainActivity : Activity() {

    // (اختياري) روابط mp4 مباشرة تُشغَّل مع الملفات المحلية
    private val videoUrls = listOf<String>(
        // "https://example.com/video1.mp4",
    )

    private class AppInfo(val pkg: String, val label: String, val icon: Drawable, val intent: Intent)
    private class Holder(val root: LinearLayout, val img: ImageView, val txt: TextView) :
        RecyclerView.ViewHolder(root)
    private class RowViews(val root: LinearLayout, val icon: ImageView, val value: TextView)

    // ---------------- النصوص بثلاث لغات: [عربي، فرنسي، إنجليزي] ----------------
    private val STR = mapOf(
        "title_settings" to arrayOf("إعدادات اللانشر", "Réglages du lanceur", "Launcher settings"),
        "interval" to arrayOf("مدة تغيير الخلفية", "Durée du fond", "Background change time"),
        "until_end" to arrayOf("حتى نهاية الفيديو", "Jusqu'à la fin de la vidéo", "Until the video ends"),
        "sec" to arrayOf("ثانية", "s", "s"),
        "min" to arrayOf("دقيقة", "min", "min"),
        "fade" to arrayOf("انتقال ناعم بين الفيديوهات", "Fondu entre les vidéos", "Smooth video transition"),
        "on" to arrayOf("تشغيل", "Activé", "On"),
        "off" to arrayOf("إيقاف", "Désactivé", "Off"),
        "bright" to arrayOf("سطوع الخلفية", "Luminosité du fond", "Background brightness"),
        "music_mode" to arrayOf("وضع الموسيقى", "Mode musique", "Music mode"),
        "auto" to arrayOf("تلقائي", "Automatique", "Automatic"),
        "manual" to arrayOf("يدوي", "Manuel", "Manual"),
        "music_play" to arrayOf("تشغيل الموسيقى الآن", "Lancer la musique", "Play music now"),
        "music_stop" to arrayOf("إيقاف الموسيقى", "Arrêter la musique", "Stop music"),
        "music_next" to arrayOf("الأغنية التالية", "Piste suivante", "Next track"),
        "music_vol" to arrayOf("مستوى صوت الموسيقى", "Volume de la musique", "Music volume"),
        "autohide" to arrayOf("إخفاء الشريط تلقائياً", "Masquer la barre auto", "Auto-hide the bar"),
        "disabled" to arrayOf("معطّل", "Désactivé", "Disabled"),
        "clock" to arrayOf("الساعة والتاريخ", "Heure et date", "Clock and date"),
        "right" to arrayOf("يمين", "Droite", "Right"),
        "left" to arrayOf("يسار", "Gauche", "Left"),
        "hide_clock" to arrayOf("إخفاء", "Masquer", "Hide"),
        "lang" to arrayOf("اللغة", "Langue", "Language"),
        "lang_auto" to arrayOf("تلقائي (لغة النظام)", "Auto (langue du système)", "Auto (system language)"),
        "apps" to arrayOf("إدارة التطبيقات", "Gérer les applications", "Manage apps"),
        "visible_apps" to arrayOf("التطبيقات الظاهرة", "Applications affichées", "Visible apps"),
        "reset_order" to arrayOf("إعادة الترتيب الافتراضي", "Ordre par défaut", "Reset app order"),
        "skip_video" to arrayOf("تخطي الفيديو الحالي", "Passer la vidéo", "Skip current video"),
        "export" to arrayOf("تصدير الإعدادات إلى ملف", "Exporter les réglages", "Export settings"),
        "import" to arrayOf("استيراد الإعدادات من ملف", "Importer les réglages", "Import settings"),
        "save" to arrayOf("حفظ", "Enregistrer", "Save"),
        "cancel" to arrayOf("إلغاء", "Annuler", "Cancel"),
        "move_left" to arrayOf("نقل لليسار", "Déplacer à gauche", "Move left"),
        "move_right" to arrayOf("نقل لليمين", "Déplacer à droite", "Move right"),
        "hide" to arrayOf("إخفاء", "Masquer", "Hide"),
        "add" to arrayOf("إضافة", "Ajouter", "Add"),
        "no_videos" to arrayOf("لا توجد فيديوهات — ضعها في مجلد Aerial", "Aucune vidéo — placez-les dans le dossier Aerial", "No videos — put them in the Aerial folder"),
        "no_music" to arrayOf("لا توجد موسيقى — ضعها في Aerial/Music", "Aucune musique — placez-la dans Aerial/Music", "No music — put it in Aerial/Music"),
        "exported" to arrayOf("تم التصدير: ", "Exporté : ", "Exported: "),
        "imported" to arrayOf("تم استيراد الإعدادات", "Réglages importés", "Settings imported"),
        "failed" to arrayOf("تعذّرت العملية: ", "Échec : ", "Failed: "),
        "sys_fail" to arrayOf("تعذّر فتح إعدادات النظام", "Impossible d'ouvrir les réglages système", "Cannot open system settings"),
        "perm_title" to arrayOf("صلاحية الوصول إلى الملفات", "Accès aux fichiers", "File access"),
        "perm_msg" to arrayOf("لقراءة الفيديوهات والموسيقى من مجلد Aerial يحتاج اللانشر إلى صلاحية الوصول إلى الملفات.", "Pour lire les vidéos et la musique du dossier Aerial, le lanceur a besoin de l'accès aux fichiers.", "To read videos and music from the Aerial folder, the launcher needs file access."),
        "perm_grant" to arrayOf("منح الصلاحية", "Accorder l'accès", "Grant access"),
        "perm_later" to arrayOf("لاحقاً", "Plus tard", "Later"),
        "perm_row" to arrayOf("صلاحية الملفات", "Accès aux fichiers", "File access"),
        "perm_ok" to arrayOf("ممنوحة", "Accordé", "Granted"),
        "perm_no" to arrayOf("غير ممنوحة", "Non accordé", "Not granted"),
        "perm_fail" to arrayOf("تعذّر فتح شاشة الصلاحية، راجع README (adb)", "Impossible d'ouvrir l'écran, voir le README (adb)", "Cannot open the permission screen, see README (adb)")
    )

    // 0 عربي، 1 فرنسي، 2 إنجليزي (تلقائي = لغة النظام)
    private fun langIdx(): Int = when (prefs.getInt("lang", 0)) {
        1 -> 0
        2 -> 1
        3 -> 2
        else -> when (Locale.getDefault().language) {
            "ar" -> 0
            "fr" -> 1
            else -> 2
        }
    }

    private fun s(k: String): String = STR[k]?.get(langIdx()) ?: k

    private fun loc(): Locale = when (prefs.getInt("lang", 0)) {
        1 -> Locale("ar")
        2 -> Locale.FRENCH
        3 -> Locale.ENGLISH
        else -> Locale.getDefault()
    }

    // ---------------- قيم الإعدادات ----------------
    private val intervalValues = intArrayOf(0, 15, 30, 60, 120, 300, 600)
    private val brightValues = intArrayOf(100, 80, 60, 40, 25)
    private val volValues = intArrayOf(10, 25, 40, 60, 80)
    private val hideValues = intArrayOf(0, 5, 10, 30, 60)
    private val clockValues = intArrayOf(0, 1, 2)
    private val langValues = intArrayOf(0, 1, 2, 3)

    private fun durLabel(sec: Int): String =
        if (sec == 0) s("until_end") else if (sec < 60) "$sec " + s("sec") else "${sec / 60} " + s("min")

    private fun intervalLabels() = intervalValues.map { durLabel(it) }
    private fun brightLabels() = brightValues.map { "$it%" }
    private fun volLabels() = volValues.map { "$it%" }
    private fun hideLabels() = hideValues.map { if (it == 0) s("disabled") else durLabel(it) }
    private fun clockLabels() = listOf(s("right"), s("left"), s("hide_clock"))
    private fun langLabels() = listOf(s("lang_auto"), "العربية", "Français", "English")
    private fun onOff(v: Int) = if (v == 1) s("on") else s("off")

    private fun curLabel(key: String, def: Int, values: IntArray, labels: List<String>): String =
        labels[values.indexOf(prefs.getInt(key, def)).coerceAtLeast(0)]

    private val videoExt = setOf("mp4", "mov", "mkv", "webm")
    private val audioExt = setOf("mp3", "m4a", "aac", "ogg", "opus", "flac", "wav")

    // ---------------- عناصر الواجهة ----------------
    private lateinit var playerView: PlayerView
    private lateinit var recycler: RecyclerView
    private lateinit var dim: View
    private lateinit var fadeView: View
    private lateinit var topbar: LinearLayout
    private lateinit var wifi: ImageView
    private lateinit var gear: ImageView
    private lateinit var sysGear: ImageView
    private lateinit var clockBox: View
    private lateinit var clock: TextClock
    private lateinit var dateView: TextView
    private lateinit var prefs: SharedPreferences
    private val handler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var music: ExoPlayer? = null
    private var allApps: List<AppInfo> = emptyList()
    private var shown: List<AppInfo> = emptyList()
    private var rowHidden = false
    private var openDialog: Dialog? = null

    // 1% من ارتفاع الشاشة بالبكسل: كل الأحجام والمسافات نسبية له
    private var u = 10f
    private val iconPx get() = (u * 11f).toInt()
    private val gapPx get() = (u * 2.2f).toInt()
    private val labelW get() = (iconPx * 1.35f).toInt()

    // شريط دوّار: يُفعَّل فقط إذا لم تكفِ العناصر لملء الشاشة
    private var loop = false
    private var loopBase = 0
    private fun slotCount(): Int = shown.size + 1          // +1 = زر الإضافة
    private fun absPos(idx: Int): Int = if (loop) loopBase + idx else idx

    private fun glass(focused: Boolean) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(if (focused) 0x4DFFFFFF else 0x26FFFFFF)
        setStroke(maxOf(2, (u * 0.25f).toInt()), if (focused) 0xDDFFFFFF.toInt() else 0x55FFFFFF)
    }

    private val adapter = object : RecyclerView.Adapter<Holder>() {
        override fun getItemCount(): Int = if (loop) Int.MAX_VALUE else slotCount()

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val ctx = this@MainActivity
            val root = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = RecyclerView.LayoutParams(labelW, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { setMargins(gapPx / 2, 0, gapPx / 2, 0) }
                isFocusable = true
                isClickable = true
            }
            val img = ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
                scaleType = ImageView.ScaleType.FIT_CENTER
                val p = (iconPx * 0.22f).toInt()
                setPadding(p, p, p, p)
                background = glass(false)
                imageAlpha = 205          // صورة التطبيق شبه شفافة
            }
            val txt = TextView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(labelW, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { topMargin = (u * 1.0f).toInt() }
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, u * 2.3f)
                setShadowLayer(8f, 0f, 2f, 0xAA000000.toInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                alpha = 0f                // الاسم يظهر عند التحديد فقط
            }
            root.setOnFocusChangeListener { v, has ->
                val sc = if (has) 1.12f else 1f
                v.animate().scaleX(sc).scaleY(sc).setDuration(140).start()
                img.background = glass(has)
                img.imageAlpha = if (has) 235 else 205
                txt.animate().alpha(if (has) 1f else 0f).setDuration(140).start()
                if (has) {                // دورة كاملة حول نفسها
                    img.animate().cancel()
                    img.rotation = 0f
                    img.animate().rotation(360f).setDuration(650)
                        .setInterpolator(DecelerateInterpolator())
                        .withEndAction { img.rotation = 0f }.start()
                }
            }
            root.addView(img)
            root.addView(txt)
            return Holder(root, img, txt)
        }

        override fun onBindViewHolder(h: Holder, position: Int) {
            val idx = position % slotCount()
            if (idx == shown.size) {      // زر +
                h.img.setImageResource(R.drawable.ic_plus)
                h.txt.text = s("add")
                h.root.setOnClickListener { manageApps() }
                h.root.setOnLongClickListener(null)
                return
            }
            val app = shown[idx]
            h.img.setImageDrawable(app.icon)
            h.txt.text = app.label
            h.root.setOnClickListener {
                try { startActivity(app.intent) } catch (_: Exception) { }
            }
            h.root.setOnLongClickListener { appMenu(app); true }
        }
    }

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) = reloadApps()
    }

    private val nets = HashSet<Network>()
    private val netCb = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            runOnUiThread { nets.add(network); updateWifi() }
        }
        override fun onLost(network: Network) {
            runOnUiThread { nets.remove(network); updateWifi() }
        }
    }

    private fun updateWifi() { wifi.alpha = if (nets.isEmpty()) 0.3f else 1f }

    // ---------------- دورة حياة النشاط ----------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        prefs = getSharedPreferences("launcher", MODE_PRIVATE)
        u = resources.displayMetrics.heightPixels / 100f
        setContentView(R.layout.activity_main)
        // الشاشة الرئيسية تبقى LTR دائماً (اتجاه "يمين/يسار" ثابت)
        findViewById<View>(android.R.id.content).layoutDirection = View.LAYOUT_DIRECTION_LTR

        playerView = findViewById(R.id.player)
        playerView.useController = false
        playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        dim = findViewById(R.id.dim)
        fadeView = findViewById(R.id.fade)
        topbar = findViewById(R.id.topbar)
        wifi = findViewById(R.id.wifi)
        gear = findViewById(R.id.gear)
        sysGear = findViewById(R.id.sysgear)
        clockBox = findViewById(R.id.clockBox)
        clock = findViewById(R.id.clock)
        dateView = findViewById(R.id.date)
        recycler = findViewById(R.id.apps)

        setupSizes()
        setupTopIcons()

        recycler.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        recycler.adapter = adapter
        applyClock()
        applyDim()
    }

    private fun setupSizes() {
        val ic = (u * 4.4f).toInt()
        val pad = (ic * 0.14f).toInt()
        wifi.layoutParams = LinearLayout.LayoutParams(ic, ic)
        wifi.setPadding(pad, pad, pad, pad)
        sysGear.layoutParams = LinearLayout.LayoutParams(ic, ic).apply { setMargins((u * 0.8f).toInt(), 0, 0, 0) }
        sysGear.setPadding(pad, pad, pad, pad)
        gear.layoutParams = LinearLayout.LayoutParams(ic, ic).apply { setMargins((u * 0.8f).toInt(), 0, (u * 1.6f).toInt(), 0) }
        gear.setPadding(pad, pad, pad, pad)
        clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, u * 5.2f)
        dateView.setTextSize(TypedValue.COMPLEX_UNIT_PX, u * 2.4f)
        val m = (u * 3.5f).toInt()
        (topbar.layoutParams as FrameLayout.LayoutParams).setMargins(m, m, m, m)
        recycler.setPadding((u * 4f).toInt(), (u * 3f).toInt(), (u * 4f).toInt(), (u * 3.5f).toInt())
        recycler.clipToPadding = false
        recycler.clipChildren = false
    }

    private fun growOnFocus(v: View) {
        v.setOnFocusChangeListener { x, has ->
            val sc = if (has) 1.35f else 1f
            x.animate().scaleX(sc).scaleY(sc).alpha(if (has) 1f else 0.85f).setDuration(120).start()
        }
    }

    private fun setupTopIcons() {
        wifi.setImageResource(R.drawable.ic_wifi)
        gear.setImageResource(R.drawable.ic_gear)
        if (gear.drawable == null) gear.setImageResource(android.R.drawable.ic_menu_manage)
        sysGear.setImageResource(R.drawable.ic_tune)
        if (sysGear.drawable == null) sysGear.setImageResource(android.R.drawable.ic_menu_preferences)
        gear.setOnClickListener { settingsMenu() }
        sysGear.setOnClickListener { openSystemSettings() }
        growOnFocus(gear)
        growOnFocus(sysGear)
    }

    private fun openSystemSettings() {
        try {
            startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(this, s("sys_fail"), Toast.LENGTH_LONG).show()
        }
    }

    override fun onStart() {
        super.onStart()
        rowHidden = false
        recycler.visibility = View.VISIBLE
        recycler.alpha = 1f
        applyClock()
        applyDim()
        handler.post(dateRunnable)
        startPlayer()
        if (prefs.getInt("musicmode", 0) == 0) startMusic()   // تلقائي
        reloadApps()
        scheduleHide()
        if (!hasFileAccess() && !prefs.getBoolean("permshown", false)) {
            prefs.edit().putBoolean("permshown", true).apply()
            recycler.postDelayed({ showPermDialog() }, 700)
        }
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        registerReceiver(pkgReceiver, f)
        nets.clear()
        updateWifi()
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            cm.registerNetworkCallback(
                NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),
                netCb
            )
        } catch (_: Exception) { }
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacksAndMessages(null)
        openDialog?.dismiss()
        unregisterReceiver(pkgReceiver)
        try {
            (getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).unregisterNetworkCallback(netCb)
        } catch (_: Exception) { }
        stopPlayer()
        stopMusic()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() { /* الشاشة الرئيسية: تجاهل زر الرجوع */ }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (e.action == KeyEvent.ACTION_DOWN) {
            if (e.keyCode == KeyEvent.KEYCODE_MENU) { settingsMenu(); return true }
            if (rowHidden) { showRow(); scheduleHide(); return true }
            // التنقل بين الشريط (أسفل) والترسين (أعلى)
            if (e.keyCode == KeyEvent.KEYCODE_DPAD_UP && recycler.hasFocus()) {
                gear.requestFocus(); scheduleHide(); return true
            }
            if (e.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && (gear.isFocused || sysGear.isFocused)) {
                recycler.getChildAt(0)?.requestFocus(); scheduleHide(); return true
            }
        }
        scheduleHide()
        return super.dispatchKeyEvent(e)
    }

    // ---------------- التاريخ (بلغة اللانشر) ----------------

    private val dateRunnable = object : Runnable {
        override fun run() {
            updateDate()
            handler.postDelayed(this, 20000)
        }
    }

    private fun updateDate() {
        val l = loc()
        val pat = DateFormat.getBestDateTimePattern(l, "EEEdMMMM")
        dateView.text = java.text.SimpleDateFormat(pat, l).format(java.util.Date())
    }

    // ---------------- الفيديو ----------------

    private fun mediaDirs(): List<File> {
        val ext = getExternalFilesDirs(null).filterNotNull()
        // 1) مجلد التطبيق الخاص: .../Android/data/<pkg>/files/aerial
        val appDirs = ext.map { File(it, "aerial") } + File(filesDir, "aerial")
        appDirs.forEach { it.mkdirs() }
        // 2) مجلد Aerial في جذر كل وحدة تخزين (الداخلي + USB): /storage/XXXX/Aerial
        val rootDirs = ext.mapNotNull {
            val r = it.absolutePath.substringBefore("/Android/", "")
            if (r.isEmpty()) null else File(r, "Aerial")
        }
        return appDirs + rootDirs
    }

    private fun filesIn(dirs: List<File>, exts: Set<String>): List<File> =
        dirs.flatMap { d ->
            d.listFiles { f -> f.isFile && f.extension.lowercase() in exts }?.toList() ?: emptyList()
        }.distinctBy { it.absolutePath }

    private fun videoItems(): List<MediaItem> {
        val local = filesIn(mediaDirs(), videoExt).map { MediaItem.fromUri(Uri.fromFile(it)) }
        return (local + videoUrls.map { MediaItem.fromUri(it) }).shuffled()
    }

    private fun fadeOn() = prefs.getInt("fade", 1) == 1

    private fun fadeTo(target: Float, ms: Long, end: (() -> Unit)? = null) {
        fadeView.animate().alpha(target).setDuration(ms).withEndAction { end?.invoke() }.start()
    }

    private var fadingOut = false
    private var errorCount = 0

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            fadingOut = false
            if (fadeOn()) fadeTo(0f, 800) else fadeView.alpha = 0f
            scheduleSkip()
        }

        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_READY) errorCount = 0
        }

        override fun onPlayerError(error: PlaybackException) {
            val p = player ?: return
            // تخطَّ الملف المعطوب أو غير المقروء (مع حد لتفادي حلقة لا نهائية)
            if (++errorCount <= p.mediaItemCount) {
                p.seekToNextMediaItem()
                p.prepare()
                p.play()
            }
        }
    }

    // مراقبة قرب نهاية الفيديو لبدء التلاشي قبل التبديل
    private val pollRunnable = object : Runnable {
        override fun run() {
            val p = player ?: return
            if (fadeOn() && !fadingOut && p.playbackState == Player.STATE_READY) {
                val d = p.duration
                val rem = d - p.currentPosition
                if (d > 0 && rem in 0L..800L) {
                    fadingOut = true
                    fadeTo(1f, 600)
                }
            }
            handler.postDelayed(this, 300)
        }
    }

    private val skipRunnable = Runnable { skipNow() }

    private fun skipNow() {
        val p = player ?: return
        if (fadeOn()) {
            fadeTo(1f, 500) { p.seekToNextMediaItem(); scheduleSkip() }
        } else {
            p.seekToNextMediaItem()
            scheduleSkip()
        }
    }

    private fun scheduleSkip() {
        handler.removeCallbacks(skipRunnable)
        val sec = prefs.getInt("interval", 0)
        if (sec > 0 && player != null) handler.postDelayed(skipRunnable, sec * 1000L)
    }

    private fun startPlayer() {
        val items = videoItems()
        if (items.isEmpty()) {
            Toast.makeText(this, s("no_videos"), Toast.LENGTH_LONG).show()
            return
        }
        errorCount = 0
        fadingOut = false
        val p = ExoPlayer.Builder(this).build()
        // حد أقصى 1080p ليناسب الأجهزة الضعيفة
        p.trackSelectionParameters =
            p.trackSelectionParameters.buildUpon().setMaxVideoSize(1920, 1080).build()
        p.volume = 0f
        p.repeatMode = Player.REPEAT_MODE_ALL
        p.addListener(playerListener)
        p.setMediaItems(items)
        p.prepare()
        p.playWhenReady = true
        playerView.player = p
        player = p
        scheduleSkip()
        handler.postDelayed(pollRunnable, 300)
    }

    private fun stopPlayer() {
        playerView.player = null
        player?.removeListener(playerListener)
        player?.release()
        player = null
        fadeView.alpha = 0f
    }

    // ---------------- الموسيقى ----------------

    private var musicErrors = 0
    private val musicListener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_READY) musicErrors = 0
        }
        override fun onPlayerError(error: PlaybackException) {
            val m = music ?: return
            if (++musicErrors <= m.mediaItemCount) {
                m.seekToNextMediaItem()
                m.prepare()
                m.play()
            }
        }
    }

    // ملفات الصوت داخل Aerial/Music (أو Aerial نفسه)
    private fun startMusic(): Boolean {
        if (music != null) return true
        val dirs = mediaDirs().flatMap { listOf(it, File(it, "Music")) }
        val items = filesIn(dirs, audioExt).map { MediaItem.fromUri(Uri.fromFile(it)) }.shuffled()
        if (items.isEmpty()) return false
        musicErrors = 0
        val m = ExoPlayer.Builder(this).build()
        m.repeatMode = Player.REPEAT_MODE_ALL
        m.volume = prefs.getInt("mvol", 40) / 100f
        m.addListener(musicListener)
        m.setMediaItems(items)
        m.prepare()
        m.playWhenReady = true
        music = m
        return true
    }

    private fun stopMusic() {
        music?.removeListener(musicListener)
        music?.release()
        music = null
    }

    // تشغيل/إيقاف يدوي للموسيقى
    private fun toggleMusicNow() {
        if (music != null) {
            stopMusic()
        } else if (!startMusic()) {
            Toast.makeText(this, s("no_music"), Toast.LENGTH_LONG).show()
        }
    }

    private fun applyDim() {
        dim.alpha = 1f - prefs.getInt("bright", 100) / 100f
    }

    // ---------------- التطبيقات ----------------

    private fun hiddenSet(): MutableSet<String> =
        HashSet(prefs.getStringSet("hidden", emptySet()) ?: emptySet())

    private fun savedOrder(): List<String> =
        (prefs.getString("order", "") ?: "").split(",").filter { it.isNotEmpty() }

    private fun saveOrder(l: List<AppInfo>) {
        prefs.edit().putString("order", l.joinToString(",") { it.pkg }).apply()
    }

    private fun reloadApps() {
        val pm = packageManager
        val seen = HashSet<String>()
        val out = ArrayList<AppInfo>()
        for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val q = Intent(Intent.ACTION_MAIN).addCategory(cat)
            for (ri in pm.queryIntentActivities(q, 0)) {
                val pkg = ri.activityInfo.packageName
                if (pkg == packageName || !seen.add(pkg)) continue
                val i = Intent(Intent.ACTION_MAIN)
                    .setClassName(pkg, ri.activityInfo.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                out.add(AppInfo(pkg, ri.loadLabel(pm).toString(), ri.loadIcon(pm), i))
            }
        }
        allApps = out
        applyList()
        recycler.scrollToPosition(absPos(0))
        recycler.post { if (!rowHidden) recycler.getChildAt(0)?.requestFocus() }
    }

    // ترتيب (المحفوظ ثم الأبجدي) + إخفاء + تحديد وضع الشريط الدوّار
    private fun applyList() {
        val hidden = hiddenSet()
        val order = savedOrder()
        val sorted = allApps.sortedWith(
            compareBy<AppInfo>(
                { val i = order.indexOf(it.pkg); if (i < 0) Int.MAX_VALUE else i },
                { it.label.lowercase() }
            )
        )
        allApps = sorted
        shown = sorted.filter { it.pkg !in hidden }
        val n = slotCount()
        val total = n * (labelW + gapPx)
        loop = total > resources.displayMetrics.widthPixels - (u * 8f).toInt()
        loopBase = if (loop) { val mid = Int.MAX_VALUE / 2; mid - mid % n } else 0
        adapter.notifyDataSetChanged()
    }

    private fun focusPosition(abs: Int) {
        recycler.scrollToPosition(abs)
        recycler.postDelayed({
            recycler.findViewHolderForAdapterPosition(abs)?.itemView?.requestFocus()
        }, 150)
    }

    private fun move(app: AppInfo, delta: Int) {
        val list = shown.toMutableList()
        val i = list.indexOf(app)
        val j = i + delta
        if (i < 0 || j < 0 || j >= list.size) return
        java.util.Collections.swap(list, i, j)
        saveOrder(list + allApps.filter { it !in list })
        applyList()
        focusPosition(absPos(j))
    }

    private fun hide(app: AppInfo) {
        val pos = shown.indexOf(app)
        val h = hiddenSet()
        h.add(app.pkg)
        prefs.edit().putStringSet("hidden", h).apply()
        applyList()
        focusPosition(absPos(minOf(pos, shown.size).coerceAtLeast(0)))
    }

    private fun copyIcon(d: Drawable): Drawable = d.constantState?.newDrawable()?.mutate() ?: d

    // ---------------- لوحات زجاجية ----------------

    private fun rowBg(focused: Boolean) = GradientDrawable().apply {
        cornerRadius = u * 1.6f
        setColor(if (focused) 0x40FFFFFF else 0x00000000)
        if (focused) setStroke(maxOf(2, (u * 0.18f).toInt()), 0x88FFFFFF.toInt())
    }

    private fun glassDialog(title: String, focusIndex: Int = 0, fill: (LinearLayout, Dialog) -> Unit): Dialog {
        val dlg = Dialog(this)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (langIdx() == 0) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            background = GradientDrawable().apply {
                cornerRadius = u * 2.6f                    // زوايا مقوّسة من الجهات الأربع
                setColor(0xB8141A22.toInt())               // شفافية زجاجية
                setStroke(maxOf(2, (u * 0.2f).toInt()), 0x44FFFFFF)
            }
            val p = (u * 2.2f).toInt()
            setPadding(p, p, p, p)
        }
        card.addView(TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, u * 2.9f)
            setPadding((u * 1.4f).toInt(), 0, (u * 1.4f).toInt(), (u * 1.4f).toInt())
        })
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val sv = ScrollView(this).apply {
            addView(list)
            isVerticalScrollBarEnabled = false
        }
        card.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        fill(list, dlg)
        val many = list.childCount > 8
        if (many) {
            sv.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        dlg.setContentView(card)
        dlg.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.3f)
            setLayout(
                (resources.displayMetrics.widthPixels * 0.44f).toInt(),
                if (many) (resources.displayMetrics.heightPixels * 0.88f).toInt() else ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        openDialog = dlg
        dlg.show()
        list.getChildAt(focusIndex)?.requestFocus()
        return dlg
    }

    private fun addRow(
        list: LinearLayout, iconRes: Int, icon: Drawable?, text: String, value: String?,
        onClick: (RowViews) -> Unit
    ): RowViews {
        val isz = (u * 3.4f).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            isClickable = true
            setPadding((u * 1.4f).toInt(), (u * 1.1f).toInt(), (u * 1.4f).toInt(), (u * 1.1f).toInt())
            background = rowBg(false)
        }
        val iv = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(isz, isz).apply { marginEnd = (u * 1.4f).toInt() }
            scaleType = ImageView.ScaleType.FIT_CENTER
            if (icon != null) setImageDrawable(copyIcon(icon))
            else if (iconRes != 0) setImageResource(iconRes)
            else visibility = View.GONE
        }
        val tv = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            this.text = text
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, u * 2.3f)
        }
        val vv = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            this.text = value ?: ""
            setTextColor(0xCCFFFFFF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_PX, u * 2.1f)
        }
        root.addView(iv)
        root.addView(tv)
        root.addView(vv)
        val rv = RowViews(root, iv, vv)
        root.setOnFocusChangeListener { v, has -> v.background = rowBg(has) }
        root.setOnClickListener { onClick(rv) }
        list.addView(
            root,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { bottomMargin = (u * 0.4f).toInt() }
        )
        return rv
    }

    // ضغطة مطوّلة على تطبيق
    private fun appMenu(app: AppInfo) {
        glassDialog(app.label) { list, dlg ->
            addRow(list, R.drawable.ic_left, null, s("move_left"), null) { dlg.dismiss(); move(app, -1) }
            addRow(list, R.drawable.ic_right, null, s("move_right"), null) { dlg.dismiss(); move(app, 1) }
            addRow(list, R.drawable.ic_eyeoff, null, s("hide"), null) { dlg.dismiss(); hide(app) }
        }
    }

    // قائمة اختيار واحد
    private fun pick(
        title: String, labels: List<String>, values: IntArray, key: String, def: Int, after: () -> Unit
    ) {
        val cur = prefs.getInt(key, def)
        val sel = values.indexOf(cur).coerceAtLeast(0)
        glassDialog(title, sel) { list, dlg ->
            labels.forEachIndexed { i, label ->
                addRow(list, 0, null, label, if (values[i] == cur) "●" else null) {
                    prefs.edit().putInt(key, values[i]).apply()
                    dlg.dismiss()
                    after()
                    settingsMenu()
                }
            }
        }
    }

    private fun settingsMenu() {
        glassDialog(s("title_settings")) { list, dlg ->
            fun act(icon: Int, text: String, value: String?, close: Boolean = true, f: (RowViews) -> Unit) =
                addRow(list, icon, null, text, value) { rv -> if (close) dlg.dismiss(); f(rv) }

            act(R.drawable.ic_timer, s("interval"), curLabel("interval", 0, intervalValues, intervalLabels())) {
                pick(s("interval"), intervalLabels(), intervalValues, "interval", 0) { scheduleSkip() }
            }
            act(R.drawable.ic_video, s("fade"), onOff(prefs.getInt("fade", 1)), false) { rv ->
                prefs.edit().putInt("fade", if (fadeOn()) 0 else 1).apply()
                rv.value.text = onOff(prefs.getInt("fade", 1))
                if (!fadeOn()) fadeView.alpha = 0f
            }
            act(R.drawable.ic_bright, s("bright"), curLabel("bright", 100, brightValues, brightLabels())) {
                pick(s("bright"), brightLabels(), brightValues, "bright", 100) { applyDim() }
            }
            act(
                R.drawable.ic_music, s("music_mode"),
                if (prefs.getInt("musicmode", 0) == 0) s("auto") else s("manual"), false
            ) { rv ->
                val nv = if (prefs.getInt("musicmode", 0) == 0) 1 else 0
                prefs.edit().putInt("musicmode", nv).apply()
                rv.value.text = if (nv == 0) s("auto") else s("manual")
            }
            act(
                if (music != null) R.drawable.ic_pause else R.drawable.ic_play,
                if (music != null) s("music_stop") else s("music_play"), null
            ) { toggleMusicNow() }
            act(R.drawable.ic_ff, s("music_next"), null) { music?.seekToNextMediaItem() }
            act(R.drawable.ic_volume, s("music_vol"), curLabel("mvol", 40, volValues, volLabels())) {
                pick(s("music_vol"), volLabels(), volValues, "mvol", 40) {
                    music?.volume = prefs.getInt("mvol", 40) / 100f
                }
            }
            act(R.drawable.ic_eye, s("autohide"), curLabel("autohide", 0, hideValues, hideLabels())) {
                pick(s("autohide"), hideLabels(), hideValues, "autohide", 0) { scheduleHide() }
            }
            act(R.drawable.ic_calendar, s("clock"), curLabel("clock", 0, clockValues, clockLabels())) {
                pick(s("clock"), clockLabels(), clockValues, "clock", 0) { applyClock() }
            }
            act(R.drawable.ic_lang, s("lang"), curLabel("lang", 0, langValues, langLabels())) {
                pick(s("lang"), langLabels(), langValues, "lang", 0) { updateDate() }
            }
            act(R.drawable.ic_folder, s("perm_row"), if (hasFileAccess()) s("perm_ok") else s("perm_no")) {
                requestFileAccess()
            }
            act(R.drawable.ic_apps, s("apps"), null) { manageApps() }
            act(R.drawable.ic_reset, s("reset_order"), null) {
                prefs.edit().remove("order").apply()
                applyList()
            }
            act(R.drawable.ic_skip, s("skip_video"), null) { skipNow() }
            act(R.drawable.ic_save, s("export"), null) { exportSettings() }
            act(R.drawable.ic_load, s("import"), null) { importSettings() }
        }
    }

    private fun manageApps() {
        val hidden = hiddenSet()
        val checked = BooleanArray(allApps.size) { allApps[it].pkg !in hidden }
        glassDialog(s("visible_apps")) { list, dlg ->
            allApps.forEachIndexed { i, a ->
                addRow(list, 0, a.icon, a.label, if (checked[i]) "●" else "") { rv ->
                    checked[i] = !checked[i]
                    rv.value.text = if (checked[i]) "●" else ""
                }
            }
            addRow(list, R.drawable.ic_save, null, s("save"), null) {
                val h = HashSet<String>()
                allApps.forEachIndexed { i, a -> if (!checked[i]) h.add(a.pkg) }
                prefs.edit().putStringSet("hidden", h).apply()
                dlg.dismiss()
                applyList()
                recycler.scrollToPosition(absPos(0))
            }
            addRow(list, R.drawable.ic_close, null, s("cancel"), null) { dlg.dismiss() }
        }
    }

    // ---------------- صلاحية الوصول إلى الملفات ----------------

    private fun hasFileAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else if (Build.VERSION.SDK_INT >= 23)
            checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        else true

    private fun tryStart(i: Intent): Boolean = try {
        startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (_: Exception) { false }

    private fun requestFileAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            val pkg = Uri.parse("package:$packageName")
            if (tryStart(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkg))) return
            if (tryStart(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))) return
            if (tryStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg))) return
            Toast.makeText(this, s("perm_fail"), Toast.LENGTH_LONG).show()
        } else if (Build.VERSION.SDK_INT >= 23) {
            requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), 1)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // أعد قراءة الفيديوهات والموسيقى بعد منح الصلاحية
        stopPlayer(); stopMusic()
        startPlayer()
        if (prefs.getInt("musicmode", 0) == 0) startMusic()
    }

    private fun showPermDialog() {
        if (isFinishing || hasFileAccess()) return
        glassDialog(s("perm_title"), 1) { list, dlg ->
            list.addView(TextView(this).apply {
                text = s("perm_msg")
                setTextColor(0xCCFFFFFF.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_PX, u * 2.2f)
                setPadding((u * 1.4f).toInt(), 0, (u * 1.4f).toInt(), (u * 1.4f).toInt())
            })
            addRow(list, R.drawable.ic_folder, null, s("perm_grant"), null) { dlg.dismiss(); requestFileAccess() }
            addRow(list, R.drawable.ic_close, null, s("perm_later"), null) { dlg.dismiss() }
        }
    }

    // ---------------- تصدير/استيراد الإعدادات ----------------

    private fun settingsFile() =
        File(Environment.getExternalStorageDirectory(), "Aerial/launcher-settings.json")

    private fun exportSettings() {
        try {
            val o = JSONObject()
            for ((k, v) in prefs.all) {
                when (v) {
                    is Int -> o.put(k, v)
                    is Boolean -> o.put(k, v)
                    is String -> o.put(k, v)
                    is Set<*> -> o.put(k, JSONArray(v.toList()))
                }
            }
            val f = settingsFile()
            f.parentFile?.mkdirs()
            f.writeText(o.toString(2))
            Toast.makeText(this, s("exported") + f.absolutePath, Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, s("failed") + e.message, Toast.LENGTH_LONG).show()
        }
    }

    private fun importSettings() {
        try {
            val o = JSONObject(settingsFile().readText())
            val ed = prefs.edit()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                when (val v = o.get(k)) {
                    is Int -> ed.putInt(k, v)
                    is Boolean -> ed.putBoolean(k, v)
                    is String -> ed.putString(k, v)
                    is JSONArray -> {
                        val set = HashSet<String>()
                        for (i in 0 until v.length()) set.add(v.getString(i))
                        ed.putStringSet(k, set)
                    }
                }
            }
            ed.apply()
            applyClock(); applyDim(); updateDate(); applyList()
            recycler.scrollToPosition(absPos(0))
            stopMusic()
            if (prefs.getInt("musicmode", 0) == 0) startMusic()
            scheduleSkip(); scheduleHide()
            Toast.makeText(this, s("imported"), Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, s("failed") + e.message, Toast.LENGTH_LONG).show()
        }
    }

    // ---------------- الساعة وإخفاء الشريط ----------------

    private fun applyClock() {
        val mode = prefs.getInt("clock", 0)
        clockBox.visibility = if (mode == 2) View.GONE else View.VISIBLE
        val lp = topbar.layoutParams as FrameLayout.LayoutParams
        lp.gravity = Gravity.TOP or (if (mode == 1) Gravity.LEFT else Gravity.RIGHT)
        topbar.layoutParams = lp
    }

    private val hideRunnable = Runnable { hideRow() }

    private fun scheduleHide() {
        handler.removeCallbacks(hideRunnable)
        val sec = prefs.getInt("autohide", 0)
        if (sec > 0 && !rowHidden) handler.postDelayed(hideRunnable, sec * 1000L)
    }

    private fun hideRow() {
        if (rowHidden) return
        rowHidden = true
        recycler.animate().alpha(0f).setDuration(300).withEndAction {
            if (rowHidden) recycler.visibility = View.INVISIBLE
        }.start()
    }

    private fun showRow() {
        if (!rowHidden) return
        rowHidden = false
        recycler.visibility = View.VISIBLE
        recycler.animate().alpha(1f).setDuration(200).start()
        recycler.post { recycler.getChildAt(0)?.requestFocus() }
    }
}
