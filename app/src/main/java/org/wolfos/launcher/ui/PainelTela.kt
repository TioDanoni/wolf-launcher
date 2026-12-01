package org.wolfos.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.wolfos.launcher.avisos.Musica
import org.wolfos.launcher.dados.Aparelho
import org.wolfos.launcher.dados.Armazenamento
import org.wolfos.launcher.dados.Bateria
import org.wolfos.launcher.dados.Evento
import org.wolfos.launcher.dados.Lanterna
import org.wolfos.launcher.dados.Nota
import org.wolfos.launcher.dados.PartePainel
import org.wolfos.launcher.dados.Previsao
import org.wolfos.launcher.dados.Tempo
import org.wolfos.launcher.dados.TimerWolf
import org.wolfos.launcher.dados.WidgetSalvo
import org.wolfos.launcher.dados.interpretar
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Tudo o que o Painel mostra. */
class EstadoPainel(
    val previsao: Previsao?,
    val unidade: String,
    val aparelhos: List<Aparelho>,
    val temBluetooth: Boolean,
    val timer: TimerWolf,
    /** Muda quando o timer muda (a tela le de novo). */
    val timerMudou: Int,
    val musica: Musica?,
    val notas: List<Nota>,
    val eventos: List<Evento>,
    val temAgenda: Boolean,
    val widgets: List<WidgetSalvo>,
    val ordem: List<PartePainel>,
    val escondidas: Set<PartePainel>,
    /** 0 = pequeno, 1 = medio, 2 = grande (so das partes que tem tamanho). */
    val tamanhos: Map<PartePainel, Int> = emptyMap(),
    /** Os apps de casa inteligente instalados. */
    val casa: List<org.wolfos.launcher.dados.AppInfo> = emptyList(),
    /** A rotina ligada agora ("Trabalho"), ou nula. */
    val rotina: String? = null,
    /** Quando o Modo Caca acaba (0 = desligado). */
    val cacaAte: Long = 0L,
)

/** O que o Painel faz. */
class AcoesPainel(
    val voltar: () -> Unit,
    val abrirClima: () -> Unit,
    val pedirBluetooth: () -> Unit,
    val scanner: () -> Unit,
    val comecarTimer: (Int, String) -> Unit,
    val pararTimer: () -> Unit,
    val alternarCrono: () -> Unit,
    val zerarCrono: () -> Unit,
    val acoesPlayer: AcoesPlayer,
    val adicionarNota: (String, Boolean) -> Unit,
    val alternarNota: (Long) -> Unit,
    val apagarNota: (Long) -> Unit,
    val limparFeitas: () -> Unit,
    val abrirEvento: (Evento) -> Unit,
    val entrarEvento: (Evento) -> Unit,
    val permitirAgenda: () -> Unit,
    val acoesWidgets: AcoesWidgets,
    val moverParte: (PartePainel, Int) -> Unit,
    val alternarParte: (PartePainel) -> Unit,
    val tamanhoParte: (PartePainel, Int) -> Unit = { _, _ -> },
    val abrirApp: (org.wolfos.launcher.dados.AppInfo) -> Unit = {},
    val comecarCaca: (Int) -> Unit = {},
    val pararCaca: () -> Unit = {},
    val buscarNaWeb: (String) -> Unit = {},
)

private val HM = DateTimeFormatter.ofPattern("HH:mm")

/**
 * O Painel (deslizar para a esquerda): a central de ferramentas. Clima e bateria,
 * controles rapidos (lanterna, timer, scanner, calculadora), o timer correndo, a musica,
 * notas e tarefas, os proximos compromissos, o armazenamento e os widgets do Android.
 * Cada parte pode ser reordenada ou escondida em "Personalizar painel".
 */
