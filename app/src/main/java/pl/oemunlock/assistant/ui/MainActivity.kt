package pl.oemunlock.assistant.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import pl.oemunlock.assistant.R
import pl.oemunlock.assistant.domain.Brand

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        buildBrandGrid()
        findViewById<Button>(R.id.consentButton).setOnClickListener { askConsent() }
        if (Prefs.consent(this) == null) askConsent() else showDetection()
    }

    private fun askConsent() {
        AlertDialog.Builder(this)
            .setTitle(R.string.consent_title)
            .setMessage(R.string.consent_message)
            .setPositiveButton(R.string.consent_yes) { _, _ -> saveConsent(true) }
            .setNegativeButton(R.string.consent_no) { _, _ -> saveConsent(false) }
            .show()
    }

    private fun saveConsent(value: Boolean) {
        Prefs.setConsent(this, value)
        showDetection()
    }

    private fun showDetection() {
        val text = findViewById<TextView>(R.id.detected)
        val start = findViewById<Button>(R.id.analyzeDetected)
        if (Prefs.consent(this) == true) {
            val brand = Brand.detect(Build.MANUFACTURER, Build.BRAND, Build.MODEL)
            text.text = getString(R.string.detected, brand.displayName, Build.MODEL)
            start.visibility = View.VISIBLE
            start.setOnClickListener { analyze(brand) }
        } else {
            text.setText(R.string.detection_off)
            start.visibility = View.GONE
        }
    }

    private fun buildBrandGrid() {
        val container = findViewById<LinearLayout>(R.id.brandContainer)
        Brand.values().toList().chunked(2).forEachIndexed { index, pair ->
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            pair.forEach { brand ->
                val button = layoutInflater.inflate(R.layout.item_brand, row, false) as Button
                button.text = brand.displayName
                button.setOnClickListener { analyze(brand) }
                row.addView(button)
            }
            val animation = AnimationUtils.loadAnimation(this, R.anim.slide_up)
            animation.startOffset = index * 60L
            row.startAnimation(animation)
            container.addView(row)
        }
    }

    private fun analyze(brand: Brand) {
        val model = findViewById<EditText>(R.id.manualModel).text.toString().trim()
        startActivity(
            Intent(this, AnalysisActivity::class.java)
                .putExtra(AnalysisActivity.EXTRA_BRAND, brand.name)
                .putExtra(AnalysisActivity.EXTRA_MODEL, model)
        )
    }
}
