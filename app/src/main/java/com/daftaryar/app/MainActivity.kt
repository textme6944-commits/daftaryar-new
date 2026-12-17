
package com.daftaryar.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Entry(
    val id: String = UUID.randomUUID().toString(),
    val type: String,
    val title: String,
    val amount: String,
    val paid: String = "0",
    val party: String = "",
    val dueDate: String = "",
    val notes: String = ""
) {
    val remaining: Long
        get() = (amountValue(amount) - amountValue(paid)).coerceAtLeast(0)
}

private val Green = Color(0xFF287C65)
private val LightGreen = Color(0xFFE7F4EE)
private val Mint = Color(0xFFD8EEE4)
private val Blue = Color(0xFFE5F0FC)
private val Dark = Color(0xFF253B35)
private val Background = Color(0xFFF6F9F7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                DaftarYarApp()
            }
        }
    }
}

fun amountValue(value: String): Long {
    val normalized = value
        .replace("٬", "")
        .replace(",", "")
        .replace("،", "")
        .replace(" ", "")
        .replace("۰", "0").replace("۱", "1")
        .replace("۲", "2").replace("۳", "3")
        .replace("۴", "4").replace("۵", "5")
        .replace("۶", "6").replace("۷", "7")
        .replace("۸", "8").replace("۹", "9")
        .replace("٠", "0").replace("١", "1")
        .replace("٢", "2").replace("٣", "3")
        .replace("٤", "4").replace("٥", "5")
        .replace("٦", "6").replace("٧", "7")
        .replace("٨", "8").replace("٩", "9")

    return normalized.toLongOrNull() ?: 0L
}

