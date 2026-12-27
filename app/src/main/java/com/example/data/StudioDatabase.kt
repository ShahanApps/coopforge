package com.example.data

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val symbolName: String,
    val type: String,
    val createdAt: Long,
    val updatedAt: Long,
    val notes: String,
    val payloadJson: String
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [ProjectEntity::class], version = 1, exportSchema = false)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        @Volatile
        private var instance: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "coopforge_studio.db"
                ).build().also { instance = it }
            }
    }
}

class ProjectRepository(private val dao: ProjectDao) {
    val projects: Flow<List<StudioProject>> = dao.observeAll().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { StudioJson.decodeProject(entity.payloadJson) }.getOrNull()
        }
    }

    suspend fun save(project: StudioProject) {
        val stamped = project.copy(updatedAt = System.currentTimeMillis())
        dao.upsert(
            ProjectEntity(
                id = stamped.id,
                name = stamped.name,
                symbolName = stamped.symbolName,
                type = stamped.type.name,
                createdAt = stamped.createdAt,
                updatedAt = stamped.updatedAt,
                notes = stamped.notes,
                payloadJson = StudioJson.encodeProject(stamped)
            )
        )
    }

    suspend fun delete(id: String) = dao.deleteById(id)
}
