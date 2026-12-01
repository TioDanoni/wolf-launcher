package org.wolfos.launcher.dados

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.DisplayMetrics
import android.util.LruCache
import android.util.Xml
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.util.Collections

/** Um pacote de icones instalado (padrao Nova/ADW, o da maioria na Play Store). */
data class PacoteIcones(val pacote: String, val nome: String)

/**
 * Os icones dos apps, carregados so quando aparecem na tela e guardados num cache
 * pequeno. O estilo vale para o launcher inteiro:
 * - ORIGINAL: o icone colorido do app;
 * - LINHA: todos numa cor so (branco): o icone tematico do app ou um desenho tirado dele;
 * - VIVOS: todos no mesmo formato: uma placa na cor do proprio app (bem viva) e o desenho em branco;
 * - PALETA: o mesmo, pintado na cor da paleta na hora de desenhar;
 * - CINZA: o icone do app sem cor, suave;
 * - "pack:<pacote>": o desenho de um pacote de icones instalado.
 */
object Icones {
    private const val TAMANHO = 112
    private val cache = LruCache<String, ImageBitmap>(300)

    @Volatile
    var estilo: String = "ORIGINAL"
        private set

    /** Muda quando o estilo muda: a tela redesenha os icones. */
    val versao = mutableIntStateOf(0)

    fun definirEstilo(novo: String) {
        if (novo == estilo) return
        estilo = novo
        cache.evictAll()
        mapaDoPacote = null
        versao.intValue++
    }

    fun daMemoria(app: AppInfo): ImageBitmap? = cache.get(app.chave)

    /** Pintar este icone com a cor da paleta (so no estilo PALETA, e so os que tem tema). */
    @Suppress("UNUSED_PARAMETER")
    fun tingir(app: AppInfo): Boolean = estilo == "PALETA"

    suspend fun carregar(contexto: Context, app: AppInfo): ImageBitmap? {
        cache.get(app.chave)?.let { return it }
        val e = estilo
        return withContext(Dispatchers.IO) {
            runCatching {
                when {
                    e == "LINHA" || e == "PALETA" -> emLinha(contexto, app, vivo = false)
                    e == "VIVOS" -> emLinha(contexto, app, vivo = true)
                    e == "CINZA" -> cinza(contexto, app)
                    e.startsWith("pack:") -> doPacote(contexto, app, e.removePrefix("pack:")) ?: original(contexto, app)
                    else -> original(contexto, app)
                }
            }.getOrNull()
        }?.also { if (e == estilo) cache.put(app.chave, it) }
    }

    private fun original(contexto: Context, app: AppInfo): ImageBitmap =
        contexto.packageManager.getActivityIcon(ComponentName(app.pacote, app.atividade)).toBitmap(TAMANHO, TAMANHO).asImageBitmap()