@Composable
fun PainelTela(estado: EstadoPainel, acoes: AcoesPainel) {
    var personalizando by remember { mutableStateOf(false) }
    var escolhendoTimer by remember { mutableStateOf(false) }
    AreaDeGestos(
        aoDeslizar = { dx, dy -> if (direcao(dx, dy) == 0 && dx > 0) acoes.voltar() },
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 6.dp)) {
                TituloTela("Painel", Modifier.weight(1f))
                estado.rotina?.let { r ->
                    Text(
                        "MODO ${r.uppercase()}", style = cartaz(15.sp, MaterialTheme.colorScheme.primary).copy(shadow = null),
                        modifier = Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape).padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                BotaoIcone(Icons.Outlined.Tune, "Personalizar painel") { personalizando = true }
            }
            var i = 0
            for (parte in estado.ordem) {
                if (parte in estado.escondidas) continue
                val visivel = when (parte) {
                    PartePainel.MUSICA -> estado.musica != null
                    PartePainel.CASA -> estado.casa.isNotEmpty()
                    else -> true
                }
                if (!visivel) continue
                key(parte) {
                    Column(Modifier.entrada(i++, atraso = 45L)) {
                        when (parte) {
                            PartePainel.ENERGIA -> LinhaEnergia(estado, acoes)
                            PartePainel.SOM_LUZ -> SomELuz()
                            PartePainel.ATALHOS -> Atalhos(estado, acoes)
                            PartePainel.TIMER_CALCULO -> TimerECalculo(estado, acoes) { escolhendoTimer = true }
                            PartePainel.NOTAS -> BlocoNotas(estado.notas, acoes, estado.tamanhos[PartePainel.NOTAS] ?: 1)
                            PartePainel.COPIADO -> BlocoCopiado(acoes)
                            PartePainel.CASA -> BlocoCasa(estado.casa, estado.tamanhos[PartePainel.CASA] ?: 1, acoes.abrirApp)
                            PartePainel.MUSICA -> estado.musica?.let { m -> Bloco { Player(m, acoes.acoesPlayer) } }
                            PartePainel.AGENDA -> Bloco { Proximos(estado, acoes) }
                            PartePainel.WIDGETS -> WidgetsDoAndroid(estado.widgets, acoes.acoesWidgets)
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
                    .clip(CircleShape)
                    .clickable { personalizando = true }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Outlined.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Personalizar painel", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
    if (personalizando) Personalizar(estado, acoes) { personalizando = false }
    if (escolhendoTimer) EscolherTimer(estado.timer, acoes) { escolhendoTimer = false }
}

// ---------------------------------------------------------------- pecas comuns

@Composable
private fun Titulo(texto: String, modifier: Modifier = Modifier, fim: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().padding(start = 6.dp, end = 0.dp, top = 12.dp, bottom = 4.dp)) {
        Text(texto, style = cartaz(17.sp, MaterialTheme.colorScheme.primary).copy(shadow = null), modifier = Modifier.weight(1f))
        fim?.invoke()
    }
}

@Composable
private fun BotaoIcone(icone: ImageVector, descricao: String, cor: Color = MaterialTheme.colorScheme.primary, aoTocar: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(42.dp).clip(CircleShape).clickable(onClick = aoTocar),
    ) { Icon(icone, contentDescription = descricao, tint = cor, modifier = Modifier.size(22.dp)) }
}

/** Uma barra fina de progresso, no degrade da paleta. */
@Composable
private fun Barra(parte: Float, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(parte.coerceIn(0f, 1f), label = "barra")
    Box(modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Texto.copy(alpha = 0.12f))) {
        Box(Modifier.fillMaxWidth(p).height(4.dp).clip(CircleShape).background(degradeH()))
    }
}

/** Le de novo a cada intervalo, enquanto o Painel esta aberto. */
@Composable
private fun <T> aCada(ms: Long, chave: Any? = null, ler: () -> T): T {
    val v by produceState(ler(), chave) {
        while (true) {
            value = ler()
            delay(ms)
        }
    }
    return v
}

// ---------------------------------------------------------------- timer

private fun relogio(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s % 3600 / 60, s % 60) else "%02d:%02d".format(s / 60, s % 60)
}

