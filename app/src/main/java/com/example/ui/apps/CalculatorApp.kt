package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalJiskiiColors
import com.example.ui.theme.MonoFontFamily
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun CalculatorApp() {
    val shell = LocalJiskiiColors.current
    var expr by remember { mutableStateOf("0") }
    var result by remember { mutableStateOf("") }
    var devMode by remember { mutableStateOf(false) }

    fun evaluate(input: String): String {
        return runCatching {
            val sanitized = input.replace("×", "*").replace("÷", "/").replace(" ", "")
            val value = evalExpression(sanitized)
            if (value == value.toLong().toDouble()) value.toLong().toString()
            else "%.6f".format(value).trimEnd('0').trimEnd('.')
        }.getOrDefault("Error")
    }

    fun pressKey(k: String) {
        when (k) {
            "C" -> { expr = "0"; result = "" }
            "⌫" -> expr = if (expr.length <= 1) "0" else expr.dropLast(1)
            "=" -> {
                val r = evaluate(expr)
                result = r
                if (r != "Error") expr = r
            }
            "√" -> {
                val v = expr.toDoubleOrNull() ?: return
                expr = if (v >= 0) "%.6f".format(sqrt(v)).trimEnd('0').trimEnd('.') else "Error"
            }
            "x²" -> {
                val v = expr.toDoubleOrNull() ?: return
                expr = v.pow(2).let { if (it == it.toLong().toDouble()) it.toLong().toString() else "%.4f".format(it) }
            }
            "sin" -> {
                val v = expr.toDoubleOrNull() ?: return
                expr = "%.5f".format(sin(Math.toRadians(v))).trimEnd('0').trimEnd('.')
            }
            "cos" -> {
                val v = expr.toDoubleOrNull() ?: return
                expr = "%.5f".format(cos(Math.toRadians(v))).trimEnd('0').trimEnd('.')
            }
            else -> {
                expr = if (expr == "0" && k.all { it.isDigit() }) k else expr + k
                result = evaluate(expr).takeIf { it != "Error" }.orEmpty()
            }
        }
    }

    val intVal = expr.toDoubleOrNull()?.toLong()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = !devMode, onClick = { devMode = false }, label = { Text("Standard") })
            FilterChip(selected = devMode, onClick = { devMode = true }, label = { Text("Dev Base") })
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(shell.terminalBg)
                .padding(14.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = expr,
                fontFamily = MonoFontFamily,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.testTag("calc_display"),
            )
            if (devMode && intVal != null) {
                Spacer(Modifier.height(6.dp))
                Text("HEX: ${intVal.toString(16).uppercase()}", fontFamily = MonoFontFamily, fontSize = 11.sp, color = Color(0xFF00D2FF))
                Text("OCT: ${intVal.toString(8)}", fontFamily = MonoFontFamily, fontSize = 11.sp, color = Color(0xFFF59E0B))
                Text("BIN: ${intVal.toString(2)}", fontFamily = MonoFontFamily, fontSize = 11.sp, color = Color(0xFF10B981))
            } else {
                Text(
                    text = result,
                    fontFamily = MonoFontFamily,
                    fontSize = 14.sp,
                    color = shell.accent,
                    maxLines = 1,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        val rows = listOf(
            listOf("√", "x²", "sin", "cos"),
            listOf("C", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("(", "0", ".", "="),
        )
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "-", "+", "=")
                        val isAccent = key == "="
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isAccent -> shell.accent
                                        isOp -> shell.accent.copy(alpha = 0.22f)
                                        key == "C" -> Color(0xFFF43F5E).copy(alpha = 0.2f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    }
                                )
                                .clickable { pressKey(key) }
                                .testTag("calc_key_$key"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = key,
                                fontFamily = MonoFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isAccent -> Color(0xFF061018)
                                    key == "C" -> Color(0xFFF43F5E)
                                    isOp -> shell.accent
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun evalExpression(str: String): Double {
    var pos = -1
    var ch = 0
    fun nextChar() { ch = if (++pos < str.length) str[pos].code else -1 }
    fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) { nextChar(); return true }
        return false
    }
    fun parseExpression(): Double {
        var x = 0.0
        fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var v: Double
            val startPos = pos
            if (eat('('.code)) {
                v = parseExpression()
                eat(')'.code)
            } else if ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) {
                while ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) nextChar()
                v = str.substring(startPos, pos).toDouble()
            } else throw IllegalArgumentException("Unexpected char")
            return v
        }
        fun parseTerm(): Double {
            var v = parseFactor()
            while (true) {
                v = when {
                    eat('*'.code) -> v * parseFactor()
                    eat('/'.code) -> v / parseFactor()
                    eat('%'.code) -> v % parseFactor()
                    else -> return v
                }
            }
        }
        x = parseTerm()
        while (true) {
            x = when {
                eat('+'.code) -> x + parseTerm()
                eat('-'.code) -> x - parseTerm()
                else -> return x
            }
        }
    }
    nextChar()
    return parseExpression()
}
