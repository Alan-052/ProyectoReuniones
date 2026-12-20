package com.example.proyreuniones.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyreuniones.model.Meeting
import com.example.proyreuniones.ui.components.monthName
import com.example.proyreuniones.ui.theme.Orange
import com.example.proyreuniones.ui.theme.PaleBlue
import com.example.proyreuniones.ui.theme.White

@Composable
fun ListScreen(
    meetings: List<Meeting>,
    groupTitle: String,
    isAdmin: Boolean,
    selectedDate: String,
    onDateSelected: (String) -> Unit,
    month: Int,
    year: Int,
    onMonthChange: (Int, Int) -> Unit,
    onSelectMeeting: (Int) -> Unit,
    onCreateMeeting: () -> Unit,
    onBackToHome: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("Reuniones · $groupTitle", color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    if (month == 1) onMonthChange(12, year - 1)
                    else onMonthChange(month - 1, year)
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = White)
            ) { Text("‹") }
            Text("${monthName(month)} $year", Modifier.weight(1f), color = White, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
            OutlinedButton(
                onClick = {
                    if (month == 12) onMonthChange(1, year + 1)
                    else onMonthChange(month + 1, year)
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = White)
            ) { Text("›") }
        }
        // Solo los días que existen en el mes (antes se mostraban 31 siempre, incluso en febrero).
        val days = (1..com.example.proyreuniones.ui.MeetingFormat.daysInMonth(month, year)).toList()
        LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.height(190.dp), userScrollEnabled = false) {
            items(days.size) { idx ->
                val day = days[idx]
                val formattedDate = "%02d/%02d/%04d".format(day, month, year)
                Box(
                    Modifier.padding(2.dp)
                        .background(if (selectedDate == formattedDate) Orange else White, RoundedCornerShape(5.dp))
                        .clickable { onDateSelected(formattedDate) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$day", color = Color.DarkGray, fontSize = 13.sp)
                }
            }
        }
        Text("Fecha seleccionada: $selectedDate", modifier = Modifier.fillMaxWidth().background(White).padding(10.dp), textAlign = TextAlign.Center)
        // Conservamos el índice original para abrir los detalles de la reunión correcta.
        val todaysMeetings = meetings.withIndex().filter { it.value.date == selectedDate }
        val otherMeetings = meetings.withIndex().filter { it.value.date != selectedDate }

        LazyColumn(Modifier.weight(1f)) {
            item {
                Text(
                    "Reuniones del día",
                    color = White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)
                )
            }
            if (todaysMeetings.isEmpty()) {
                item {
                    Text(
                        "No hay reuniones para $selectedDate.",
                        color = White,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                }
            } else {
                items(todaysMeetings, key = { "today_${it.index}_${it.value.id}" }) { indexedMeeting ->
                    val idx = indexedMeeting.index
                    val meeting = indexedMeeting.value
                    MeetingListCard(meeting = meeting, onClick = { onSelectMeeting(idx) })
                }
            }

            item {
                Text(
                    "Demás reuniones",
                    color = White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)
                )
            }
            if (otherMeetings.isEmpty()) {
                item {
                    Text(
                        "No hay otras reuniones registradas.",
                        color = White,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                }
            } else {
                items(otherMeetings, key = { "other_${it.index}_${it.value.id}" }) { indexedMeeting ->
                    val idx = indexedMeeting.index
                    val meeting = indexedMeeting.value
                    MeetingListCard(meeting = meeting, onClick = { onSelectMeeting(idx) })
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onCreateMeeting, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6CFF72), contentColor = Color.DarkGray)) {
                Text("Crear reunión")
            }
            Button(onClick = onBackToHome, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = PaleBlue, contentColor = Color.DarkGray)) {
                Text("Regresar")
            }
        }
    }
}


@Composable
private fun MeetingListCard(meeting: Meeting, onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = White),
        shape = RoundedCornerShape(2.dp)
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(meeting.title, fontWeight = FontWeight.Bold)
            Text("${meeting.date} · ${meeting.start} - ${meeting.end}", fontSize = 13.sp)
            Text(meeting.description, maxLines = 2, fontSize = 12.sp)
        }
    }
}