/** Escolher o timer: os tempos comuns, o Pomodoro e o cronometro. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EscolherTimer(t: TimerWolf, acoes: AcoesPainel, aoFechar: () -> Unit) {
    Folha(aoFechar) {
        Text("Timer", style = cartaz(28.sp).copy(shadow = null), modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
        SecaoMenu("Contagem regressiva")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            for (m in listOf(1, 3, 5, 10, 15, 20, 30, 45, 60)) {
                Pilula(if (m == 60) "1 h" else "$m min", destaque = false) { acoes.comecarTimer(m, "Timer de $m min"); aoFechar() }
            }
        }
        SecaoMenu("Foco")
        LinhaMenu(Icons.Outlined.Timer, "Pomodoro", "25 min de foco; depois, uma pausa de 5") { acoes.comecarTimer(25, "Pomodoro"); aoFechar() }
        LinhaMenu(Icons.Outlined.Timer, "Pausa curta", "5 min") { acoes.comecarTimer(5, "Pausa"); aoFechar() }
        SecaoMenu("Cronômetro")
        LinhaMenu(
            Icons.Outlined.Timer, if (t.cronoInicio > 0) "Pausar o cronômetro" else "Começar o cronômetro",
            "conta no próprio Painel",
        ) { acoes.alternarCrono(); aoFechar() }
    }
}

// ---------------------------------------------------------------- compromissos e espaco

@Composable
private fun Proximos(estado: EstadoPainel, acoes: AcoesPainel) {
    RotuloBloco("Próximos compromissos")
    when {
        !estado.temAgenda -> Text(
            "Permitir ver a agenda", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp,
            style = TextStyle(textDecoration = TextDecoration.Underline),
            modifier = Modifier.clickable(onClick = acoes.permitirAgenda),
        )
        estado.eventos.isEmpty() -> Text("Nada nas próximas 24 h.", color = TextoFraco, fontSize = 13.5.sp, modifier = Modifier)
        else -> for (e in estado.eventos.take(when (estado.tamanhos[PartePainel.AGENDA] ?: 1) { 0 -> 2; 1 -> 4; else -> 8 })) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { acoes.abrirEvento(e) }.padding(vertical = 8.dp),
            ) {
                Text(
                    if (e.diaInteiro) "dia" else LocalDateTime.ofInstant(Instant.ofEpochMilli(e.inicio), ZoneId.systemDefault()).format(HM),
                    color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(52.dp),
                )
                Text(e.titulo, color = Texto, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (e.link != null) {
                    Text(
                        "Entrar", color = MaterialTheme.colorScheme.primary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(CircleShape).clickable { acoes.entrarEvento(e) }.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- casa inteligente

// ---------------------------------------------------------------- widgets do Android

@Composable
private fun WidgetsDoAndroid(widgets: List<WidgetSalvo>, acoes: AcoesWidgets) {
    var escolhendo by remember { mutableStateOf(false) }
    Titulo("Widgets") { BotaoIcone(Icons.Outlined.Add, "Adicionar widget") { escolhendo = true } }
    if (widgets.isEmpty()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp).clip(RoundedCornerShape(12.dp)).clickable { escolhendo = true }.padding(vertical = 6.dp),
        ) {
            Icon(Icons.Outlined.Widgets, contentDescription = null, tint = TextoFraco, modifier = Modifier.size(18.dp))
            Text("Adicionar um widget do Android", color = TextoFraco, fontSize = 13.5.sp, modifier = Modifier.padding(start = 10.dp))
        }
    }
    for (w in widgets) key(w.id) { WidgetAndroid(w, acoes) }
    if (escolhendo) EscolherWidget(aoEscolher = { info -> escolhendo = false; acoes.adicionar(info) }, aoFechar = { escolhendo = false })
}

// ---------------------------------------------------------------- personalizar

@Composable
private fun Personalizar(estado: EstadoPainel, acoes: AcoesPainel, aoFechar: () -> Unit) {
    Folha(aoFechar) {
        Text("Personalizar painel", style = cartaz(28.sp).copy(shadow = null), modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
        Text(
            "A chave mostra ou esconde cada parte; as setas mudam a ordem; P, M e G mudam o tamanho. Timer e música só aparecem quando estão em uso.",
            color = TextoFraco, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
        )
        estado.ordem.forEachIndexed { i, p ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)) {
                Text(p.titulo, color = if (p in estado.escondidas) TextoFraco else Texto, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (p.temTamanho) {
                    val atual = estado.tamanhos[p] ?: 1
                    listOf("P", "M", "G").forEachIndexed { t, letra ->
                        Text(
                            letra,
                            color = if (t == atual) MaterialTheme.colorScheme.primary else TextoFraco,
                            fontSize = 14.sp, fontWeight = if (t == atual) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clip(CircleShape).clickable { acoes.tamanhoParte(p, t) }.padding(horizontal = 8.dp, vertical = 8.dp),
                        )
                    }
                }
                BotaoIcone(Icons.Outlined.KeyboardArrowUp, "Subir", if (i > 0) Texto else TextoFraco.copy(alpha = 0.3f)) { acoes.moverParte(p, -1) }
                BotaoIcone(Icons.Outlined.KeyboardArrowDown, "Descer", if (i < estado.ordem.lastIndex) Texto else TextoFraco.copy(alpha = 0.3f)) { acoes.moverParte(p, 1) }
                Spacer(Modifier.width(6.dp))
                ChaveWolf(p !in estado.escondidas) { acoes.alternarParte(p) }
            }
        }
    }
}

// ---------------------------------------------------------------- os blocos (Painel em bento)

private val FormaBloco = RoundedCornerShape(22.dp)

/**
 * Um bloco do Painel: vidro bem leve com contorno fino (o wallpaper aparece atras).
 * Ligado, ele enche com o degrade da paleta.
 */
