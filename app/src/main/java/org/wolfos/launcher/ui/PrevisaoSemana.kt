package org.wolfos.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.wolfos.launcher.dados.DiaPrevisto
import org.wolfos.launcher.dados.Previsao
import org.wolfos.launcher.dados.Semana
import org.wolfos.launcher.dados.Tempo
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val PT = Locale.forLanguageTag("pt-BR")
private val DIA_SEMANA = DateTimeFormatter.ofPattern("EEE", PT)
private val HH = DateTimeFormatter.ofPattern("HH")
private val HHMM = DateTimeFormatter.ofPattern("HH:mm")

/** As cores do frio ao calor (barras dos dias e a curva das horas). */
private val FRIO = Color(0xFF6FB7FF)
private val CALOR = Color(0xFFFF8A4C)
private val SOL = Color(0xFFFFC94A)

/** O fundo da folha: escuro, para o ceu brilhar em cima. */
private val FundoClima = Color(0xFF0E1118)

/**
 * O clima detalhado, numa folha que sobe de baixo:
 * - o ceu de agora, animado (sol girando, nuvens passando, chuva caindo, neve, raios,
 *   estrelas a noite), com a temperatura grande por cima;
 * - os detalhes (sensacao, umidade, vento, UV);
 * - a curva das proximas horas, que se desenha ao abrir;
 * - o arco do sol, do nascer ao por, com o sol onde ele esta agora;
 * - os 7 dias, com as barras da minima a maxima crescendo uma a uma.
 * A previsao vem guardada no celular: abre na hora, sem esperar a internet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrevisaoSemana(agora: Previsao, semana: Semana?, unidade: String, aoFechar: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = aoFechar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FundoClima,
        contentColor = Texto,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Ceu(agora, unidade)
            if (semana == null) {
                Esqueleto()
                return@Column
            }
            Detalhes(semana, unidade)
            Titulo("Próximas horas")
            CurvaDasHoras(semana)
            if (semana.nascer != null && semana.por != null) {
                Titulo("Sol")
                ArcoDoSol(semana.nascer, semana.por)
            }
            Titulo("7 dias")
            val minSemana = semana.dias.minOfOrNull { it.minima } ?: 0
            val maxSemana = semana.dias.maxOfOrNull { it.maxima } ?: 1
            semana.dias.forEachIndexed { i, d -> LinhaDia(d, i, minSemana, maxSemana, unidade) }
            val minutos = ((System.currentTimeMillis() - semana.quando) / 60_000).coerceAtLeast(0)
            Text(
                (if (minutos < 2) "Atualizado agora" else if (minutos < 60) "Atualizado há $minutos min" else "Atualizado há ${minutos / 60} h") +
                    " · Open-Meteo",
                color = TextoFraco.copy(alpha = 0.6f), fontSize = 11.5.sp,
                modifier = Modifier.padding(start = 24.dp, top = 14.dp),
            )
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 24.dp, top = 22.dp, bottom = 10.dp)) {
        Garra(1, 12.dp)
        Text(texto, style = cartaz(17.sp, TextoFraco).copy(shadow = null), modifier = Modifier.padding(start = 6.dp))
    }
}

// ---------------------------------------------------------------- o ceu

/** As duas cores do ceu (em cima e embaixo) para o tempo e a hora. */
private fun coresDoCeu(codigo: Int, dia: Boolean): Pair<Color, Color> = when (codigo) {
    0, 1 -> if (dia) Color(0xFF2F6FD6) to Color(0xFF7DB8F0) else Color(0xFF0A0F2C) to Color(0xFF2C2163)
    2, 3, 45, 48 -> if (dia) Color(0xFF475A73) to Color(0xFF8C9DB3) else Color(0xFF161B29) to Color(0xFF323A4F)
    in 71..77, 85, 86 -> Color(0xFF5B7191) to Color(0xFFB9CBE0)
    in 95..99 -> Color(0xFF17122B) to Color(0xFF45375F)
    else -> if (dia) Color(0xFF26364C) to Color(0xFF52698A) else Color(0xFF0F1624) to Color(0xFF253349)
}

