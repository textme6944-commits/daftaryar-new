
package com.daftaryar.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.DecimalFormat

private val Green = Color(0xFF087F6E)
private val Blue = Color(0xFF2878C8)
private val Background = Color(0xFFF3F6F8)

data class FinancialItem(
    val id: Long,
    val title: String,
    val type: String,
    val amount: Long,
    val paid: Long,
    val person: String,
    val date: String,
    val notes: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            DaftaryarApp(this)
        }
    }
}

private fun money(value: Long): String =
    DecimalFormat("#,###").format(value) + " تومان"

private fun loadData(context: Context): List<FinancialItem> {
    return try {
        val raw = context.getSharedPreferences(
            "daftaryar",
            Context.MODE_PRIVATE
        ).getString("items", "[]") ?: "[]"

        val array = JSONArray(raw)

        List(array.length()) { i ->
            val obj = array.getJSONObject(i)

            FinancialItem(
                id = obj.optLong("id"),
                title = obj.optString("title"),
                type = obj.optString("type"),
                amount = obj.optLong("amount"),
                paid = obj.optLong("paid"),
                person = obj.optString("person"),
                date = obj.optString("date"),
                notes = obj.optString("notes")
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
}

private fun saveData(context: Context, items: List<FinancialItem>) {
    val array = JSONArray()

    items.forEach { item ->
        val obj = JSONObject()
        obj.put("id", item.id)
        obj.put("title", item.title)
        obj.put("type", item.type)
        obj.put("amount", item.amount)
        obj.put("paid", item.paid)
        obj.put("person", item.person)
        obj.put("date", item.date)
        obj.put("notes", item.notes)
        array.put(obj)
    }

    context.getSharedPreferences(
        "daftaryar",
        Context.MODE_PRIVATE
    ).edit().putString("items", array.toString()).apply()
}

@Composable
fun DaftaryarApp(context: Context) {
    var records by remember {
        mutableStateOf(loadData(context))
    }

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    var darkMode by remember {
        mutableStateOf(false)
    }

    var showEditor by remember {
        mutableStateOf(false)
    }

    var editingItem by remember {
        mutableStateOf<FinancialItem?>(null)
    }

    val colorScheme = if (darkMode) {
        darkColorScheme(
            primary = Color(0xFF48C9B0),
            secondary = Blue
        )
    } else {
        lightColorScheme(
            primary = Green,
            secondary = Blue,
            background = Background
        )
    }

    MaterialTheme(colorScheme = colorScheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                "دفتر‌یار",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                "مدیریت هوشمند امور مالی",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    },
                    navigationIcon = {
                        Icon(
                            Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Green,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                editingItem = null
                                showEditor = true
                            }
                        ) {
                            Icon(
                                Icons.Default.AddCircle,
                                contentDescription = "ثبت مورد",
                                tint = Green
                            )
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Home, null) },
                        label = { Text("خانه") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.ReceiptLong, null) },
                        label = { Text("موارد") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.BarChart, null) },
                        label = { Text("گزارش‌ها") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.Settings, null) },
                        label = { Text("تنظیمات") }
                    )
                }
            },
            floatingActionButton = {
                if (selectedTab == 1) {
                    FloatingActionButton(
                        onClick = {
                            editingItem = null
                            showEditor = true
                        },
                        containerColor = Green
                    ) {
                        Icon(Icons.Default.Add, "افزودن")
                    }
                }
            }
        ) { padding ->

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (selectedTab) {
                    0 -> HomeScreen(
                        records = records,
                        onAdd = {
                            editingItem = null
                            showEditor = true
                        }
                    )

                    1 -> ItemsScreen(
                        records = records,
                        onEdit = {
                            editingItem = it
                            showEditor = true
                        },
                        onDelete = {
                            records = records.filter { item ->
                                item.id != it.id
                            }
                            saveData(context, records)
                        }
                    )

                    2 -> ReportsScreen(records)

                    3 -> SettingsScreen(
                        darkMode = darkMode,
                        onDarkModeChange = {
                            darkMode = it
                        },
                        onClear = {
                            records = emptyList()
                            saveData(context, records)
                        }
                    )
                }
            }
        }

        if (showEditor) {
            EntryEditor(
                item = editingItem,
                onDismiss = {
                    showEditor = false
                },
                onSave = { item ->
                    records = if (editingItem == null) {
                        records + item
                    } else {
                        records.map {
                            if (it.id == item.id) item else it
                        }
                    }

                    saveData(context, records)
                    showEditor = false
                }
            )
        }
    }
}

