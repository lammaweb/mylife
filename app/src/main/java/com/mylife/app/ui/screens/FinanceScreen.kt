package com.mylife.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylife.app.MyLifeApp
import com.mylife.app.data.FinanceTransaction
import com.mylife.app.t
import com.mylife.app.ui.theme.*
import com.mylife.app.util.Sfx
import com.mylife.app.util.n
import kotlinx.coroutines.launch

@Composable
fun FinanceScreen() {
    val db = (LocalContext.current.applicationContext as MyLifeApp).db
    val scope = rememberCoroutineScope()
    val tx by db.transactions().observeAll().collectAsState(emptyList())
    var amount by remember { mutableStateOf("") }; var cat by remember { mutableStateOf("") }; var income by remember { mutableStateOf(false) }
    val inc = tx.filter { it.type == "INCOME" }.sumOf { it.amount }; val exp = tx.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    LazyColumn(Modifier.fillMaxSize().screenBackground(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(t("المالية", "Finance"), fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(Modifier.weight(1f)) { Text(t("الدخل", "Income"), fontSize = 12.sp); Text(n(inc.toInt()), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3F9B2F)) }
                GlassCard(Modifier.weight(1f)) { Text(t("المصروف", "Expenses"), fontSize = 12.sp); Text(n(exp.toInt()), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE5484D)) }
            }
        }
        item { GlassCard(Modifier.fillMaxWidth()) { Text(t("الرصيد", "Balance"), fontSize = 12.sp); Text(n((inc - exp).toInt()), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = SkyBlue) } }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(), label = { Text(t("المبلغ", "Amount")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(cat, { cat = it }, Modifier.fillMaxWidth(), label = { Text(t("البند", "Category")) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!income, { income = false }, { Text(t("مصروف", "Expense")) }); FilterChip(income, { income = true }, { Text(t("دخل", "Income")) })
                }
                Button({
                    val a = amount.toDoubleOrNull()
                    val category = cat.trim().ifBlank { t("عام", "General") }   // نلتقطها قبل المسح
                    val type = if (income) "INCOME" else "EXPENSE"
                    if (a != null && a > 0) { scope.launch { db.transactions().upsert(FinanceTransaction(amount = a, type = type, category = category)) }; Sfx.add(); amount = ""; cat = "" }
                }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = BtnBg, contentColor = BtnFg)) { Text(t("تسجيل", "Add")) }
            }
        }
        items(tx, key = { it.id }) { x ->
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(x.category, Modifier.weight(1f))
                    Text((if (x.type == "INCOME") "+" else "−") + n(x.amount.toInt()), fontWeight = FontWeight.Bold, color = if (x.type == "INCOME") Color(0xFF3F9B2F) else Color(0xFFE5484D))
                    IconButton({ Sfx.delete(); scope.launch { db.transactions().delete(x) } }) { Icon(Icons.Filled.Delete, "delete", tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
        item { Text(t("الميزانية والرسوم البيانية والتقارير بتتضاف في مرحلة لاحقة.", "Budgets, charts and reports come later."), fontSize = 12.sp) }
        item { Copyright() }
    }
}
