package com.yebok.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Bg = Color(0xFF101114)
private val Panel = Color(0xFF1B1D23)
private val Panel2 = Color(0xFF252832)
private val Accent = Color(0xFFB9A2FF)
private val Muted = Color(0xFF9297A3)
private val Green = Color(0xFF9AD9B0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("yebok_local", MODE_PRIVATE)
        setContent {
            var tab by remember { mutableStateOf("Главная") }
            var tasks by remember { mutableStateOf(loadTasks(prefs.getString("tasks", null))) }
            var lessons by remember { mutableStateOf(loadLessons(prefs.getString("lessons", null))) }
            var grades by remember { mutableStateOf(loadGrades(prefs.getString("grades", null))) }
            fun persist() {
                prefs.edit().putString("tasks", tasksJson(tasks)).putString("lessons", lessonsJson(lessons)).putString("grades", gradesJson(grades)).apply()
            }
            MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel)) {
                Surface(Modifier.fillMaxSize(), color = Bg) {
                    Column(Modifier.fillMaxSize()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("YE", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                            Text("BOK", color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                            Spacer(Modifier.weight(1f))
                            Text("У", color = Accent, modifier = Modifier.background(Color(0xFF302A42), RoundedCornerShape(14.dp)).padding(horizontal = 15.dp, vertical = 9.dp), fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when (tab) {
                                "Главная" -> HomeScreen(lessons, tasks, grades)
                                "Уроки" -> LessonsScreen(lessons, onAdd = { name, time, day -> lessons = lessons + Lesson(name, time, day); persist() })
                                "Оценки" -> GradesScreen(grades, onAdd = { subject, value -> grades = grades + Grade(subject, value); persist() })
                                "Домашка" -> TasksScreen(tasks, onAdd = { title, subject -> tasks = tasks + Task(title, subject, false); persist() }, onToggle = { i -> tasks = tasks.toMutableList().also { it[i] = it[i].copy(done = !it[i].done) }; persist() }, onDelete = { i -> tasks = tasks.toMutableList().also { it.removeAt(i) }; persist() })
                                else -> ProfileScreen()
                            }
                        }
                        Row(Modifier.fillMaxWidth().background(Color(0xFF17181D)).padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            listOf("Главная", "Уроки", "Оценки", "Домашка", "Профиль").forEach { item ->
                                Column(Modifier.weight(1f).clickable { tab = item }.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(when(item) { "Главная" -> "⌂"; "Уроки" -> "▦"; "Оценки" -> "✧"; "Домашка" -> "☷"; else -> "◉" }, color = if (tab == item) Accent else Muted, fontSize = 20.sp)
                                    Text(item, color = if (tab == item) Accent else Muted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class Lesson(val name: String, val time: String, val day: String)
data class Grade(val subject: String, val value: Int)
data class Task(val title: String, val subject: String, val done: Boolean)

@Composable private fun HomeScreen(lessons: List<Lesson>, tasks: List<Task>, grades: List<Grade>) {
    val average = if (grades.isEmpty()) "—" else String.format("%.1f", grades.map { it.value }.average())
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        item { Text("ТВОЁ УЧЕБНОЕ ПРОСТРАНСТВО", color = Muted, fontSize = 11.sp, letterSpacing = 1.sp); Text("Привет, ученик", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 5.dp, bottom = 16.dp)) }
        item { CardBox { Text("ТВОЙ СРЕДНИЙ БАЛЛ", color = Muted, fontSize = 11.sp); Text(average, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold); Text("По добавленным оценкам", color = Muted, fontSize = 12.sp) } }
        item { SectionTitle("Ближайшие уроки") }
        if (lessons.isEmpty()) item { EmptyCard("Добавь уроки в разделе «Уроки»") } else items(lessons.take(3)) { LessonRow(it) }
        item { SectionTitle("Домашние задания") }
        val active = tasks.filter { !it.done }
        if (active.isEmpty()) item { EmptyCard("Новых заданий нет") } else items(active.take(3)) { TaskRow(it) }
        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable private fun LessonsScreen(lessons: List<Lesson>, onAdd: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }; var time by remember { mutableStateOf("08:30") }; var day by remember { mutableStateOf("Понедельник") }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        ScreenHeading("Расписание", "МОЯ ШКОЛА")
        LazyColumn(Modifier.weight(1f)) { if (lessons.isEmpty()) item { EmptyCard("Пока нет уроков. Добавь первый ниже.") } else items(lessons.size) { LessonRow(lessons[it]) } }
        CardBox {
            Text("Добавить урок", color = Color.White, fontWeight = FontWeight.Bold)
            Field(name, { name = it }, "Предмет")
            Field(time, { time = it }, "Время, например 08:30")
            var expanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { expanded = true }) { Text(day, color = Accent) }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота").forEach { DropdownMenuItem(text = { Text(it) }, onClick = { day = it; expanded = false }) } }
            }
            AccentButton("Сохранить урок") { if (name.isNotBlank()) { onAdd(name.trim(), time.trim(), day); name = "" } }
        }
    }
}

@Composable private fun GradesScreen(grades: List<Grade>, onAdd: (String, Int) -> Unit) {
    var subject by remember { mutableStateOf("") }; var value by remember { mutableStateOf("5") }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        ScreenHeading("Мои оценки", "УСПЕВАЕМОСТЬ")
        CardBox { Text("СРЕДНИЙ БАЛЛ", color = Muted, fontSize = 11.sp); Text(if (grades.isEmpty()) "—" else String.format("%.1f", grades.map { it.value }.average()), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold) }
        Text("Последние оценки", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 14.dp))
        LazyColumn(Modifier.weight(1f)) { if (grades.isEmpty()) item { EmptyCard("Оценок пока нет") } else items(grades.size) { val g = grades[grades.lastIndex - it]; Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(g.subject, color = Color.White); Text(g.value.toString(), color = if (g.value >= 4) Green else Accent, fontWeight = FontWeight.Bold) } } }
        CardBox { Text("Добавить оценку", color = Color.White, fontWeight = FontWeight.Bold); Field(subject, { subject = it }, "Предмет"); Field(value, { value = it.filter(Char::isDigit).take(1) }, "Оценка от 2 до 5"); AccentButton("Сохранить оценку") { val v = value.toIntOrNull(); if (subject.isNotBlank() && v != null && v in 2..5) { onAdd(subject.trim(), v); subject = ""; value = "5" } } }
    }
}

@Composable private fun TasksScreen(tasks: List<Task>, onAdd: (String, String) -> Unit, onToggle: (Int) -> Unit, onDelete: (Int) -> Unit) {
    var title by remember { mutableStateOf("") }; var subject by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        ScreenHeading("Домашка", "НЕ ЗАБУДЬ СДЕЛАТЬ")
        LazyColumn(Modifier.weight(1f)) { if (tasks.isEmpty()) item { EmptyCard("Заданий пока нет") } else itemsIndexed(tasks) { index, task -> Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Checkbox(task.done, { onToggle(index) }, colors = CheckboxDefaults.colors(checkedColor = Accent)); Column(Modifier.weight(1f)) { Text(task.title, color = if (task.done) Muted else Color.White, fontWeight = FontWeight.SemiBold); Text(task.subject, color = Muted, fontSize = 12.sp) }; Text("Удалить", color = Accent, modifier = Modifier.clickable { onDelete(index) }.padding(8.dp), fontSize = 12.sp) } } }
        CardBox { Text("Новое задание", color = Color.White, fontWeight = FontWeight.Bold); Field(title, { title = it }, "Что задали?"); Field(subject, { subject = it }, "Предмет"); AccentButton("Добавить задание") { if (title.isNotBlank() && subject.isNotBlank()) { onAdd(title.trim(), subject.trim()); title = ""; subject = "" } } }
    }
}

