
package com.daftaryar.app

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

data class Entry(
    val type: String,
    val title: String,
    val amount: String,
    val date: String
)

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

@Composable
fun DaftarYarApp() {
    val context = LocalContext.current
    val entries = remember {
        mutableStateListOf<Entry>().apply {
            addAll(loadEntries(context))
        }
    }

    var showDialog by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("طلب") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "دفتر‌یار",
            style = MaterialTheme.typography.headlineLarge
        )

        Text("مدیریت وام‌ها، قرض‌ها و پرداختی‌ها")

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = { showDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("＋ ثبت مورد جدید")
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "تعداد موارد ثبت‌شده: ${entries.size}",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(12.dp))

        if (entries.isEmpty()) {
            Text("هنوز موردی ثبت نکرده‌ای.")
        }

        entries.forEachIndexed { index, entry ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        entry.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text("نوع: ${entry.type}")
                    Text("مبلغ: ${entry.amount}")
                    Text("تاریخ: ${entry.date}")

                    TextButton(
                        onClick = {
                            entries.removeAt(index)
                            saveEntries(context, entries)
                        }
                    ) {
                        Text("حذف")
                    }
                }
            }
        }
    }

    if (showDialog) {
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var date by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("ثبت مورد جدید") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("نوع مورد را انتخاب کن:")

                    listOf("طلب", "بدهی", "وام", "قسط", "پرداختی", "دریافتی")
                        .forEach { type ->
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
                        placeholder = { Text("مثلاً ۱۴۰۵/۱۰/۲۰") },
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
                            showDialog = false
                        }
                    }
                ) {
                    Text("ذخیره")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}