/** O ceu de agora, desenhado e animado, com a temperatura grande por cima. */
@Composable
private fun Ceu(agora: Previsao, unidade: String) {
    val (cima, baixo) = coresDoCeu(agora.codigo, agora.dia)
    val c = agora.codigo
    val sol = c in 0..1 && agora.dia
    val lua = c in 0..2 && !agora.dia
    val nuvens = when (c) { 1 -> 1; 2 -> 2; 3, 45, 48 -> 4; in 51..67, in 80..82 -> 3; in 95..99 -> 4; in 71..77, 85, 86 -> 2; else -> 0 }
    val chuva = when (c) { in 51..57 -> 35; in 61..67, in 80..82 -> 80; in 95..99 -> 110; else -> 0 }
    val neve = if (c in 71..77 || c == 85 || c == 86) 60 else 0
    val raio = c in 95..99
    val neblina = c == 45 || c == 48

    // um relogio que anda devagar (um minuto por volta); o desenho le ele so na hora de pintar
    val relogio = rememberInfiniteTransition(label = "ceu")
    val fase = relogio.animateFloat(0f, 60f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "t")
    val gotas = remember(chuva) { List(chuva) { Triple(Random.nextFloat(), Random.nextFloat(), 0.7f + Random.nextFloat() * 0.6f) } }
    val flocos = remember(neve) { List(neve) { Triple(Random.nextFloat(), Random.nextFloat(), 0.5f + Random.nextFloat()) } }
    val estrelas = remember(lua) { if (lua) List(46) { Triple(Random.nextFloat(), Random.nextFloat() * 0.75f, Random.nextFloat() * 6f) } else emptyList() }

    // a temperatura conta ate a de agora quando a folha abre
    val graus = remember { Animatable((agora.graus - 8).toFloat()) }
    LaunchedEffect(agora.graus) { graus.animateTo(agora.graus.toFloat(), tween(900, easing = FastOutSlowInEasing)) }

    Box(Modifier.fillMaxWidth().height(268.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val t = fase.value
            drawRect(Brush.verticalGradient(listOf(cima, baixo)))
            estrelas.forEach { (x, y, p) ->
                val brilho = 0.25f + 0.75f * abs(sin(t * 1.3f + p))
                drawCircle(Color.White.copy(alpha = brilho * 0.9f), radius = 1.2.dp.toPx() + p * 0.15f, center = Offset(x * size.width, y * size.height))
            }
            if (sol) desenharSol(t)
            if (lua) desenharLua(baixo)
            repeat(nuvens) { i -> desenharNuvem(t, i, nuvens, agora.dia) }
            if (neblina) {
                repeat(4) { i ->
                    val y = size.height * (0.35f + i * 0.14f)
                    val x = ((t * (14f + i * 6f)).dp.toPx()) % size.width
                    drawRoundRect(
                        Color.White.copy(alpha = 0.10f),
                        topLeft = Offset(x - size.width, y),
                        size = Size(size.width * 1.6f, 14.dp.toPx()),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(7.dp.toPx()),
                    )
                }
            }
            val comprimento = 16.dp.toPx()
            gotas.forEach { (x0, y0, v) ->
                val queda = size.height * 1.4f * v
                val y = (y0 * (size.height + comprimento) + t * queda) % (size.height + comprimento) - comprimento
                val x = (x0 * size.width + y * 0.18f) % size.width
                drawLine(
                    Color(0xFFBFD8FF).copy(alpha = 0.55f),
                    Offset(x, y), Offset(x - comprimento * 0.18f, y + comprimento * v),
                    strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round,
                )
            }
            flocos.forEach { (x0, y0, v) ->
                val queda = size.height * 0.18f * v
                val y = (y0 * size.height + t * queda) % size.height
                val x = x0 * size.width + sin(t * 1.4f * v + x0 * 9f) * 10.dp.toPx()
                drawCircle(Color.White.copy(alpha = 0.85f), radius = 1.6.dp.toPx() * v + 0.6f, center = Offset(x, y))
            }
            if (raio) {
                // o clarao: duas piscadas rapidas a cada 6 s, e o raio desenhado na primeira
                val ciclo = t % 6f
                val clarao = when {
                    ciclo < 0.08f -> 0.55f
                    ciclo in 0.16f..0.22f -> 0.35f
                    else -> 0f
                }
                if (clarao > 0f) {
                    drawRect(Color.White.copy(alpha = clarao * 0.5f))
                    val x = size.width * 0.3f
                    val p = Path().apply {
                        moveTo(x, size.height * 0.18f)
                        lineTo(x - 18.dp.toPx(), size.height * 0.42f)
                        lineTo(x + 4.dp.toPx(), size.height * 0.42f)
                        lineTo(x - 14.dp.toPx(), size.height * 0.7f)
                    }
                    drawPath(p, Color.White.copy(alpha = clarao + 0.3f), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            // a base do ceu some no fundo da folha
            drawRect(Brush.verticalGradient(0.55f to Color.Transparent, 1f to FundoClima))
        }
        // a pegada para arrastar, por cima do ceu
        Box(
            Modifier.align(Alignment.TopCenter).padding(top = 10.dp).size(width = 36.dp, height = 4.dp)
                .clip(CircleShape).background(Color.White.copy(alpha = 0.45f)),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 10.dp)) {
            Text(agora.cidade.uppercase(), style = cartaz(18.sp, Texto.copy(alpha = 0.9f)))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "${graus.value.toInt()}°",
                    style = TextStyle(fontFamily = FonteUivo, fontSize = 112.sp, lineHeight = 104.sp, color = Texto, shadow = SombraTexto),
                )
                Column(Modifier.padding(start = 14.dp, bottom = 18.dp)) {
                    Text(Tempo.descricao(agora.codigo).uppercase(), style = cartaz(22.sp))
                    Text(
                        "máx ${agora.maxima}$unidade  ·  mín ${agora.minima}$unidade",
                        color = Texto.copy(alpha = 0.8f), fontSize = 13.5.sp, style = TextStyle(shadow = SombraTexto),
                    )
                }
            }
        }
    }
}