    /**
     * O icone numa cor so (branco), para todos os apps ficarem iguais: a camada
     * monocromatica que o app entrega (Android 13+) ou, sem ela, um desenho tirado do
     * proprio icone ([glifo]). Os dois saem do mesmo tamanho.
     */
    private fun emLinha(contexto: Context, app: AppInfo, vivo: Boolean): ImageBitmap {
        val d = contexto.packageManager.getActivityIcon(ComponentName(app.pacote, app.atividade))
        // mutate: o Android guarda os icones em cache, e o filtro nao pode vazar para o colorido
        val mono = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) (d as? AdaptiveIconDrawable)?.monochrome?.mutate() else null
        val n = TAMANHO
        val alfa = IntArray(n * n)
        if (mono != null) {
            val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
            // a camada tem 108 unidades e so as 72 do meio aparecem: estica 25% para cada lado
            val sobra = n / 4
            mono.setBounds(-sobra, -sobra, n + sobra, n + sobra)
            mono.colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN)
            mono.draw(Canvas(bmp))
            val px = IntArray(n * n)
            bmp.getPixels(px, 0, n, 0, 0, n, n)
            for (k in px.indices) alfa[k] = px[k] ushr 24
            // a cor vem do icone colorido (o desenho, da camada de uma cor)
            val cor = if (vivo) glifo(d, IntArray(n * n)) else 0
            return (if (vivo) placaViva(alfa, cor) else doAlfa(alfa)).asImageBitmap()
        }
        // ilustracao (jogo, foto, logo cheio de cores): o desenho de uma cor sairia um rabisco;
        // no Vivos fica o icone de verdade, recortado no mesmo formato dos outros
        if (vivo && ehIlustracao(d)) return recortado(d).asImageBitmap()
        val cor = glifo(d, alfa)
        return (if (vivo) placaViva(alfa, cor) else doAlfa(alfa)).asImageBitmap()
    }

    /** Muitas cores diferentes, cada uma com um bom pedaco do icone: e uma ilustracao. */
    private fun ehIlustracao(d: Drawable): Boolean {
        val n = 48
        val px = IntArray(n * n)
        d.toBitmap(n, n).let { b ->
            (if (b.config == Bitmap.Config.ARGB_8888) b else b.copy(Bitmap.Config.ARGB_8888, false)).getPixels(px, 0, n, 0, 0, n, n)
        }
        val contagem = HashMap<Int, Int>()
        var opacos = 0
        for (p in px) {
            if (p ushr 24 < 128) continue
            opacos++
            // baldes largos (3 bits por canal): degrades suaves caem em poucos baldes
            val b = ((p shr 21) and 0x7 shl 6) or ((p shr 13) and 0x7 shl 3) or ((p shr 5) and 0x7)
            contagem[b] = (contagem[b] ?: 0) + 1
        }
        if (opacos == 0) return false
        val maior = contagem.values.max()
        val relevantes = contagem.values.count { it > opacos * 0.03f }
        return relevantes >= 7 && maior < opacos * 0.45f
    }

    /** O icone original, ampliado para encher e recortado na placa arredondada. */
    private fun recortado(d: Drawable): Bitmap {
        val n = TAMANHO
        val saida = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val tela = Canvas(saida)
        val margem = n * 0.03f
        val caminho = android.graphics.Path().apply {
            addRoundRect(margem, margem, n - margem, n - margem, n * 0.27f, n * 0.27f, android.graphics.Path.Direction.CW)
        }
        tela.clipPath(caminho)
        tela.drawColor(0xFF1C1E26.toInt())
        if (d is AdaptiveIconDrawable) {
            // as camadas tem 108 unidades e as 72 do meio sao o icone: desenha as duas cheias
            val sobra = n / 4
            for (camada in listOf(d.background, d.foreground)) {
                camada?.mutate()?.let { it.setBounds(-sobra, -sobra, n + sobra, n + sobra); it.draw(tela) }
            }
        } else {
            // icone antigo (ja vem com a forma dele): um pouco maior, para encher a placa
            val extra = (n * 0.08f).toInt()
            val c = d.mutate()
            c.setBounds(-extra, -extra, n + extra, n + extra)
            c.draw(tela)
        }
        return saida
    }

    /**
     * O icone "vivo": uma placa arredondada igual para todos, num degrade da cor do app
     * com a saturacao puxada, e o desenho por cima (branco; escuro se a placa for clara).
     * Apps sem cor (preto/branco/cinza) ganham uma placa grafite.
     */
    private fun placaViva(alfa: IntArray, cor: Int): Bitmap {
        val n = TAMANHO
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(cor, hsv)
        if (hsv[1] < 0.18f) {
            hsv[1] = 0.10f; hsv[2] = 0.20f
        } else {
            hsv[1] = hsv[1].coerceIn(0.68f, 0.96f)
            hsv[2] = hsv[2].coerceIn(0.66f, 0.95f)
        }
        val c1 = android.graphics.Color.HSVToColor(hsv)
        val c2 = android.graphics.Color.HSVToColor(floatArrayOf((hsv[0] + 22f) % 360f, hsv[1], hsv[2] * 0.78f))
        val saida = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val tela = Canvas(saida)
        val tinta = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
        tinta.shader = android.graphics.LinearGradient(0f, 0f, n.toFloat(), n.toFloat(), c1, c2, android.graphics.Shader.TileMode.CLAMP)
        val margem = n * 0.03f
        tela.drawRoundRect(margem, margem, n - margem, n - margem, n * 0.27f, n * 0.27f, tinta)
        tinta.shader = null
        // placa clara (amarelo, ciano claro): o desenho escuro le melhor que o branco
        val brilho = (android.graphics.Color.red(c1) * 3 + android.graphics.Color.green(c1) * 6 + android.graphics.Color.blue(c1)) / 10
        if (brilho > 185) tinta.colorFilter = PorterDuffColorFilter(0xFF16181D.toInt(), PorterDuff.Mode.SRC_IN)
        val dentro = n * 0.19f
        tela.drawBitmap(doAlfa(alfa), null, android.graphics.RectF(dentro, dentro, n - dentro, n - dentro), tinta)
        return saida
    }

    /** A cor media dos pixels opacos que sao (ou nao sao) do desenho. */
    private fun corMedia(px: IntArray, alfa: IntArray, doDesenho: Boolean): Int {
        var r = 0L; var g = 0L; var b = 0L; var q = 0
        for (k in px.indices) {
            if (px[k] ushr 24 < 128 || (alfa[k] > 128) != doDesenho) continue
            r += (px[k] shr 16) and 0xFF; g += (px[k] shr 8) and 0xFF; b += px[k] and 0xFF; q++
        }
        return if (q == 0) android.graphics.Color.DKGRAY else android.graphics.Color.rgb((r / q).toInt(), (g / q).toInt(), (b / q).toInt())
    }

    /**
     * Tira um desenho de uma cor so de um icone colorido. Tres casos:
     * - o icone tem uma "placa" de fundo de uma cor (a maioria): fica o que e diferente dela;
     * - e uma forma cheia com degrade (sem cor dominante): fica o que foge da cor media;
     * - e um logo solto sobre o transparente: fica a silhueta.
     * Devolve a cor do app (a da placa; se ela for branca/preta, a do desenho).
     */
    private fun glifo(d: Drawable, alfa: IntArray): Int {
        val n = TAMANHO
        val px = IntArray(n * n)
        d.toBitmap(n, n).let { b ->
            (if (b.config == Bitmap.Config.ARGB_8888) b else b.copy(Bitmap.Config.ARGB_8888, false)).getPixels(px, 0, n, 0, 0, n, n)
        }
        fun balde(p: Int) = ((p shr 20) and 0xF shl 8) or ((p shr 12) and 0xF shl 4) or ((p shr 4) and 0xF)
        val contagem = HashMap<Int, Int>()
        var opacos = 0
        for (p in px) {
            if (p ushr 24 < 128) continue
            opacos++
            val b = balde(p)
            contagem[b] = (contagem[b] ?: 0) + 1
        }
        if (opacos == 0) return android.graphics.Color.DKGRAY
        fun longe(p: Int, r: Int, g: Int, b: Int) =
            kotlin.math.abs(((p shr 16) and 0xFF) - r) + kotlin.math.abs(((p shr 8) and 0xFF) - g) + kotlin.math.abs((p and 0xFF) - b)

        val dominante = contagem.maxByOrNull { it.value }!!
        if (dominante.value > opacos * 0.30f) {
            // a cor da placa: a media dos pixels do balde mais comum
            var r = 0L; var g = 0L; var b = 0L; var q = 0
            for (p in px) if (p ushr 24 >= 128 && balde(p) == dominante.key) { r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF; q++ }
            val R = (r / q).toInt(); val G = (g / q).toInt(); val B = (b / q).toInt()
            var cobre = 0
            for (k in px.indices) {
                val a = px[k] ushr 24
                if (a < 40) { alfa[k] = 0; continue }
                val v = ((longe(px[k], R, G, B) - 40) * 255 / 110).coerceIn(0, 255) * a / 255
                alfa[k] = v
                if (v > 128) cobre++
            }
            // sobrou um desenho de verdade (nem quase nada, nem quase tudo)? entao serve
            if (cobre > opacos * 0.03f && cobre < opacos * 0.85f) {
                val hsv = FloatArray(3)
                android.graphics.Color.RGBToHSV(R, G, B, hsv)
                return if (hsv[1] < 0.18f) corMedia(px, alfa, true) else android.graphics.Color.rgb(R, G, B)
            }
        }
        if (opacos > n * n * 0.5f) {
            // forma cheia com degrade: o desenho costuma ser bem mais claro (ou escuro) que o
            // fundo, entao fica o que foge do brilho do meio
            fun brilho(p: Int) = (((p shr 16) and 0xFF) * 3 + ((p shr 8) and 0xFF) * 6 + (p and 0xFF)) / 10
            val brilhos = IntArray(256)
            for (p in px) if (p ushr 24 >= 128) brilhos[brilho(p)]++
            var meio = 0; var acumulado = 0
            while (meio < 255 && acumulado + brilhos[meio] < opacos / 2) { acumulado += brilhos[meio]; meio++ }
            var cobre = 0
            for (k in px.indices) {
                val a = px[k] ushr 24
                val v = if (a < 40) 0 else ((kotlin.math.abs(brilho(px[k]) - meio) - 55) * 255 / 50).coerceIn(0, 255) * a / 255
                alfa[k] = v
                if (v > 128) cobre++
            }
            if (cobre > opacos * 0.03f && cobre < opacos * 0.7f) return corMedia(px, alfa, false)
        }
        // logo solto (ou nada deu certo): a silhueta
        for (k in px.indices) alfa[k] = px[k] ushr 24
        return corMedia(px, alfa, true)
    }

    /** Monta o desenho branco a partir do alfa, recortado e centrado: todos do mesmo tamanho. */
    private fun doAlfa(alfa: IntArray): Bitmap {
        val n = TAMANHO
        val maior = alfa.max()
        if (maior in 41..239) for (k in alfa.indices) alfa[k] = alfa[k] * 255 / maior
        var x0 = n; var y0 = n; var x1 = -1; var y1 = -1
        for (y in 0 until n) for (x in 0 until n) if (alfa[y * n + x] > 40) {
            if (x < x0) x0 = x
            if (x > x1) x1 = x
            if (y < y0) y0 = y
            if (y > y1) y1 = y
        }
        val bruto = Bitmap.createBitmap(IntArray(n * n) { (alfa[it] shl 24) or 0xFFFFFF }, n, n, Bitmap.Config.ARGB_8888)
        if (x1 < x0 || y1 < y0) return bruto
        val saida = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val w = x1 - x0 + 1; val h = y1 - y0 + 1
        val f = n * 0.80f / maxOf(w, h)
        val lw = w * f; val lh = h * f
        Canvas(saida).drawBitmap(
            bruto,
            android.graphics.Rect(x0, y0, x1 + 1, y1 + 1),
            android.graphics.RectF((n - lw) / 2f, (n - lh) / 2f, (n + lw) / 2f, (n + lh) / 2f),
            android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG),
        )
        return saida
    }

    private fun cinza(contexto: Context, app: AppInfo): ImageBitmap {
        val d = contexto.packageManager.getActivityIcon(ComponentName(app.pacote, app.atividade))
        val bmp = Bitmap.createBitmap(TAMANHO, TAMANHO, Bitmap.Config.ARGB_8888)
        desenharSemCor(d, Canvas(bmp), 0.82f)
        return bmp.asImageBitmap()
    }

    /** O icone sem cor (e um pouco mais claro/suave quando [forca] < 1). */
    private fun desenharSemCor(d: Drawable, tela: Canvas, forca: Float) {
        val c = d.mutate()
        c.setBounds(0, 0, TAMANHO, TAMANHO)
        val m = ColorMatrix().apply { setSaturation(0f) }
        if (forca < 1f) {
            // menos contraste e um pouco mais claro: fica "suave" sobre o wallpaper
            val k = forca
            val desloca = (1f - k) * 128f
            m.postConcat(ColorMatrix(floatArrayOf(k, 0f, 0f, 0f, desloca, 0f, k, 0f, 0f, desloca, 0f, 0f, k, 0f, desloca, 0f, 0f, 0f, 1f, 0f)))
        }
        c.colorFilter = ColorMatrixColorFilter(m)
        c.draw(tela)
        c.colorFilter = null
    }

    // ---------------------------------------------------------------- pacotes de icones

    private val ACOES_PACOTE = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.gau.go.launcherex.theme")

    /** Os pacotes de icones instalados. */
    fun pacotesInstalados(contexto: Context): List<PacoteIcones> {
        val pm = contexto.packageManager
        return ACOES_PACOTE.flatMap { acao ->
            runCatching { pm.queryIntentActivities(Intent(acao), PackageManager.GET_META_DATA) }.getOrDefault(emptyList())
        }
            .map { it.activityInfo.packageName }
            .distinct()
            .mapNotNull { p ->
                runCatching { PacoteIcones(p, pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString()) }.getOrNull()
            }
            .sortedBy { it.nome.lowercase() }
    }

    /** O pacote aberto agora: os recursos dele e o mapa "pacote/atividade" -> nome do desenho. */
    private var mapaDoPacote: Pair<Resources, Map<String, String>>? = null

    private fun doPacote(contexto: Context, app: AppInfo, pacote: String): ImageBitmap? {
        val (res, mapa) = mapaDoPacote ?: abrirPacote(contexto, pacote)?.also { mapaDoPacote = it } ?: return null
        val nome = mapa[app.chave] ?: return null
        val id = res.getIdentifier(nome, "drawable", pacote).takeIf { it != 0 } ?: return null
        @Suppress("DEPRECATION")
        val d = runCatching { res.getDrawableForDensity(id, DisplayMetrics.DENSITY_XXXHIGH, null) }.getOrNull()
            ?: res.getDrawable(id, null)
        return d.toBitmap(TAMANHO, TAMANHO).asImageBitmap()
    }

    /** Le o appfilter.xml do pacote (em res/xml ou em assets). */
    private fun abrirPacote(contexto: Context, pacote: String): Pair<Resources, Map<String, String>>? = runCatching {
        val res = contexto.packageManager.getResourcesForApplication(pacote)
        val id = res.getIdentifier("appfilter", "xml", pacote)
        val leitor: XmlPullParser = if (id != 0) {
            res.getXml(id)
        } else {
            Xml.newPullParser().apply { setInput(res.assets.open("appfilter.xml"), "UTF-8") }
        }
        val mapa = HashMap<String, String>()
        var ev = leitor.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && leitor.name == "item") {
                val componente = leitor.getAttributeValue(null, "component")
                val desenho = leitor.getAttributeValue(null, "drawable")
                if (componente != null && !desenho.isNullOrBlank()) {
                    // "ComponentInfo{com.whatsapp/com.whatsapp.Main}" -> "com.whatsapp/com.whatsapp.Main"
                    val dentro = componente.substringAfter('{', "").substringBefore('}')
                    val p = dentro.substringBefore('/')
                    var a = dentro.substringAfter('/', "")
                    if (a.startsWith(".")) a = p + a
                    if (p.isNotEmpty() && a.isNotEmpty()) mapa.putIfAbsent("$p/$a", desenho)
                }
            }
            ev = leitor.next()
        }
        res to mapa
    }.getOrNull()

    /** O app foi atualizado ou removido: o icone pode ter mudado. */
    fun esquecer(pacote: String) {
        cache.snapshot().keys.filter { it.startsWith("$pacote/") }.forEach(cache::remove)
        if (estilo == "pack:$pacote") mapaDoPacote = null
    }
}
