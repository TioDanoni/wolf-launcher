package org.wolfos.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em

/**
 * O jeito da tela inicial. Poster: tudo na fonte de cartaz, em maiusculas, com a hora
 * enorme e as marcas de garra. Fenda: o relogio deitado na borda esquerda e o resto numa
 * coluna ao lado. Limpo: o relogio fino em cima (com os estilos de relogio dos ajustes).
 */
enum class EstiloInicio(val titulo: String) {
    POSTER("Pôster"),
    FENDA("Fenda"),
    LIMPO("Limpo"),
}

/** O estilo valendo para as pecas da tela inicial (fora dela, o Limpo). */
val LocalEstiloInicio = compositionLocalOf { EstiloInicio.LIMPO }

/** O texto de cartaz: a fonte condensada, com as letras um pouco abertas. */
fun cartaz(tamanho: TextUnit, cor: Color = Texto): TextStyle =
    TextStyle(fontFamily = FonteUivo, fontSize = tamanho, letterSpacing = 0.06.em, color = cor, shadow = SombraTexto)

/**
 * As marcas de garra (as do logo): [n] riscos inclinados que afinam para baixo. E a
 * assinatura do Poster: ao lado da data e nos apps com notificacao.
 */
@Composable
fun Garra(n: Int = 3, altura: Dp = 13.dp, cor: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier) {
    val passo = altura * 0.42f
    Canvas(modifier.size(width = passo * n + altura * 0.4f, height = altura)) {
        val h = size.height
        val inclina = h * 0.42f
        val grosso = h * 0.2f
        for (i in 0 until n) {
            val x = passo.toPx() * i
            drawPath(
                Path().apply {
                    moveTo(x + inclina, 0f)
                    lineTo(x + inclina + grosso, 0f)
                    lineTo(x + grosso * 0.25f, h)
                    lineTo(x, h)
                    close()
                },
                cor,
            )
        }
    }
}

/** O titulo de uma tela: as garras e o nome na fonte de cartaz (a assinatura do launcher). */
@Composable
fun TituloTela(texto: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Garra(3, 20.dp)
        Text(texto, style = cartaz(38.sp), maxLines = 1, modifier = Modifier.padding(start = 10.dp))
    }
}