private fun DrawScope.desenharSol(t: Float) {
    val centro = Offset(size.width * 0.78f, size.height * 0.3f)
    val r = 30.dp.toPx()
    val pulso = 1f + 0.08f * sin(t * 2f)
    drawCircle(Brush.radialGradient(listOf(SOL.copy(alpha = 0.45f), Color.Transparent), centro, r * 3.2f * pulso), r * 3.2f * pulso, centro)
    rotate(t * 6f, centro) {
        repeat(12) { i ->
            val a = i * (2 * PI / 12).toFloat()
            val de = r * 1.35f
            val ate = r * (if (i % 2 == 0) 1.85f else 1.65f)
            drawLine(
                SOL.copy(alpha = 0.8f),
                Offset(centro.x + cos(a) * de, centro.y + sin(a) * de),
                Offset(centro.x + cos(a) * ate, centro.y + sin(a) * ate),
                strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round,
            )
        }
    }
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE89A), SOL), centro, r), r, centro)
}

private fun DrawScope.desenharLua(ceu: Color) {
    val centro = Offset(size.width * 0.78f, size.height * 0.3f)
    val r = 26.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(Color(0x55E9E3FF), Color.Transparent), centro, r * 3f), r * 3f, centro)
    drawCircle(Color(0xFFF1EDFF), r, centro)
    // a sombra que faz a lua crescente
    drawCircle(ceu, r * 0.92f, Offset(centro.x + r * 0.5f, centro.y - r * 0.28f))
}