@Composable
private fun Bloco(
    modifier: Modifier = Modifier,
    ligado: Boolean = false,
    aoTocar: (() -> Unit)? = null,
    preenchimento: androidx.compose.ui.unit.Dp = 16.dp,
    conteudo: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val cor = MaterialTheme.colorScheme.primary
    val segunda = MaterialTheme.colorScheme.secondary
    val toque = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val apertado by toque.collectIsPressedAsState()
    val escala by animateFloatAsState(if (apertado) 0.97f else 1f, label = "bloco")
    Column(
        modifier
            .fillMaxWidth()
            .androidx_graphicsLayer(escala)
            .clip(FormaBloco)
            .background(if (ligado) Brush.linearGradient(listOf(cor, segunda)) else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.075f), Color.White.copy(alpha = 0.035f))))
            .border(1.dp, if (ligado) Color.Transparent else Color.White.copy(alpha = 0.16f), FormaBloco)
            .then(if (aoTocar != null) Modifier.clickable(interactionSource = toque, indication = null, onClick = aoTocar) else Modifier)
            .padding(preenchimento),
        content = conteudo,
    )
}

private fun Modifier.androidx_graphicsLayer(escala: Float): Modifier =
    this.then(Modifier.graphicsLayer { scaleX = escala; scaleY = escala })

/** O nome pequeno de um bloco, na fonte de cartaz. */
@Composable
private fun RotuloBloco(texto: String, cor: Color = TextoFraco, modifier: Modifier = Modifier) {
    Text(texto.uppercase(), style = cartaz(15.sp, cor).copy(shadow = null), modifier = modifier)
}

/** O valor grande de um bloco ("54%", "24:38"). */
@Composable
private fun Grandao(texto: String, tamanho: androidx.compose.ui.unit.TextUnit = 30.sp, cor: Color = Texto, modifier: Modifier = Modifier) {
    Text(texto, style = cartaz(tamanho, cor).copy(shadow = null), maxLines = 1, modifier = modifier)
}

// ---- energia: a bateria (com os fones e o espaco) e, ao lado, lanterna e Nao perturbe

