package com.example.blockada

import android.Manifest
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var store: RuleStore
    private lateinit var content: LinearLayout
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { render() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = RuleStore(this)

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp, 24.dp, 20.dp, 24.dp)
        }
        setContentView(ScrollView(this).apply { addView(content) })
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        content.removeAllViews()
        content.addView(text("Blockada", 30f, true))
        content.addView(text("Lokale Selbstkontrolle fuer Apps. Keine Cloud, kein Account, keine Telemetrie.", 15f))

        section("Berechtigungen")
        permissionRow(
            label = "Accessibility Service",
            granted = isAccessibilityEnabled(),
            action = {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        )
        permissionRow(
            label = "Overlay",
            granted = Settings.canDrawOverlays(this),
            action = {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionRow(
                label = "Notification",
                granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
                action = { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
            )
        }

        section("Monitoring")
        content.addView(Button(this).apply {
            text = if (store.isMonitoringEnabled()) "Monitoring stoppen" else "Monitoring starten"
            setAllCaps(false)
            setOnClickListener {
                if (store.isMonitoringEnabled()) stopMonitoring() else startMonitoring()
                render()
            }
        })
        content.addView(text("Ohne gestartetes Monitoring werden Ziel-Apps nicht unterbrochen.", 13f))

        section("Regeln")
        content.addView(Button(this).apply {
            text = "Ziel-App auswaehlen"
            setAllCaps(false)
            setOnClickListener { chooseApp() }
        })

        val rules = store.getRules()
        if (rules.isEmpty()) {
            content.addView(text("Noch keine Regeln. Fuege zuerst Instagram, YouTube, Browser oder eine andere App hinzu.", 15f))
        } else {
            rules.forEach { rule -> ruleRow(rule) }
        }
    }

    private fun permissionRow(label: String, granted: Boolean, action: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 6.dp, 0, 6.dp)
        }
        row.addView(text("$label: ${if (granted) "aktiv" else "fehlt"}", 15f), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(Button(this).apply {
            text = "Öffnen"
            setAllCaps(false)
            setOnClickListener { action() }
        })
        content.addView(row)
    }

    private fun ruleRow(rule: AppRule) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14.dp, 14.dp, 14.dp, 14.dp)
            setBackgroundColor(0xFFF2F2F2.toInt())
        }
        box.addView(text(rule.label, 19f, true))
        box.addView(text(rule.packageName, 12f))
        val summary = buildString {
            if (rule.blockEnabled) append("Block ${rule.blockWindowLabel()} · ")
            if (rule.interruptEnabled) append("${rule.waitSeconds}s warten · 1/3/5/10 min Hold-Auswahl · ")
            append("${rule.dailyLimitMinutes} min/Tag · ${rule.maxSessionsPerDay} Sessions/Tag")
        }
        box.addView(text(summary, 14f))

        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(Button(this).apply {
            text = "Bearbeiten"
            setAllCaps(false)
            setOnClickListener { editRule(rule) }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        buttons.addView(Button(this).apply {
            text = "Löschen"
            setAllCaps(false)
            setOnClickListener { confirmDelete(rule) }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(buttons)
        content.addView(box, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 10.dp
        })
    }

    private fun chooseApp() {
        val apps = loadLauncherApps()
        if (apps.isEmpty()) {
            Toast.makeText(this, "Keine Launcher-Apps gefunden.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Ziel-App")
            .setItems(apps.map { it.label }.toTypedArray()) { _, which ->
                editRule(AppRule(packageName = apps[which].packageName, label = apps[which].label))
            }
            .show()
    }

    private fun editRule(existing: AppRule) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24.dp, 8.dp, 24.dp, 0)
        }
        val block = CheckBox(this).apply {
            text = "Block-Regel aktiv"
            isChecked = existing.blockEnabled
        }
        val interrupt = CheckBox(this).apply {
            text = "Reibungs-Regel aktiv"
            isChecked = existing.interruptEnabled
        }
        val start = edit(existing.blockStartMinute.toClockText(), "Block Start HH:MM")
        val end = edit(existing.blockEndMinute.toClockText(), "Block Ende HH:MM")
        val wait = edit(existing.waitSeconds.toString(), "Wartezeit Sekunden")
        val daily = edit(existing.dailyLimitMinutes.toString(), "Tageslimit Minuten")
        val sessions = edit(existing.maxSessionsPerDay.toString(), "Max Sessions pro Tag")
        val behavior = spinner(BlockBehavior.entries.map { it.name }, existing.blockBehavior.ordinal)
        val override = spinner(OverrideLevel.entries.map { it.name }, existing.overrideLevel.ordinal)

        root.addView(block)
        addField(root, "Sperre beginnt", "Uhrzeit im Format HH:MM, ab der die App blockiert wird.", start)
        addField(root, "Sperre endet", "Uhrzeit im Format HH:MM, ab der die App wieder bewertet wird.", end)
        root.addView(interrupt)
        addField(root, "Wartezeit", "Sekunden, die du vor jeder neuen Session warten musst.", wait)
        addField(root, "Tageslimit", "Maximale erlaubte Nutzungszeit pro Tag in Minuten. 0 deaktiviert das Limit.", daily)
        addField(root, "Session-Anzahl", "Maximale Anzahl freigegebener Sessions pro Tag. 0 deaktiviert das Limit.", sessions)
        root.addView(text("Block-Verhalten", 13f))
        root.addView(behavior)
        root.addView(text("Override", 13f))
        root.addView(override)

        AlertDialog.Builder(this)
            .setTitle(existing.label)
            .setView(root)
            .setNegativeButton("Abbrechen", null)
            .setPositiveButton("Speichern") { _, _ ->
                val rule = existing.copy(
                    blockEnabled = block.isChecked,
                    interruptEnabled = interrupt.isChecked,
                    blockStartMinute = parseClock(start.text.toString(), existing.blockStartMinute),
                    blockEndMinute = parseClock(end.text.toString(), existing.blockEndMinute),
                    waitSeconds = wait.text.toString().toIntOrNull()?.coerceIn(1, 300) ?: existing.waitSeconds,
                    dailyLimitMinutes = daily.text.toString().toIntOrNull()?.coerceIn(0, 1440) ?: existing.dailyLimitMinutes,
                    maxSessionsPerDay = sessions.text.toString().toIntOrNull()?.coerceIn(0, 99) ?: existing.maxSessionsPerDay,
                    blockBehavior = BlockBehavior.entries[behavior.selectedItemPosition],
                    overrideLevel = OverrideLevel.entries[override.selectedItemPosition]
                )
                store.upsertRule(rule)
                render()
            }
            .show()
    }

    private fun addField(root: LinearLayout, label: String, description: String, field: EditText) {
        root.addView(text(label, 14f, true), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 10.dp
        })
        root.addView(text(description, 12f))
        root.addView(field)
    }

    private fun confirmDelete(rule: AppRule) {
        AlertDialog.Builder(this)
            .setTitle("${rule.label} löschen?")
            .setMessage("Die App wird danach nicht mehr kontrolliert, solange keine andere passende Regel existiert.")
            .setNegativeButton("Abbrechen", null)
            .setPositiveButton("Loeschen") { _, _ ->
                store.deleteRule(rule.packageName)
                render()
            }
            .show()
    }

    private fun startMonitoring() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(Intent(this, MonitoringService::class.java))
        } else {
            startService(Intent(this, MonitoringService::class.java))
        }
    }

    private fun stopMonitoring() {
        stopService(Intent(this, MonitoringService::class.java))
        store.setMonitoringEnabled(false)
    }

    private fun loadLauncherApps(): List<LauncherApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map {
                LauncherApp(
                    label = it.loadLabel(packageManager).toString(),
                    packageName = it.activityInfo.packageName
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val expected = ComponentName(this, AppAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    private fun edit(value: String, hint: String): EditText {
        return EditText(this).apply {
            setText(value)
            this.hint = hint
            setSingleLine(true)
        }
    }

    private fun spinner(values: List<String>, selected: Int): Spinner {
        return Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, values)
            setSelection(selected)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = Unit
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
    }

    private fun section(title: String) {
        content.addView(text(title, 21f, true), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 22.dp
        })
    }

    private fun text(value: String, size: Float, bold: Boolean = false): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(0xFF111111.toInt())
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 4.dp, 0, 4.dp)
        }
    }

    private fun parseClock(value: String, fallback: Int): Int {
        val parts = value.trim().split(':')
        if (parts.size != 2) return fallback
        val hour = parts[0].toIntOrNull() ?: return fallback
        val minute = parts[1].toIntOrNull() ?: return fallback
        if (hour !in 0..23 || minute !in 0..59) return fallback
        return hour * 60 + minute
    }

    private val Int.dp: Int
        get() = (this * resources.displayMetrics.density).toInt()

    private data class LauncherApp(val label: String, val packageName: String)
}
