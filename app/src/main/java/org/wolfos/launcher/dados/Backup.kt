package org.wolfos.launcher.dados

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * O backup dos ajustes: tudo o que o launcher guarda (favoritos, rotinas, notas, gestos,
 * cores, o que o Wolf Sense aprendeu...) num arquivo so, que a pessoa salva onde quiser
 * e restaura depois (celular novo, reinstalacao). Nada vai para a internet.
 */
object Backup {
    /** Ficam de fora: os widgets (os numeros deles so valem neste celular) e o que nao e nosso. */
    private fun entra(nome: String) = nome != "widgets" && !nome.startsWith("androidx") && !nome.startsWith("WebView") && !nome.startsWith("com.google")

    private fun arquivos(contexto: Context): List<String> =
        File(contexto.applicationInfo.dataDir, "shared_prefs").list().orEmpty()
            .filter { it.endsWith(".xml") }.map { it.removeSuffix(".xml") }.filter(::entra)

    fun exportar(contexto: Context): String {
        val tudo = JSONObject()
        tudo.put("wolflauncher_backup", 1)
        val dados = JSONObject()
        for (nome in arquivos(contexto)) {
            val arq = JSONObject()
            for ((chave, valor) in contexto.getSharedPreferences(nome, Context.MODE_PRIVATE).all) {
                val item = JSONObject()
                when (valor) {
                    is String -> item.put("t", "s").put("v", valor)
                    is Int -> item.put("t", "i").put("v", valor)
                    is Long -> item.put("t", "l").put("v", valor)
                    is Float -> item.put("t", "f").put("v", valor.toDouble())
                    is Boolean -> item.put("t", "b").put("v", valor)
                    is Set<*> -> item.put("t", "c").put("v", JSONArray(valor.map { it.toString() }))
                    else -> continue
                }
                arq.put(chave, item)
            }
            dados.put(nome, arq)
        }
        tudo.put("dados", dados)
        return tudo.toString()
    }

    fun salvar(contexto: Context, destino: Uri): Boolean = runCatching {
        contexto.contentResolver.openOutputStream(destino)!!.use { it.write(exportar(contexto).toByteArray()) }
        true
    }.getOrDefault(false)

    /** Troca os ajustes pelos do arquivo. Falso se o arquivo nao for um backup do WolfLauncher. */
    fun restaurar(contexto: Context, origem: Uri): Boolean = runCatching {
        val texto = contexto.contentResolver.openInputStream(origem)!!.use { it.readBytes().toString(Charsets.UTF_8) }
        val tudo = JSONObject(texto)
        if (!tudo.has("wolflauncher_backup")) return false
        val dados = tudo.getJSONObject("dados")
        for (nome in dados.keys()) {
            if (!entra(nome)) continue
            val arq = dados.getJSONObject(nome)
            val e = contexto.getSharedPreferences(nome, Context.MODE_PRIVATE).edit().clear()
            for (chave in arq.keys()) {
                val item = arq.getJSONObject(chave)
                when (item.getString("t")) {
                    "s" -> e.putString(chave, item.getString("v"))
                    "i" -> e.putInt(chave, item.getInt("v"))
                    "l" -> e.putLong(chave, item.getLong("v"))
                    "f" -> e.putFloat(chave, item.getDouble("v").toFloat())
                    "b" -> e.putBoolean(chave, item.getBoolean("v"))
                    "c" -> item.getJSONArray("v").let { a -> e.putStringSet(chave, (0 until a.length()).map(a::getString).toSet()) }
                }
            }
            e.commit()
        }
        true
    }.getOrDefault(false)

    /** Abre o launcher de novo do zero, para ler os ajustes restaurados. */
    fun reiniciar(contexto: Context) {
        contexto.packageManager.getLaunchIntentForPackage(contexto.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            ?.let(contexto::startActivity)
        Runtime.getRuntime().exit(0)
    }
}
