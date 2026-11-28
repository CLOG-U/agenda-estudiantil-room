package com.clogu.agendaroom.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeliveryDao {
    @Query("SELECT * FROM deliveries ORDER BY completed ASC, id DESC")
    fun observeDeliveries(): Flow<List<Delivery>>

    @Query("SELECT * FROM deliveries WHERE id = :id")
    fun observeDelivery(id: Long): Flow<Delivery?>

    @Insert
    suspend fun add(delivery: Delivery): Long

    @Query("UPDATE deliveries SET title = :title, subject = :subject, notes = :notes WHERE id = :id")
    suspend fun edit(id: Long, title: String, subject: String, notes: String): Int

    @Query("UPDATE deliveries SET completed = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Delete
    suspend fun delete(delivery: Delivery)
}
