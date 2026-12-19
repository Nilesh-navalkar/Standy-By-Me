package com.nightglance.standby.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class CalculatorState {
    var display by mutableStateOf("0")
        private set
    private var pending: Double? = null
    private var op: Char? = null
    private var fresh = true

    private fun format(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "Error"
        val r = Math.round(v * 1_000_000.0) / 1_000_000.0
        return if (r == Math.floor(r) && Math.abs(r) < 1e12) r.toLong().toString() else r.toString()
    }

    private fun compute(a: Double, b: Double, o: Char): Double = when (o) {
        '+' -> a + b
        '\u2212' -> a - b
        '\u00D7' -> a * b
        '\u00F7' -> if (b == 0.0) Double.NaN else a / b
        else -> b
    }

    fun digit(d: Char) {
        if (fresh) {
            display = if (d == '.') "0." else d.toString()
            fresh = false
        } else {
            if (d == '.' && display.contains('.')) return
            display = if (display == "0" && d != '.') d.toString() else display + d
        }
    }

    fun operator(o: Char) {
        val value = display.toDoubleOrNull() ?: 0.0
        val p = pending
        if (p != null && !fresh) {
            val result = compute(p, value, op ?: '+')
            display = format(result)
            pending = result
        } else {
            pending = value
        }
        op = o
        fresh = true
    }

    fun equals() {
        val value = display.toDoubleOrNull() ?: return
        val p = pending ?: return
        val o = op ?: return
        display = format(compute(p, value, o))
        pending = null
        op = null
        fresh = true
    }

    fun clear() {
        display = "0"
        pending = null
        op = null
        fresh = true
    }

    fun negate() {
        val v = display.toDoubleOrNull() ?: return
        display = format(-v)
    }

    fun percent() {
        val v = display.toDoubleOrNull() ?: return
        display = format(v / 100.0)
        fresh = true
    }

    fun backspace() {
        if (fresh) return
        display = if (display.length <= 1) "0" else display.dropLast(1)
        if (display == "0" || display == "-") {
            display = "0"
            fresh = true
        }
    }
}

@Composable
fun CalculatorPage(modifier: Modifier = Modifier) {
    val state = remember { CalculatorState() }

    Column(modifier = modifier, verticalArrangement = Arrangement.Center) {
        Text(
            text = state.display,
            color = Palette.Text,
            fontSize = 34.sp,
            fontWeight = FontWeight.Light,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        CalculatorKeys(state)
    }
}

@Composable
private fun CalculatorKeys(state: CalculatorState) {
    val rows = listOf(
        listOf("C", "\u00B1", "%", "\u00F7"),
        listOf("7", "8", "9", "\u00D7"),
        listOf("4", "5", "6", "\u2212"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "\u232B", "=")
    )

    Column(Modifier.fillMaxWidth()) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { label ->
                    val isOperator = label in listOf("\u00F7", "\u00D7", "\u2212", "+", "=")
                    val tint = when {
                        label == "C" -> Palette.Rose
                        isOperator -> Palette.Amber
                        else -> Palette.Text
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .padding(3.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { applyKey(state, label) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = tint, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

private fun applyKey(state: CalculatorState, label: String) {
    when (label) {
        "C" -> state.clear()
        "\u00B1" -> state.negate()
        "%" -> state.percent()
        "\u232B" -> state.backspace()
        "=" -> state.equals()
        "\u00F7", "\u00D7", "\u2212", "+" -> state.operator(label[0])
        else -> if (label.isNotEmpty()) state.digit(label[0])
    }
}
