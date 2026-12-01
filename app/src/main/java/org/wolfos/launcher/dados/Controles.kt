package org.wolfos.launcher.dados

import android.app.NotificationManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Os controles do Painel. Volume e lanterna o launcher muda direto; brilho e girar a tela
 * pedem "modificar configuracoes do sistema" (uma vez); Nao perturbe pede o acesso a ele.
 * Wi-Fi, Bluetooth e dados o Android nao deixa nenhum app ligar: abre o painel do sistema.
 */
object Controles {
    // ---- volume (musica e videos)
    fun volume(c: Context): Float {
        val a = c.getSystemService(AudioManager::class.java) ?: return 0f
        val max = a.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return a.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }

    fun definirVolume(c: Context, f: Float) {
        val a = c.getSystemService(AudioManager::class.java) ?: return
        val max = a.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching { a.setStreamVolume(AudioManager.STREAM_MUSIC, (f.coerceIn(0f, 1f) * max).toInt(), 0) }
    }

    // ---- brilho e girar a tela (configuracoes do sistema)
    fun podeMudarSistema(c: Context) = Settings.System.canWrite(c)

    fun pedirMudarSistema(c: Context) {
        Apps.abrirTela(c, Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + c.packageName)))
    }

    fun brilho(c: Context): Float =
        runCatching { Settings.System.getInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(0.5f)

    fun definirBrilho(c: Context, f: Float) {
        if (!podeMudarSistema(c)) return
        runCatching {
            Settings.System.putInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            Settings.System.putInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (f * 255).toInt().coerceIn(2, 255))
        }
    }

    fun girar(c: Context): Boolean =
        runCatching { Settings.System.getInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION) == 1 }.getOrDefault(false)

    fun alternarGirar(c: Context) {
        if (!podeMudarSistema(c)) return pedirMudarSistema(c)
        runCatching { Settings.System.putInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (girar(c)) 0 else 1) }
    }

    // ---- nao perturbe
    fun podeNaoPerturbe(c: Context) = c.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true

    fun naoPerturbe(c: Context): Boolean =
        (c.getSystemService(NotificationManager::class.java)?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL) >
            NotificationManager.INTERRUPTION_FILTER_ALL

    fun alternarNaoPerturbe(c: Context) {
        val n = c.getSystemService(NotificationManager::class.java) ?: return
        if (!n.isNotificationPolicyAccessGranted) {
            Apps.abrirTela(c, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            return
        }
        runCatching {
            n.setInterruptionFilter(if (naoPerturbe(c)) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        }
    }

    // ---- internet: o painelzinho do proprio Android por cima (Wi-Fi e dados)
    fun abrirInternet(c: Context) {
        val painel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) else Intent(Settings.ACTION_WIFI_SETTINGS)
        if (!Apps.abrirTela(c, painel)) Apps.abrirTela(c, Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }

    // ---- o que foi copiado por ultimo (o Android so deixa ler com o launcher na frente)
    fun copiado(c: Context): String? = runCatching {
        c.getSystemService(ClipboardManager::class.java)?.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.coerceToText(c)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    fun enviar(c: Context, texto: String) {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
        Apps.abrirTela(c, Intent.createChooser(i, null))
    }
}
