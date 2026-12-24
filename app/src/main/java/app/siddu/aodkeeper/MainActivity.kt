package app.siddu.aodkeeper

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {

    private lateinit var logView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep the last crash so it can be shown on the next launch.
        val crashFile = File(filesDir, "crash.txt")
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                crashFile.writeText(AodRunner.describe(error, 25))
            } catch (_: Throwable) {
            }
            previousHandler?.uncaughtException(thread, error)
        }

        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (_: Exception) {
            "?"
        }
        root.addView(text("AOD Keeper  v$version", 22f))
        root.addView(
            text(
                "1. Pair once: Developer options > Wireless debugging > Pair device with " +
                    "pairing code. Keep that dialog visible (split screen / floating window), " +
                    "type its port and code below, tap Pair.\n" +
                    "2. After every reboot: turn Wireless debugging on, then tap Run (or use " +
                    "the \"AOD fix\" Quick Settings tile).",
                14f
            )
        )

        val pairPort = field("Pairing port", InputType.TYPE_CLASS_NUMBER)
        val pairCode = field("6-digit pairing code", InputType.TYPE_CLASS_NUMBER)
        root.addView(pairPort)
        root.addView(pairCode)
        root.addView(Button(this).apply {
            text = "Pair"
            setOnClickListener {
                val port = pairPort.text.toString().toIntOrNull()
                val code = pairCode.text.toString().trim()
                if (port == null || code.isEmpty()) {
                    log("Enter the pairing port and code.")
                } else {
                    background { AodRunner.pair(applicationContext, port, code) { m -> log(m) } }
                }
            }
        })

        val connectPort = field("Connect port (optional, blank = auto)", InputType.TYPE_CLASS_NUMBER)
        root.addView(connectPort)
        root.addView(CheckBox(this).apply {
            text = "Turn Wireless debugging off afterwards"
            isChecked = AodRunner.turnOffAfter(applicationContext)
            setOnCheckedChangeListener { _, checked ->
                AodRunner.setTurnOffAfter(applicationContext, checked)
            }
        })
        root.addView(Button(this).apply {
            text = "Run AOD fix"
            setOnClickListener {
                val port = connectPort.text.toString().toIntOrNull()
                background { AodRunner.fire(applicationContext, port) { m -> log(m) } }
            }
        })

        logView = text("", 13f)
        logView.setTextIsSelectable(true)
        root.addView(logView)
        if (crashFile.exists()) {
            log("Last crash:\n" + crashFile.readText())
            crashFile.delete()
        }

        val scroll = ScrollView(this).apply { addView(root) }
        scroll.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(scroll)
    }

    private fun text(value: String, size: Float) = TextView(this).apply {
        text = value
        textSize = size
        setPadding(0, 0, 0, (8 * resources.displayMetrics.density).toInt())
    }

    private fun field(hintText: String, type: Int) = EditText(this).apply {
        hint = hintText
        inputType = type
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun log(message: String) {
        runOnUiThread {
            logView.text = "${logView.text}${message}\n"
        }
    }

    private fun background(block: () -> Unit) {
        Thread {
            try {
                block()
            } catch (t: Throwable) {
                log(AodRunner.describe(t))
            }
        }.start()
    }
}