@Composable
private fun LinhaEnergia(estado: EstadoPainel, acoes: AcoesPainel) {
    val contexto = LocalContext.current
    val cor = MaterialTheme.colorScheme.primary
    val segunda = MaterialTheme.colorScheme.secondary
    val bateria = aCada(30_000) { Bateria.estado(contexto) }
    val (livre, total) = aCada(60_000) { Armazenamento.agora() }
    var lanterna by remember { mutableStateOf(Lanterna.ligada) }
    val naoPerturbe = aCada(1500) { org.wolfos.launcher.dados.Controles.naoPerturbe(contexto) }
    var naoPerturbeAgora by remember(naoPerturbe) { mutableStateOf(naoPerturbe) }
    Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Bloco(Modifier.weight(1f).fillMaxHeight()) {
            val (pct, carregando) = bateria ?: (0 to false)
            val anda by animateFloatAsState(pct / 100f, androidx.compose.animation.core.tween(900), label = "bat")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val traco = 6.dp.toPx()
                        val area = androidx.compose.ui.geometry.Size(size.width - traco, size.height - traco)
                        val canto = androidx.compose.ui.geometry.Offset(traco / 2, traco / 2)
                        drawArc(Color.White.copy(alpha = 0.14f), 0f, 360f, false, canto, area, style = androidx.compose.ui.graphics.drawscope.Stroke(traco))
                        drawArc(
                            Brush.sweepGradient(listOf(cor, segunda, cor)), -90f, 360f * anda, false, canto, area,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(traco, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                        )
                    }
                    Grandao("$pct%", 21.sp, if (pct <= 15 && !carregando) Perigo else Texto)
                }
                Column(Modifier.padding(start = 12.dp)) {
                    RotuloBloco("Celular")
                    Grandao(if (carregando) "CARREGA" else "BATERIA", 20.sp)
                }
            }
            Box(Modifier.weight(1f))
            val fone = estado.aparelhos.firstOrNull { it.bateria != null } ?: estado.aparelhos.firstOrNull()
            when {
                fone != null -> {
                    Barra((fone.bateria ?: 0) / 100f)
                    Text(
                        fone.nome + (fone.bateria?.let { " · $it%" } ?: ""), color = TextoFraco, fontSize = 12.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp),
                    )
                }
                !estado.temBluetooth -> Text(
                    "Ver fones conectados", color = cor, fontSize = 12.5.sp,
                    style = TextStyle(textDecoration = TextDecoration.Underline),
                    modifier = Modifier.clickable(onClick = acoes.pedirBluetooth),
                )
                total > 0 -> {
                    Barra(1f - livre.toFloat() / total)
                    Text("${Armazenamento.texto(livre)} livres", color = TextoFraco, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BlocoBotao(
                if (lanterna) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff, "Lanterna", lanterna, Modifier.weight(1f),
            ) { Lanterna.alternar(contexto); lanterna = Lanterna.ligada }
            BlocoBotao(
                Icons.Outlined.DoNotDisturbOn, "Não perturbe", naoPerturbeAgora, Modifier.weight(1f),
                sub = if (!org.wolfos.launcher.dados.Controles.podeNaoPerturbe(contexto)) "toque para permitir" else null,
            ) {
                org.wolfos.launcher.dados.Controles.alternarNaoPerturbe(contexto)
                if (org.wolfos.launcher.dados.Controles.podeNaoPerturbe(contexto)) naoPerturbeAgora = !naoPerturbeAgora
            }
        }
    }
}

/** Um bloco que e um botao de liga/desliga: o desenho e o nome lado a lado. */
@Composable
private fun BlocoBotao(icone: ImageVector, nome: String, ligado: Boolean, modifier: Modifier = Modifier, sub: String? = null, aoTocar: () -> Unit) {
    Bloco(modifier.fillMaxHeight(), ligado = ligado, aoTocar = aoTocar, preenchimento = 14.dp) {
        Box(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icone, contentDescription = null, tint = if (ligado) Fundo else Texto, modifier = Modifier.size(22.dp))
            Column(Modifier.padding(start = 10.dp)) {
                Text(nome.uppercase(), style = cartaz(18.sp, if (ligado) Fundo else Texto).copy(shadow = null), maxLines = 1)
                if (sub != null) Text(sub, color = if (ligado) Fundo.copy(alpha = 0.7f) else TextoFraco, fontSize = 11.sp, maxLines = 1)
            }
        }
        Box(Modifier.weight(1f))
    }
}

// ---- volume e brilho: barras grossas que se arrastam

@Composable
private fun SomELuz() {
    val contexto = LocalContext.current
    val podeBrilho = aCada(1500) { org.wolfos.launcher.dados.Controles.podeMudarSistema(contexto) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BarraArrastavel(
            Icons.Outlined.VolumeUp, "Volume",
            ler = { org.wolfos.launcher.dados.Controles.volume(contexto) },
            mudar = { org.wolfos.launcher.dados.Controles.definirVolume(contexto, it) },
        )
        BarraArrastavel(
            Icons.Outlined.LightMode, "Brilho",
            ler = { org.wolfos.launcher.dados.Controles.brilho(contexto) },
            mudar = { org.wolfos.launcher.dados.Controles.definirBrilho(contexto, it) },
            bloqueada = if (podeBrilho) null else "toque para permitir",
            aoBloqueada = { org.wolfos.launcher.dados.Controles.pedirMudarSistema(contexto) },
        )
    }
}

/**
 * Uma barra grossa: o degrade enche ate o valor; arrastar (ou tocar) em qualquer ponto
 * muda na hora. Sem permissao, tocar leva para permitir.
 */
