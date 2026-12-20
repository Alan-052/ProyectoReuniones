package com.example.proyreuniones.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyreuniones.ui.theme.White

data class GroupInfo(val id: String, val name: String, val memberUids: List<String>)
data class GroupUser(val uid: String, val name: String, val email: String)

@Composable
fun GroupsScreen(
    groups: List<GroupInfo>, users: List<GroupUser>, isAdmin: Boolean, currentUid: String,
    onOpenGroup: (GroupInfo) -> Unit, onOpenGeneral: () -> Unit,
    onCreateGroup: (String) -> Unit, onDeleteGroup: (GroupInfo) -> Unit,
    onToggleMember: (GroupInfo, GroupUser, Boolean) -> Unit,
    onSetAllMembers: (GroupInfo, Boolean) -> Unit, onBack: () -> Unit
) {
    var newGroupName by rememberSaveable { mutableStateOf("") }
    var expandedGroupId by rememberSaveable { mutableStateOf<String?>(null) }
    var userSearch by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Chats y grupos", color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Button(onClick = onOpenGeneral, modifier = Modifier.fillMaxWidth()) {
            Text("Abrir chat general")
        }

        if (isAdmin) {
            Spacer(Modifier.height(12.dp))
            Text("Administrar grupos", color = White, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newGroupName,
                    onValueChange = { newGroupName = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Nombre del grupo") },
                    singleLine = true
                )
                Button(onClick = {
                    val name = newGroupName.trim()
                    if (name.isNotEmpty()) {
                        onCreateGroup(name)
                        newGroupName = ""
                    }
                }) { Text("Crear") }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (groups.isEmpty()) {
            Text("Todavía no perteneces a ningún grupo.", color = White)
        }

        LazyColumn(Modifier.weight(1f)) {
            items(groups, key = { it.id }) { group ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(group.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text("${group.memberUids.size} integrante(s)", fontSize = 12.sp)
                            }
                            Button(onClick = { onOpenGroup(group) }) { Text("Abrir chat") }
                            if (isAdmin) {
                                TextButton(onClick = { onDeleteGroup(group) }) {
                                    Text("Eliminar", color = Color.Red)
                                }
                            }
                        }

                        if (isAdmin) {
                            Spacer(Modifier.height(8.dp))
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (expandedGroupId == group.id) {
                                            expandedGroupId = null
                                            userSearch = ""
                                        } else {
                                            expandedGroupId = group.id
                                            userSearch = ""
                                        }
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFEAF1FF)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Asignar usuarios", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            if (expandedGroupId == group.id) "Pulsa para ocultar la lista"
                                            else "Pulsa para buscar y agregar integrantes",
                                            fontSize = 11.sp,
                                            color = Color.DarkGray
                                        )
                                    }
                                    Text(
                                        "${group.memberUids.size}/${users.size}",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2457A7)
                                    )
                                    Text(
                                        if (expandedGroupId == group.id) "▲" else "▼",
                                        modifier = Modifier.padding(start = 8.dp),
                                        color = Color(0xFF2457A7)
                                    )
                                }
                            }

                            // Solo se muestra la búsqueda y la lista del grupo seleccionado.
                            if (expandedGroupId == group.id) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onSetAllMembers(group, true) },
                                        modifier = Modifier.weight(1f),
                                        enabled = users.isNotEmpty() && group.memberUids.size < users.size,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                    ) { Text("Poner a todos", fontSize = 13.sp, maxLines = 1) }
                                    OutlinedButton(
                                        onClick = { onSetAllMembers(group, false) },
                                        modifier = Modifier.weight(1f),
                                        enabled = group.memberUids.isNotEmpty(),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                    ) { Text("Quitar a todos", fontSize = 13.sp, maxLines = 1) }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = userSearch,
                                    onValueChange = { userSearch = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Buscar usuarios") },
                                    placeholder = { Text("Nombre o correo electrónico") },
                                    singleLine = true
                                )
                                val filteredUsers = users.filter { user ->
                                    user.name.contains(userSearch.trim(), ignoreCase = true) ||
                                        user.email.contains(userSearch.trim(), ignoreCase = true)
                                }
                                if (filteredUsers.isEmpty()) {
                                    Text(
                                        if (users.isEmpty()) "No hay usuarios normales registrados."
                                        else "No se encontraron usuarios.",
                                        modifier = Modifier.padding(10.dp),
                                        fontSize = 12.sp,
                                        color = Color.DarkGray
                                    )
                                } else {
                                    filteredUsers.forEach { user ->
                                        Row(
                                            Modifier.fillMaxWidth().padding(
                                                start = 4.dp, top = 5.dp, bottom = 5.dp
                                            ),
                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(user.name)
                                                Text(
                                                    user.email,
                                                    fontSize = 11.sp,
                                                    color = Color.DarkGray
                                                )
                                            }
                                            Checkbox(
                                                checked = user.uid in group.memberUids,
                                                onCheckedChange = { checked ->
                                                    onToggleMember(group, user, checked)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Regresar", color = White)
        }
    }
}
