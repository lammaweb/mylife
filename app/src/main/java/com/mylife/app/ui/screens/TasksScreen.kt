package com.mylife.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylife.app.MyLifeApp
import com.mylife.app.data.TaskItem
import com.mylife.app.t
import com.mylife.app.ui.theme.*
import com.mylife.app.util.Sfx
import com.mylife.app.util.n
import kotlinx.coroutines.launch

@Composable
fun TasksScreen() {
    val db = (LocalContext.current.applicationContext as MyLifeApp).db
    val scope = rememberCoroutineScope()
    val tasks by db.tasks().observeAll().collectAsState(emptyList())
    var text by remember { mutableStateOf("") }
    val done = tasks.count { it.done }
    LazyColumn(Modifier.fillMaxSize().screenBackground(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(t("المهام", "Tasks"), fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Ring(if (tasks.isEmpty()) 0f else done / tasks.size.toFloat(), t("منجز", "Done"), "${n(done)}/${n(tasks.size)}", SkyBlue)
                    Column(Modifier.weight(1f)) {
                        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text(t("مهمة جديدة", "New task")) }, singleLine = true)
                        Button({
                            // نلتقط النص أولاً: الـ coroutine بتشتغل بعد ما نمسح الخانة فكان بيتحفظ فاضي
                            val title = text.trim()
                            if (title.isNotEmpty()) {
                                scope.launch { db.tasks().upsert(TaskItem(title = title)) }
                                Sfx.add()
                                text = ""
                            }
                        }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = BtnBg, contentColor = BtnFg)) { Text(t("إضافة", "Add")) }
                    }
                }
            }
        }
        items(tasks, key = { it.id }) { tk ->
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(tk.done, { checked -> if (checked) Sfx.done(); scope.launch { db.tasks().upsert(tk.copy(done = checked)) } })
                    Text(tk.title.ifBlank { t("(بدون عنوان)", "(untitled)") }, Modifier.weight(1f), textDecoration = if (tk.done) TextDecoration.LineThrough else null)
                    IconButton({ Sfx.delete(); scope.launch { db.tasks().delete(tk) } }) { Icon(Icons.Filled.Delete, "delete", tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
        item { Copyright() }
    }
}
