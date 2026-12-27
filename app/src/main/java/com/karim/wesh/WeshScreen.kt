package com.karim.wesh

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WeshScreen(
    state: WeshState,
    onMicClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0C12), Color(0xFF101422), Color(0xFF0A0C12))
                )
            )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp)
                .padding(top = 18.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("وش", fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("مساعدك الصوتي", fontSize = 12.sp, color = TextSecondary)
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(Icons.Rounded.Settings, contentDescription = "الإعدادات", tint = TextSecondary)
                }
            }

            Face(
                expression = state.expression,
                talking = state.status == Status.SPEAKING,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp)
            )

            StatusPill(state.status, state.engine)

            Spacer(Modifier.height(12.dp))

            ConversationLog(
                lines = state.lines,
                error = state.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            )

            Spacer(Modifier.height(14.dp))

            MicButton(
                listening = state.status == Status.LISTENING,
                busy = state.status == Status.THINKING,
                onClick = onMicClick
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = hintFor(state),
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (state.needsKey) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xCC05070C))
            )
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 34.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(PanelHigh)
                    .border(1.dp, Color(0xFF262C3F), RoundedCornerShape(24.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, tint = Color(0xFFFFD166))
                Spacer(Modifier.height(12.dp))
                Text("محتاج مفتاح", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "حط مفتاح Gemini أو Groq من الإعدادات وأنا أشتغل.",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onSettingsClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) {
                    Text("افتح الإعدادات")
                }
            }
        }
    }
}

private fun hintFor(state: WeshState): String = when {
    state.needsKey -> "مستني المفتاح من الإعدادات"
    state.status == Status.LISTENING -> "بتسمعك… اتكلم براحتك"
    state.status == Status.THINKING -> "بيفكر…"
    state.status == Status.SPEAKING -> "بيتكلم…"
    !state.error.isNullOrBlank() -> state.error
    else -> "دوس على المايك واتكلم معايا"
}

@Composable
private fun StatusPill(status: Status, engine: String?) {
    val label: String
    val dot: Color
    when (status) {
        Status.IDLE -> { label = "جاهز"; dot = Color(0xFF5B7CFF) }
        Status.LISTENING -> { label = "بيسمع"; dot = Color(0xFF00C08B) }
        Status.THINKING -> { label = "بيفكر"; dot = Color(0xFFFFB020) }
        Status.SPEAKING -> { label = "بيتكلم"; dot = Color(0xFFFF7A9A) }
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Panel)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 13.sp, color = TextPrimary)
        if (!engine.isNullOrBlank()) {
            Spacer(Modifier.width(10.dp))
            Text(engine, fontSize = 11.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun ConversationLog(lines: List<ChatLine>, error: String?, modifier: Modifier = Modifier) {
    Column(modifier.clipToBounds(), verticalArrangement = Arrangement.Bottom) {
        if (lines.isEmpty()) {
            LogRow(Speaker.WESH, "أهلاً يا كريم. دوس على المايك واتكلم معايا.")
        } else {
            lines.takeLast(3).forEach { LogRow(it.speaker, it.text) }
        }
        if (!error.isNullOrBlank()) {
            Text(
                text = error,
                fontSize = 11.sp,
                color = Color(0xFFFF8A80),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun LogRow(speaker: Speaker, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(if (speaker == Speaker.USER) Color(0xFF5B7CFF) else Color(0xFFFFD166))
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = if (speaker == Speaker.USER) TextSecondary else TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MicButton(listening: Boolean, busy: Boolean, onClick: () -> Unit) {
    val gradient = if (listening) {
        Brush.linearGradient(listOf(Color(0xFF00C08B), Color(0xFF00A07A)))
    } else {
        Brush.linearGradient(listOf(Color(0xFF5B7CFF), Color(0xFF7C5CFF)))
    }
    Box(
        Modifier
            .size(88.dp)
            .clip(CircleShape)
            .background(gradient)
            .clickable(enabled = !busy, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (listening) Icons.Rounded.Stop else Icons.Rounded.Mic,
            contentDescription = if (listening) "وقف" else "اتكلم",
            tint = Color.White,
            modifier = Modifier.size(36.dp)
        )
    }
}

@Composable
fun SettingsDialog(
    gemini: String,
    groq: String,
    voiceId: String,
    ratePercent: Int,
    edgeEnabled: Boolean,
    onSave: (String, String, String, Int, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var geminiText by remember { mutableStateOf(gemini) }
    var groqText by remember { mutableStateOf(groq) }
    var voice by remember { mutableStateOf(voiceId) }
    var rate by remember { mutableStateOf(ratePercent) }
    var edge by remember { mutableStateOf(edgeEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelHigh,
        title = { Text("الإعدادات", color = TextPrimary, fontSize = 18.sp) },
        text = {
            Column {
                Text("الصوت", fontSize = 12.sp, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EdgeVoice.ALL.forEach { option ->
                        FilterChip(
                            selected = voice == option.id,
                            onClick = { voice = option.id },
                            label = { Text(option.label, fontSize = 12.sp) },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "سرعة الكلام: ${if (rate >= 0) "+" else ""}$rate%",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
                Slider(
                    value = rate.toFloat(),
                    onValueChange = { rate = it.toInt() },
                    valueRange = -30f..30f,
                    steps = 5
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = edge, onCheckedChange = { edge = it })
                    Spacer(Modifier.width(8.dp))
                    Text("صوت إيدج العصبي (أحسن صوت، محتاج نت)", fontSize = 11.sp, color = TextSecondary)
                }
                Spacer(Modifier.height(14.dp))
                Text("مفتاح Gemini", fontSize = 12.sp, color = TextSecondary)
                OutlinedTextField(
                    value = geminiText,
                    onValueChange = { geminiText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                )
                Spacer(Modifier.height(12.dp))
                Text("مفتاح Groq", fontSize = 12.sp, color = TextSecondary)
                OutlinedTextField(
                    value = groqText,
                    onValueChange = { groqText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "المفاتيح بتتخزن على جهازك بس. لو حطيت الاتنين، Gemini بيتجرب الأول وبعده Groq.",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    lineHeight = 16.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(geminiText, groqText, voice, rate, edge) }) {
                Text("حفظ", color = Accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}
