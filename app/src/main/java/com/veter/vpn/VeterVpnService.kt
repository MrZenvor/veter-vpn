package com.veter.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors

class VeterVpnService : VpnService() {

    private val worker = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + worker)
    private var tun: ParcelFileDescriptor? = null
    private var proxy: Process? = null
    private var logJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopVpn()
            ACTION_START -> startVpn()
            else -> if (VpnBus.phase.value == VpnPhase.OFF) stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startVpn() {
        if (VpnBus.phase.value == VpnPhase.ON || VpnBus.phase.value == VpnPhase.CONNECTING) return
        VpnBus.phase.value = VpnPhase.CONNECTING
        VpnBus.error.value = null
        startInForeground("Подключение…")
        scope.launch {
            try {
                startProxy()
                waitProxyPort()
                val fd = establishTun() ?: error("Не удалось создать VPN-интерфейс")
                tun = fd
                val cfg = File(filesDir, "hev-socks5.yml")
                cfg.writeText(HEV_CONFIG)
                if (!hev.htproxy.TProxyService.TProxyStartService(cfg.absolutePath, fd.fd)) {
                    error("Туннель не запустился. Проверьте системное разрешение VPN.")
                }
                delay(300)
                check(hev.htproxy.TProxyService.TProxyIsRunning()) {
                    "Туннель не подтвердил запуск"
                }
                VpnBus.phase.value = VpnPhase.ON
                notifyText("Подключено · обход блокировок активен")
            } catch (e: Exception) {
                Log.e(TAG, "start failed", e)
                VpnBus.error.value = e.message ?: "Ошибка запуска"
                cleanup()
            }
        }
    }

    private fun stopVpn() {
        if (VpnBus.phase.value == VpnPhase.OFF) {
            stopSelf()
            return
        }
        VpnBus.phase.value = VpnPhase.STOPPING
        scope.launch { cleanup() }
    }

    private fun cleanup() {
        runCatching { hev.htproxy.TProxyService.TProxyStopService() }
        proxy?.let { p ->
            runCatching {
                p.destroy()
                var waited = 0
                while (p.alive() && waited < 700) {
                    Thread.sleep(50)
                    waited += 50
                }
                if (p.alive()) p.killHard()
            }
        }
        proxy = null
        logJob?.cancel()
        logJob = null
        runCatching { tun?.close() }
        tun = null
        VpnBus.phase.value = VpnPhase.OFF
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startProxy() {
        val exe = File(applicationInfo.nativeLibraryDir, "libbyedpi.so")
        check(exe.canExecute()) { "Движок ByeDPI не найден" }
        val cmd = mutableListOf(exe.absolutePath, "-i", "127.0.0.1", "-p", "1080")
        cmd += Prefs.byedpiArgs(this)
        Log.i(TAG, "byedpi: " + cmd.joinToString(" "))
        val p = ProcessBuilder(cmd).redirectErrorStream(true).start()
        proxy = p
        logJob = scope.launch(Dispatchers.IO) {
            runCatching {
                BufferedReader(InputStreamReader(p.inputStream)).useLines { lines ->
                    lines.forEach { Log.d("ByeDPI", it) }
                }
            }
        }
    }

    private suspend fun waitProxyPort() {
        repeat(60) {
            if (proxy?.alive() != true) error("ByeDPI завершился — проверьте параметры обхода")
            runCatching {
                Socket().use { it.connect(InetSocketAddress("127.0.0.1", 1080), 150) }
            }.onSuccess { return }
            delay(100)
        }
        error("ByeDPI не открыл порт 1080")
    }

    private fun establishTun(): ParcelFileDescriptor? {
        val b = Builder()
            .setSession("Veter VPN")
            .setMtu(1500)
            .addAddress("198.18.0.1", 30)
            .addRoute("0.0.0.0", 0)
            .addAddress("fc00::1", 128)
            .addRoute("::", 0)
            .addDnsServer("198.18.0.2")
            .setBlocking(true)
        if (Build.VERSION.SDK_INT >= 29) b.setMetered(false)
        runCatching { b.addDisallowedApplication(packageName) }
        return b.establish()
    }

    override fun onRevoke() {
        stopVpn()
    }

    override fun onDestroy() {
        runCatching { hev.htproxy.TProxyService.TProxyStopService() }
        runCatching { proxy?.killHard() }
        runCatching { tun?.close() }
        VpnBus.phase.value = VpnPhase.OFF
        scope.cancel()
        worker.close()
        super.onDestroy()
    }

    private fun Process.alive(): Boolean = try {
        exitValue()
        false
    } catch (e: IllegalThreadStateException) {
        true
    }

    private fun Process.killHard() {
        if (Build.VERSION.SDK_INT >= 26) destroyForcibly() else destroy()
    }

    private fun startInForeground(text: String) {
        val n = buildNotification(text)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun buildNotification(text: String): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Veter VPN", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val content = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, VeterVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_shield_small)
            .setContentTitle("Veter VPN")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(content)
            .addAction(0, "Отключить", stop)
            .build()
    }

    private fun notifyText(text: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(text))
    }

    companion object {
        const val ACTION_START = "com.veter.vpn.action.START"
        const val ACTION_STOP = "com.veter.vpn.action.STOP"
        private const val TAG = "VeterVpn"
        private const val NOTIF_ID = 1
        private const val CHANNEL = "veter_vpn"

        private val HEV_CONFIG = """
            tunnel:
              name: tun0
              mtu: 1500
              ipv4: 198.18.0.1
              ipv6: 'fc00::1'
            socks5:
              port: 1080
              address: 127.0.0.1
              udp: 'udp'
            mapdns:
              address: 198.18.0.2
              port: 53
              network: 100.64.0.0
              netmask: 255.192.0.0
              cache-size: 10000
            misc:
              task-stack-size: 86016
              tcp-buffer-size: 65536
              connect-timeout: 10000
              log-level: warn
        """.trimIndent()

        fun start(ctx: Context) {
            val i = Intent(ctx, VeterVpnService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
        }

        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, VeterVpnService::class.java).setAction(ACTION_STOP))
        }
    }
}
