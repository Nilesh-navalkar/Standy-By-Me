package com.nightglance.standby.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One task on the standby todo card. */
data class TodoItem(val text: String, val done: Boolean)

/** Simple storage: tasks live only on this phone and never leave it. */
object TodoStore {
    private const val PREFS = "standby_todo"
    private const val KEY = "items"
    private const val KEY_DAY = "day"

    /** Done tasks go away when the date changes, so the list starts clean. */
    fun load(context: android.content.Context): List<TodoItem> {
        val prefs = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY, "").orEmpty()
        val today = java.time.LocalDate.now().toString()
        val savedDay = prefs.getString(KEY_DAY, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        val items = raw.split('\n').filter { it.isNotBlank() }.map { line ->
            when {
                line.startsWith("[x] ") -> TodoItem(line.removePrefix("[x] "), true)
                line.startsWith("[ ] ") -> TodoItem(line.removePrefix("[ ] "), false)
                else -> TodoItem(line, false)
            }
        }
        if (savedDay != today) {
            val kept = items.filter { !it.done }
            save(context, kept)
            return kept
        }
        return items
    }

    fun save(context: android.content.Context, items: List<TodoItem>) {
        val raw = items.joinToString("\n") { (if (it.done) "[x] " else "[ ] ") + it.text }
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, raw)
            .putString(KEY_DAY, java.time.LocalDate.now().toString())
            .apply()
    }
}

@Composable
fun TodoPage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val items = remember {
        mutableStateListOf<TodoItem>().also { list -> list.addAll(TodoStore.load(context)) }
    }
    var adding by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }

    fun commit() {
        val text = draft.trim()
        if (text.isNotEmpty()) {
            items.add(TodoItem(text, false))
            TodoStore.save(context, items)
        }
        draft = ""
    }

    LaunchedEffect(adding) {
        if (adding) runCatching { focus.requestFocus() }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("TASKS", color = Palette.TextDim, fontSize = 10.sp, letterSpacing = 3.sp, modifier = Modifier.weight(1f))
            val pending = items.count { !it.done }
            if (items.isNotEmpty()) {
                Text("$pending LEFT", color = Palette.Outline, fontSize = 8.sp, letterSpacing = 2.sp)
                Spacer(Modifier.width(10.dp))
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Palette.SurfaceHigh)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (!adding) {
                            adding = true
                        } else {
                            commit()
                            adding = false
                            keyboard?.hide()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(if (adding) "OK" else "+", color = Palette.Amber, fontSize = if (adding) 9.sp else 16.sp)
            }
        }
        Spacer(Modifier.height(8.dp))

        if (items.isEmpty() && !adding) {
            Text(
                text = "No tasks yet. Tap + to add one.",
                color = Palette.Outline,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)
            )
        }

        items.take(8).forEach { item ->
            TodoRow(item) {
                val index = items.indexOf(item)
                if (index >= 0) {
                    items[index] = item.copy(done = !item.done)
                    TodoStore.save(context, items)
                }
            }
        }
        if (items.size > 8) {
            Text("+${items.size - 8} more", color = Palette.Outline, fontSize = 9.sp, modifier = Modifier.padding(top = 3.dp))
        }

        if (adding) {
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Palette.SurfaceHigh, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                if (draft.isEmpty()) {
                    Text("Add a task", color = Palette.Outline, fontSize = 11.sp)
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it.replace("\n", " ").take(60) },
                    textStyle = TextStyle(color = Palette.Text, fontSize = 11.sp),
                    cursorBrush = SolidColor(Palette.Amber),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            commit()
                            keyboard?.hide()
                        }
                    ),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus)
                )
            }
        }
    }
}

@Composable
private fun TodoRow(item: TodoItem, onToggle: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (item.done) Palette.Teal.copy(alpha = 0.16f) else Color.Transparent)
                .border(1.dp, if (item.done) Palette.Teal else Palette.Outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (item.done) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Complete",
                    tint = Palette.Teal,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = item.text,
            color = if (item.done) Palette.TextDim else Palette.Text,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier.weight(1f)
        )
    }
}
