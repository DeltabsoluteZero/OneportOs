package com.oneport.os.core

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import com.oneport.os.model.ProbeState
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

object RootBridge {

    fun runSuCommand(cmd: String): Pair<Int, String> {
        return try {
            val process = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val output = BufferedReader(InputStreamReader(process.inputStream)).readText().trim()
            val exitCode = process.waitFor()
            exitCode to output
        } catch (e: Exception) {
            -1 to (e.message ?: "su unavailable")
        }
    }

    fun probeDevice(context: Context, riskyOverride: Boolean): ProbeState {
        val (exitCode, idOut) = runSuCommand("id -u")
        val rootOk = exitCode == 0 && idOut.trim() == "0"

        val (_, unameOut) = runSuCommand("uname -r")
        val kernelVer = if (unameOut.isNotBlank()) unameOut else (System.getProperty("os.version") ?: "unknown")

        val (_, selinuxOut) = runSuCommand("getenforce 2>/dev/null || echo Unknown")
        val hasBinderFs = File("/dev/binderfs").exists()

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 75
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (scale > 0) (level * 100) / scale else 75
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 330) ?: 330
        val tempC = tempTenths / 10f

        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val screenLockSet = km.isDeviceSecure

        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)

        return ProbeState(
            rootGranted = rootOk,
            kernelVersion = kernelVer,
            selinuxMode = selinuxOut.ifBlank { "Unknown" },
            hasBinderFs = hasBinderFs,
            batteryPct = batteryPct,
            tempCelsius = tempC,
            screenLockEnabled = screenLockSet,
            riskyOverride = riskyOverride,
            freeSpaceGb = freeGb
        )
    }

    fun stageAndSwitch(context: Context, imagePath: String, osId: String): Pair<Boolean, String> {
        val scriptFile = File(context.filesDir, "oneport-switch.sh")
        context.assets.open("scripts/oneport-switch.sh").use { input ->
            scriptFile.outputStream().use { output -> input.copyTo(output) }
        }
        scriptFile.setExecutable(true)

        val (code, out) = runSuCommand("sh ${scriptFile.absolutePath} "$imagePath" "$osId"")
        return (code == 0) to out
    }

    fun returnToHost(context: Context, osId: String): Pair<Boolean, String> {
        val scriptFile = File(context.filesDir, "oneport-return.sh")
        context.assets.open("scripts/oneport-return.sh").use { input ->
            scriptFile.outputStream().use { output -> input.copyTo(output) }
        }
        scriptFile.setExecutable(true)

        val (code, out) = runSuCommand("sh ${scriptFile.absolutePath} "$osId"")
        return (code == 0) to out
    }
}
