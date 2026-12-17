
package com.daftaryar.app

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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

data class Entry(
    val type: String,
    val title: String,
    val amount: String,
    val date: String
)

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

fun loadEntries(context: Context): List<Entry> {
    return try {
        val raw = context.getSharedPreferences(
            "daftaryar", Context.MODE_PRIVATE
        ).getString("entries", "[]") ?: "[]"

        val array = JSONArray(raw)

        (0 until array.length()).map {
            val item = array.getJSONObject(it)
            Entry(
                item.getString("type"),
                item.getString("title"),
                item.getString("amount"),
                item.getString("date")
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
}

fun saveEntries(context: Context, entries: List<Entry>) {
    val array = JSONArray()

    entries.forEach {
        array.put(JSONObject().apply {
            put("type", it.type)
            put("title", it.title)
            put("amount", it.amount)
            put("date", it.date)
        })
    }

    context.getSharedPreferences(
        "daftaryar", Context.MODE_PRIVATE
    ).edit().putString("entries", array.toString()).apply()
}

fun amountValue(value: String): Long {
    val normalized = value
        .replace("٬", "")
        .replace(",", "")
        .replace("،", "")
        .replace(" ", "")
        .replace("۰", "0")
        .replace("۱", "1")
        .replace("۲", "2")
        .replace("۳", "3")
        .replace("۴", "4")
        .replace("۵", "5")
        .replace("۶", "6")
        .replace("۷", "7")
        .replace("۸", "8")
        .replace("۹", "9")
        .replace("٠", "0")
        .replace("١", "1")
        .replace("٢", "2")
        .replace("٣", "3")
        .replace("٤", "4")
        .replace("٥", "5")
        .replace("٦", "6")
        .replace("٧", "7")
        .replace("٨", "8")
        .replace("٩", "9")

    return normalized.toLongOrNull() ?: 0L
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
    var showDialog by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("طلب") }

    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }

    val totalDebt = entries
        .filter { it.type == "بدهی" || it.type == "وام" }
        .sumOf { amountValue(it.amount) }

    val totalRequest = entries
        .filter { it.type == "طلب" || it.type == "دریافتی" }
        .sumOf { amountValue(it.amount) }

    val totalItems = entries.size

    Scaffold(
        containerColor = Background,

        bottomBar = {
            NavigationBar(
                containerColor = Blue,
                contentColor = Dark
            ) {
                val tabs = listOf(
                    "خانه",
                    "موارد",
                    "گزارش‌ها",
                    "تنظیمات"
                )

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

                0 -> {
                    HomeScreen(
                        totalDebt = totalDebt,
                        totalRequest = totalRequest,
                        totalItems = totalItems,
                        onAdd = { showDialog = true },
                        onReports = { selectedPage = 2 },
                        onItems = { selectedPage = 1 }
                    )
                }

                1 -> {
                    ItemsScreen(
                        entries = entries,
                        onAdd = { showDialog = true },
                        onDelete = {
                            entries.remove(it)
                            saveEntries(context, entries)
                        }
                    )
                }

                2 -> {
                    ReportsScreen(
                        entries = entries,
                        totalDebt = totalDebt,
                        totalRequest = totalRequest
                    )
                }

                3 -> {
                    SettingsScreen()
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("ثبت مورد جدید") },

            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 450.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("نوع مورد را انتخاب کن:")

                    listOf(
                        "طلب", "بدهی", "وام",
                        "قسط", "پرداختی", "دریافتی"
                    ).forEach { type ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedType == type,
                                onClick = { selectedType = type }
                            )
                            Text(type)
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان یا نام شخص") },
                        singleLine = true
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("مبلغ به تومان") },
                        singleLine = true
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("تاریخ پرداخت یا سررسید") },
                        placeholder = { Text("۱۴۰۵/۱۰/۲۰") },
                        singleLine = true
                    )
                }
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        if (title.isNotBlank() && amount.isNotBlank()) {
                            entries.add(
                                Entry(
                                    selectedType,
                                    title,
                                    amount,
                                    date
                                )
                            )

                            saveEntries(context, entries)

                            title = ""
                            amount = ""
                            date = ""
                            selectedType = "طلب"
                            showDialog = false
                        }
                    }
                ) {
                    Text("ذخیره")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = { showDialog = false }
                ) {
                    Text("انصراف")
                }
            }
        )
    }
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

    Spacer(Modifier.height(5.dp))

    Text(
        "یک قدم تا آرامش مالی...",
        color = Dark,
        style = MaterialTheme.typography.bodyLarge
    )

    Spacer(Modifier.height(22.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = LightGreen
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "نمای کلی وضعیت مالی",
                color = Green,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(18.dp))

            Text("مجموع بدهی‌ها و وام‌ها")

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

            Text("مجموع طلب‌ها و دریافتی‌ها")

            Text(
                "$totalRequest تومان",
                style = MaterialTheme.typography.titleLarge,
                color = Green,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Spacer(Modifier.height(18.dp))

    Text(
        "دسترسی سریع",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = Dark
    )

    Spacer(Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickCard(
            "＋",
            "ثبت مورد جدید",
            Modifier.weight(1f),
            onAdd
        )

        QuickCard(
            "▤",
            "مدیریت موارد",
            Modifier.weight(1f),
            onItems
        )
    }

    Spacer(Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickCard(
            "▥",
            "گزارش‌ها",
            Modifier.weight(1f),
            onReports
        )

        QuickCard(
            "✓",
            "موارد ثبت‌شده: $totalItems",
            Modifier.weight(1f),
            onItems
        )
    }

    Spacer(Modifier.height(20.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Mint
        )
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                "دفتر مالی شما",
                fontWeight = FontWeight.Bold,
                color = Green
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "تمام وام‌ها، بدهی‌ها، طلب‌ها و پرداختی‌های خود را در یک مکان مدیریت کن."
            )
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
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                symbol,
                color = Green,
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(5.dp))
            Text(
                label,
                color = Dark,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun ItemsScreen(
    entries: List<Entry>,
    onAdd: () -> Unit,
    onDelete: (Entry) -> Unit
) {
    Text(
        "موارد ثبت‌شده",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = Green
    )

    Spacer(Modifier.height(15.dp))

    Button(
        onClick = onAdd,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = Green
        )
    ) {
        Text("＋ ثبت مورد جدید")
    }

    Spacer(Modifier.height(12.dp))

    if (entries.isEmpty()) {
        EmptyMessage("هنوز موردی ثبت نکرده‌ای.")
    }

    entries.forEach { entry ->
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Green
                )

                Spacer(Modifier.height(5.dp))

                Text("نوع: ${entry.type}")
                Text("مبلغ: ${entry.amount} تومان")
                Text("تاریخ: ${entry.date.ifBlank { "ثبت نشده" }}")

                TextButton(
                    onClick = { onDelete(entry) }
                ) {
                    Text("حذف", color = Color.Red)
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

    Spacer(Modifier.height(16.dp))

    SummaryCard("مجموع بدهی‌ها و وام‌ها", totalDebt)
    SummaryCard("مجموع طلب‌ها و دریافتی‌ها", totalRequest)

    Spacer(Modifier.height(16.dp))

    Text(
        "گزارش بر اساس نوع",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(10.dp))

    listOf(
        "طلب", "بدهی", "وام",
        "قسط", "پرداختی", "دریافتی"
    ).forEach { type ->
        val total = entries
            .filter { it.type == type }
            .sumOf { amountValue(it.amount) }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(15.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(type)
                Text("$total تومان", color = Green)
            }
        }
    }

    Text("تعداد کل موارد: ${entries.size}")
}

@Composable
fun SummaryCard(label: String, amount: Long) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = LightGreen
        )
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

    Spacer(Modifier.height(18.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                "دفتر‌یار",
                style = MaterialTheme.typography.titleLarge,
                color = Green
            )
            Spacer(Modifier.height(8.dp))
            Text("مدیریت و سامان‌دهی امور مالی شخصی")
            Spacer(Modifier.height(12.dp))
            Text("نسخه بازسازی‌شده")
        }
    }
}

@Composable
fun EmptyMessage(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 35.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, color = Color.Gray)
    }
}
