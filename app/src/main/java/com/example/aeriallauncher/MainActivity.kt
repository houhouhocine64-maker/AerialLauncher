package com.example.aeriallauncher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.media3.common.MediaItem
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

    private class AppInfo(val label: String, val icon: Drawable, val intent: Intent)
    private class Holder(val root: LinearLayout, val img: ImageView, val txt: TextView) :
        RecyclerView.ViewHolder(root)

    private lateinit var playerView: PlayerView
    private lateinit var recycler: RecyclerView
    private var player: ExoPlayer? = null
    private var apps: List<AppInfo> = emptyList()

    private val adapter = object : RecyclerView.Adapter<Holder>() {
        override fun getItemCount() = apps.size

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
            val app = apps[position]
            h.img.setImageDrawable(app.icon)
            h.txt.text = app.label
            h.root.setOnClickListener {
                try { startActivity(app.intent) } catch (_: Exception) { }
            }
        }
    }

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) = reloadApps()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_main)
        playerView = findViewById(R.id.player)
        playerView.useController = false
        playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        recycler = findViewById(R.id.apps)
        recycler.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        recycler.adapter = adapter
    }

    override fun onStart() {
        super.onStart()
        startPlayer()
        reloadApps()
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        registerReceiver(pkgReceiver, f)
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(pkgReceiver)
        stopPlayer()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() { /* الشاشة الرئيسية: تجاهل زر الرجوع */ }

    private fun videoItems(): List<MediaItem> {
        val base = getExternalFilesDir(null) ?: filesDir
        val dir = File(base, "aerial").apply { mkdirs() }
        val ext = setOf("mp4", "mov", "mkv", "webm")
        val local = dir.listFiles { f -> f.extension.lowercase() in ext }
            ?.map { MediaItem.fromUri(Uri.fromFile(it)) } ?: emptyList()
        return (local + videoUrls.map { MediaItem.fromUri(it) }).shuffled()
    }

    private fun startPlayer() {
        val items = videoItems()
        if (items.isEmpty()) return
        val p = ExoPlayer.Builder(this).build()
        // حد أقصى 1080p ليناسب الأجهزة الضعيفة
        p.trackSelectionParameters =
            p.trackSelectionParameters.buildUpon().setMaxVideoSize(1920, 1080).build()
        p.volume = 0f
        p.repeatMode = Player.REPEAT_MODE_ALL
        p.setMediaItems(items)
        p.prepare()
        p.playWhenReady = true
        playerView.player = p
        player = p
    }

    private fun stopPlayer() {
        playerView.player = null
        player?.release()
        player = null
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
                out.add(AppInfo(ri.loadLabel(pm).toString(), ri.loadIcon(pm), i))
            }
        }
        apps = out.sortedBy { it.label.lowercase() }
        adapter.notifyDataSetChanged()
        recycler.post { recycler.getChildAt(0)?.requestFocus() }
    }
}