@Composable
private fun BarraArrastavel(
    icone: ImageVector,
    nome: String,
    ler: () -> Float,
    mudar: (Float) -> Unit,
    bloqueada: String? = null,
    aoBloqueada: () -> Unit = {},
) {
    val cor = MaterialTheme.colorScheme.primary
    val segunda = MaterialTheme.colorScheme.secondary
    var valor by remember { mutableStateOf(ler()) }
    var arrastando by remember { mutableStateOf(false) }
    // o valor de fora (botoes de volume do celular, brilho automatico) entra quando o dedo nao esta na barra
    val deFora = aCada(1200) { ler() }
    LaunchedEffect(deFora) { if (!arrastando) valor = deFora }
    val mostrado by animateFloatAsState(valor, if (arrastando) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(250), label = nome)
    var largura by remember { mutableStateOf(1f) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(FormaBloco)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), FormaBloco)
            .androidx_tamanho { largura = it }
            .then(
                if (bloqueada != null) Modifier.clickable(onClick = aoBloqueada)
                else Modifier.pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> arrastando = true; valor = (o.x / largura).coerceIn(0f, 1f); mudar(valor) },
                        onDragEnd = { arrastando = false },
                        onDragCancel = { arrastando = false },
                    ) { m, _ ->
                        m.consume()
                        valor = (m.position.x / largura).coerceIn(0f, 1f)
                        mudar(valor)
                    }
                }.pointerInput(Unit) {
                    detectTapGestures { o -> valor = (o.x / largura).coerceIn(0f, 1f); mudar(valor) }
                },
            ),
    ) {
        if (bloqueada == null) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(mostrado.coerceIn(0.001f, 1f)).padding(4.dp)
                    .clip(RoundedCornerShape(18.dp)).background(Brush.horizontalGradient(listOf(cor, segunda))),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            val sobre = bloqueada == null && mostrado > 0.25f
            Icon(icone, contentDescription = null, tint = if (sobre) Fundo else Texto, modifier = Modifier.size(20.dp))
            Text(nome.uppercase(), style = cartaz(19.sp, if (sobre) Fundo else Texto).copy(shadow = null), modifier = Modifier.padding(start = 10.dp).weight(1f))
            Text(
                bloqueada ?: "${(mostrado * 100).toInt()}%",
                style = if (bloqueada != null) TextStyle(color = TextoFraco, fontSize = 12.sp) else cartaz(19.sp, Texto).copy(shadow = null),
            )
        }
    }
}

private fun Modifier.androidx_tamanho(aoMedir: (Float) -> Unit): Modifier =
    this.then(Modifier.onSizeChanged { aoMedir(it.width.toFloat().coerceAtLeast(1f)) })

// ---- os quatro atalhos pequenos

@Composable
private fun Atalhos(estado: EstadoPainel, acoes: AcoesPainel) {
    val contexto = LocalContext.current
    val girando = aCada(1500) { org.wolfos.launcher.dados.Controles.girar(contexto) }
    var girarAgora by remember(girando) { mutableStateOf(girando) }
    val agora = aCada(15_000, estado.cacaAte) { System.currentTimeMillis() }
    val cacando = estado.cacaAte > agora
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Quadrado(Icons.Outlined.ScreenRotation, "Girar", girarAgora, Modifier.weight(1f)) {
            val podia = org.wolfos.launcher.dados.Controles.podeMudarSistema(contexto)
            org.wolfos.launcher.dados.Controles.alternarGirar(contexto)
            if (podia) girarAgora = !girarAgora
        }
        Quadrado(Icons.Outlined.TrackChanges, if (cacando) "${((estado.cacaAte - agora) / 60_000) + 1} min" else "Caça", cacando, Modifier.weight(1f)) {
            if (cacando) acoes.pararCaca() else acoes.comecarCaca(45)
        }
        Quadrado(Icons.Outlined.Wifi, "Internet", false, Modifier.weight(1f)) { org.wolfos.launcher.dados.Controles.abrirInternet(contexto) }
        Quadrado(Icons.Outlined.QrCodeScanner, "Scanner", false, Modifier.weight(1f), acoes.scanner)
    }
}