/** Uma nuvem feita de bolhas, passando devagar da esquerda para a direita. */
private fun DrawScope.desenharNuvem(t: Float, i: Int, total: Int, dia: Boolean) {
    val largura = size.width * (0.42f + 0.1f * (i % 2))
    val velocidade = (9f + i * 4f).dp.toPx()
    val inicio = size.width * (i.toFloat() / total)
    val x = ((inicio + t * velocidade) % (size.width + largura)) - largura
    val y = size.height * (0.16f + 0.13f * i)
    val cor = (if (dia) Color.White else Color(0xFF9AA6C2)).copy(alpha = if (dia) 0.82f - i * 0.1f else 0.35f)
    val h = largura * 0.32f
    drawRoundRect(cor, Offset(x, y + h * 0.45f), Size(largura, h * 0.55f), androidx.compose.ui.geometry.CornerRadius(h * 0.3f))
    drawCircle(cor, h * 0.42f, Offset(x + largura * 0.3f, y + h * 0.55f))
    drawCircle(cor, h * 0.55f, Offset(x + largura * 0.55f, y + h * 0.42f))
    drawCircle(cor, h * 0.36f, Offset(x + largura * 0.78f, y + h * 0.62f))
}

// ---------------------------------------------------------------- detalhes de agora

@Composable
private fun Detalhes(s: Semana, unidade: String) {
    val itens = listOfNotNull(
        s.sensacao?.let { "Sensação" to "$it$unidade" },
        s.umidade?.let { "Umidade" to "$it%" },
        s.vento?.let { "Vento" to "$it ${if (unidade == "°F") "mph" else "km/h"}" },
        s.uv?.let { "UV" to "$it · ${nivelUv(it)}" },
    )
    if (itens.isEmpty()) return
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)) {
        itens.forEachIndexed { i, (rotulo, valor) ->
            Column(Modifier.weight(1f).entrada(i, atraso = 60L)) {
                Text(rotulo, color = TextoFraco, fontSize = 12.sp)
                Text(valor, style = cartaz(22.sp).copy(shadow = null), maxLines = 1)
            }
        }
    }
}

private fun nivelUv(uv: Int) = when {
    uv <= 2 -> "baixo"
    uv <= 5 -> "médio"
    uv <= 7 -> "alto"
    else -> "forte"
}

// ---------------------------------------------------------------- as proximas horas

/**
 * As proximas 24 horas: a hora, o desenho do tempo e a chuva em colunas; no meio, a
 * curva da temperatura (do azul do frio ao laranja do calor) que se desenha ao abrir.
 */
