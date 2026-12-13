package com.example.aeriallauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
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

    // ---------- خيارات الإعدادات ----------
    private val intervalLabels = arrayOf("حتى نهاية الفيديو", "15 ثانية", "30 ثانية", "دقيقة واحدة", "دقيقتان", "5 دقائق", "10 دقائق")
    private val intervalValues = intArrayOf(0, 15, 30, 60, 120, 300, 600)
    private val brightLabels = arrayOf("100%", "80%", "60%", "40%", "25%")
    private val brightValues = intArrayOf(100, 80, 60, 40, 25)
    private val musicLabels = arrayOf("تشغيل", "إيقاف")
    private val musicValues = intArrayOf(1, 0)
    private val volLabels = arrayOf("10%", "25%", "40%", "60%", "80%")
    private val volValues = intArrayOf(10, 25, 40, 60, 80)
    private val hideLabels = arrayOf("معطّل", "5 ثوانٍ", "10 ثوانٍ", "30 ثانية", "دقيقة")
    private val hideValues = intArrayOf(0, 5, 10, 30, 60)
    private val clockLabels = arrayOf("يمين", "يسار", "إخفاء الساعة والتاريخ")
    private val clockValues = intArrayOf(0, 1, 2)

    private val videoExt = setOf("mp4", "mov", "mkv", "webm")
    private val audioExt = setOf("mp3", "m4a", "aac", "ogg", "opus", "flac", "wav")

    // ---------- عناصر الواجهة ----------
    private lateinit var playerView: PlayerView
    private lateinit var recycler: RecyclerView
    private lateinit var dim: View
    private lateinit var topbar: LinearLayout
    private lateinit var wifi: ImageView
    private lateinit var gear: ImageView
    private lateinit var clockBox: View
    private lateinit var clock: TextClock
    private lateinit var dateView: TextClock
    private lateinit var prefs: SharedPreferences
    private val handler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var music: ExoPlayer? = null
    private var allApps: List<AppInfo> = emptyList()
    private var shown: List<AppInfo> = emptyList()
    private var rowHidden = false

    // 1% من ارتفاع الشاشة بالبكسل: كل الأحجام والمسافات نسبية له
    private var u = 10f
    private val iconPx get() = (u * 9.5f).toInt()
    private val gapPx get() = (u * 2.2f).toInt()
    private val labelW get() = (iconPx * 1.45f).toInt()

    private fun glass(focused: Boolean) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(if (focused) 0x55FFFFFF else 0x2EFFFFFF)
        setStroke(maxOf(2, (u * 0.25f).toInt()), if (focused) 0xCCFFFFFF.toInt() else 0x55FFFFFF)
    }

    private val adapter = object : RecyclerView.Adapter<Holder>() {
        override fun getItemCount() = shown.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val ctx = this@MainActivity
            val root = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = RecyclerView.LayoutParams(labelW, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { setMargins(gapPx / 2, 0, gapPx / 2, 0) }
                isFocusable = true
                isClickable = true
                alpha = 0.9f
            }
            val img = ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
                scaleType = ImageView.ScaleType.FIT_CENTER
                val p = (iconPx * 0.2f).toInt()
                setPadding(p, p, p, p)
                background = glass(false)
            }
            val txt = TextView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(labelW, ViewGroup.LayoutParams.WRAP_CONTENT)
                    .apply { topMargin = (u * 1.0f).toInt() }
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, u * 2.2f)
                setShadowLayer(8f, 0f, 2f, 0xAA000000.toInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
            }
            root.setOnFocusChangeListener { v, has ->
                val s = if (has) 1.15f else 1f
                v.animate().scaleX(s).scaleY(s).alpha(if (has) 1f else 0.9f).setDuration(120).start()
                img.background = glass(has)
            }
            root.addView(img)
            root.addView(txt)
            return Holder(root, img, txt)
        }

        override fun onBindViewHolder(h: Holder, position: Int) {
            val app = shown[position]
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

        playerView = findViewById(R.id.player)
        playerView.useController = false
        playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        dim = findViewById(R.id.dim)
        topbar = findViewById(R.id.topbar)
        wifi = findViewById(R.id.wifi)
        gear = findViewById(R.id.gear)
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

    private fun setupTopIcons() {
        wifi.setImageResource(R.drawable.ic_wifi)
        gear.setImageResource(R.drawable.ic_gear)
        if (gear.drawable == null) gear.setImageResource(android.R.drawable.ic_menu_manage)
        gear.setOnClickListener { settingsMenu() }
        gear.setOnFocusChangeListener { v, has ->
            val s = if (has) 1.35f else 1f
            v.animate().scaleX(s).scaleY(s).alpha(if (has) 1f else 0.85f).setDuration(120).start()
        }
    }

    override fun onStart() {
        super.onStart()
        rowHidden = false
        recycler.visibility = View.VISIBLE
        recycler.alpha = 1f
        applyDateFormat()
        applyClock()
        applyDim()
        startPlayer()
        startMusic()
        reloadApps()
        scheduleHide()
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
            // التنقل بين الشريط (أسفل) وأيقونة الإعدادات (أعلى)
            if (e.keyCode == KeyEvent.KEYCODE_DPAD_UP && recycler.hasFocus()) {
                gear.requestFocus(); scheduleHide(); return true
            }
            if (e.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && gear.isFocused) {
                recycler.getChildAt(0)?.requestFocus(); scheduleHide(); return true
            }
        }
        scheduleHide()
        return super.dispatchKeyEvent(e)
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

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = scheduleSkip()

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
    private var errorCount = 0

    private val skipRunnable = Runnable {
        player?.seekToNextMediaItem()
        scheduleSkip()
    }

    private fun scheduleSkip() {
        handler.removeCallbacks(skipRunnable)
        val s = prefs.getInt("interval", 0)
        if (s > 0 && player != null) handler.postDelayed(skipRunnable, s * 1000L)
    }

    private fun startPlayer() {
        val items = videoItems()
        if (items.isEmpty()) {
            Toast.makeText(this, "لا توجد فيديوهات (مجلد Aerial)", Toast.LENGTH_LONG).show()
            return
        }
        errorCount = 0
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
    }

    private fun stopPlayer() {
        playerView.player = null
        player?.removeListener(playerListener)
        player?.release()
        player = null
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

    // الموسيقى: ملفات صوت داخل Aerial/Music (أو Aerial نفسه)
    private fun startMusic() {
        if (prefs.getInt("music", 1) == 0) return
        val dirs = mediaDirs().flatMap { listOf(it, File(it, "Music")) }
        val items = filesIn(dirs, audioExt).map { MediaItem.fromUri(Uri.fromFile(it)) }.shuffled()
        if (items.isEmpty()) return
        musicErrors = 0
        val m = ExoPlayer.Builder(this).build()
        m.repeatMode = Player.REPEAT_MODE_ALL
        m.volume = prefs.getInt("mvol", 40) / 100f
        m.addListener(musicListener)
        m.setMediaItems(items)
        m.prepare()
        m.playWhenReady = true
        music = m
    }

    private fun stopMusic() {
        music?.removeListener(musicListener)
        music?.release()
        music = null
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
        recycler.post { if (!rowHidden) recycler.getChildAt(0)?.requestFocus() }
    }

    // ترتيب (المحفوظ ثم الأبجدي) + إخفاء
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
        adapter.notifyDataSetChanged()
    }

    private fun focusPosition(pos: Int) {
        recycler.scrollToPosition(pos)
        recycler.postDelayed({
            recycler.findViewHolderForAdapterPosition(pos)?.itemView?.requestFocus()
        }, 120)
    }

    private fun move(app: AppInfo, delta: Int) {
        val list = shown.toMutableList()
        val i = list.indexOf(app)
        val j = i + delta
        if (i < 0 || j < 0 || j >= list.size) return
        java.util.Collections.swap(list, i, j)
        saveOrder(list + allApps.filter { it !in list })
        applyList()
        focusPosition(j)
    }

    private fun hide(app: AppInfo) {
        val pos = shown.indexOf(app)
        val h = hiddenSet()
        h.add(app.pkg)
        prefs.edit().putStringSet("hidden", h).apply()
        applyList()
        focusPosition((minOf(pos, shown.size - 1)).coerceAtLeast(0))
    }

    // ---------------- القوائم ----------------

    // ضغطة مطوّلة على تطبيق
    private fun appMenu(app: AppInfo) {
        val items = arrayOf("نقل لليسار", "نقل لليمين", "إخفاء", "إلغاء")
        AlertDialog.Builder(this).setTitle(app.label).setItems(items) { _, which ->
            when (which) {
                0 -> move(app, -1)
                1 -> move(app, 1)
                2 -> hide(app)
            }
        }.show()
    }

    private fun cur(key: String, def: Int, labels: Array<String>, values: IntArray): String =
        labels[values.indexOf(prefs.getInt(key, def)).coerceAtLeast(0)]

    private fun settingsMenu() {
        val items = arrayOf(
            "مدة تغيير الخلفية: " + cur("interval", 0, intervalLabels, intervalValues),
            "سطوع الخلفية: " + cur("bright", 100, brightLabels, brightValues),
            "الموسيقى: " + cur("music", 1, musicLabels, musicValues),
            "مستوى صوت الموسيقى: " + cur("mvol", 40, volLabels, volValues),
            "إخفاء الشريط تلقائياً: " + cur("autohide", 0, hideLabels, hideValues),
            "الساعة والتاريخ: " + cur("clock", 0, clockLabels, clockValues),
            "إدارة التطبيقات (إظهار/إخفاء)",
            "إعادة الترتيب الافتراضي للتطبيقات",
            "تخطي الفيديو الحالي",
            "الأغنية التالية",
            "إغلاق"
        )
        AlertDialog.Builder(this).setTitle("إعدادات اللانشر").setItems(items) { _, w ->
            when (w) {
                0 -> pick("مدة تغيير الخلفية", intervalLabels, intervalValues, "interval", 0) { scheduleSkip() }
                1 -> pick("سطوع الخلفية", brightLabels, brightValues, "bright", 100) { applyDim() }
                2 -> pick("الموسيقى", musicLabels, musicValues, "music", 1) { stopMusic(); startMusic() }
                3 -> pick("مستوى صوت الموسيقى", volLabels, volValues, "mvol", 40) {
                    music?.volume = prefs.getInt("mvol", 40) / 100f
                }
                4 -> pick("إخفاء الشريط تلقائياً", hideLabels, hideValues, "autohide", 0) { scheduleHide() }
                5 -> pick("الساعة والتاريخ", clockLabels, clockValues, "clock", 0) { applyClock() }
                6 -> manageApps()
                7 -> { prefs.edit().remove("order").apply(); applyList() }
                8 -> { player?.seekToNextMediaItem(); scheduleSkip() }
                9 -> music?.seekToNextMediaItem()
            }
        }.show()
    }

    private fun pick(
        title: String, labels: Array<String>, values: IntArray, key: String, def: Int, after: () -> Unit
    ) {
        val curIdx = values.indexOf(prefs.getInt(key, def)).coerceAtLeast(0)
        AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(labels, curIdx) { d, which ->
            prefs.edit().putInt(key, values[which]).apply()
            d.dismiss()
            after()
        }.show()
    }

    private fun manageApps() {
        val hidden = hiddenSet()
        val names = allApps.map { it.label }.toTypedArray()
        val checked = BooleanArray(allApps.size) { allApps[it].pkg !in hidden }
        AlertDialog.Builder(this).setTitle("التطبيقات الظاهرة")
            .setMultiChoiceItems(names, checked) { _, which, isChecked -> checked[which] = isChecked }
            .setPositiveButton("حفظ") { _, _ ->
                val h = HashSet<String>()
                allApps.forEachIndexed { i, a -> if (!checked[i]) h.add(a.pkg) }
                prefs.edit().putStringSet("hidden", h).apply()
                applyList()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    // ---------------- الساعة والتاريخ وإخفاء الشريط ----------------

    // التاريخ حسب لغة النظام (اليوم + الرقم + الشهر)
    private fun applyDateFormat() {
        val pat = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEdMMMM")
        dateView.format12Hour = pat
        dateView.format24Hour = pat
    }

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
        val s = prefs.getInt("autohide", 0)
        if (s > 0 && !rowHidden) handler.postDelayed(hideRunnable, s * 1000L)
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
