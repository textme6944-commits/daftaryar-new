
package com.daftaryar.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.DecimalFormat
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

private val Green = Color(0xFF176B55)
private val GreenDark = Color(0xFF104B3D)
private val Mint = Color(0xFFE2F3EA)
private val LightGreen = Color(0xFFF1F8F4)
private val Blue = Color(0xFFEAF2FC)
private val Gold = Color(0xFFFFF2D8)
private val RedLight = Color(0xFFFFEEEE)
private val Dark = Color(0xFF243B34)
private val Grey = Color(0xFF788780)
private val Background = Color(0xFFF5F8F6)

private val entryTypes = listOf(
    "طلب", "بدهی", "وام", "قسط", "پرداختی", "دریافتی"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Green,
                    secondary = Color(0xFF65A98D),
                    background = Background,
                    surface = Color.White
                )
            ) {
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

fun money(value: Long): String {
    val formatted = DecimalFormat("#,###").format(value)
    return formatted
        .replace(",", "٬")
        .replace("0", "۰").replace("1", "۱")
        .replace("2", "۲").replace("3", "۳")
        .replace("4", "۴").replace("5", "۵")
        .replace("6", "۶").replace("7", "۷")
        .replace("8", "۸").replace("9", "۹")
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
                    "dueDate", item.optString("date", "")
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

    var page by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Entry?>(null) }

    fun persist() {
        saveEntries(context, entries)
    }

    val debt = entries
        .filter { it.type in listOf("بدهی", "وام", "قسط") }
        .sumOf { it.remaining }

    val request = entries
        .filter { it.type == "طلب" }
        .sumOf { it.remaining }

    val received = entries
        .filter { it.type == "دریافتی" }
        .sumOf { amountValue(it.amount) }

    val paid = entries
        .filter { it.type == "پرداختی" }
        .sumOf { amountValue(it.amount) }

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                val labels = listOf(
                    "خانه", "موارد", "گزارش‌ها", "تنظیمات"
                )
                val symbols = listOf("⌂", "▤", "▥", "⚙")

                labels.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = page == index,
                        onClick = { page = index },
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
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            when (page) {
                0 -> HomeScreen(
                    debt = debt,
                    request = request,
                    received = received,
                    paid = paid,
                    count = entries.size,
                    onAdd = {
                        editing = null
                        showEditor = true
                    },
                    onItems = { page = 1 },
                    onReports = { page = 2 }
                )

                1 -> ItemsScreen(
                    entries = entries,
                    onAdd = {
                        editing = null
                        showEditor = true
                    },
                    onEdit = {
                        editing = it
                        showEditor = true
                    },
                    onDelete = { deleting = it }
                )

                2 -> ReportsScreen(entries)

                3 -> SettingsScreen(entries.size)
            }
        }
    }

    if (showEditor) {
        EntryEditor(
            entry = editing,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                val index = entries.indexOfFirst {
                    it.id == updated.id
                }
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

    deleting?.let { item ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف مورد") },
            text = {
                Text("آیا از حذف «${item.title}» اطمینان داری؟")
            },
            confirmButton = {
                TextButton(onClick = {
                    entries.remove(item)
                    persist()
                    deleting = null
                }) {
                    Text("حذف", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
fun Header(title: String, subtitle: String) {
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = GreenDark
    )
    Spacer(Modifier.height(4.dp))
    Text(subtitle, color = Grey)
}

@Composable
fun HomeScreen(
    debt: Long,
    request: Long,
    received: Long,
    paid: Long,
    count: Int,
    onAdd: () -> Unit,
    onItems: () -> Unit,
    onReports: () -> Unit
) {
    Header("دفتر‌یار", "مدیریت هوشمند امور مالی شما")

    Spacer(Modifier.height(18.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = GreenDark
        )
    ) {
        Column(Modifier.padding(22.dp)) {
            Text(
                "نمای کلی وضعیت مالی",
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(18.dp))
            Text("مجموع مانده بدهی، وام و اقساط", color = Mint)
            Spacer(Modifier.height(5.dp))
            Text(
                "${money(debt)} تومان",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 16.dp),
                color = Color.White.copy(alpha = 0.25f)
            )
            Text("مجموع مانده طلب‌ها", color = Mint)
            Spacer(Modifier.height(5.dp))
            Text(
                "${money(request)} تومان",
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Spacer(Modifier.height(18.dp))

    Text(
        "خلاصه حساب‌ها",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = Dark
    )

    Spacer(Modifier.height(10.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard(
            "دریافتی‌ها", received, Mint,
            Modifier.weight(1f)
        )
        StatCard(
            "پرداختی‌ها", paid, Blue,
            Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(18.dp))

    Text(
        "دسترسی سریع",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = Dark
    )

    Spacer(Modifier.height(10.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickCard(
            "＋", "ثبت مورد جدید",
            Modifier.weight(1f), onAdd
        )
        QuickCard(
            "▤", "مدیریت موارد",
            Modifier.weight(1f), onItems
        )
    }

    Spacer(Modifier.height(10.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickCard(
            "▥", "گزارش‌های مالی",
            Modifier.weight(1f), onReports
        )
        QuickCard(
            "✓", "تعداد موارد: $count",
            Modifier.weight(1f), onItems
        )
    }

    Spacer(Modifier.height(18.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Gold)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                "همه حساب‌ها، یک‌جا",
                fontWeight = FontWeight.Bold,
                color = Dark
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "طلب‌ها، بدهی‌ها، وام‌ها و پرداختی‌هایت را " +
                    "در دفتر‌یار منظم نگه دار."
            )
        }
    }
}

@Composable
fun StatCard(
    label: String,
    amount: Long,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = color)
    ) {
        Column(Modifier.padding(15.dp)) {
            Text(label, color = Dark)
            Spacer(Modifier.height(10.dp))
            Text(
                money(amount),
                fontWeight = FontWeight.Bold,
                color = GreenDark,
                style = MaterialTheme.typography.titleLarge
            )
            Text("تومان", color = Grey)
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
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(Mint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    symbol,
                    color = Green,
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                label,
                color = Dark,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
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

    Header("مدیریت موارد", "جست‌وجو و مدیریت حساب‌های ثبت‌شده")

    Spacer(Modifier.height(14.dp))

    Button(
        onClick = onAdd,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Green
        )
    ) {
        Text("＋ ثبت مورد جدید")
    }

    Spacer(Modifier.height(12.dp))

    OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("جست‌وجو در عنوان یا طرف‌حساب") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp)
    )

    Spacer(Modifier.height(12.dp))

    entryTypes.chunked(3).forEach { group ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            group.forEach { type ->
                FilterChip(
                    selected = filter == type,
                    onClick = {
                        filter = if (filter == type) "همه" else type
                    },
                    label = { Text(type) }
                )
            }
        }
    }

    FilterChip(
        selected = filter == "همه",
        onClick = { filter = "همه" },
        label = { Text("نمایش همه موارد") }
    )

    val visible = entries.filter {
        (filter == "همه" || it.type == filter) &&
            (it.title.contains(search, true) ||
                it.party.contains(search, true))
    }

    Spacer(Modifier.height(10.dp))

    Text(
        "تعداد نتایج: ${visible.size}",
        color = Grey
    )

    if (visible.isEmpty()) {
        EmptyMessage("موردی برای نمایش وجود ندارد.")
    }

    visible.forEach { entry ->
        EntryCard(entry, onEdit, onDelete)
    }
}

@Composable
fun EntryCard(
    entry: Entry,
    onEdit: (Entry) -> Unit,
    onDelete: (Entry) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        entry.title,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(entry.type, color = Green)
                }

                Text(
                    "●",
                    color = if (entry.remaining == 0L) Green
                    else Color(0xFFE2A33A)
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Background
            )

            if (entry.party.isNotBlank()) {
                InfoLine("طرف‌حساب", entry.party)
            }

            InfoLine("مبلغ کل", "${money(amountValue(entry.amount))} تومان")
            InfoLine("پرداخت‌شده", "${money(amountValue(entry.paid))} تومان")

            Text(
                "مانده: ${money(entry.remaining)} تومان",
                color = Green,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            if (entry.dueDate.isNotBlank()) {
                InfoLine("تاریخ", entry.dueDate)
            }

            if (entry.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("یادداشت: ${entry.notes}", color = Grey)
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

@Composable
fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Grey)
        Text(value, color = Dark)
    }
}

@Composable
fun ReportsScreen(entries: List<Entry>) {
    Header("گزارش‌های مالی", "مرور وضعیت حساب‌ها و گردش مالی")

    Spacer(Modifier.height(16.dp))

    val debt = entries
        .filter { it.type in listOf("بدهی", "وام", "قسط") }
        .sumOf { it.remaining }

    val request = entries
        .filter { it.type == "طلب" }
        .sumOf { it.remaining }

    val received = entries
        .filter { it.type == "دریافتی" }
        .sumOf { amountValue(it.amount) }

    val paid = entries
        .filter { it.type == "پرداختی" }
        .sumOf { amountValue(it.amount) }

    SummaryCard("مانده بدهی‌ها، وام‌ها و اقساط", debt)
    SummaryCard("مانده طلب‌ها", request)
    SummaryCard("مجموع دریافتی‌ها", received)
    SummaryCard("مجموع پرداختی‌ها", paid)

    Spacer(Modifier.height(14.dp))

    Text(
        "گزارش تفکیکی",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(8.dp))

    entryTypes.forEach { type ->
        val matching = entries.filter { it.type == type }
        val total = if (type == "پرداختی" || type == "دریافتی") {
            matching.sumOf { amountValue(it.amount) }
        } else {
            matching.sumOf { it.remaining }
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(15.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(type, color = Dark, fontWeight = FontWeight.Bold)
                    Text("${matching.size} مورد", color = Grey)
                }
                Text(
                    "${money(total)} تومان",
                    color = Green,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    Text("تعداد کل موارد: ${entries.size}", color = Grey)
}

@Composable
fun SummaryCard(label: String, amount: Long) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(
            containerColor = LightGreen
        )
    ) {
        Column(Modifier.padding(17.dp)) {
            Text(label, color = Dark)
            Spacer(Modifier.height(7.dp))
            Text(
                "${money(amount)} تومان",
                color = Green,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SettingsScreen(count: Int) {
    Header("تنظیمات", "مدیریت برنامه دفتر‌یار")

    Spacer(Modifier.height(18.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "دفتر‌یار",
                color = Green,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Text("مدیریت و سامان‌دهی امور مالی شخصی")
            HorizontalDivider(Modifier.padding(vertical = 14.dp))
            InfoLine("نسخه برنامه", "نسخه توسعه‌یافته")
            InfoLine("تعداد موارد ثبت‌شده", "$count")
            Spacer(Modifier.height(12.dp))
            Text(
                "اطلاعات ثبت‌شده در حافظه داخلی همین دستگاه نگهداری می‌شوند.",
                color = Grey
            )
        }
    }

    Spacer(Modifier.height(14.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Mint)
    ) {
        Text(
            "دفتر‌یار؛ نظم بیشتر، آرامش مالی بیشتر.",
            modifier = Modifier.padding(18.dp),
            color = GreenDark,
            fontWeight = FontWeight.Bold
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
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (entry == null) "ثبت مورد جدید"
                else "ویرایش مورد"
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("نوع مورد", fontWeight = FontWeight.Bold)

                entryTypes.chunked(2).forEach { group ->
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
                                Text(
                                    item,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان مورد") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = party,
                    onValueChange = { party = it },
                    label = { Text("نام طرف‌حساب") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("مبلغ کل به تومان") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = paid,
                    onValueChange = { paid = it },
                    label = { Text("مبلغ پرداخت‌شده") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("تاریخ سررسید یا پرداخت") },
                    placeholder = { Text("۱۴۰۵/۱۰/۲۰") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                if (error.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, color = Color.Red)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val total = amountValue(amount)
                    val paidValue = amountValue(paid)

                    error = when {
                        title.isBlank() ->
                            "عنوان مورد را وارد کن."
                        amount.isBlank() || total <= 0 ->
                            "مبلغ معتبر وارد کن."
                        paidValue > total ->
                            "مبلغ پرداخت‌شده نمی‌تواند بیشتر از مبلغ کل باشد."
                        else -> ""
                    }

                    if (error.isBlank()) {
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
fun EmptyMessage(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 35.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, color = Grey)
    }
}