@Composable
private fun CurvaDasHoras(s: Semana) {
    val horas = s.horas
    if (horas.isEmpty()) return
    val medidor = rememberTextMeasurer()
    val desenho = remember { Animatable(0f) }
    LaunchedEffect(Unit) { desenho.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val coluna = 58.dp
    val menor = horas.minOf { it.graus }
    val maior = horas.maxOf { it.graus }
    Box(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        Row {
            horas.forEachIndexed { i, h ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(coluna)) {
                    Text(
                        if (i == 0) "Agora" else h.hora.format(HH) + "h",
                        color = if (i == 0) Texto else TextoFraco, fontSize = 12.5.sp,
                        fontWeight = if (i == 0) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    Box(Modifier.padding(vertical = 8.dp)) { IconeTempo(h.codigo, h.dia, 24.dp) }
                    // o espaco da curva (desenhada por cima de todas as colunas)
                    Box(Modifier.height(86.dp))
                    Text(if (h.chuva >= 20) "${h.chuva}%" else " ", color = FRIO, fontSize = 11.5.sp)
                }
            }
        }
        Canvas(Modifier.matchParentSize()) {
            val topo = 18.sp.toPx() + 16.dp.toPx() + 24.dp.toPx()
            val alto = 86.dp.toPx()
            val passo = coluna.toPx()
            val faixa = (maior - menor).coerceAtLeast(1).toFloat()
            fun ponto(i: Int): Offset {
                val f = (horas[i].graus - menor) / faixa
                return Offset(passo * i + passo / 2, topo + 26.dp.toPx() + (1f - f) * (alto - 34.dp.toPx()))
            }
            val linha = Path()
            val area = Path()
            for (i in horas.indices) {
                val p = ponto(i)
                if (i == 0) {
                    linha.moveTo(p.x, p.y); area.moveTo(p.x, topo + alto); area.lineTo(p.x, p.y)
                } else {
                    val a = ponto(i - 1)
                    val meio = (a.x + p.x) / 2
                    linha.cubicTo(meio, a.y, meio, p.y, p.x, p.y)
                    area.cubicTo(meio, a.y, meio, p.y, p.x, p.y)
                }
            }
            area.lineTo(ponto(horas.lastIndex).x, topo + alto)
            area.close()
            val gradiente = Brush.verticalGradient(listOf(CALOR, FRIO), startY = topo + 26.dp.toPx(), endY = topo + alto - 8.dp.toPx())
            // a curva se desenha da esquerda para a direita
            clipRect(right = size.width * desenho.value) {
                drawPath(area, Brush.verticalGradient(listOf(CALOR.copy(alpha = 0.22f), Color.Transparent), startY = topo, endY = topo + alto))
                drawPath(linha, gradiente, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                for (i in horas.indices) {
                    val p = ponto(i)
                    drawCircle(FundoClima, 4.5.dp.toPx(), p)
                    drawCircle(androidx.compose.ui.graphics.lerp(FRIO, CALOR, (horas[i].graus - menor) / faixa), 3.dp.toPx(), p)
                    val rotulo = medidor.measure("${horas[i].graus}°", TextStyle(color = Texto, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                    drawText(rotulo, topLeft = Offset(p.x - rotulo.size.width / 2f, p.y - rotulo.size.height - 4.dp.toPx()))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- o sol

/** O arco do dia: do nascer ao por do sol, com o sol onde ele esta agora. */
@Composable
private fun ArcoDoSol(nascer: LocalDateTime, por: LocalDateTime) {
    val zona = ZoneId.systemDefault()
    val ini = nascer.atZone(zona).toInstant().toEpochMilli()
    val fim = por.atZone(zona).toInstant().toEpochMilli()
    val agora = System.currentTimeMillis()
    val alvo = ((agora - ini).toFloat() / (fim - ini).coerceAtLeast(1)).coerceIn(0f, 1f)
    val anda = remember { Animatable(0f) }
    LaunchedEffect(alvo) { anda.animateTo(alvo, tween(1400, easing = FastOutSlowInEasing)) }
    val noite = agora < ini || agora > fim
    val pulso by rememberInfiniteTransition(label = "sol").animateFloat(0.85f, 1.15f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "p")
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val r = minOf(size.width / 2 - 16.dp.toPx(), size.height - 14.dp.toPx())
            val centro = Offset(size.width / 2, size.height - 6.dp.toPx())
            val canto = Offset(centro.x - r, centro.y - r)
            drawLine(Texto.copy(alpha = 0.15f), Offset(0f, centro.y), Offset(size.width, centro.y), strokeWidth = 1.dp.toPx())
            drawArc(
                Texto.copy(alpha = 0.22f), 180f, 180f, false, canto, Size(r * 2, r * 2),
                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))),
            )
            drawArc(
                Brush.horizontalGradient(listOf(CALOR, SOL), startX = centro.x - r, endX = centro.x + r),
                180f, 180f * anda.value, false, canto, Size(r * 2, r * 2),
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
            )
            val angulo = PI + PI * anda.value
            val p = Offset(centro.x + (r * cos(angulo)).toFloat(), centro.y + (r * sin(angulo)).toFloat())
            val cor = if (noite) Lilas else SOL
            drawCircle(Brush.radialGradient(listOf(cor.copy(alpha = 0.55f), Color.Transparent), p, 22.dp.toPx() * pulso), 22.dp.toPx() * pulso, p)
            drawCircle(cor, 7.dp.toPx(), p)
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Nasce", color = TextoFraco, fontSize = 12.sp)
                Text(nascer.format(HHMM), style = cartaz(20.sp).copy(shadow = null))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Se põe", color = TextoFraco, fontSize = 12.sp)
                Text(por.format(HHMM), style = cartaz(20.sp).copy(shadow = null))
            }
        }
    }
}

// ---------------------------------------------------------------- os 7 dias

/** Um dia: o nome, o desenho, a chuva, a minima, a barrinha (crescendo) e a maxima. */
@Composable
private fun LinhaDia(d: DiaPrevisto, i: Int, minSemana: Int, maxSemana: Int, unidade: String) {
    val nome = when (d.data) {
        LocalDate.now() -> "Hoje"
        LocalDate.now().plusDays(1) -> "Amanhã"
        else -> d.data.format(DIA_SEMANA).replace(".", "").replaceFirstChar { it.uppercase() }
    }
    val cresce = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(200L + i * 70L)
        cresce.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().entrada(i, atraso = 50L).padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Text(nome.uppercase(), style = cartaz(19.sp, if (i == 0) Texto else Texto.copy(alpha = 0.85f)).copy(shadow = null), modifier = Modifier.width(78.dp))
        IconeTempo(d.codigo, true, 24.dp)
        Text(if (d.chuva >= 20) "${d.chuva}%" else "", color = FRIO, fontSize = 12.sp, modifier = Modifier.width(46.dp).padding(start = 8.dp))
        Text("${d.minima}°", color = TextoFraco, fontSize = 15.sp, modifier = Modifier.width(34.dp))
        // a barrinha: a faixa do dia dentro da faixa da semana, crescendo do meio dela
        Canvas(Modifier.weight(1f).height(6.dp)) {
            val total = (maxSemana - minSemana).coerceAtLeast(1).toFloat()
            val ini = (d.minima - minSemana) / total
            val fim = (d.maxima - minSemana) / total
            val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
            drawRoundRect(Texto.copy(alpha = 0.10f), cornerRadius = r)
            val meio = (ini + fim) / 2
            val meia = ((fim - ini).coerceAtLeast(0.06f) / 2) * cresce.value
            val x0 = (meio - meia) * size.width
            val x1 = (meio + meia) * size.width
            if (x1 > x0) {
                drawRoundRect(
                    Brush.horizontalGradient(listOf(lerpCor(ini), lerpCor(fim)), startX = x0, endX = x1),
                    topLeft = Offset(x0, 0f), size = Size(x1 - x0, size.height), cornerRadius = r,
                )
            }
        }
        Text("${d.maxima}$unidade", color = Texto, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 12.dp).width(44.dp))
    }
}

/** Do azul (frio) ao laranja (calor). */
private fun lerpCor(f: Float): Color = androidx.compose.ui.graphics.lerp(FRIO, CALOR, f.coerceIn(0f, 1f))

// ---------------------------------------------------------------- carregando

/** Sem previsao guardada ainda (primeira vez): barras pulsando no lugar das partes. */
@Composable
private fun Esqueleto() {
    val pulso by rememberInfiniteTransition(label = "esqueleto").animateFloat(0.05f, 0.13f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "a")
    Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        listOf(0.9f, 1f, 0.7f, 1f, 1f, 1f, 1f).forEachIndexed { i, w ->
            Box(
                Modifier.padding(vertical = 7.dp).fillMaxWidth(w).height(if (i == 1) 90.dp else 18.dp)
                    .clip(RoundedCornerShape(9.dp)).graphicsLayer { alpha = 1f }.background(Texto.copy(alpha = pulso)),
            )
        }
    }
}
