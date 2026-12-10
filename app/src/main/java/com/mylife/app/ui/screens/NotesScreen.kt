package com.mylife.app.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylife.app.AppSettings
import com.mylife.app.MyLifeApp
import com.mylife.app.data.Note
import com.mylife.app.t
import com.mylife.app.util.Sfx
import com.mylife.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun NotesScreen() {
    val ctx = LocalContext.current
    val db = (ctx.applicationContext as MyLifeApp).db
    val scope = rememberCoroutineScope()
    val notes by db.notes().observeAll().collectAsState(emptyList())
    var editing by remember { mutableStateOf<Note?>(null) }   // ملاحظة جديدة/معدّلة (نصية أو من الصوت)
    var msg by remember { mutableStateOf<String?>(null) }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            val text = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            editing = Note(title = text.split(" ").take(4).joinToString(" "), content = text, isVoice = true)
        }
    }
    fun listen() {
        try {
            speech.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (AppSettings.lang == "en") "en-US" else "ar-EG")
                putExtra(RecognizerIntent.EXTRA_PROMPT, t("اتكلم…", "Speak…"))
            })
        } catch (e: ActivityNotFoundException) { msg = t("خدمة التعرف على الصوت غير متاحة على الجهاز", "Speech recognition is not available on this device") }
    }
    Box(Modifier.fillMaxSize().screenBackground()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 100.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(t("الملاحظات", "Notes"), fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            msg?.let { m -> item { Text(m, color = MaterialTheme.colorScheme.error) } }
            if (notes.isEmpty()) item { Text(t("مفيش ملاحظات. اضغط الميكروفون وقول اللي في بالك.", "No notes yet. Tap the mic and speak.")) }
            items(notes, key = { it.id }) { n ->
                GlassCard(Modifier.fillMaxWidth(), onClick = { editing = n }) {
                    if (n.isVoice) Pill(t("ملاحظة صوتية - نص مفرّغ", "Voice note - transcribed"), SkyBlue)
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(n.title.ifBlank { t("بدون عنوان", "Untitled") }, fontWeight = FontWeight.Bold)
                            Text(n.content, fontSize = 14.sp)
                        }
                        IconButton({ scope.launch { db.notes().upsert(n.copy(pinned = !n.pinned, updatedAt = System.currentTimeMillis())) } }) {
                            Icon(if (n.pinned) Icons.Filled.Star else Icons.Filled.StarBorder, "pin", tint = SkyBlue)
                        }
                        IconButton({ Sfx.delete(); scope.launch { db.notes().delete(n) } }) { Icon(Icons.Filled.Delete, "delete", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            item { Copyright() }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallFloatingActionButton({ editing = Note() }, containerColor = MaterialTheme.colorScheme.surface) { Icon(Icons.Filled.Add, t("ملاحظة", "Note")) }
            FloatingActionButton({ listen() }, containerColor = SkyBlue, contentColor = androidx.compose.ui.graphics.Color.White) { Icon(Icons.Filled.Mic, t("تسجيل صوتي", "Voice")) }
        }
    }
    editing?.let { n0 ->
        var title by remember(n0) { mutableStateOf(n0.title) }
        var body by remember(n0) { mutableStateOf(n0.content) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (n0.isVoice && n0.id == 0L) t("النص المكتوب من التسجيل", "Transcribed text") else t("ملاحظة", "Note")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text(t("العنوان", "Title")) }, singleLine = true)
                    OutlinedTextField(body, { body = it }, label = { Text(t("المحتوى", "Content")) }, minLines = 3)
                }
            },
            confirmButton = {
                TextButton({
                    if (title.isNotBlank() || body.isNotBlank()) scope.launch {
                        Sfx.add()
                        db.notes().upsert(n0.copy(title = title.ifBlank { body.take(20) }, content = body, updatedAt = System.currentTimeMillis()))
                    }
                    editing = null
                }) { Text(t("حفظ", "Save")) }
            },
            dismissButton = { TextButton({ editing = null }) { Text(t("تجاهل", "Discard")) } }
        )
    }
}
