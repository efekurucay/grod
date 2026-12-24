package dev.grod.quick

import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.*
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.*
import android.view.WindowManager.LayoutParams
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import org.json.JSONArray
import java.util.concurrent.Executors

class Edge : Service() {
    private val ui by lazy { Ui(this) }
    private val wm by lazy { getSystemService(WindowManager::class.java) }
    private val keyboard by lazy { getSystemService(InputMethodManager::class.java) }
    private val clipboard by lazy { getSystemService(ClipboardManager::class.java) }
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val handle by lazy { FrameLayout(this) }
    private var panel: LinearLayout? = null
    private lateinit var input: EditText
    private lateinit var grid: GridView
    private lateinit var apps: TextView
    private lateinit var history: TextView
    private lateinit var empty: TextView
    private var entries = listOf<Entry>()
    private var icons = mapOf<String, Drawable>()
    private var matches = listOf<Entry>()
    private var clips = listOf<Clip>()
    private var showingClips = false
    private var editing: Clip? = null
    private var pendingKeyboard = false
    private var hovered: View? = null

    override fun onBind(intent: Intent?) = null

    private val changes = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) hide() else loadApps()
        }
    }

    private val shortcut = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (panel != null || getSystemService(KeyguardManager::class.java).isKeyguardLocked) return
            open()
            focusSearch()
        }
    }

    private fun loadApps() {
        worker.execute {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val images = mutableMapOf<String, Drawable>()
            val found = packageManager.queryIntentActivities(intent, 0).mapNotNull {
                val info = it.activityInfo
                if (!info.exported || info.packageName == packageName) return@mapNotNull null
                val id = ComponentName(info.packageName, info.name).flattenToString()
                images[id] = it.loadIcon(packageManager)
                Entry(id, it.loadLabel(packageManager).toString())
            }
            main.post {
                entries = found.map { it.copy(count = prefs.getInt(it.id, 0)) }
                icons = images
                if (panel != null && !showingClips) refresh()
            }
        }
    }

    private fun params(width: Int, height: Int, flags: Int) =
        LayoutParams(width, height, LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT)

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        val notifications = getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(NotificationChannel("edge", "Hızlı erişim", NotificationManager.IMPORTANCE_LOW))
        val setup = PendingIntent.getActivity(this, 0, Intent(this, Setup::class.java), PendingIntent.FLAG_IMMUTABLE)
        startForeground(1, Notification.Builder(this, "edge").setContentTitle("Grod Quick")
            .setContentText("Kenar çizgisi etkin • Ayarlar için dokun").setContentIntent(setup)
            .setSmallIcon(R.drawable.quick).setOngoing(true).build())
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val flags = if (Build.VERSION.SDK_INT >= 33) RECEIVER_EXPORTED else 0
        registerReceiver(shortcut, IntentFilter("dev.grod.OPEN_QUICK"), "dev.grod.permission.OPEN_QUICK", null, flags)
        // Only the adb shell and privileged diagnostics senders may invoke the device shortcut.
        registerReceiver(shortcut, IntentFilter("dev.grod.quick.SWIPE"), "android.permission.DUMP", null, flags)
        registerReceiver(changes, IntentFilter(Intent.ACTION_SCREEN_OFF))
        registerReceiver(changes, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        })
        loadApps()
        handle.addView(View(this).apply { background = ui.box(R.color.grod_accent, null, 4) },
            FrameLayout.LayoutParams(dp(4), dp(54), Gravity.RIGHT or Gravity.CENTER_VERTICAL))
        handle.contentDescription = "Grod Quick"
        handle.setOnClickListener { open(); focusSearch() }
        var x = 0f
        var y = 0f
        handle.setOnTouchListener { _, event ->
            val left = (x - event.rawX) / resources.displayMetrics.density
            val up = (y - event.rawY) / resources.displayMetrics.density
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    x = event.rawX
                    y = event.rawY
                    open()
                }
                MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                    val pos = IntArray(2)
                    grid.getLocationOnScreen(pos)
                    val index = grid.pointToPosition(event.rawX.toInt() - pos[0], event.rawY.toInt() - pos[1])
                    val hit = if (index == AdapterView.INVALID_POSITION) null else grid.getChildAt(index - grid.firstVisiblePosition)
                    val choice = gesture(left, up, hit != null && !showingClips)
                    if (event.actionMasked == MotionEvent.ACTION_UP && choice == Gesture.HISTORY) select(true)
                    val next = if (choice == Gesture.LAUNCH) hit else null
                    if (next !== hovered) {
                        hovered?.background = null
                        hovered = next
                        next?.background = ui.box(R.color.grod_muted, R.color.grod_ring, 6)
                        next?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    if (event.actionMasked == MotionEvent.ACTION_UP && !showingClips) {
                        if (next != null) next.performClick() else focusSearch()
                    }
                }
                MotionEvent.ACTION_CANCEL -> hide()
            }
            true
        }
        wm.addView(handle, params(dp(26), dp(94), LayoutParams.FLAG_NOT_FOCUSABLE).apply {
            gravity = Gravity.RIGHT or Gravity.BOTTOM
            this.y = dp(102)
        })
        if (Build.VERSION.SDK_INT >= 29) handle.systemGestureExclusionRects = listOf(Rect(0, 0, dp(26), dp(94)))
    }

    private fun open() {
        if (panel != null) return
        val root = object : LinearLayout(this) {
            override fun dispatchTouchEvent(event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    hide()
                    return true
                }
                return super.dispatchTouchEvent(event)
            }

            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    if (event.action == KeyEvent.ACTION_UP) hide()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }

            override fun onWindowFocusChanged(focused: Boolean) {
                super.onWindowFocusChanged(focused)
                if (focused && panel === this) {
                    if (showingClips) capture()
                    if (pendingKeyboard) focusSearch()
                }
            }
        }
        panel = root
        root.orientation = LinearLayout.VERTICAL
        root.background = ui.box(R.color.grod_background, R.color.grod_border, 20)
        root.setPadding(dp(8), dp(4), dp(8), dp(8))
        val row = LinearLayout(this)
        apps = tab("Uygulamalar", R.drawable.lucide_layout_grid) { select(false) }
        history = tab("Pano", R.drawable.clipboard) { select(true) }
        row.addView(apps, LinearLayout.LayoutParams(0, dp(48), 1.4f))
        row.addView(history, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(8) })
        val close = ui.iconButton(R.drawable.lucide_x, "Kapat") { hide() }
        grid = GridView(this).apply {
            isVerticalScrollBarEnabled = true
        }
        empty = ui.muted("").apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), 0, dp(16), 0)
        }
        root.addView(grid, -1, dp(152))
        root.addView(empty, -1, dp(152))
        grid.emptyView = empty
        input = ui.input("").apply {
            background = null
            textSize = 18f
            val mark = getDrawable(R.drawable.grod_mark)?.mutate()?.apply {
                setTint(ui.color(R.color.grod_muted_foreground))
                setBounds(0, 0, dp(24), dp(24))
            }
            setCompoundDrawables(mark, null, null, null)
            compoundDrawablePadding = dp(8)
            setPadding(dp(8), 0, 0, 0)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_GO or EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            setOnEditorActionListener { _, _, _ ->
                if (showingClips) grid.getChildAt(0)?.performClick() else matches.firstOrNull()?.let(::launch)
                true
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) = refresh()
            })
        }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(input, LinearLayout.LayoutParams(0, dp(56), 1f))
            addView(close, dp(48), dp(48))
        }
        root.addView(header, 0)
        val divider = View(this).apply { setBackgroundColor(ui.color(R.color.grod_border)) }
        root.addView(divider, 1, LinearLayout.LayoutParams(-1, 1).apply { bottomMargin = dp(12) })
        root.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        select(false)
        val width = minOf(dp(440), resources.displayMetrics.widthPixels - dp(24))
        wm.addView(root, params(width, -2, LayoutParams.FLAG_DIM_BEHIND or LayoutParams.FLAG_NOT_TOUCH_MODAL or
            LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or LayoutParams.FLAG_SECURE).apply {
            gravity = Gravity.CENTER
            dimAmount = 0.38f
            softInputMode = LayoutParams.SOFT_INPUT_ADJUST_RESIZE or LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
        })
    }

    private fun focusSearch() {
        input.requestFocus()
        pendingKeyboard = !input.hasWindowFocus()
        if (!pendingKeyboard) input.post {
            if (input.isAttachedToWindow) keyboard.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun hide() {
        val root = panel ?: return
        keyboard.hideSoftInputFromWindow(input.windowToken, 0)
        panel = null
        pendingKeyboard = false
        hovered = null
        wm.removeView(root)
    }

    private fun tab(title: String, icon: Int, click: () -> Unit) =
        ui.button(title, Ui.Kind.GHOST, click).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(8), 0)
            textSize = 14f
            val symbol = getDrawable(icon)?.mutate()?.apply { setBounds(0, 0, dp(18), dp(18)) }
            setCompoundDrawables(symbol, null, null, null)
            compoundDrawablePadding = dp(8)
        }

    private fun styleTab(tab: TextView, selected: Boolean) {
        tab.isSelected = selected
        val color = ui.color(if (selected) R.color.grod_foreground else R.color.grod_muted_foreground)
        tab.setTextColor(color)
        tab.compoundDrawables[0]?.setTint(if (selected) ui.color(R.color.grod_accent) else color)
        tab.background = if (selected) ui.box(R.color.grod_muted, R.color.grod_border, 10)
            else ui.box(R.color.grod_surface, null, 10)
    }

    private fun select(pano: Boolean) {
        showingClips = pano
        editing = null
        styleTab(apps, !pano)
        styleTab(history, pano)
        input.hint = if (pano) "Panoda ara" else "Uygulama ara"
        if (pano) {
            val data = JSONArray(prefs.getString("clips", "[]"))
            clips = List(data.length()) {
                val pair = data.getJSONArray(it)
                Clip(pair.getString(0), pair.getBoolean(1))
            }
            if (panel?.hasWindowFocus() == true) capture()
        }
        input.setText("")
    }

    private fun capture() {
        if (!prefs.getBoolean("capture", false)) return
        val data = clipboard.primaryClip ?: return
        val stamp = data.description.timestamp
        if (stamp > 0 && stamp == prefs.getLong("lastCopy", 0L)) return
        val text = data.getItemAt(0).text ?: return
        val sensitive = data.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true
        val updated = remember(clips, text.toString(), sensitive)
        if (updated != clips) save(updated)
        prefs.edit().putLong("lastCopy", stamp).apply()
    }

    private fun save(updated: List<Clip>) {
        clips = updated
        editing = null
        val data = JSONArray()
        for (item in clips) data.put(JSONArray().put(item.text).put(item.pinned))
        prefs.edit().putString("clips", data.toString()).apply()
        refresh()
    }

    private fun launch(entry: Entry) {
        val intent = Intent.makeMainActivity(ComponentName.unflattenFromString(entry.id)!!)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        hide()
        try {
            startActivity(intent)
        } catch (e: RuntimeException) {
            if (e !is ActivityNotFoundException && e !is SecurityException) throw e
            Toast.makeText(this, "Uygulama açılamadı", Toast.LENGTH_SHORT).show()
            loadApps()
            return
        }
        val count = entry.count + 1
        prefs.edit().putInt(entry.id, count).apply()
        entries = entries.map { if (it == entry) it.copy(count = count) else it }
    }

    private fun refresh() {
        val q = fold(input.text.toString())
        val list = showingClips || q.isNotEmpty()
        grid.numColumns = if (list) 1 else 4
        grid.verticalSpacing = dp(if (list) 4 else 8)
        val filtered = if (showingClips) clips.filter { q.isEmpty() || q in it.key } else emptyList()
        matches = if (showingClips) emptyList() else results(entries, q)
        empty.text = when {
            !showingClips || q.isNotBlank() -> "Sonuç yok"
            !prefs.getBoolean("capture", false) -> "Geçmiş kapalı. Grod Quick ayarlarından pano kaydını açabilirsin."
            else -> "Kayıt yok. Bir metin kopyalayıp Pano’yu tekrar aç."
        }
        val scrollTo = editing?.let { filtered.indexOf(it) } ?: 0
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = if (showingClips) filtered.size else matches.size
            override fun getItem(position: Int): Any = if (showingClips) filtered[position] else matches[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
                if (showingClips) return clipView(filtered[position])
                val entry = matches[position]
                return ui.text(entry.label, if (list) 16f else 12f, bold = list && position == 0).apply {
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    val icon = icons.getValue(entry.id)
                    if (list) {
                        height = dp(48)
                        gravity = Gravity.START or Gravity.CENTER_VERTICAL
                        setPadding(dp(12), 0, dp(12), 0)
                        icon.setBounds(0, 0, dp(28), dp(28))
                        setCompoundDrawables(icon, null, null, null)
                        compoundDrawablePadding = dp(12)
                        if (position == 0) background = ui.box(R.color.grod_muted, null, 6)
                    } else {
                        height = dp(72)
                        setPadding(dp(4), dp(4), dp(4), dp(8))
                        icon.setBounds(0, 0, dp(32), dp(32))
                        setCompoundDrawables(null, icon, null, null)
                        compoundDrawablePadding = dp(4)
                    }
                    setOnClickListener { launch(entry) }
                }
            }
        }
        if (scrollTo > 0) grid.setSelection(scrollTo)
    }

    private fun clipView(item: Clip): View {
        if (item == editing) return LinearLayout(this).apply {
            fun option(name: String, click: () -> Unit) = addView(ui.button(name, Ui.Kind.QUIET, click), LinearLayout.LayoutParams(0, -2, 1f))
            option(if (item.pinned) "Çöz" else "Sabitle") {
                save(clips.map { if (it == item) it.copy(pinned = !it.pinned) else it }.sortedByDescending { it.pinned })
            }
            option("Sil") { save(clips - item) }
            option("Vazgeç") { editing = null; refresh() }
        }
        return ui.text((if (item.pinned) "★  " else "") + item.text, 14f).apply {
            minHeight = dp(48)
            background = ui.box(R.color.grod_surface, null, 6)
            setPadding(dp(12), dp(4), dp(12), dp(4))
            setOnClickListener {
                clipboard.setPrimaryClip(ClipData.newPlainText("Quick", item.text))
                hide()
                if (Build.VERSION.SDK_INT < 33) Toast.makeText(this@Edge, "Kopyalandı", Toast.LENGTH_SHORT).show()
            }
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setOnLongClickListener { editing = item; refresh(); true }
        }
    }

    override fun onDestroy() {
        hide()
        if (handle.isAttachedToWindow) {
            unregisterReceiver(shortcut)
            unregisterReceiver(changes)
            wm.removeView(handle)
        }
        worker.shutdownNow()
        super.onDestroy()
    }
}
