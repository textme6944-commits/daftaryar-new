
package com.daftaryar.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Green = Color(0xFF087F5B)
private val Mint = Color(0xFFE0F5ED)
private val Blue = Color(0xFF2979FF)
private val Background = Color(0xFFF4F7F6)
private val Red = Color(0xFFE53935)

data class FinancialItem(
    val id: Long,
    val type: String,
    val title: String,
    val amount: Long,
    val date: String
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            DaftaryarApp(this)
        }
    }
}

@Composable
fun DaftaryarApp(context: Context) {

    val prefs = remember {
        context.getSharedPreferences("daftaryar_data", Context.MODE_PRIVATE)
    }

    var records by remember {
        mutableStateOf(loadRecords(prefs))
    }

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    var showAddDialog by remember {
        mutableStateOf(false)
    }

    fun saveRecords() {
        val array = JSONArray()

        records.forEach {
            val obj = JSONObject()
            obj.put("id", it.id)
            obj.put("type", it.type)
            obj.put("title", it.title)
            obj.put("amount", it.amount)
            obj.put("date", it.date)
            array.put(obj)
        }

        prefs.edit().putString("records", array.toString()).apply()
    }

    fun addRecord(item: FinancialItem) {
        records = records + item
        saveRecords()
    }

    fun deleteRecord(item: FinancialItem) {
        records = records.filterNot { it.id == item.id }
        saveRecords()
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Green,
            secondary = Blue,
            background = Background
        )
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Text("⌂", fontSize = 22.sp) },
                        label = { Text("خانه") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Text("▤", fontSize = 22.sp) },
                        label = { Text("موارد") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Text("▥", fontSize = 22.sp) },
                        label = { Text("گزارش‌ها") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Text("⚙", fontSize = 22.sp) },
                        label = { Text("تنظیمات") }
                    )
                }
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {

                when (selectedTab) {

                    0 -> HomeScreen(
                        records = records,
                        onAdd = { showAddDialog = true },
                        onItems = { selectedTab = 1 }
                    )

                    1 -> ItemsScreen(
                        records = records,
                        onAdd = { showAddDialog = true },
                        onDelete = { deleteRecord(it) }
                    )

                    2 -> ReportsScreen(records)

                    3 -> SettingsScreen(
                        recordsCount = records.size
                    )
                }
            }
        }

        if (showAddDialog) {
            AddRecordDialog(
                onDismiss = {
                    showAddDialog = false
                },
                onSave = {
                    addRecord(it)
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
fun HomeScreen(
    records: List<FinancialItem>,
    onAdd: () -> Unit,
    onItems: () -> Unit
) {

    val income = records
        .filter { it.type == "دریافتی" || it.type == "طلب" }
        .sumOf { it.amount }

    val expenses = records
        .filter { it.type == "پرداختی" || it.type == "بدهی" }
        .sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            "دفتر‌یار",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Green
        )

        Text(
            "مدیریت هوشمند امور مالی شما",
            color = Color.Gray
        )

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Green
            ),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp)
            ) {

                Text(
                    "خلاصه وضعیت مالی",
                    color = Color.White
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "تعداد کل موارد ثبت شده",
                    color = Color.White.copy(alpha = 0.8f)
                )

                Text(
                    records.size.toString(),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("مجموع دریافتی و طلب", color = Color.White)
                        Text(
                            money(income),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column {
                        Text("مجموع پرداختی و بدهی", color = Color.White)
                        Text(
                            money(expenses),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onAdd,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("＋ ثبت مورد جدید", fontSize = 17.sp)
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onItems,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("مشاهده همه موارد")
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "آخرین ثبت‌ها",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        if (records.isEmpty()) {
            EmptyMessage("هنوز موردی ثبت نشده است")
        } else {
            LazyColumn {
                items(records.takeLast(5).reversed()) {
                    RecordCard(it)
                }
            }
        }
    }
}

@Composable
fun ItemsScreen(
    records: List<FinancialItem>,
    onAdd: () -> Unit,
    onDelete: (FinancialItem) -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            "مدیریت موارد",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Green
        )

        Spacer(Modifier.height(14.dp))

        Button(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("＋ افزودن مورد")
        }

        Spacer(Modifier.height(12.dp))

        if (records.isEmpty()) {
            EmptyMessage("فهرست موارد خالی است")
        } else {
            LazyColumn {
                items(records.reversed(), key = { it.id }) { item ->
                    RecordCard(
                        item = item,
                        onDelete = { onDelete(item) }
                    )
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(records: List<FinancialItem>) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            "گزارش‌های مالی",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Green
        )

        Spacer(Modifier.height(18.dp))

        val types = listOf(
            "طلب",
            "بدهی",
            "وام",
            "قسط",
            "پرداختی",
            "دریافتی"
        )

        types.forEach { type ->

            val total = records
                .filter { it.type == type }
                .sumOf { it.amount }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        type,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        money(total),
                        color = Green
                    )
                }
            }
        }

        Spacer(Modifier.height(15.dp))

        Text(
            "تعداد کل ثبت‌ها: ${records.size}",
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SettingsScreen(recordsCount: Int) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            "تنظیمات",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Green
        )

        Spacer(Modifier.height(20.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {

                Text(
                    "دفتر‌یار",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))

                Text("نسخه 1.0")

                Text("مدیریت امور مالی و حساب‌های شخصی")

                Spacer(Modifier.height(12.dp))

                Text("تعداد موارد ذخیره شده: $recordsCount")

                Spacer(Modifier.height(12.dp))

                Text(
                    "اطلاعات در حافظه داخلی برنامه ذخیره می‌شود.",
                    color = Green
                )
            }
        }
    }
}

