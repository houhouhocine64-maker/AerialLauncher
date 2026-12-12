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
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class MainActivity : Activity() {

    // (اختياري) روابط mp4 مباشرة تُشغَّل مع الملفات المحلية
    private val videoUrls = listOf<String>(
        // "https://example.com/video1.mp4",
    )

    private class AppInfo(val pkg: String, val label: String, val icon: Drawable, val intent: Intent)
    private class Holder(val root: LinearLayout, val img: ImageView, val txt: TextView) :
        RecyclerView.ViewHolder(root)

    // خيارات الإعدادات
    private val intervalLabels = arrayOf("حتى نهاية الفيديو", "15 ثانية", "30 ثانية", "دقيقة واحدة", "دقيقتان", "5 دقائق", "10 دقائق")
    private val intervalValues = intArrayOf(0, 15, 30, 60, 120, 300, 600)
    private val hideLabels = arrayOf("معطّل", "5 ثوانٍ", "10 ثوانٍ", "30 ثانية", "دقيقة")
    private val hideValues = intArrayOf(0, 5, 10, 30, 60)
    private val clockLabels = arrayOf("يمين", "يسار", "إخفاء")
    private val clockValues = intArrayOf(0, 1, 2)

    private lateinit var playerView: PlayerView
    private lateinit var recycler: RecyclerView
    private lateinit var clock: View
    private lateinit var prefs: SharedPreferences
    private val handler = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var allApps: List<AppInfo> = emptyList()
    private var shown: List<AppInfo> = emptyList()
    private var rowHidden = false

    private val adapter = object : RecyclerView.Adapter<Holder>() {
        override fun getItemCount() = shown.size + 1   // +1 = زر الإعدادات

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val ctx = this@MainActivity
            val root = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = RecyclerView.LayoutParams(dp(140), ViewGroup.LayoutParams.WRAP_CONTENT)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                isFocusable = true
                isClickable = true
                alpha = 0.75f
                setOnFocusChangeListener { v, has ->
                    val s = if (has) 1.2f else 1f
                    v.animate().scaleX(s).scaleY(s).alpha(if (has) 1f else 0.75f)
                        .setDuration(120).start()
                }
            }
            val img = ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(120), dp(68))
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            val txt = TextView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(120), ViewGroup.LayoutParams.WRAP_CONTENT)
                setTextColor(Color.WHITE)
                textSize = 13f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
            }
            root.addView(img)
            root.addView(txt)
            return Holder(root, img, txt)
        }

        override fun onBindViewHolder(h: Holder, position: Int) {
            if (position == shown.size) {
                h.img.setImageDrawable(getDrawable(android.R.drawable.ic_menu_manage))
                h.img.setColorFilter(Color.WHITE)
                h.txt.text = "الإعدادات"
                h.root.setOnClickListener { settingsMenu() }
                h.root.setOnLongClickListener(null)
                return
            }
            val app = shown[position]
            h.img.clearColorFilter()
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

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // ---------------- دورة حياة النشاط ----------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        prefs = getSharedPreferences("launcher", MODE_PRIVATE)
        setContentView(R.layout.activity_main)
        playerView = findViewById(R.id.player)
        playerView.useController = false
        playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        clock = findViewById(R.id.clock)
        recycler = findViewById(R.id.apps)
        recycler.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        recycler.adapter = adapter
        applyClock()
    }

    override fun onStart() {
        super.onStart()
        rowHidden = false
        recycler.visibility = View.VISIBLE
        recycler.alpha = 1f
        startPlayer()
        reloadApps()
        scheduleHide()
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        registerReceiver(pkgReceiver, f)
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacksAndMessages(null)
        unregisterReceiver(pkgReceiver)
        stopPlayer()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() { /* الشاشة الرئيسية: تجاهل زر الرجوع */ }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (e.action == KeyEvent.ACTION_DOWN) {
            if (e.keyCode == KeyEvent.KEYCODE_MENU) { settingsMenu(); return true }
            if (rowHidden) { showRow(); scheduleHide(); return true }
        }
        scheduleHide()
        return super.dispatchKeyEvent(e)
    }

    // ---------------- الفيديو ----------------

    private fun videoItems(): List<MediaItem> {
        val ext = setOf("mp4", "mov", "mkv", "webm")
        val ext_dirs = getExternalFilesDirs(null).filterNotNull()
        // 1) مجلد التطبيق الخاص: .../Android/data/<pkg>/files/aerial
        val appDirs = ext_dirs.map { File(it, "aerial") } + File(filesDir, "aerial")
        appDirs.forEach { it.mkdirs() }
        // 2) مجلد Aerial في جذر كل وحدة تخزين (الداخلي + USB): /storage/XXXX/Aerial
        val rootDirs = ext_dirs.mapNotNull {
            val r = it.absolutePath.substringBefore("/Android/", "")
            if (r.isEmpty()) null else File(r, "Aerial")
        }
        val files = (appDirs + rootDirs).flatMap { d ->
            d.listFiles { f -> f.extension.lowercase() in ext }?.toList() ?: emptyList()
        }.distinctBy { it.absolutePath }
        val local = files.map { MediaItem.fromUri(Uri.fromFile(it)) }
        return (local + videoUrls.map { MediaItem.fromUri(it) }).shuffled()
    }

    private var errorCount = 0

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
            "إخفاء الشريط تلقائياً: " + cur("autohide", 0, hideLabels, hideValues),
            "الساعة: " + cur("clock", 0, clockLabels, clockValues),
            "إدارة التطبيقات (إظهار/إخفاء)",
            "إعادة الترتيب الافتراضي للتطبيقات",
            "تخطي الفيديو الحالي",
            "إغلاق"
        )
        AlertDialog.Builder(this).setTitle("إعدادات اللانشر").setItems(items) { _, w ->
            when (w) {
                0 -> pick("مدة تغيير الخلفية", intervalLabels, intervalValues, "interval") { scheduleSkip() }
                1 -> pick("إخفاء الشريط تلقائياً", hideLabels, hideValues, "autohide") { scheduleHide() }
                2 -> pick("الساعة", clockLabels, clockValues, "clock") { applyClock() }
                3 -> manageApps()
                4 -> { prefs.edit().remove("order").apply(); applyList() }
                5 -> { player?.seekToNextMediaItem(); scheduleSkip() }
            }
        }.show()
    }

    private fun pick(
        title: String, labels: Array<String>, values: IntArray, key: String, after: () -> Unit
    ) {
        val curIdx = values.indexOf(prefs.getInt(key, 0)).coerceAtLeast(0)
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

    // ---------------- الساعة وإخفاء الشريط ----------------

    private fun applyClock() {
        val mode = prefs.getInt("clock", 0)
        if (mode == 2) {
            clock.visibility = View.GONE
            return
        }
        clock.visibility = View.VISIBLE
        val lp = clock.layoutParams as FrameLayout.LayoutParams
        lp.gravity = Gravity.TOP or (if (mode == 1) Gravity.LEFT else Gravity.RIGHT)
        clock.layoutParams = lp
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
