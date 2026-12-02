package com.example.automate.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Автосервіс або евакуатор, якого додав користувач.
 *
 * Вбудований перелік містить лише офіційні екстрені номери, тому власні
 * контакти це єдине джерело комерційних сервісів у застосунку. Вони
 * зберігаються в базі, бо це дані користувача, які мають вижити оновлення.
 */
@Entity(
    tableName = "assistance_contacts",
    indices = [Index(value = ["kind"]), Index(value = ["created_at"])],
)
data class AssistanceContactEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    /** Назва константи `AssistanceKind`. */
    @ColumnInfo(name = "kind")
    val kind: String,

    @ColumnInfo(name = "city")
    val city: String?,

    @ColumnInfo(name = "phone")
    val phone: String,

    @ColumnInfo(name = "note")
    val note: String?,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,
)

@Dao
interface AssistanceContactDao {

    @Query("SELECT * FROM assistance_contacts ORDER BY created_at DESC")
    fun observeAll(): Flow<List<AssistanceContactEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(contact: AssistanceContactEntity): Long

    @Update
    suspend fun update(contact: AssistanceContactEntity)

    @Query("DELETE FROM assistance_contacts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM assistance_contacts")
    suspend fun count(): Int
}