@Composable
private fun Quadrado(icone: ImageVector, nome: String, ligado: Boolean, modifier: Modifier, aoTocar: () -> Unit) {
    Bloco(modifier.aspectRatio(1f), ligado = ligado, aoTocar = aoTocar, preenchimento = 8.dp) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Icon(icone, contentDescription = nome, tint = if (ligado) Fundo else Texto, modifier = Modifier.size(24.dp))
        }
        Text(
            nome.uppercase(), style = cartaz(14.sp, if (ligado) Fundo else TextoFraco).copy(shadow = null), maxLines = 1,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 4.dp),
        )
    }
}

// ---- timer e calculadora, lado a lado

@Composable
private fun TimerECalculo(estado: EstadoPainel, acoes: AcoesPainel, abrirTimer: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(142.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BlocoTimer(estado, acoes, abrirTimer, Modifier.weight(1f).fillMaxHeight())
        BlocoCalculo(Modifier.weight(1f).fillMaxHeight())
    }
}

/** O timer: correndo, o tempo grande e "parar"; parado, os tempos de um toque. */
@Composable
private fun BlocoTimer(estado: EstadoPainel, acoes: AcoesPainel, abrirTimer: () -> Unit, modifier: Modifier) {
    val t = estado.timer
    val cor = MaterialTheme.colorScheme.primary
    val agora = aCada(1000, estado.timerMudou) { System.currentTimeMillis() }
    val correndo = t.fim > agora
    val crono = t.cronoInicio > 0 || t.cronoAcumulado > 0
    Bloco(modifier, aoTocar = abrirTimer) {
        RotuloBloco(if (correndo) t.rotulo else if (crono) "Cronômetro" else "Timer")
        when {
            correndo -> {
                Grandao(relogio(t.fim - agora), 40.sp)
                Box(Modifier.weight(1f))
                Barra(if (t.duracao > 0) 1f - (t.fim - agora).toFloat() / t.duracao else 0f)
                Text("Parar", color = cor, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp).clickable(onClick = acoes.pararTimer))
            }
            crono -> {
                Grandao(relogio(t.cronoAcumulado + if (t.cronoInicio > 0) agora - t.cronoInicio else 0), 40.sp)
                Box(Modifier.weight(1f))
                Row {
                    Text(if (t.cronoInicio > 0) "Pausar" else "Continuar", color = cor, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = acoes.alternarCrono))
                    Text("Zerar", color = TextoFraco, fontSize = 13.5.sp, modifier = Modifier.padding(start = 16.dp).clickable(onClick = acoes.zerarCrono))
                }
            }
            else -> {
                Grandao("00:00", 40.sp, Texto.copy(alpha = 0.35f))
                Box(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (m in listOf(5, 10, 25)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(34.dp).clip(CircleShape).border(1.5.dp, cor, CircleShape)
                                .clickable { acoes.comecarTimer(m, if (m == 25) "Pomodoro" else "Timer de $m min") },
                        ) { Text("$m", style = cartaz(16.sp, cor).copy(shadow = null)) }
                    }
                }
            }
        }
    }
}

