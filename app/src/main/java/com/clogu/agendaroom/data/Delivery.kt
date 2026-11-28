package com.clogu.agendaroom.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "deliveries")
data class Delivery(
    val title: String,
    val subject: String,
    val notes: String = "",
    val completed: Boolean = false,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)