@Composable
fun AddRecordDialog(
    onDismiss: () -> Unit,
    onSave: (FinancialItem) -> Unit
) {

    var type by remember { mutableStateOf("طلب") }
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }

    val types = listOf(
        "طلب",
        "بدهی",
        "وام",
        "قسط",
        "پرداختی",
        "دریافتی"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("ثبت مورد جدید")
        },
        text = {
            Column {

                Text("نوع مورد")

                var expanded by remember {
                    mutableStateOf(false)
                }

                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(type)
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = {
                            expanded = false
                        }
                    ) {
                        types.forEach {
                            DropdownMenuItem(
                                text = { Text(it) },
                                onClick = {
                                    type = it
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان یا نام شخص") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it.filter { c -> c.isDigit() }
                    },
                    label = { Text("مبلغ به تومان") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("تاریخ یا سررسید") },
                    placeholder = { Text("مثلاً 1405/09/27") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = amount.toLongOrNull() ?: 0L

                    if (title.isNotBlank() && value > 0) {
                        onSave(
                            FinancialItem(
                                id = System.currentTimeMillis(),
                                type = type,
                                title = title,
                                amount = value,
                                date = date
                            )
                        )
                    }
                }
            ) {
                Text("ثبت")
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
fun RecordCard(
    item: FinancialItem,
    onDelete: (() -> Unit)? = null
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(16.dp)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Text(
                    "${item.type} • ${item.date}",
                    color = Color.Gray,
                    fontSize = 12.sp
                )

                Text(
                    money(item.amount),
                    color = Green,
                    fontWeight = FontWeight.Bold
                )
            }

            if (onDelete != null) {
                TextButton(
                    onClick = onDelete
                ) {
                    Text(
                        "حذف",
                        color = Red
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyMessage(message: String) {

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(25.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            message,
            color = Color.Gray
        )
    }
}

fun money(amount: Long): String {
    return "%,d تومان".format(amount)
}

fun loadRecords(prefs: android.content.SharedPreferences): List<FinancialItem> {

    val result = mutableListOf<FinancialItem>()

    try {
        val array = JSONArray(
            prefs.getString("records", "[]")
        )

        for (i in 0 until array.length()) {

            val obj = array.getJSONObject(i)

            result.add(
                FinancialItem(
                    id = obj.getLong("id"),
                    type = obj.getString("type"),
                    title = obj.getString("title"),
                    amount = obj.getLong("amount"),
                    date = obj.getString("date")
                )
            )
        }
    } catch (_: Exception) {
    }

    return result
}