fun loadEntries(context: Context): List<Entry> {
    return try {
        val raw = context.getSharedPreferences(
            "daftaryar", Context.MODE_PRIVATE
        ).getString("entries", "[]") ?: "[]"

        val array = JSONArray(raw)

        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            Entry(
                id = item.optString("id").ifBlank {
                    UUID.randomUUID().toString()
                },
                type = item.optString("type", "طلب"),
                title = item.optString("title"),
                amount = item.optString("amount"),
                paid = item.optString("paid", "0"),
                party = item.optString("party", ""),
                dueDate = item.optString(
                    "dueDate",
                    item.optString("date", "")
                ),
                notes = item.optString("notes", "")
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
}

fun saveEntries(context: Context, entries: List<Entry>) {
    val array = JSONArray()

    entries.forEach { entry ->
        array.put(JSONObject().apply {
            put("id", entry.id)
            put("type", entry.type)
            put("title", entry.title)
            put("amount", entry.amount)
            put("paid", entry.paid)
            put("party", entry.party)
            put("dueDate", entry.dueDate)
            put("notes", entry.notes)
        })
    }

    context.getSharedPreferences(
        "daftaryar", Context.MODE_PRIVATE
    ).edit().putString("entries", array.toString()).apply()
}

@Composable
fun DaftarYarApp() {
    val context = LocalContext.current

    val entries = remember {
        mutableStateListOf<Entry>().apply {
            addAll(loadEntries(context))
        }
    }

    var selectedPage by remember { mutableIntStateOf(0) }
    var editingEntry by remember { mutableStateOf<Entry?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    fun persist() {
        saveEntries(context, entries)
    }

    val totalDebt = entries
        .filter { it.type == "بدهی" || it.type == "وام" || it.type == "قسط" }
        .sumOf { it.remaining }

    val totalRequest = entries
        .filter { it.type == "طلب" }
        .sumOf { it.remaining }

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(containerColor = Blue) {
                val tabs = listOf("خانه", "موارد", "گزارش‌ها", "تنظیمات")
                val symbols = listOf("⌂", "▤", "▥", "⚙")

                tabs.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selectedPage == index,
                        onClick = { selectedPage = index },
                        icon = {
                            Text(
                                symbols[index],
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            when (selectedPage) {
                0 -> HomeScreen(
                    totalDebt = totalDebt,
                    totalRequest = totalRequest,
                    totalItems = entries.size,
                    onAdd = {
                        editingEntry = null
                        showEditor = true
                    },
                    onReports = { selectedPage = 2 },
                    onItems = { selectedPage = 1 }
                )

                1 -> ItemsScreen(
                    entries = entries,
                    onAdd = {
                        editingEntry = null
                        showEditor = true
                    },
                    onEdit = {
                        editingEntry = it
                        showEditor = true
                    },
                    onDelete = {
                        entries.remove(it)
                        persist()
                    }
                )

                2 -> ReportsScreen(
                    entries = entries,
                    totalDebt = totalDebt,
                    totalRequest = totalRequest
                )

                3 -> SettingsScreen()
            }
        }
    }

    if (showEditor) {
        EntryEditor(
            entry = editingEntry,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                val index = entries.indexOfFirst { it.id == updated.id }
                if (index >= 0) {
                    entries[index] = updated
                } else {
                    entries.add(updated)
                }
                persist()
                showEditor = false
            }
        )
    }
}

@Composable
fun EntryEditor(
    entry: Entry?,
    onDismiss: () -> Unit,
    onSave: (Entry) -> Unit
) {
    var type by remember(entry) {
        mutableStateOf(entry?.type ?: "طلب")
    }
    var title by remember(entry) {
        mutableStateOf(entry?.title ?: "")
    }
    var amount by remember(entry) {
        mutableStateOf(entry?.amount ?: "")
    }
    var paid by remember(entry) {
        mutableStateOf(entry?.paid ?: "0")
    }
    var party by remember(entry) {
        mutableStateOf(entry?.party ?: "")
    }
    var date by remember(entry) {
        mutableStateOf(entry?.dueDate ?: "")
    }
    var notes by remember(entry) {
        mutableStateOf(entry?.notes ?: "")
    }

    val types = listOf("طلب", "بدهی", "وام", "قسط", "پرداختی", "دریافتی")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (entry == null) "ثبت مورد جدید" else "ویرایش مورد")
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("نوع مورد", fontWeight = FontWeight.Bold)

                types.chunked(2).forEach { group ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        group.forEach { item ->
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = type == item,
                                    onClick = { type = item }
                                )
                                Text(item, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان مورد") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = party,
                    onValueChange = { party = it },
                    label = { Text("نام طرف‌حساب") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("مبلغ کل به تومان") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = paid,
                    onValueChange = { paid = it },
                    label = { Text("مبلغ پرداخت‌شده") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("تاریخ سررسید یا پرداخت") },
                    placeholder = { Text("۱۴۰۵/۱۰/۲۰") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت") },
                    minLines = 2
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val total = amountValue(amount)
                    val paidValue = amountValue(paid)

                    if (
                        title.isNotBlank() &&
                        amount.isNotBlank() &&
                        total > 0 &&
                        paidValue <= total
                    ) {
                        onSave(
                            Entry(
                                id = entry?.id ?: UUID.randomUUID().toString(),
                                type = type,
                                title = title.trim(),
                                amount = amount.trim(),
                                paid = paid.trim().ifBlank { "0" },
                                party = party.trim(),
                                dueDate = date.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                }
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
fun HomeScreen(
    totalDebt: Long,
    totalRequest: Long,
    totalItems: Int,
    onAdd: () -> Unit,
    onReports: () -> Unit,
    onItems: () -> Unit
) {
    Text(
        "دفتر‌یار",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = Green
    )

    Text("یک قدم تا آرامش مالی...", color = Dark)

    Spacer(Modifier.height(20.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = LightGreen)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("نمای کلی وضعیت مالی", color = Green, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            Text("مانده بدهی‌ها، وام‌ها و اقساط")
            Text(
                "$totalDebt تومان",
                style = MaterialTheme.typography.headlineSmall,
                color = Dark,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = Green.copy(alpha = 0.25f)
            )
            Text("مانده طلب‌ها")
            Text(
                "$totalRequest تومان",
                style = MaterialTheme.typography.titleLarge,
                color = Green,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Spacer(Modifier.height(20.dp))
    Text("دسترسی سریع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickCard("＋", "ثبت مورد جدید", Modifier.weight(1f), onAdd)
        QuickCard("▤", "مدیریت موارد", Modifier.weight(1f), onItems)
    }

    Spacer(Modifier.height(10.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickCard("▥", "گزارش‌ها", Modifier.weight(1f), onReports)
        QuickCard("✓", "تعداد موارد: $totalItems", Modifier.weight(1f), onItems)
    }

    Spacer(Modifier.height(20.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Mint)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("دفتر مالی شما", fontWeight = FontWeight.Bold, color = Green)
            Spacer(Modifier.height(6.dp))
            Text("وام‌ها، بدهی‌ها، طلب‌ها و پرداختی‌های خود را در یک مکان مدیریت کن.")
        }
    }
}

@Composable
fun QuickCard(
    symbol: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.height(112.dp),
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(symbol, color = Green, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(5.dp))
            Text(label, color = Dark, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun ItemsScreen(
    entries: List<Entry>,
    onAdd: () -> Unit,
    onEdit: (Entry) -> Unit,
    onDelete: (Entry) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("همه") }

    Text(
        "موارد ثبت‌شده",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = Green
    )

    Spacer(Modifier.height(12.dp))

    Button(
        onClick = onAdd,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Green)
    ) {
        Text("＋ ثبت مورد جدید")
    }

    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("جست‌وجو در عنوان یا طرف‌حساب") },
        singleLine = true
    )

    Spacer(Modifier.height(8.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("همه", "طلب", "بدهی", "وام", "قسط").forEach { item ->
            FilterChip(
                selected = filter == item,
                onClick = { filter = item },
                label = { Text(item) }
            )
        }
    }

    val visibleEntries = entries.filter {
        (filter == "همه" || it.type == filter) &&
            (it.title.contains(search, true) ||
                it.party.contains(search, true))
    }

    Spacer(Modifier.height(10.dp))

    if (visibleEntries.isEmpty()) {
        EmptyMessage("موردی برای نمایش وجود ندارد.")
    }

    visibleEntries.forEach { entry ->
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(Modifier.padding(15.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        entry.title,
                        fontWeight = FontWeight.Bold,
                        color = Green,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(entry.type, color = Green)
                }

                if (entry.party.isNotBlank()) Text("طرف‌حساب: ${entry.party}")
                Text("مبلغ کل: ${entry.amount} تومان")
                Text("پرداخت‌شده: ${entry.paid} تومان")
                Text(
                    "مانده: ${entry.remaining} تومان",
                    color = Dark,
                    fontWeight = FontWeight.Bold
                )
                Text("سررسید: ${entry.dueDate.ifBlank { "تعیین نشده" }}")

                if (entry.notes.isNotBlank()) {
                    Text("یادداشت: ${entry.notes}")
                }

                Row {
                    TextButton(onClick = { onEdit(entry) }) {
                        Text("ویرایش")
                    }
                    TextButton(onClick = { onDelete(entry) }) {
                        Text("حذف", color = Color.Red)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(
    entries: List<Entry>,
    totalDebt: Long,
    totalRequest: Long
) {
    Text(
        "گزارش‌ها",
        style = MaterialTheme.typography.headlineMedium,
        color = Green,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(14.dp))

    SummaryCard("مانده بدهی‌ها، وام‌ها و اقساط", totalDebt)
    SummaryCard("مانده طلب‌ها", totalRequest)

    Spacer(Modifier.height(14.dp))
    Text("گزارش بر اساس نوع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

    listOf("طلب", "بدهی", "وام", "قسط", "پرداختی", "دریافتی").forEach { type ->
        val total = entries
            .filter { it.type == type }
            .sumOf { it.remaining }

        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(15.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(type)
                Text("$total تومان", color = Green, fontWeight = FontWeight.Bold)
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    Text("تعداد کل موارد: ${entries.size}")
}

@Composable
fun SummaryCard(label: String, amount: Long) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = LightGreen)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(label, color = Dark)
            Spacer(Modifier.height(8.dp))
            Text(
                "$amount تومان",
                color = Green,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SettingsScreen() {
    Text(
        "تنظیمات",
        style = MaterialTheme.typography.headlineMedium,
        color = Green,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(16.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("دفتر‌یار", style = MaterialTheme.typography.titleLarge, color = Green)
            Spacer(Modifier.height(8.dp))
            Text("مدیریت و سامان‌دهی امور مالی شخصی")
            Spacer(Modifier.height(8.dp))
            Text("نسخه در حال توسعه")
            Spacer(Modifier.height(8.dp))
            Text("اطلاعات ثبت‌شده روی همین دستگاه ذخیره می‌شوند.")
        }
    }
}

@Composable
fun EmptyMessage(message: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 35.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, color = Color.Gray)
    }
}
