package com.natal.tv

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar

class MainActivity : Activity() {

    private data class StoreApp(val name: String, val packageName: String)

    // Lista editável: troque/adicione apps com o nome e o ID do pacote da Play Store.
    // (O Google Play não tem API pública para listar a loja inteira.)
    private val storeApps = listOf(
        StoreApp("YouTube", "com.google.android.youtube.tv"),
        StoreApp("Netflix", "com.netflix.ninja"),
        StoreApp("Disney+", "com.disney.disneyplus"),
        StoreApp("Prime Video", "com.amazon.amazonvideo.livingroom"),
        StoreApp("Spotify", "com.spotify.tv.android"),
        StoreApp("Pluto TV", "tv.pluto.android"),
        StoreApp("Plex", "com.plexapp.android"),
        StoreApp("Kodi", "org.xbmc.kodi"),
        StoreApp("VLC", "org.videolan.vlc"),
    )

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            updateCountdown()
            handler.postDelayed(this, 1000)
        }
    }

    private lateinit var label: TextView
    private lateinit var number: TextView
    private lateinit var sub: TextView
    private lateinit var time: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        label = findViewById(R.id.countdownLabel)
        number = findViewById(R.id.countdownNumber)
        sub = findViewById(R.id.countdownSub)
        time = findViewById(R.id.countdownTime)

        val list = findViewById<RecyclerView>(R.id.storeApps)
        list.layoutManager = GridLayoutManager(this, 3)
        list.adapter = AppAdapter(storeApps) { openInStore(it.packageName) }

        findViewById<Button>(R.id.openStore).setOnClickListener { openPlayStore() }
        findViewById<Button>(R.id.installPlugin).setOnClickListener { pickApk() }
        findViewById<Button>(R.id.openStore).requestFocus()
    }

    override fun onResume() {
        super.onResume()
        handler.post(tick)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
    }

    // ---------- Contagem regressiva ----------

    private fun updateCountdown() {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)

        val today = startOfDay(now)
        var christmas = startOfDay(Calendar.getInstance().apply { set(year, Calendar.DECEMBER, 25) })

        if (today.timeInMillis == christmas.timeInMillis) {
            label.text = ""
            number.text = "🎄"
            sub.text = "Feliz Natal!"
            time.text = ""
            return
        }
        if (today.after(christmas)) {
            christmas = startOfDay(Calendar.getInstance().apply { set(year + 1, Calendar.DECEMBER, 25) })
        }

        val days = Math.round((christmas.timeInMillis - today.timeInMillis) / 86_400_000.0).toInt()
        label.text = "Faltam"
        number.text = days.toString()
        sub.text = if (days == 1) "dia para o Natal 🎅" else "dias para o Natal 🎅"

        val msLeft = christmas.timeInMillis - now.timeInMillis
        val h = (msLeft / 3_600_000) % 24
        val m = (msLeft / 60_000) % 60
        val s = (msLeft / 1000) % 60
        time.text = String.format("%d dias, %02d:%02d:%02d", msLeft / 86_400_000, h, m, s)
    }

    private fun startOfDay(c: Calendar): Calendar = (c.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    // ---------- Play Store ----------

    private fun openPlayStore() {
        val pm = packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage("com.android.vending")
            ?: pm.getLaunchIntentForPackage("com.android.vending")
        if (intent != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, R.string.no_store, Toast.LENGTH_LONG).show()
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store")))
        }
    }

    private fun openInStore(pkg: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))
        } catch (e: ActivityNotFoundException) {
            try {
                startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                )
            } catch (e2: ActivityNotFoundException) {
                Toast.makeText(this, R.string.no_store, Toast.LENGTH_LONG).show()
            }
        }
    }

    // ---------- Plugins (instalação de APK) ----------

    private fun pickApk() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        try {
            startActivityForResult(intent, REQ_PICK_APK)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_picker, Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK_APK && resultCode == RESULT_OK) {
            data?.data?.let { installApk(it) }
        }
    }

    private fun installApk(uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            Toast.makeText(this, R.string.allow_unknown, Toast.LENGTH_LONG).show()
            startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
            )
            return
        }
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(install)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Não foi possível abrir o instalador de pacotes.", Toast.LENGTH_LONG).show()
        }
    }

    // ---------- Adapter ----------

    private class AppAdapter(
        private val items: List<StoreApp>,
        private val onClick: (StoreApp) -> Unit,
    ) : RecyclerView.Adapter<AppAdapter.VH>() {

        class VH(val tv: TextView) : RecyclerView.ViewHolder(tv)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false) as TextView)

        override fun onBindViewHolder(holder: VH, position: Int) {
            val app = items[position]
            holder.tv.text = app.name
            holder.tv.setOnClickListener { onClick(app) }
        }

        override fun getItemCount() = items.size
    }

    companion object {
        private const val REQ_PICK_APK = 1001
    }
}
