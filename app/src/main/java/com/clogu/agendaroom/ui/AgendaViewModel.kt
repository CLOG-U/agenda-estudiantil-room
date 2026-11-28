package com.clogu.agendaroom.ui

import android.app.Application
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.clogu.agendaroom.data.AgendaDatabase
import com.clogu.agendaroom.data.Delivery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class DeliveryEditor(
    val id: Long? = null,
    val title: String = "",
    val subject: String = "",
    val notes: String = "",
)

internal data class DeliveryDetails(val delivery: Delivery?, val readFailed: Boolean = false)

internal class AgendaViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AgendaDatabase.get(application).deliveries()

    val deliveries: StateFlow<List<Delivery>?> = dao.observeDeliveries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var editor by mutableStateOf<DeliveryEditor?>(null)
        private set
    var writing by mutableStateOf(false)
        private set
    var writeFailed by mutableStateOf(false)
        private set

    fun observeDelivery(id: Long): Flow<DeliveryDetails> = dao.observeDelivery(id)
        .distinctUntilChanged()
        .map { DeliveryDetails(it) }
        .catch { error ->
            if (error !is SQLiteException) throw error
            Log.e("AgendaRoom", "Error al consultar una entrega", error)
            emit(DeliveryDetails(delivery = null, readFailed = true))
        }

    fun openEditor(delivery: Delivery? = null) {
        writeFailed = false
        editor = if (delivery == null) {
            DeliveryEditor()
        } else {
            DeliveryEditor(delivery.id, delivery.title, delivery.subject, delivery.notes)
        }
    }

    fun updateEditor(value: DeliveryEditor) {
        if (!writing) editor = value
    }

    fun closeEditor() {
        if (writing) return
        editor = null
        writeFailed = false
    }

    fun save() {
        val draft = editor ?: return
        val title = draft.title.trim()
        val subject = draft.subject.trim()
        val notes = draft.notes.trim()
        if (title.isEmpty() || subject.isEmpty()) return

        write {
            val id = draft.id
            if (id == null) {
                dao.add(Delivery(title, subject, notes))
            } else if (dao.edit(id, title, subject, notes) == 0) {
                writeFailed = true
                return@write
            }
            editor = null
        }
    }

    fun setCompleted(delivery: Delivery, completed: Boolean) = write {
        dao.setCompleted(delivery.id, completed)
    }

    fun delete(delivery: Delivery) = write { dao.delete(delivery) }

    private fun write(operation: suspend () -> Unit) {
        if (writing) return
        writing = true
        writeFailed = false
        viewModelScope.launch {
            try {
                operation()
            } catch (error: SQLiteException) {
                Log.e("AgendaRoom", "Error al guardar una entrega", error)
                writeFailed = true
            } finally {
                writing = false
            }
        }
    }
}
