package pl.oemunlock.assistant.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import pl.oemunlock.assistant.R
import pl.oemunlock.assistant.domain.BootloaderState
import pl.oemunlock.assistant.domain.Brand
import pl.oemunlock.assistant.domain.CompatibilityEngine
import pl.oemunlock.assistant.domain.Report
import pl.oemunlock.assistant.domain.ToggleAnswer
import pl.oemunlock.assistant.domain.Verdict
import pl.oemunlock.assistant.domain.catalog.BrandCatalog

class ResultActivity : Activity() {

    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = Session.report
        if (report == null) {
            // Proces został zrestartowany – wracamy do wyboru marki.
            finish()
            return
        }
        setContentView(R.layout.activity_result)
        content = findViewById(R.id.content)
        render(report)
        content.startAnimation(AnimationUtils.loadAnimation(this, R.anim.slide_up))
    }

    private fun render(report: Report) {
        verdict(report)
        device(report)
        toggle(report)
        checklist(report)

        section(R.string.section_method, report.methodName)
        report.steps.forEachIndexed { i, step -> text("${i + 1}. $step") }
        report.commands.forEach { command ->
            val view = add(R.layout.item_command)
            view.findViewById<TextView>(R.id.description).text = command.description
            view.findViewById<TextView>(R.id.command).text = command.command
            view.setOnClickListener { copy(command.command) }
        }

        if (report.components.isNotEmpty()) {
            section(R.string.section_components, null)
            report.components.forEach { component ->
                val button = add(R.layout.item_link) as Button
                val tag = if (component.thirdParty) " [zewnętrzny]" else ""
                button.text = "${component.name}$tag\n${component.description}"
                button.setOnClickListener { open(component.url) }
            }
        }

        section(R.string.section_temp_root, null)
        text(report.tempRoot)

        if (report.warnings.isNotEmpty()) {
            section(R.string.section_warnings, null)
            report.warnings.forEach { text("• $it") }
        }
        text(getString(R.string.verified_on, BrandCatalog.VERIFIED_ON))
    }

    private fun verdict(report: Report) {
        val (label, color) = when (report.verdict) {
            Verdict.SUPPORTED -> R.string.verdict_supported to R.color.neon_green
            Verdict.CONDITIONAL -> R.string.verdict_conditional to R.color.neon_yellow
            Verdict.NOT_SUPPORTED -> R.string.verdict_no to R.color.neon_red
            Verdict.UNKNOWN -> R.string.verdict_unknown to R.color.neon_pink
            Verdict.ALREADY_UNLOCKED -> R.string.verdict_unlocked to R.color.neon_cyan
        }
        findViewById<TextView>(R.id.model).text = report.modelName
        findViewById<TextView>(R.id.verdict).apply {
            setText(label)
            setTextColor(getColor(color))
        }
        findViewById<TextView>(R.id.headline).text = report.headline
        report.reasons.forEach { text("• $it") }
        report.alternative?.let {
            section(R.string.section_alternative, null)
            text(it)
        }
    }

    private fun device(report: Report) {
        section(R.string.section_device, null)
        val s = Session.snapshot
        if (s == null || !report.fromThisDevice) {
            text(getString(R.string.no_device_data))
            return
        }
        val state = when (s.bootloader) {
            BootloaderState.LOCKED -> "zablokowany"
            BootloaderState.UNLOCKED -> "odblokowany"
            BootloaderState.UNKNOWN -> "nieznany"
        }
        text("Android ${s.androidRelease} (API ${s.sdk}), poprawki: ${s.securityPatch}")
        s.oneUiVersion?.let { text("One UI $it") }
        text("Kompilacja: ${s.buildIncremental}")
        text("Bootloader: $state (${s.bootloaderSource})")
    }

    private fun toggle(report: Report) {
        if (report.verdict == Verdict.ALREADY_UNLOCKED) return
        section(R.string.section_toggle, null)
        val view = add(R.layout.view_toggle)
        val advice = view.findViewById<TextView>(R.id.advice)
        advice.text = CompatibilityEngine.toggleAdvice(report.brand, ToggleAnswer.NOT_CHECKED)
        view.findViewById<RadioGroup>(R.id.answers).setOnCheckedChangeListener { _, id ->
            val answer = when (id) {
                R.id.answerAvailable -> ToggleAnswer.AVAILABLE
                R.id.answerGreyed -> ToggleAnswer.GREYED_OUT
                R.id.answerMissing -> ToggleAnswer.MISSING
                else -> ToggleAnswer.NOT_CHECKED
            }
            advice.text = CompatibilityEngine.toggleAdvice(report.brand, answer)
        }
        if (report.fromThisDevice) {
            view.findViewById<Button>(R.id.openDeveloper).setOnClickListener {
                openSettings(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            }
            view.findViewById<Button>(R.id.openAbout).setOnClickListener {
                openSettings(Settings.ACTION_DEVICE_INFO_SETTINGS)
            }
        } else {
            view.findViewById<View>(R.id.openDeveloper).visibility = View.GONE
            view.findViewById<View>(R.id.openAbout).visibility = View.GONE
        }
    }

    private fun checklist(report: Report) {
        if (report.verdict == Verdict.NOT_SUPPORTED || report.verdict == Verdict.ALREADY_UNLOCKED) return
        section(R.string.section_checklist, null)

        val s = Session.snapshot?.takeIf { report.fromThisDevice }
        if (s != null) {
            text(mark(s.developerOptionsEnabled) + " Opcje programisty")
            text(mark(s.usbDebuggingEnabled) + " Debugowanie USB")
            s.batteryPercent?.let { text(mark(it >= 50) + " Bateria $it% (zalecane min. 50%)") }
        }

        val items = mutableListOf(
            "backup" to "Mam kopię zapasową danych",
            "computer" to "Mam komputer z Platform-Tools",
            "cable" to "Mam kabel USB z transmisją danych",
            "account" to "Znam hasło do konta Google (i producenta)"
        )
        if (report.brand == Brand.XIAOMI || report.brand == Brand.REDMI || report.brand == Brand.POCO) {
            items.add("approval" to "Mój wniosek w Xiaomi Community został zatwierdzony")
        }

        val bar = add(R.layout.item_progress) as ProgressBar
        bar.max = items.size
        val prefs = Prefs.of(this)
        val boxes = mutableListOf<CheckBox>()
        fun refresh() {
            bar.progress = boxes.count { it.isChecked }
        }
        items.forEach { (key, label) ->
            val box = add(R.layout.item_check) as CheckBox
            val prefKey = "check_${report.brand.name}_$key"
            box.text = label
            box.isChecked = prefs.getBoolean(prefKey, false)
            box.setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(prefKey, checked).apply()
                refresh()
            }
            boxes.add(box)
        }
        refresh()
    }

    private fun mark(ok: Boolean) = if (ok) "✔" else "✖"

    private fun add(layout: Int): View {
        val view = layoutInflater.inflate(layout, content, false)
        content.addView(view)
        return view
    }

    private fun section(title: Int, subtitle: String?) {
        (add(R.layout.item_section) as TextView).text =
            if (subtitle == null) getString(title) else "${getString(title)}: $subtitle"
    }

    private fun text(value: String) {
        (add(R.layout.item_text) as TextView).text = value
    }

    private fun copy(value: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("komenda", value))
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    private fun open(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            copy(url)
        }
    }

    private fun openSettings(action: String) {
        try {
            startActivity(Intent(action))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_LONG).show()
        } catch (e: SecurityException) {
            Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_LONG).show()
        }
    }
}
