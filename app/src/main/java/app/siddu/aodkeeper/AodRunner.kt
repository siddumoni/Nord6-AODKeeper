package app.siddu.aodkeeper

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import java.io.IOException

/** Connects to this phone's own Wireless debugging and runs the keep-AOD-on debug command. */
object AodRunner {

    private const val COMMAND =
        "dumpsys activity service com.android.systemui/.keyguard.KeyguardService debug keep_aod_on 1"

    private const val PREFS = "aodkeeper"
    private const val KEY_TURN_OFF = "turn_off_wireless_debugging"

    /** Short, copy-pasteable description of an error, including Errors that are not Exceptions. */
    fun describe(t: Throwable, lines: Int = 8): String =
        "${t.javaClass.name}: ${t.message}\n" +
            t.stackTrace.take(lines).joinToString("\n") { "  at $it" } +
            (t.cause?.let { "\nCaused by: ${it.javaClass.name}: ${it.message}" } ?: "")

    fun turnOffAfter(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_TURN_OFF, false)

    fun setTurnOffAfter(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_TURN_OFF, value).apply()
    }

    private fun canWriteSecure(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    private fun setWirelessDebugging(context: Context, on: Boolean): Boolean {
        if (!canWriteSecure(context)) return false
        return try {
            val value = if (on) 1 else 0
            if (on) Settings.Global.putInt(context.contentResolver, "development_settings_enabled", 1)
            Settings.Global.putInt(context.contentResolver, "adb_wifi_enabled", value)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** One-time pairing. Needs the port and 6-digit code from "Pair device with pairing code". */
    @Synchronized
    fun pair(context: Context, port: Int, code: String, log: (String) -> Unit): Boolean {
        return try {
            val ok = AdbManager.get(context).pair("127.0.0.1", port, code)
            log(if (ok) "Paired. You can now run the fix." else "Pairing failed.")
            ok
        } catch (e: Throwable) {
            log("Pairing error: ${describe(e)}")
            false
        }
    }

    /**
     * Runs the command. [manualPort] is the "IP address & Port" port from the Wireless debugging
     * screen; when null the app tries to discover it automatically.
     */
    @Synchronized
    fun fire(context: Context, manualPort: Int?, log: (String) -> Unit): Boolean {
        val manager = AdbManager.get(context)
        var enabledByUs = false
        try {
            if (!manager.isConnected) {
                if (setWirelessDebugging(context, true)) {
                    enabledByUs = true
                    log("Wireless debugging switched on.")
                    Thread.sleep(2500)
                }
                log("Connecting...")
                val connected = if (manualPort != null) {
                    manager.connect("127.0.0.1", manualPort)
                } else {
                    manager.connectTls(context, 15_000)
                }
                if (!connected && !manager.isConnected) {
                    log("Could not connect. Is Wireless debugging on and Wi-Fi connected?")
                    return false
                }
            }
            val stream = manager.openStream("shell:$COMMAND")
            // The shell closes the stream when the command ends, which this library reports as an
            // IOException("Stream closed") instead of end-of-file. Treat that as normal completion.
            val output = StringBuilder()
            try {
                val reader = stream.openInputStream().bufferedReader()
                val buffer = CharArray(1024)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    output.append(buffer, 0, count)
                }
            } catch (_: IOException) {
            }
            try {
                stream.close()
            } catch (_: IOException) {
            }
            val text = output.toString().trim()
            log(if (text.isEmpty()) "Done. Command sent." else "Done. Output: $text")
            return true
        } catch (e: Throwable) {
            log("Error: ${describe(e)}")
            return false
        } finally {
            try {
                if (turnOffAfter(context)) {
                    manager.disconnect()
                    setWirelessDebugging(context, false)
                }
            } catch (_: Exception) {
            }
        }
    }
}
