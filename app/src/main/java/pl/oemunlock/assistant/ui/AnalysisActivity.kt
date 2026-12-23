package pl.oemunlock.assistant.ui

import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ProgressBar
import android.widget.TextView
import pl.oemunlock.assistant.R
import pl.oemunlock.assistant.device.DeviceInspector
import pl.oemunlock.assistant.domain.AnalysisRequest
import pl.oemunlock.assistant.domain.Brand
import pl.oemunlock.assistant.domain.CompatibilityEngine

class AnalysisActivity : Activity() {

    private val main = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_analysis)
        val brand = intent.getStringExtra(EXTRA_BRAND)
            ?.let { name -> Brand.values().firstOrNull { it.name == name } }
        if (brand == null) {
            finish()
            return
        }
        val model = intent.getStringExtra(EXTRA_MODEL)
        val consent = Prefs.consent(this) == true
        val appContext = applicationContext

        Thread {
            step(20, if (consent) R.string.step_reading else R.string.step_no_consent)
            val snapshot = if (consent) DeviceInspector(appContext).read() else null
            step(60, R.string.step_bootloader)
            val report = CompatibilityEngine.analyze(AnalysisRequest(brand, snapshot, model))
            step(85, R.string.step_rules)
            step(100, R.string.step_done)
            main.post {
                if (isFinishing || isDestroyed) return@post
                Session.snapshot = snapshot
                Session.report = report
                startActivity(Intent(this, ResultActivity::class.java))
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                finish()
            }
        }.start()
    }

    /** Pokazuje etap i daje animacji czas na dojście do wartości. */
    private fun step(progress: Int, message: Int) {
        main.post {
            val bar = findViewById<ProgressBar>(R.id.progress)
            ObjectAnimator.ofInt(bar, "progress", bar.progress, progress * 10)
                .setDuration(350)
                .start()
            findViewById<TextView>(R.id.stepText).setText(message)
            findViewById<TextView>(R.id.percent).text = getString(R.string.percent, progress)
        }
        Thread.sleep(420)
    }

    companion object {
        const val EXTRA_BRAND = "brand"
        const val EXTRA_MODEL = "model"
    }
}