@Composable private fun ProfileScreen() {
    Column(Modifier.fillMaxSize().padding(18.dp)) { ScreenHeading("Профиль", "ЛИЧНЫЙ КАБИНЕТ"); CardBox { Text("У", color = Accent, fontSize = 32.sp, fontWeight = FontWeight.Bold); Text("Ученик YEBOK", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp); Text("Локальный профиль", color = Muted, fontSize = 12.sp) }; CardBox { Text("О приложении", color = Color.White, fontWeight = FontWeight.Bold); Text("YEBOK 0.2 — первая нативная Android-версия. Данные хранятся только на этом устройстве. Аккаунты, серверная синхронизация и интеграция с ЕСИА ещё не подключены.", color = Muted, fontSize = 13.sp) } }
}

@Composable private fun ScreenHeading(title: String, eyebrow: String) { Text(eyebrow, color = Muted, fontSize = 11.sp, letterSpacing = 1.sp); Text(title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 5.dp, bottom = 16.dp)) }
@Composable private fun SectionTitle(s: String) { Text(s, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)) }
@Composable private fun CardBox(content: @Composable ColumnScope.() -> Unit) { Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).background(Panel, RoundedCornerShape(20.dp)).padding(16.dp), content = content) }
@Composable private fun EmptyCard(s: String) { CardBox { Text(s, color = Muted, fontSize = 13.sp) } }
@Composable private fun LessonRow(l: Lesson) { Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(l.time, color = Muted, fontSize = 12.sp, modifier = Modifier.width(55.dp)); Box(Modifier.width(4.dp).height(36.dp).background(Accent, RoundedCornerShape(4.dp))); Column(Modifier.padding(start = 12.dp)) { Text(l.name, color = Color.White, fontWeight = FontWeight.SemiBold); Text(l.day, color = Muted, fontSize = 11.sp) } } }
@Composable private fun TaskRow(t: Task) { Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) { Text("•", color = Accent); Column(Modifier.padding(start = 10.dp)) { Text(t.title, color = Color.White, fontSize = 14.sp); Text(t.subject, color = Muted, fontSize = 11.sp) } } }
@Composable private fun Field(value: String, onChange: (String) -> Unit, hint: String) { BasicTextField(value, onChange, modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp).background(Color(0xFF111318), RoundedCornerShape(12.dp)).padding(13.dp), singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), decorationBox = { inner -> Box { if (value.isEmpty()) Text(hint, color = Muted, fontSize = 14.sp); inner() } }) }
@Composable private fun AccentButton(label: String, action: () -> Unit) { Button(onClick = action, modifier = Modifier.fillMaxWidth().padding(top = 9.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF17131F)), shape = RoundedCornerShape(13.dp)) { Text(label, fontWeight = FontWeight.Bold) } }