@Composable
fun HomeScreen(
    records: List<FinancialItem>,
    onAdd: () -> Unit
) {
    val totalDebt = records
        .filter { it.type == "بدهی" || it.type == "قسط" }
        .sumOf { (it.amount - it.paid).coerceAtLeast(0) }

    val totalClaim = records
        .filter { it.type == "طلب" }
        .sumOf { (it.amount - it.paid).coerceAtLeast(0) }

    val totalPaid = records.sumOf { it.paid }

    val totalItems = records.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "داشبورد مالی",
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                "خلاصه وضعیت مالی شما",
                color = Color.Gray
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    title = "مجموع طلب",
                    value = money(totalClaim),
                    color = Green,
                    modifier = Modifier.weight(1f)
                )

                StatCard(
                    title = "مجموع بدهی",
                    value = money(totalDebt),
                    color = Color(0xFFD9534F),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    title = "پرداخت‌شده",
                    value = money(totalPaid),
                    color = Blue,
                    modifier = Modifier.weight(1f)
                )

                StatCard(
                    title = "کل گردش ثبت‌شده",
                    value = money(totalItems),
                    color = Color(0xFF8E44AD),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Green
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        "مدیریت امور مالی",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "تمام موارد مالی خود را یکجا ثبت و پیگیری کنید.",
                        color = Color.White
                    )

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = onAdd,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Green
                        )
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("ثبت مورد جدید")
                    }
                }
            }
        }

        item {
            Text(
                "آخرین موارد ثبت‌شده",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (records.isEmpty()) {
            item {
                EmptyState("هنوز مورد مالی ثبت نشده است")
            }
        } else {
            items(records.takeLast(5).reversed()) { item ->
                RecordCard(item)
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                title,
                color = color,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(8.dp))

            Text(
                value,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
fun ItemsScreen(
    records: List<FinancialItem>,
    onEdit: (FinancialItem) -> Unit,
    onDelete: (FinancialItem) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("همه") }
    var deleteItem by remember { mutableStateOf<FinancialItem?>(null) }

    val types = listOf(
        "همه", "طلب", "بدهی", "وام", "قسط",
        "پرداختی", "دریافتی"
    )

    val filtered = records.filter {
        (selectedType == "همه" || it.type == selectedType) &&
                (
                        it.title.contains(search, ignoreCase = true) ||
                                it.person.contains(search, ignoreCase = true)
                        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "مدیریت موارد مالی",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("جستجوی عنوان یا شخص") },
            leadingIcon = {
                Icon(Icons.Default.Search, null)
            },
            singleLine = true
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            types.take(4).forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(type) }
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            types.drop(4).forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(type) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyState("موردی پیدا نشد")
                }
            }

            items(filtered.reversed()) { item ->
                RecordCard(
                    item = item,
                    onEdit = { onEdit(item) },
                    onDelete = { deleteItem = item }
                )
            }
        }
    }

    if (deleteItem != null) {
        AlertDialog(
            onDismissRequest = {
                deleteItem = null
            },
            title = { Text("حذف مورد") },
            text = {
                Text("آیا از حذف این مورد اطمینان دارید؟")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(deleteItem!!)
                        deleteItem = null
                    }
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deleteItem = null
                    }
                ) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
