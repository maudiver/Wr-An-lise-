package com.wr.overlay.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.wr.overlay.data.WrChinaSyncClient
import com.wr.overlay.engine.ItemIcon
import com.wr.overlay.engine.RecommendationEngine
import org.json.JSONObject

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var rootContainer: LinearLayout
    private lateinit var panel: LinearLayout
    private lateinit var champListContainer: LinearLayout
    private lateinit var resultContainer: LinearLayout
    private lateinit var statusText: TextView

    private lateinit var syncClient: WrChinaSyncClient
    private val snapshotUrl =
        "https://raw.githubusercontent.com/maudiver/Wr-An-lise-/main/app/src/main/assets/wrchina_snapshot.json"

    private val championsByLane = mutableMapOf<String, List<String>>()
    private val myAllies = mutableSetOf<String>()
    private val enemies = mutableSetOf<String>()
    private var myChampion: String = "Nami"
    private var currentTab = "ENEMY" // "ME", "ALLY", "ENEMY"
    private var currentLane = "Suporte"
    private var isExpanded = false
    private var activePatch = "7.3i"

    private lateinit var engine: RecommendationEngine

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(1, createNotification())

        // Carrega os JSONs locais primeiro (para funcionar offline)
        loadChampionsJson()
        val profilesRaw = readAssetOrNull("champion_profiles.json")
        val catalogRaw = readAssetOrNull("item_catalog.json")
        engine = RecommendationEngine(profilesRaw, catalogRaw)

        // Sincroniza com o GitHub em segundo plano
        syncClient = WrChinaSyncClient(this)
        syncClient.loadCached()?.let { applySnapshot(it) }
        syncClient.fetchAsync(snapshotUrl) { remoteSnapshot ->
            if (remoteSnapshot != null) {
                applySnapshot(remoteSnapshot)
            }
        }

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 180
        }

        rootContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Bolha REDONDA
        val bubble = TextView(this).apply {
            text = "WR"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            width = 132
            height = 132
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1D4ED8"))
                setStroke(4, Color.parseColor("#93C5FD"))
            }
        }

        panel = buildPanel()
        panel.visibility = View.GONE

        rootContainer.addView(bubble)
        rootContainer.addView(panel)

        bubble.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f
            private var moved = false

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) {
                            moved = true
                            params.x = initialX + dx
                            params.y = initialY + dy
                            windowManager.updateViewLayout(rootContainer, params)
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) {
                            isExpanded = !isExpanded
                            panel.visibility = if (isExpanded) View.VISIBLE else View.GONE
                        }
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(rootContainer, params)
    }

    private fun applySnapshot(json: JSONObject) {
        val lanesObj = json.optJSONObject("champions_by_lane") ?: return
        val updated = mutableMapOf<String, List<String>>()

        lanesObj.keys().forEach { lane ->
            val arr = lanesObj.optJSONArray(lane) ?: return@forEach
            updated[lane] = List(arr.length()) { idx -> arr.getString(idx) }
        }

        if (updated.isNotEmpty()) {
            championsByLane.clear()
            championsByLane.putAll(updated)
            activePatch = json.optString("patch", activePatch)
            if (::champListContainer.isInitialized) {
                renderChampionButtons()
            }
            if (::statusText.isInitialized) {
                updateStatus()
            }
        }
    }

    private fun buildPanel(): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 20)
            background = GradientDrawable().apply {
                cornerRadius = 24f
                setColor(Color.parseColor("#EB0F172A"))
                setStroke(2, Color.parseColor("#334155"))
            }
            layoutParams = LinearLayout.LayoutParams(780, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        statusText = TextView(this).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 11f
            setPadding(0, 0, 0, 8)
        }
        box.addView(statusText)

        // Abas do Draft
        val tabsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("ME" to "Eu", "ALLY" to "Aliados", "ENEMY" to "Inimigos").forEach { (key, label) ->
            val btn = Button(this).apply {
                text = label
                textSize = 10f
                setOnClickListener {
                    currentTab = key
                    renderChampionButtons()
                }
            }
            tabsRow.addView(btn, LinearLayout.LayoutParams(0, 96, 1f))
        }
        box.addView(tabsRow)

        // Filtros por rota
        val laneScroll = HorizontalScrollView(this)
        val lanesRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Baron", "Jungle", "Mid", "Duo", "Suporte").forEach { lane ->
            val btn = Button(this).apply {
                text = lane
                textSize = 10f
                setOnClickListener {
                    currentLane = lane
                    renderChampionButtons()
                }
            }
            lanesRow.addView(btn)
        }
        laneScroll.addView(lanesRow)
        box.addView(laneScroll)

        // Lista rolável de campeões
        val champScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 300)
        }
        champListContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        champScroll.addView(champListContainer)
        box.addView(champScroll)

        // Botões de ação
        val actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnGenerate = Button(this).apply {
            text = "Gerar Build"
            textSize = 11f
            setOnClickListener { renderBuildIcons() }
        }
        val btnClear = Button(this).apply {
            text = "Limpar"
            textSize = 11f
            setOnClickListener {
                myAllies.clear()
                enemies.clear()
                resultContainer.removeAllViews()
                updateStatus()
                renderChampionButtons()
            }
        }
        actionRow.addView(btnGenerate, LinearLayout.LayoutParams(0, 96, 2f))
        actionRow.addView(btnClear, LinearLayout.LayoutParams(0, 96, 1f))
        box.addView(actionRow)

        resultContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 0)
        }
        box.addView(resultContainer)

        updateStatus()
        renderChampionButtons()
        return box
    }

    private fun renderChampionButtons() {
        champListContainer.removeAllViews()
        val list = championsByLane[currentLane].orEmpty()
        list.chunked(3).forEach { rowChamps ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowChamps.forEach { champ ->
                val selected = when (currentTab) {
                    "ME" -> myChampion == champ
                    "ALLY" -> champ in myAllies
                    else -> champ in enemies
                }
                val btn = Button(this).apply {
                    text = if (selected) "✓ $champ" else champ
                    textSize = 9f
                    setOnClickListener {
                        when (currentTab) {
                            "ME" -> myChampion = champ
                            "ALLY" -> {
                                if (champ in myAllies) myAllies.remove(champ)
                                else if (myAllies.size < 4) myAllies.add(champ)
                            }
                            else -> {
                                if (champ in enemies) enemies.remove(champ)
                                else if (enemies.size < 5) enemies.add(champ)
                            }
                        }
                        updateStatus()
                        renderChampionButtons()
                    }
                }
                row.addView(btn, LinearLayout.LayoutParams(0, 88, 1f))
            }
            champListContainer.addView(row)
        }
    }

    private fun renderBuildIcons() {
        resultContainer.removeAllViews()
        val plan = engine.generateDraftPlan(myChampion, currentLane, myAllies, enemies)

        // Core
        val coreTitle = TextView(this).apply {
            text = "CORE (${plan.archetype})"
            setTextColor(Color.parseColor("#93C5FD"))
            textSize = 10f
        }
        resultContainer.addView(coreTitle)

        val coreRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 4, 0, 8)
        }
        plan.coreIcons.forEach { coreRow.addView(createItemIconView(it)) }
        resultContainer.addView(coreRow)

        // Situacionais
        if (plan.situationalIcons.isNotEmpty()) {
            val sitTitle = TextView(this).apply {
                text = "SITUACIONAIS"
                setTextColor(Color.parseColor("#FCD34D"))
                textSize = 10f
            }
            resultContainer.addView(sitTitle)

            val sitRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 4, 0, 8)
            }
            plan.situationalIcons.forEach { sitRow.addView(createItemIconView(it)) }
            resultContainer.addView(sitRow)
        }

        val info = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 10f
            text = buildString {
                appendLine("Evitar: ${plan.avoidItems.joinToString("; ")}")
                appendLine("Rota: ${plan.laneOrderNote}")
                append("Pré-obj: ${plan.preObjectiveNote}")
            }
        }
        resultContainer.addView(info)
    }

    private fun createItemIconView(item: ItemIcon): View {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(6, 0, 6, 0)
        }

        val resId = resources.getIdentifier(item.iconKey, "drawable", packageName)
        if (resId != 0) {
            val img = ImageView(this).apply {
                setImageResource(resId)
                layoutParams = LinearLayout.LayoutParams(84, 84)
            }
            wrapper.addView(img)
        } else {
            val badge = TextView(this).apply {
                text = item.shortLabel
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                width = 84
                height = 84
                background = GradientDrawable().apply {
                    cornerRadius = 14f
                    setColor(Color.parseColor(item.colorHex))
                }
            }
            wrapper.addView(badge)
        }

        val label = TextView(this).apply {
            text = item.name.take(9)
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 8f
            gravity = Gravity.CENTER
        }
        wrapper.addView(label)
        return wrapper
    }

    private fun updateStatus() {
        statusText.text = "Patch $activePatch | Eu: $myChampion | Aliados: ${myAllies.size}/4 | Inimigos: ${enemies.size}/5"
    }

    private fun loadChampionsJson() {
        val raw = readAssetOrNull("champions_by_lane.json") ?: return
        val json = JSONObject(raw)
        json.keys().forEach { lane ->
            val arr = json.getJSONArray(lane)
            championsByLane[lane] = List(arr.length()) { arr.getString(it) }
        }
    }

    private fun readAssetOrNull(fileName: String): String? {
        return try {
            assets.open(fileName).bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        }
    }

    private fun createNotification(): Notification {
        val channelId = "wr_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "WR Análise Overlay",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            return Notification.Builder(this, channelId)
                .setContentTitle("WR Análise ativo")
                .setContentText("Bolha redonda pronta para o Draft")
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .build()
        }
        @Suppress("DEPRECATION")
        return Notification.Builder(this)
            .setContentTitle("WR Análise ativo")
            .setContentText("Bolha redonda pronta para o Draft")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::rootContainer.isInitialized) {
            windowManager.removeView(rootContainer)
        }
    }
}
