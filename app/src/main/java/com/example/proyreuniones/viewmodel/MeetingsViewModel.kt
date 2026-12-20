package com.example.proyreuniones.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyreuniones.data.LocalMeetingPhoto
import com.example.proyreuniones.data.LocalPhotoDatabase
import com.example.proyreuniones.data.toLocal
import com.example.proyreuniones.model.Meeting
import com.example.proyreuniones.ui.MeetingFormat
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * ViewModel de reuniones (MVVM).
 *
 * - La interfaz SIEMPRE lee de Room (fuente única de verdad), así funciona sin Internet.
 * - Firestore se escucha en tiempo real y cada cambio se copia a Room.
 * - Room emite un Flow y Compose redibuja la lista automáticamente.
 */
class MeetingsViewModel(app: Application) : AndroidViewModel(app) {

    private val db = LocalPhotoDatabase.get(app)
    private val firestore = FirebaseFirestore.getInstance()
    private var registration: ListenerRegistration? = null
    private var listeningUid = ""
    private var listeningGroupId = "general"

    private val activeGroup = MutableStateFlow("general")

    val meetings: StateFlow<List<Meeting>> = combine(db.meetings().observeAll(), activeGroup) { list, groupId ->
        list.map { it.toMeeting() }.filter { it.groupId == groupId }
            .sortedWith(compareBy<Meeting> { MeetingFormat.sortKey(it.date) }.thenBy { it.start })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error.asStateFlow()

    /** Empieza a escuchar Firestore para el usuario con sesión; si cambia el usuario, reinicia. */
    fun listen(uid: String, groupId: String = "general") {
        if (uid == listeningUid && groupId == listeningGroupId) return
        registration?.remove()
        registration = null
        listeningUid = uid
        listeningGroupId = groupId
        activeGroup.value = groupId
        if (uid.isBlank()) return

        registration = firestore.collection("meetings").whereEqualTo("groupId", groupId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                _error.value = "Sin conexión: se muestran las reuniones guardadas en el teléfono."
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            _error.value = ""
            val remote = snapshot.documents.mapNotNull { it.toMeeting()?.toLocal() }
            val removedIds = snapshot.documentChanges
                .filter { it.type == DocumentChange.Type.REMOVED }
                .map { it.document.id }

            viewModelScope.launch(Dispatchers.IO) {
                if (snapshot.metadata.isFromCache) {
                    // Datos de la caché de Firestore (sin red): solo se agregan y se quitan los borrados,
                    // para no vaciar Room si la caché de Firestore está incompleta.
                    db.meetings().upsertAll(remote)
                    removedIds.forEach { db.meetings().delete(it) }
                } else {
                    db.meetings().replaceGroup(groupId, remote)
                }
            }
        }
    }

    /** Guarda en Room la ruta local de la fotografía de una reunión. */
    fun savePhoto(meetingId: String, localPath: String) {
        if (meetingId.isBlank() || localPath.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.photos().save(LocalMeetingPhoto(meetingId = meetingId, localPath = localPath))
        }
    }

    /** Ruta de la foto guardada en el teléfono, o null si no existe. */
    suspend fun localPhoto(meetingId: String): String? = withContext(Dispatchers.IO) {
        db.photos().find(meetingId)?.localPath?.takeIf { File(it).exists() }
    }

    /** Quita la reunión de Room al borrarla (el listener también lo haría al recibir el cambio). */
    fun forgetMeeting(meetingId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.meetings().delete(meetingId)
            db.photos().find(meetingId)?.localPath?.let { File(it).delete() }
            db.photos().delete(meetingId)
        }
    }

    override fun onCleared() {
        registration?.remove()
        super.onCleared()
    }
}

private fun DocumentSnapshot.toMeeting(): Meeting? {
    val data = data ?: return null
    return Meeting(
        id = id,
        title = data["title"] as? String ?: "",
        description = data["description"] as? String ?: "",
        date = data["date"] as? String ?: "",
        start = data["start"] as? String ?: "",
        end = data["end"] as? String ?: "",
        image = data["image"] as? String ?: "Imagen de referencia",
        imageUrl = data["imageUrl"] as? String ?: "",
        location = data["location"] as? String ?: "Ubicación no definida",
        latitude = (data["latitude"] as? Number)?.toDouble(),
        longitude = (data["longitude"] as? Number)?.toDouble(),
        creatorUid = data["creatorUid"] as? String ?: "",
        creatorName = data["creatorName"] as? String ?: "Usuario",
        groupId = data["groupId"] as? String ?: "general"
    )
}