fun RecordCard(
    item: FinancialItem,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val remaining = (item.amount - item.paid).coerceAtLeast(0)

    val color = when (item.type) {
        "طلب", "دریافتی" -> Green
        "بدهی", "قسط" -> Color(0xFFD9534F)
        "وام" -> Blue
        else -> Color(0xFF8E44AD)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        "${item.type} • ${item.person}",
                        color = color
                    )
                }

                Text(
                    money(item.amount),
                    color = color,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = {
                    if (item.amount > 0) {
                        (item.paid.toFloat() / item.amount)
                            .coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                color = color
            )

            Spacer(Modifier.height(6.dp))

            Text(
                "پرداخت‌شده: ${money(item.paid)}",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                "مانده: ${money(remaining)}",
                color = color,
                style = MaterialTheme.typography.bodySmall
            )

            if (item.date.isNotBlank()) {
                Text(
                    "تاریخ: ${item.date}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }

            if (item.notes.isNotBlank()) {
                Text(
                    item.notes,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (onEdit != null || onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (onEdit != null) {
                        TextButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, null)
                            Spacer(Modifier.width(4.dp))
                            Text("ویرایش")
                        }
                    }

                    if (onDelete != null) {
                        TextButton(onClick = onDelete) {
                            Icon(
                                Icons.Default.Delete,
                                null,
                                tint = Color.Red
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "حذف",
                                color = Color.Red
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(records: List<FinancialItem>) {
    val total = records.sumOf { it.amount }
    val paid = records.sumOf { it.paid }
    val remaining = records.sumOf {
        (it.amount - it.paid).coerceAtLeast(0)
    }

    val progress = if (total > 0) {
        paid.toFloat() / total
    } else {
        0f
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "گزارش‌های مالی",
                style = MaterialTheme.typography.headlineSmall
            )
        }

        item {
            StatCard(
                "مجموع مبالغ ثبت‌شده",
                money(total),
                Green,
                Modifier.fillMaxWidth()
            )
        }

        item {
            StatCard(
                "مجموع پرداخت‌شده",
                money(paid),
                Blue,
                Modifier.fillMaxWidth()
            )
        }

        item {
            StatCard(
                "مجموع مانده",
                money(remaining),
                Color(0xFFD9534F),
                Modifier.fillMaxWidth()
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp)
                ) {
                    Text(
                        "درصد پیشرفت پرداخت‌ها",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(Modifier.height(12.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = Green
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "${(progress * 100).toInt()} درصد"
                    )
                }
            }
        }

        item {
            Text(
                "تفکیک انواع موارد",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(
            listOf(
                "طلب", "بدهی", "وام", "قسط",
                "پرداختی", "دریافتی"
            )
        ) { type ->
            val sum = records
                .filter { it.type == type }
                .sumOf { it.amount }

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        type,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        money(sum),
                        color = Green
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onClear: () -> Unit
) {
    var showConfirm by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "تنظیمات",
            style = MaterialTheme.typography.headlineSmall
        )

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.DarkMode, null)

                Spacer(Modifier.width(12.dp))

                Text(
                    "حالت تاریک",
                    modifier = Modifier.weight(1f)
                )

                Switch(
                    checked = darkMode,
                    onCheckedChange = onDarkModeChange
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    showConfirm = true
                }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.DeleteForever,
                    null,
                    tint = Color.Red
                )

                Spacer(Modifier.width(12.dp))

                Text(
                    "پاک‌سازی تمام اطلاعات",
                    color = Color.Red
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    "درباره دفتر‌یار",
                    style = MaterialTheme.typography.titleMedium
                )

                Text("نسخه 1.0")

                Text("مدیریت امور مالی شخصی")
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = {
                showConfirm = false
            },
            title = {
                Text("پاک‌سازی اطلاعات")
            },
            text = {
                Text(
                    "تمام اطلاعات مالی حذف خواهد شد. " +
                            "این عملیات قابل بازگشت نیست."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClear()
                        showConfirm = false
                    }
                ) {
                    Text(
                        "پاک‌سازی",
                        color = Color.Red
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConfirm = false
                    }
                ) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
fun EntryEditor(
    item: FinancialItem?,
    onDismiss: () -> Unit,
    onSave: (FinancialItem) -> Unit
) {
    var title by remember(item) {
        mutableStateOf(item?.title ?: "")
    }

    var type by remember(item) {
        mutableStateOf(item?.type ?: "طلب")
    }

    var amount by remember(item) {
        mutableStateOf(item?.amount?.toString() ?: "")
    }

    var paid by remember(item) {
        mutableStateOf(item?.paid?.toString() ?: "0")
    }

    var person by remember(item) {
        mutableStateOf(item?.person ?: "")
    }

    var date by remember(item) {
        mutableStateOf(item?.date ?: "")
    }

    var notes by remember(item) {
        mutableStateOf(item?.notes ?: "")
    }

    val types = listOf(
        "طلب", "بدهی", "وام", "قسط",
        "پرداختی", "دریافتی"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (item == null) {
                    "ثبت مورد جدید"
                } else {
                    "ویرایش مورد"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان") },
                    singleLine = true
                )

                Text("نوع مورد مالی")

                types.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = type == option,
                            onClick = { type = option }
                        )

                        Text(
                            option,
                            modifier = Modifier.clickable {
                                type = option
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it.filter { char ->
                            char.isDigit()
                        }
                    },
                    label = { Text("مبلغ کل (تومان)") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = paid,
                    onValueChange = {
                        paid = it.filter { char ->
                            char.isDigit()
                        }
                    },
                    label = { Text("مبلغ پرداخت‌شده") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = person,
                    onValueChange = { person = it },
                    label = { Text("نام شخص یا طرف حساب") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("تاریخ") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("توضیحات") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() &&
                        amount.toLongOrNull() != null
                    ) {
                        val totalAmount =
                            amount.toLongOrNull() ?: 0L

                        val paidAmount =
                            (paid.toLongOrNull() ?: 0L)
                                .coerceIn(0L, totalAmount)

                        onSave(
                            FinancialItem(
                                id = item?.id
                                    ?: System.currentTimeMillis(),
                                title = title,
                                type = type,
                                amount = totalAmount,
                                paid = paidAmount,
                                person = person,
                                date = date,
                                notes = notes
                            )
                        )
                    }
                }
            ) {
                Text("ثبت اطلاعات")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("انصراف")
            }
        }
    )
}

@Composable
fun EmptyState(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.Inbox,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(42.dp)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                message,
                color = Color.Gray
            )
        }
    }
}
