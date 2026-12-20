package com.example.proyreuniones.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.example.proyreuniones.model.Meeting
import kotlinx.coroutines.flow.Flow

/** Ruta de la fotografía de una reunión guardada en el teléfono. */
@Entity(tableName = "meeting_photos")
data class LocalMeetingPhoto(
    @PrimaryKey val meetingId: String,
    val localPath: String,
    val savedAt: Long = System.currentTimeMillis()
)

/** Copia local de cada reunión de Firestore: permite consultarlas sin Internet. */
@Entity(tableName = "meetings_cache")
data class LocalMeeting(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val date: String,
    val start: String,
    val end: String,
    val image: String,
    val imageUrl: String,
    val location: String,
    val latitude: Double?,
    val longitude: Double?,
    val creatorUid: String,
    val creatorName: String,
    val groupId: String = "general"
) {
    fun toMeeting() = Meeting(
        id = id, title = title, description = description, date = date, start = start, end = end,
        image = image, imageUrl = imageUrl, location = location, latitude = latitude,
        longitude = longitude, creatorUid = creatorUid, creatorName = creatorName, groupId = groupId
    )
}

fun Meeting.toLocal() = LocalMeeting(
    id = id, title = title, description = description, date = date, start = start, end = end,
    image = image, imageUrl = imageUrl, location = location, latitude = latitude,
    longitude = longitude, creatorUid = creatorUid, creatorName = creatorName, groupId = groupId
)

@Dao
interface LocalMeetingPhotoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(photo: LocalMeetingPhoto)

    @Query("SELECT * FROM meeting_photos WHERE meetingId = :meetingId LIMIT 1")
    suspend fun find(meetingId: String): LocalMeetingPhoto?

    @Query("DELETE FROM meeting_photos WHERE meetingId = :meetingId")
    suspend fun delete(meetingId: String)
}

@Dao
abstract class LocalMeetingDao {
    /** Flow: Room avisa automáticamente cada vez que cambia la tabla. */
    @Query("SELECT * FROM meetings_cache")
    abstract fun observeAll(): Flow<List<LocalMeeting>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(meetings: List<LocalMeeting>)

    @Query("DELETE FROM meetings_cache WHERE id = :id")
    abstract suspend fun delete(id: String)

    @Query("DELETE FROM meetings_cache")
    abstract suspend fun clear()

    @Query("DELETE FROM meetings_cache WHERE groupId = :groupId")
    abstract suspend fun deleteByGroup(groupId: String)

    /** Sustituye solo la caché del grupo activo, sin borrar los demás grupos del dispositivo. */
    @Transaction
    open suspend fun replaceGroup(groupId: String, meetings: List<LocalMeeting>) {
        deleteByGroup(groupId)
        upsertAll(meetings)
    }
}

@Database(entities = [LocalMeetingPhoto::class, LocalMeeting::class], version = 3, exportSchema = false)
abstract class LocalPhotoDatabase : RoomDatabase() {
    abstract fun photos(): LocalMeetingPhotoDao
    abstract fun meetings(): LocalMeetingDao

    companion object {
        @Volatile private var INSTANCE: LocalPhotoDatabase? = null
        fun get(context: Context): LocalPhotoDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                LocalPhotoDatabase::class.java,
                "meeting_photos.db"
            )
                // La versión 1 solo tenía fotos; al ser una caché se puede recrear sin perder datos del servidor.
                .fallbackToDestructiveMigration(true)
                .build().also { INSTANCE = it }
        }
    }
}
