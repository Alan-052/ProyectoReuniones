package com.example.proyreuniones.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.activity.result.PickVisualMediaRequest
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.FileProvider
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.proyreuniones.model.Meeting
import com.example.proyreuniones.model.ChatMessage
import com.example.proyreuniones.ui.screens.GroupInfo
import com.example.proyreuniones.ui.screens.GroupUser
import com.google.firebase.firestore.FieldValue
import com.example.proyreuniones.ui.screens.*
import com.example.proyreuniones.ui.theme.Blue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyreuniones.viewmodel.MeetingsViewModel
import java.util.UUID

@Composable
fun ReunionesApp() {
    // IMPORTANTE: todo el estado de navegación y del formulario usa rememberSaveable.
    // Al abrir la cámara Android puede destruir y recrear la Activity (poca memoria, rotación,
    // "no conservar actividades"...). Con remember{} el estado se perdía y la app volvía a
    // la pantalla de inicio de sesión; con rememberSaveable se restaura tal cual estaba.
    var screen by rememberSaveable { mutableStateOf("login") }
    var isAdmin by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val chatScope = rememberCoroutineScope()
    val chatListState = rememberLazyListState()
    val auth = remember { FirebaseAuth.getInstance() }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val storage = remember {
        // Si no hay internet, la subida falla en 30 s en lugar de reintentar durante 10 minutos.
        FirebaseStorage.getInstance().apply { maxUploadRetryTimeMillis = 30_000L }
    }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedDate by rememberSaveable { mutableStateOf(MeetingFormat.today()) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var month by rememberSaveable { mutableIntStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1) }
    var year by rememberSaveable { mutableIntStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf("") }
    var start by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableStateOf("") }
    var image by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var pendingCameraPath by rememberSaveable { mutableStateOf("") }
    var pendingChatVideoPath by rememberSaveable { mutableStateOf("") }
    var chatVideoUrl by rememberSaveable { mutableStateOf("") }
    var chatVideoTitle by rememberSaveable { mutableStateOf("") }
    var chatScrolledCount by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var currentName by rememberSaveable { mutableStateOf("") }
    var currentGroupId by rememberSaveable { mutableStateOf("general") }
    var currentGroupName by rememberSaveable { mutableStateOf("General") }
    var groups by remember { mutableStateOf<List<GroupInfo>>(emptyList()) }
    var normalUsers by remember { mutableStateOf<List<GroupUser>>(emptyList()) }
    var chatMessages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    val currentUid = auth.currentUser?.uid.orEmpty()

    val chatActive = screen == "home" || screen == "videoPlayer"
    DisposableEffect(chatActive, currentUid, currentGroupId) {
        if (chatActive && currentUid.isNotBlank()) {
            // Recuperación de mensajes / Lectura de documentos: addSnapshotListener()
            val registration = firestore.collection("chatMessages")
                .whereEqualTo("groupId", currentGroupId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        message = "No se pudo actualizar el chat: ${error.localizedMessage ?: "error"}"
                    } else if (snapshot != null) {
                        chatMessages = snapshot.documents.filter { doc ->
                            val docGroup = doc.getString("groupId").orEmpty().ifBlank { "general" }
                            docGroup == currentGroupId
                        }.sortedBy { doc -> doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L }.map { doc ->
                            val createdAt = doc.getTimestamp("createdAt")
                            ChatMessage(
                                id = doc.id,
                                senderUid = doc.getString("senderUid").orEmpty(),
                                senderName = doc.getString("senderName") ?: "Usuario",
                                text = doc.getString("text").orEmpty(),
                                createdAtMillis = createdAt?.toDate()?.time ?: 0L,
                                attachmentUrl = doc.getString("attachmentUrl").orEmpty(),
                                attachmentType = doc.getString("attachmentType").orEmpty(),
                                attachmentName = doc.getString("attachmentName").orEmpty(),
                                thumbnailUrl = doc.getString("thumbnailUrl").orEmpty()
                            )
                        }
                    }
                }
            onDispose { registration.remove() }
        } else {
            chatMessages = emptyList()
            onDispose { }
        }
    }

    // Grupos: los administradores consultan todos; los usuarios normales solo sus grupos.
    DisposableEffect(currentUid, isAdmin) {
        if (currentUid.isBlank()) {
            groups = emptyList(); normalUsers = emptyList()
            onDispose { }
        } else {
            val groupQuery = if (isAdmin) firestore.collection("groups") else
                firestore.collection("groups").whereArrayContains("memberUids", currentUid)
            val groupListener = groupQuery.addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    groups = snapshot.documents.map { doc ->
                        GroupInfo(doc.id, doc.getString("name") ?: "Grupo", (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList())
                    }.sortedBy { it.name.lowercase() }
                    if (currentGroupId != "general" && groups.none { it.id == currentGroupId }) {
                        currentGroupId = "general"; currentGroupName = "General"; screen = "home"
                    }
                }
            }
            val usersListener = if (isAdmin) firestore.collection("users").whereEqualTo("role", "usuario")
                .addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null) normalUsers = snapshot.documents.map { doc ->
                        GroupUser(doc.id, doc.getString("name") ?: "Usuario", doc.getString("email") ?: "")
                    }.sortedBy { it.name.lowercase() }
                } else null
            onDispose { groupListener.remove(); usersListener?.remove() }
        }
    }

    /** Borra del almacenamiento privado una foto local que ya no se usará. */
    fun discardLocalPhoto(uriString: String) {
        try {
            if (uriString.isBlank() || uriString.startsWith("http")) return
            val path = Uri.parse(uriString).path ?: return
            val file = File(path)
            if (file.absolutePath.startsWith(context.filesDir.absolutePath)) file.delete()
        } catch (_: Exception) {
        }
    }

    fun photosDir(): File = File(context.filesDir, "meeting_photos").apply { mkdirs() }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val extension = when (context.contentResolver.getType(uri)) {
                    "image/png" -> ".png"
                    "image/webp" -> ".webp"
                    else -> ".jpg"
                }
                val photoFile = File.createTempFile("reunion_${System.currentTimeMillis()}_", extension, photosDir())
                try {
                    context.contentResolver.openInputStream(uri)?.use { input -> photoFile.outputStream().use(input::copyTo) }
                        ?: throw IllegalStateException("No se pudo abrir la imagen seleccionada")
                } catch (error: Exception) {
                    photoFile.delete()
                    throw error
                }
                discardLocalPhoto(image)
                image = Uri.fromFile(photoFile).toString()
                message = "Fotografía guardada localmente."
            } catch (error: Exception) {
                message = "No se pudo guardar la fotografía: ${error.localizedMessage ?: "error"}"
            }
        }
    }

    // TakePicture (con FileProvider) en lugar de TakePicturePreview:
    //  - TakePicturePreview devolvía solo una miniatura (baja calidad) dentro de un Bitmap que
    //    viaja por el sistema; en equipos con poca memoria eso termina en cierres o en perder el estado.
    //  - TakePicture escribe la foto completa en un archivo nuestro y solo devuelve éxito/fallo.
    val cameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val path = pendingCameraPath
        pendingCameraPath = ""
        val photoFile = if (path.isBlank()) null else File(path)
        if (success && photoFile != null && photoFile.exists() && photoFile.length() > 0L) {
            discardLocalPhoto(image)
            image = Uri.fromFile(photoFile).toString()
            message = "Foto tomada correctamente."
        } else {
            // El usuario canceló la cámara: se elimina el archivo vacío que se había reservado.
            photoFile?.delete()
        }
    }

    fun launchMeetingCamera() {
        try {
            val photoFile = File.createTempFile("reunion_${System.currentTimeMillis()}_", ".jpg", photosDir())
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            pendingCameraPath = photoFile.absolutePath
            cameraPicker.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingCameraPath = ""
            message = "No hay una app de cámara disponible en este dispositivo."
        } catch (error: Exception) {
            pendingCameraPath = ""
            message = "No se pudo abrir la cámara: ${error.localizedMessage ?: "error"}"
        }
    }

    /**
     * Sube una imagen o un video al chat.
     * [tempFile]: archivo temporal propio (p. ej. un video recién grabado) que se borra al terminar.
     */
    fun uploadChatAttachment(uri: Uri, tempFile: File? = null) {
        // Si el proveedor no informa el tipo, se deduce de la extensión del archivo.
        val mimeType = context.contentResolver.getType(uri).orEmpty()
            .ifBlank {
                MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(MimeTypeMap.getFileExtensionFromUrl(uri.toString()))
                    .orEmpty()
            }
            .ifBlank { "image/jpeg" }
        val isVideo = mimeType.startsWith("video/")
        val user = auth.currentUser
        if (user == null) {
            tempFile?.delete()
            message = "Tu sesión expiró. Inicia sesión nuevamente."
            return
        }

        // Las reglas de Storage rechazan archivos de 50 MB o más: se avisa antes de intentar subirlos.
        val sizeBytes = try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        } catch (_: Exception) {
            -1L
        }
        if (sizeBytes >= MAX_CHAT_ATTACHMENT_BYTES) {
            tempFile?.delete()
            message = "El archivo pesa ${sizeBytes / (1024 * 1024)} MB y el límite del chat es 50 MB."
            return
        }

        val extension = when {
            mimeType == "image/jpeg" -> "jpg"
            mimeType == "image/png" -> "png"
            mimeType == "image/webp" -> "webp"
            mimeType == "video/mp4" -> "mp4"
            mimeType == "video/quicktime" -> "mov"
            mimeType == "video/webm" -> "webm"
            mimeType == "video/3gpp" -> "3gp"
            else -> if (isVideo) "mp4" else "jpg"
        }
        val attachmentId = UUID.randomUUID().toString()
        val storageRef = storage.reference.child("chat_attachments/${user.uid}/$attachmentId.$extension")
        val thumbRef = storage.reference.child("chat_attachments/${user.uid}/${attachmentId}_thumb.jpg")

        /** Sube el archivo principal y publica el mensaje; [thumbnailUrl] solo aplica a videos. */
        fun uploadMainFile(thumbnailUrl: String) {
            message = if (isVideo) "Subiendo video al chat..." else "Subiendo archivo al chat..."
            val uploadTask = storageRef.putFile(uri, StorageMetadata.Builder().setContentType(mimeType).build())
            if (isVideo) {
                // Los videos pesan mucho más que las fotos: se muestra el avance de la subida.
                uploadTask.addOnProgressListener { snapshot ->
                    val total = snapshot.totalByteCount
                    if (total > 0) message = "Subiendo video... ${(100 * snapshot.bytesTransferred / total).toInt()}%"
                }
            }
            uploadTask
                .continueWithTask { task ->
                    if (!task.isSuccessful) throw task.exception ?: IllegalStateException("Falló la subida")
                    storageRef.downloadUrl
                }
                .addOnSuccessListener { downloadUri ->
                    val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "$attachmentId.$extension"
                    val chatData = hashMapOf(
                        "senderUid" to user.uid,
                        "senderName" to currentName.ifBlank { user.email?.substringBefore("@") ?: "Usuario" },
                        "text" to "",
                        "attachmentUrl" to downloadUri.toString(),
                        "attachmentType" to mimeType,
                        "attachmentName" to displayName,
                        "thumbnailUrl" to thumbnailUrl,
                        "groupId" to currentGroupId,
                        "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    )
                    firestore.collection("chatMessages").add(chatData)
                        .addOnSuccessListener { message = if (isVideo) "Video adjuntado al chat correctamente." else "Archivo adjuntado al chat correctamente." }
                        .addOnFailureListener { error -> message = "El archivo se subió, pero no se pudo publicar en el chat: ${error.localizedMessage ?: "error"}" }
                }
                .addOnFailureListener { error -> message = "No se pudo subir el archivo a Firebase Storage: ${error.localizedMessage ?: "error"}" }
                .addOnCompleteListener { tempFile?.delete() }
        }

        if (!isVideo) {
            uploadMainFile("")
            return
        }

        // Video: primero se genera y sube una miniatura (pesa unos KB) para que el chat muestre
        // solo una imagen. Si algo falla con la miniatura, el video se sube igual sin ella.
        message = "Preparando vista previa del video..."
        chatScope.launch {
            val thumbBytes = withContext(Dispatchers.IO) { createVideoThumbnail(context, uri) }
            if (thumbBytes == null) {
                uploadMainFile("")
                return@launch
            }
            thumbRef.putBytes(thumbBytes, StorageMetadata.Builder().setContentType("image/jpeg").build())
                .continueWithTask { task ->
                    if (!task.isSuccessful) throw task.exception ?: IllegalStateException("Falló la vista previa")
                    thumbRef.downloadUrl
                }
                .addOnSuccessListener { thumbUri -> uploadMainFile(thumbUri.toString()) }
                .addOnFailureListener { uploadMainFile("") }
        }
    }

    // PickVisualMedia permite elegir fotos Y videos (no necesita permisos de almacenamiento).
    val chatGalleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            uploadChatAttachment(uri)
        }
    }

    // Grabar un video con la cámara y subirlo al chat (máx. 60 s para no pasar el límite de 50 MB).
    val chatVideoRecorder = rememberLauncherForActivityResult(CaptureVideoLimited()) { success ->
        val path = pendingChatVideoPath
        pendingChatVideoPath = ""
        val videoFile = if (path.isBlank()) null else File(path)
        if (success && videoFile != null && videoFile.exists() && videoFile.length() > 0L) {
            try {
                val videoUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", videoFile)
                uploadChatAttachment(videoUri, videoFile)
            } catch (error: Exception) {
                videoFile.delete()
                message = "No se pudo procesar el video: ${error.localizedMessage ?: "error"}"
            }
        } else {
            // El usuario canceló la grabación: se elimina el archivo vacío reservado.
            videoFile?.delete()
        }
    }

    fun launchChatVideoRecorder() {
        try {
            val dir = File(context.filesDir, "chat_videos").apply { mkdirs() }
            val videoFile = File.createTempFile("chat_${System.currentTimeMillis()}_", ".mp4", dir)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", videoFile)
            pendingChatVideoPath = videoFile.absolutePath
            chatVideoRecorder.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingChatVideoPath = ""
            message = "No hay una app de cámara disponible para grabar video."
        } catch (error: Exception) {
            pendingChatVideoPath = ""
            message = "No se pudo abrir la cámara de video: ${error.localizedMessage ?: "error"}"
        }
    }

    val chatCameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            try {
                val photoFile = File.createTempFile("chat_${System.currentTimeMillis()}_", ".jpg", context.filesDir)
                FileOutputStream(photoFile).use { output -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output) }
                uploadChatAttachment(Uri.fromFile(photoFile))
            } catch (error: Exception) {
                message = "No se pudo procesar la fotografía: ${error.localizedMessage ?: "error"}"
            }
        }
    }

    // MVVM: las reuniones viven en MeetingsViewModel (Firestore en tiempo real + copia en Room).
    val meetingsVm: MeetingsViewModel = viewModel()
    val meetings by meetingsVm.meetings.collectAsState()
    val meetingsError by meetingsVm.error.collectAsState()
    LaunchedEffect(currentUid, currentGroupId) { meetingsVm.listen(currentUid, currentGroupId) }
    LaunchedEffect(meetingsError) { if (meetingsError.isNotBlank()) message = meetingsError }

    fun goBackList() { screen = "list" }

    /** Valida el formulario y guarda la reunión (con foto opcional) en Firebase. */
    fun submitMeeting() {
        if (saving) return // evita reuniones duplicadas por pulsar "Subir" varias veces

        val cleanTitle = title.trim()
        val cleanDescription = description.trim()
        val cleanDate = date.trim()
        val cleanStart = start.trim()
        val cleanEnd = end.trim()

        if (cleanTitle.isBlank() || cleanDescription.isBlank() || cleanDate.isBlank() || cleanStart.isBlank() || cleanEnd.isBlank()) {
            message = "Completa título, descripción, fecha y horas."
            return
        }
        if (MeetingFormat.parseDate(cleanDate) == null) {
            message = "La fecha no es válida. Usa el formato dd/MM/aaaa."
            return
        }
        if (MeetingFormat.isPast(cleanDate)) {
            message = "La fecha de la reunión no puede ser anterior a hoy."
            return
        }
        if (!MeetingFormat.isValidTime(cleanStart) || !MeetingFormat.isValidTime(cleanEnd)) {
            message = "Las horas deben tener formato HH:mm, por ejemplo 09:30."
            return
        }
        if (cleanStart >= cleanEnd) {
            message = "La hora de fin debe ser posterior a la hora de inicio."
            return
        }
        val conflict = meetings.firstOrNull { meeting ->
            meeting.date.trim() == cleanDate &&
                cleanStart < meeting.end.trim() &&
                cleanEnd > meeting.start.trim()
        }
        if (conflict != null) {
            message = "Horario ocupado: '${conflict.title}' es de ${conflict.start} a ${conflict.end}."
            return
        }
        val user = auth.currentUser
        if (user == null) {
            message = "Tu sesión expiró. Inicia sesión nuevamente."
            return
        }

        val cleanLocation = location.trim()
        val coordinates = cleanLocation.split(",")
        val latitude = coordinates.getOrNull(0)?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() }
        val longitude = coordinates.getOrNull(1)?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() }
        val creatorName = currentName.ifBlank { user.email?.substringBefore("@") ?: "Usuario" }
        val localImage = image

        saving = true
        message = "Guardando reunión..."
        val meetingRef = firestore.collection("meetings").document()

        fun fail(text: String) {
            message = text
            saving = false
        }

        fun writeMeeting(imageUrl: String) {
            try {
                val meetingData = hashMapOf<String, Any?>(
                    "title" to cleanTitle,
                    "description" to cleanDescription,
                    "date" to cleanDate,
                    "start" to cleanStart,
                    "end" to cleanEnd,
                    "image" to if (imageUrl.isNotBlank()) "Fotografía adjunta" else "Imagen de referencia",
                    "imageUrl" to imageUrl,
                    "location" to cleanLocation.ifBlank { "Ubicación no definida" },
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "creatorUid" to user.uid,
                    "creatorName" to creatorName,
                    "groupId" to currentGroupId,
                    "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
                meetingRef.set(meetingData)
                    .addOnSuccessListener {
                        saving = false
                        // La foto se conserva en el teléfono y su ruta se guarda en Room.
                        val localPath = if (localImage.isBlank()) null else Uri.parse(localImage).path
                        if (localPath != null) meetingsVm.savePhoto(meetingRef.id, localPath)
                        // Solo se navega si el usuario sigue en el formulario (no lo saques de otra pantalla).
                        if (screen == "create") {
                            selectedDate = cleanDate
                            image = ""
                            message = "Reunión creada correctamente."
                            goBackList()
                        } else {
                            message = ""
                        }
                    }
                    .addOnFailureListener { error ->
                        fail("No se pudo crear la reunión: ${error.localizedMessage ?: "error de Firebase"}")
                    }
            } catch (error: Exception) {
                fail("Ocurrió un error al preparar la reunión: ${error.localizedMessage ?: "error inesperado"}")
            }
        }

        if (localImage.isBlank()) {
            writeMeeting("")
            return
        }

        try {
            val photoUri = Uri.parse(localImage)
            val photoFile = photoUri.path?.let { File(it) }
            if (photoFile == null || !photoFile.exists() || photoFile.length() == 0L) {
                image = ""
                fail("La fotografía ya no está disponible. Elige o toma otra e inténtalo de nuevo.")
                return
            }
            // El tipo de contenido debe indicarse: las reglas de Storage solo aceptan image/*,
            // y con un archivo local Firebase lo marcaba como application/octet-stream (permiso denegado).
            val contentType = when (photoFile.extension.lowercase()) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "image/jpeg"
            }
            message = "Subiendo fotografía de la reunión a Firebase Storage..."
            val storageRef = storage.reference.child("meeting_attachments/${user.uid}/${meetingRef.id}/photo.jpg")
            storageRef.putFile(photoUri, StorageMetadata.Builder().setContentType(contentType).build())
                .continueWithTask { task ->
                    if (!task.isSuccessful) {
                        throw task.exception ?: IllegalStateException("Falló la subida de la fotografía")
                    }
                    storageRef.downloadUrl
                }
                .addOnSuccessListener { downloadUri -> writeMeeting(downloadUri.toString()) }
                .addOnFailureListener { error ->
                    fail("No se pudo subir la fotografía de la reunión: ${error.localizedMessage ?: "error"}")
                }
        } catch (error: Exception) {
            fail("No se pudo procesar la fotografía: ${error.localizedMessage ?: "error inesperado"}")
        }
    }

    // Si el guardado no responde (sin internet), se libera el formulario para no dejarlo bloqueado.
    LaunchedEffect(saving) {
        if (saving) {
            delay(45_000L)
            if (saving) {
                saving = false
                message = "La conexión es lenta. Revisa la lista: la reunión aparecerá cuando haya internet."
            }
        }
    }

    // Si la sesión de Firebase ya no existe, vuelve al inicio de sesión (no deja pantallas sin usuario).
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser == null && screen != "login" && screen != "register") {
                screen = "login"
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    // Botón "atrás" del sistema: navega entre pantallas en lugar de cerrar la app.
    BackHandler(enabled = screen != "login" && screen != "home") {
        when (screen) {
            "register" -> { screen = "login"; message = "" }
            "groups" -> screen = "home"
            "list" -> screen = "home"
            "create" -> if (!saving) { discardLocalPhoto(image); image = ""; message = ""; goBackList() }
            "locationPicker" -> screen = "create"
            "videoPlayer" -> screen = "home"
            "detail" -> { screen = "list"; message = "" }
            else -> screen = "home"
        }
    }

    Surface(Modifier.fillMaxSize(), color = Blue) {
      Box(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        when (screen) {
            "login" -> LoginScreen(
                email = email,
                onEmailChange = { email = it },
                password = password,
                onPasswordChange = { password = it },
                message = message,
                onLoginClick = {
                    val cleanEmail = email.trim()
                    if (cleanEmail.isBlank() || password.isBlank()) {
                        message = "Escribe un correo y una contraseña para continuar."
                    } else {
                        message = "Iniciando sesión..."
                        // Inicio de sesión: signInWithEmailAndPassword()
                        auth.signInWithEmailAndPassword(cleanEmail, password)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    val user = auth.currentUser
                                    if (user == null) {
                                        message = "No se pudo recuperar la sesión."
                                    } else {
                                        // Consulta del perfil y del rol / Lectura de documentos: get()
                                        firestore.collection("users").document(user.uid).get()
                                            .addOnSuccessListener { doc ->
                                                // Comprobación del rol: role == "admin"
                                                isAdmin = doc.getString("role") == "admin"
                                                currentName = doc.getString("name")?.takeIf { it.isNotBlank() }
                                                    ?: user.email?.substringBefore("@") ?: "Usuario"
                                                // Compatibilidad: los mensajes y reuniones anteriores a los grupos pasan al chat general.
                                                if (isAdmin) {
                                                    firestore.collection("chatMessages").get().addOnSuccessListener { oldChats ->
                                                        oldChats.documents.filter { !it.contains("groupId") }.forEach { it.reference.update("groupId", "general") }
                                                    }
                                                    firestore.collection("meetings").get().addOnSuccessListener { oldMeetings ->
                                                        oldMeetings.documents.filter { !it.contains("groupId") }.forEach { it.reference.update("groupId", "general") }
                                                    }
                                                }
                                                screen = "home"
                                                message = ""
                                            }
                                            .addOnFailureListener {
                                                message = "Sesión iniciada, pero no se pudo leer el perfil: ${it.localizedMessage ?: "error"}"
                                            }
                                    }
                                } else {
                                    message = when (task.exception) {
                                        is com.google.firebase.auth.FirebaseAuthInvalidUserException,
                                        is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException ->
                                            "Correo o contraseña incorrectos."
                                        else -> task.exception?.localizedMessage ?: "No se pudo iniciar sesión."
                                    }
                                }
                            }
                    }
                },
                onRegisterClick = {
                    message = ""
                    screen = "register"
                }
            )
            "register" -> RegisterScreen(
                message = message,
                onBackClick = {
                    screen = "login"
                    message = ""
                },
                onRegisterSubmit = { name, newEmail, newPassword ->
                    if (name.isBlank() || newEmail.isBlank() || newPassword.isBlank()) {
                        message = "Completa nombre, correo y contraseña."
                    } else if (newPassword.length < 6) {
                        message = "La contraseña debe tener al menos 6 caracteres."
                    } else {
                        message = "Creando cuenta..."
                        // Registro de usuarios: createUserWithEmailAndPassword()
                        auth.createUserWithEmailAndPassword(newEmail.trim(), newPassword)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    val user = auth.currentUser
                                    if (user == null) {
                                        message = "La cuenta se creó, pero no se pudo recuperar el usuario."
                                    } else {
                                        val profile = hashMapOf(
                                            "uid" to user.uid,
                                            "name" to name.trim(),
                                            "email" to newEmail.trim(),
                                            "role" to "usuario", // las cuentas nuevas siempre son usuario; un admin se asigna desde Firestore
                                            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                                        )
                                        // Guardado del perfil / Escritura de documentos: set()
                                        firestore.collection("users").document(user.uid).set(profile)
                                            .addOnSuccessListener {
                                                isAdmin = false
                                                currentName = name.trim()
                                                email = newEmail.trim()
                                                password = ""
                                                message = ""
                                                screen = "home"
                                            }
                                            .addOnFailureListener {
                                                message = "La cuenta se creó, pero falló el perfil: ${it.localizedMessage ?: "error"}. Inicia sesión de nuevo."
                                                auth.signOut()
                                            }
                                    }
                                } else {
                                    message = when (task.exception) {
                                        is com.google.firebase.auth.FirebaseAuthUserCollisionException ->
                                            "Ese correo ya está registrado."
                                        is com.google.firebase.auth.FirebaseAuthWeakPasswordException ->
                                            "La contraseña es demasiado débil (mínimo 6 caracteres)."
                                        else -> task.exception?.localizedMessage ?: "No se pudo crear la cuenta."
                                    }
                                }
                            }
                    }
                }
            )
            "home" -> HomeScreen(
                meetings = meetings,
                chatMessages = chatMessages,
                currentUid = currentUid,
                currentName = currentName.ifBlank { auth.currentUser?.email?.substringBefore("@") ?: "Usuario" },
                message = message,
                groupTitle = currentGroupName,
                onOpenGroups = { screen = "groups" },
                onOpenGeneral = { currentGroupId = "general"; currentGroupName = "General"; screen = "home" },
                onLogout = {
                    auth.signOut()
                    chatScrolledCount = 0
                    screen = "login"
                    email = ""
                    password = ""
                    isAdmin = false
                    currentGroupId = "general"; currentGroupName = "General"
                    message = ""
                },
                onNavigateToList = { screen = "list" },
                onPickGallery = {
                    try {
                        chatGalleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    } catch (_: ActivityNotFoundException) {
                        message = "No hay una app de galería disponible en este dispositivo."
                    }
                },
                onPickCamera = { chatCameraPicker.launch(null) },
                onRecordVideo = { launchChatVideoRecorder() },
                onOpenVideo = { url, title ->
                    chatVideoUrl = url
                    chatVideoTitle = title
                    screen = "videoPlayer"
                },
                listState = chatListState,
                scrolledCount = chatScrolledCount,
                onScrolled = { chatScrolledCount = it },
                onSendMessage = { text ->
                    val user = auth.currentUser
                    if (user == null) {
                        message = "Tu sesión expiró. Inicia sesión nuevamente."
                    } else {
                        val chatData = hashMapOf(
                            "senderUid" to user.uid,
                            "senderName" to currentName.ifBlank { user.email?.substringBefore("@") ?: "Usuario" },
                            "text" to text,
                            "groupId" to currentGroupId,
                            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                        // Envío de mensajes / Escritura de documentos: add()
                        firestore.collection("chatMessages").add(chatData)
                            .addOnSuccessListener { message = "" }
                            .addOnFailureListener {
                                message = "No se pudo enviar el mensaje: ${it.localizedMessage ?: "error"}"
                            }
                    }
                }
            )
            "groups" -> GroupsScreen(
                groups = groups, users = normalUsers, isAdmin = isAdmin, currentUid = currentUid,
                onOpenGroup = { group -> currentGroupId = group.id; currentGroupName = group.name; screen = "home"; message = "" },
                onOpenGeneral = { currentGroupId = "general"; currentGroupName = "General"; screen = "home" },
                onCreateGroup = { name ->
                    if (!isAdmin) message = "No tienes permisos para crear grupos."
                    else firestore.collection("groups").add(hashMapOf("name" to name, "memberUids" to emptyList<String>(), "createdAt" to FieldValue.serverTimestamp()))
                        .addOnSuccessListener { message = "Grupo creado correctamente." }
                        .addOnFailureListener { message = "No se pudo crear el grupo: ${it.localizedMessage ?: "error"}" }
                },
                onDeleteGroup = { group ->
                    if (isAdmin) {
                        message = "Eliminando grupo y sus datos..."
                        val groupRef = firestore.collection("groups").document(group.id)
                        firestore.collection("chatMessages").whereEqualTo("groupId", group.id).get()
                            .addOnSuccessListener { chats ->
                                firestore.collection("meetings").whereEqualTo("groupId", group.id).get()
                                    .addOnSuccessListener { groupMeetings ->
                                        val batch = firestore.batch()
                                        chats.documents.forEach { batch.delete(it.reference) }
                                        groupMeetings.documents.forEach { batch.delete(it.reference) }
                                        batch.delete(groupRef)
                                        batch.commit()
                                            .addOnSuccessListener {
                                                if (currentGroupId == group.id) { currentGroupId = "general"; currentGroupName = "General" }
                                                message = "Grupo eliminado junto con sus mensajes y reuniones."
                                            }
                                            .addOnFailureListener { error -> message = "No se pudo completar la eliminación: ${error.localizedMessage ?: "error"}" }
                                    }
                                    .addOnFailureListener { error -> message = "No se pudieron consultar las reuniones del grupo: ${error.localizedMessage ?: "error"}" }
                            }
                            .addOnFailureListener { error -> message = "No se pudieron consultar los mensajes del grupo: ${error.localizedMessage ?: "error"}" }
                    }
                },
                onToggleMember = { group, user, checked ->
                    if (isAdmin) firestore.collection("groups").document(group.id).update(
                        "memberUids", if (checked) FieldValue.arrayUnion(user.uid) else FieldValue.arrayRemove(user.uid)
                    ).addOnFailureListener { message = "No se pudo actualizar la membresía: ${it.localizedMessage ?: "error"}" }
                },
                onSetAllMembers = { group, addAll ->
                    if (isAdmin) {
                        val uids = normalUsers.map { it.uid }.toTypedArray()
                        if (uids.isNotEmpty()) {
                            firestore.collection("groups").document(group.id).update(
                                "memberUids", if (addAll) FieldValue.arrayUnion(*uids) else FieldValue.arrayRemove(*uids)
                            ).addOnFailureListener { message = "No se pudo actualizar la membresía: ${it.localizedMessage ?: "error"}" }
                        }
                    }
                },
                onBack = { screen = "home" }
            )
            "videoPlayer" -> VideoPlayerScreen(
                videoUrl = chatVideoUrl,
                title = chatVideoTitle,
                onBack = { screen = "home" }
            )
            "list" -> ListScreen(
                meetings = meetings,
                groupTitle = currentGroupName,
                isAdmin = isAdmin,
                selectedDate = selectedDate,
                onDateSelected = { selectedDate = it },
                month = month,
                year = year,
                onMonthChange = { newMonth, newYear ->
                    month = newMonth
                    year = newYear
                },
                onSelectMeeting = { idx ->
                    selected = idx
                    screen = "detail"
                },
                onCreateMeeting = {
                    discardLocalPhoto(image)
                    title = ""
                    description = ""
                    // La cuadrícula del calendario puede producir fechas inexistentes (31/02) o pasadas:
                    // en esos casos el formulario arranca en la fecha de hoy.
                    date = if (MeetingFormat.parseDate(selectedDate) != null && !MeetingFormat.isPast(selectedDate)) selectedDate
                    else MeetingFormat.today()
                    start = ""
                    end = ""
                    image = ""
                    location = ""
                    message = ""
                    screen = "create"
                },
                onBackToHome = { screen = "home" }
            )
            "create" -> CreateScreen(
                title = title,
                onTitleChange = { title = it },
                description = description,
                onDescriptionChange = { description = it },
                date = date,
                onDateChange = { date = it },
                start = start,
                onStartChange = { start = it },
                end = end,
                onEndChange = { end = it },
                image = image,
                onPickGallery = {
                    try {
                        galleryPicker.launch("image/*")
                    } catch (_: ActivityNotFoundException) {
                        message = "No hay una app de galería disponible en este dispositivo."
                    }
                },
                onTakePhoto = { launchMeetingCamera() },
                onChooseLocation = { screen = "locationPicker" },
                location = location,
                message = message,
                saving = saving,
                onCancel = {
                    if (!saving) {
                        discardLocalPhoto(image)
                        image = ""
                        message = ""
                        goBackList()
                    }
                },
                onSubmit = { submitMeeting() }
            )
            "locationPicker" -> LocationPickerScreen(
                onConfirm = { chosenLocation ->
                    location = chosenLocation
                    screen = "create"
                },
                onCancel = { screen = "create" }
            )
            "detail" -> {
              val detailMeeting = meetings.getOrNull(selected)
              val localPhotoPath by produceState<String?>(null, detailMeeting?.id) {
                  value = detailMeeting?.id?.let { meetingsVm.localPhoto(it) }
              }
              DetailScreen(
                meeting = detailMeeting,
                localPhotoPath = localPhotoPath,
                isAdmin = isAdmin,
                canDelete = meetings.getOrNull(selected)?.let { isAdmin || it.creatorUid == currentUid } == true,
                message = message,
                onDelete = {
                    val meeting = meetings.getOrNull(selected)
                    val user = auth.currentUser
                    if (meeting == null || user == null) {
                        message = "No se encontró la reunión o la sesión expiró."
                    } else if (!isAdmin && meeting.creatorUid != user.uid) {
                        message = "Solo puedes borrar las reuniones que tú creaste."
                    } else {
                        message = "Eliminando reunión..."
                        firestore.collection("meetings").document(meeting.id).delete()
                            .addOnSuccessListener {
                                meetingsVm.forgetMeeting(meeting.id)
                                screen = "list"
                                message = "Reunión eliminada correctamente."
                            }
                            .addOnFailureListener { error ->
                                message = "No se pudo borrar la reunión: ${error.localizedMessage ?: "error"}"
                            }
                    }
                },
                onBack = {
                    screen = "list"
                    message = ""
                },
                onLocationClick = { loc ->
                    message = "Ubicación: $loc"
                }
            )
            }
        }
      }
    }
}

/** Las reglas de Firebase Storage (storage.rules) solo aceptan adjuntos del chat menores a 50 MB. */
private const val MAX_CHAT_ATTACHMENT_BYTES = 50L * 1024 * 1024

/** CaptureVideo estándar, pero limitando la grabación a 60 segundos. */
private class CaptureVideoLimited : ActivityResultContracts.CaptureVideo() {
    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input).putExtra(MediaStore.EXTRA_DURATION_LIMIT, 60)
}