/** A calculadora: escreve a conta e o resultado aparece grande, na hora. */
@Composable
private fun BlocoCalculo(modifier: Modifier) {
    val cor = MaterialTheme.colorScheme.primary
    var conta by remember { mutableStateOf("") }
    val resultado = remember(conta) { interpretar(conta).firstOrNull { it.simbolo == "=" }?.titulo }
    Bloco(modifier) {
        RotuloBloco("Calcular")
        BasicTextField(
            value = conta,
            onValueChange = { conta = it },
            singleLine = true,
            textStyle = TextStyle(color = Texto.copy(alpha = 0.85f), fontSize = 16.sp),
            cursorBrush = SolidColor(cor),
            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
            decorationBox = { campo ->
                Box {
                    if (conta.isEmpty()) Text("150 * 0,15", color = TextoFraco, fontSize = 16.sp)
                    campo()
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        Box(Modifier.weight(1f))
        Grandao(resultado ?: "", 36.sp, modifier = Modifier.align(Alignment.End))
    }
}

// ---- anotar: o campo sempre aberto e as tarefas embaixo

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BlocoNotas(notas: List<Nota>, acoes: AcoesPainel, tamanho: Int) {
    val cor = MaterialTheme.colorScheme.primary
    var texto by remember { mutableStateOf("") }
    var tarefa by remember { mutableStateOf(true) }
    var todas by remember { mutableStateOf(false) }
    val limite = when (tamanho) { 0 -> 2; 1 -> 4; else -> Int.MAX_VALUE }
    val feitas = notas.count { it.tarefa && it.feita }
    Bloco {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RotuloBloco("Anotar", modifier = Modifier.weight(1f))
            if (feitas > 0) Text("Limpar feitas", color = TextoFraco, fontSize = 12.sp, modifier = Modifier.clickable(onClick = acoes.limparFeitas))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            BasicTextField(
                value = texto,
                onValueChange = { texto = it },
                singleLine = true,
                textStyle = TextStyle(color = Texto, fontSize = 16.sp),
                cursorBrush = SolidColor(cor),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (texto.isNotBlank()) { acoes.adicionarNota(texto, tarefa); texto = "" } }),
                decorationBox = { campo ->
                    Box {
                        if (texto.isEmpty()) Text(if (tarefa) "Nova tarefa…" else "Nova nota…", color = TextoFraco, fontSize = 16.sp)
                        campo()
                    }
                },
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
            )
            // tocar troca entre tarefa (com caixinha) e nota
            Text(
                if (tarefa) "TAREFA" else "NOTA", style = cartaz(14.sp, cor).copy(shadow = null),
                modifier = Modifier.clip(CircleShape).clickable { tarefa = !tarefa }.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(Brush.horizontalGradient(listOf(cor, Color.Transparent))))
        val ordenadas = notas.sortedWith(compareBy<Nota> { if (it.tarefa && it.feita) 2 else if (it.tarefa) 0 else 1 }.thenByDescending { it.criada })
        for (n in if (todas) ordenadas else ordenadas.take(limite)) {
            key(n.id) {
                var apagar by remember { mutableStateOf(false) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = { if (n.tarefa) acoes.alternarNota(n.id) }, onLongClick = { apagar = !apagar })
                        .padding(vertical = 6.dp),
                ) {
                    if (n.tarefa) {
                        Icon(
                            if (n.feita) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, contentDescription = null,
                            tint = if (n.feita) cor else TextoFraco, modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Box(Modifier.padding(horizontal = 7.dp).size(6.dp).clip(CircleShape).background(cor))
                    }
                    Text(
                        n.texto, color = if (n.feita) TextoFraco else Texto, fontSize = 15.sp,
                        style = TextStyle(textDecoration = if (n.feita) TextDecoration.LineThrough else null),
                        modifier = Modifier.weight(1f).padding(start = 10.dp),
                    )
                    if (apagar) BotaoIcone(Icons.Outlined.Close, "Apagar", Perigo) { acoes.apagarNota(n.id) }
                }
            }
        }
        if (ordenadas.size > limite) {
            Text(
                if (todas) "Mostrar menos" else "Ver todas (${ordenadas.size})", color = cor, fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp).clickable { todas = !todas },
            )
        }
    }
}

// ---- o ultimo texto copiado

@Composable
private fun BlocoCopiado(acoes: AcoesPainel) {
    val contexto = LocalContext.current
    val cor = MaterialTheme.colorScheme.primary
    // o Android so deixa ler o que foi copiado com o launcher na frente: le de novo a cada pouco
    val texto = aCada(2000) { org.wolfos.launcher.dados.Controles.copiado(contexto) } ?: return
    Bloco {
        RotuloBloco("Copiado")
        Text(texto, color = Texto, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.align(Alignment.End).padding(top = 8.dp)) {
            Text("Pesquisar", color = cor, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { acoes.buscarNaWeb(texto) })
            Text("Enviar", color = cor, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 18.dp).clickable { org.wolfos.launcher.dados.Controles.enviar(contexto, texto) })
        }
    }
}

// ---- casa inteligente: os apps instalados, a um toque

@Composable
private fun BlocoCasa(apps: List<org.wolfos.launcher.dados.AppInfo>, tamanho: Int, abrir: (org.wolfos.launcher.dados.AppInfo) -> Unit) {
    val lado = when (tamanho) { 0 -> 36.dp; 1 -> 44.dp; else -> 56.dp }
    Bloco {
        RotuloBloco("Casa inteligente")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 10.dp)) {
            for (app in apps) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(lado + 22.dp).clip(RoundedCornerShape(14.dp)).clickable { abrir(app) }.padding(vertical = 2.dp),
                ) {
                    IconeApp(app, lado)
                    Text(app.nome, color = Texto.copy(alpha = 0.85f), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                }
            }
        }
    }
}