private fun loadTasks(raw: String?): List<Task> = try { if (raw == null) emptyList() else JSONArray(raw).let { a -> (0 until a.length()).map { a.getJSONObject(it).let { o -> Task(o.getString("title"), o.getString("subject"), o.getBoolean("done")) } } } } catch (_: Exception) { emptyList() }
private fun loadLessons(raw: String?): List<Lesson> = try { if (raw == null) emptyList() else JSONArray(raw).let { a -> (0 until a.length()).map { a.getJSONObject(it).let { o -> Lesson(o.getString("name"), o.getString("time"), o.getString("day")) } } } } catch (_: Exception) { emptyList() }
private fun loadGrades(raw: String?): List<Grade> = try { if (raw == null) emptyList() else JSONArray(raw).let { a -> (0 until a.length()).map { a.getJSONObject(it).let { o -> Grade(o.getString("subject"), o.getInt("value")) } } } } catch (_: Exception) { emptyList() }
private fun tasksJson(items: List<Task>) = JSONArray().apply { items.forEach { put(JSONObject().put("title", it.title).put("subject", it.subject).put("done", it.done)) } }.toString()
private fun lessonsJson(items: List<Lesson>) = JSONArray().apply { items.forEach { put(JSONObject().put("name", it.name).put("time", it.time).put("day", it.day)) } }.toString()
private fun gradesJson(items: List<Grade>) = JSONArray().apply { items.forEach { put(JSONObject().put("subject", it.subject).put("value", it.value)) } }.toString()
