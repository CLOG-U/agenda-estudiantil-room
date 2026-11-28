package com.clogu.agendaroom.data

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AgendaPersistenceTest {
    @Test
    fun preservesChangesAfterReopeningTheDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "agenda-test-${UUID.randomUUID()}.db"

        try {
            runBlocking {
                withTimeout(15_000) {
                    val original = Delivery("Informe de Room", "Aplicaciones móviles")
                    val edited = original.copy(title = "Informe final", notes = "Incluir evidencia")
                    val id = withDatabase(context, name) { dao ->
                        val insertedId = dao.add(original)
                        assertEquals(original.copy(id = insertedId), dao.observeDeliveries().first().single())
                        dao.edit(insertedId, edited.title, edited.subject, edited.notes)
                        dao.setCompleted(insertedId, true)
                        insertedId
                    }

                    withDatabase(context, name) { dao ->
                        val reloaded = dao.observeDeliveries().first().single()
                        assertEquals(edited.copy(id = id, completed = true), reloaded)
                        dao.delete(reloaded)
                    }

                    withDatabase(context, name) { dao ->
                        assertTrue(dao.observeDeliveries().first().isEmpty())
                    }
                }
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun updatesOnlyTheSelectedDeliveryAndRefreshesItsDetails() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "agenda-test-${UUID.randomUUID()}.db"

        try {
            runBlocking {
                withTimeout(15_000) {
                    withDatabase(context, name) { dao ->
                        val selected = Delivery("Informe", "Aplicaciones móviles", completed = true)
                        val other = Delivery("Ejercicios", "Matemáticas")
                        val selectedId = dao.add(selected)
                        val otherId = dao.add(other)
                        assertNull(dao.observeDelivery(Long.MAX_VALUE).first())

                        coroutineScope {
                            val details = dao.observeDelivery(selectedId).produceIn(this)
                            try {
                                assertEquals(selected.copy(id = selectedId), details.receive())
                                assertEquals(1, dao.edit(selectedId, "Informe final", "Programación", "PDF listo"))
                                assertEquals(
                                    selected.copy(
                                        id = selectedId,
                                        title = "Informe final",
                                        subject = "Programación",
                                        notes = "PDF listo",
                                    ),
                                    details.receive(),
                                )
                            } finally {
                                details.cancel()
                            }
                        }

                        assertEquals(other.copy(id = otherId), dao.observeDelivery(otherId).first())
                        assertEquals(0, dao.edit(Long.MAX_VALUE, "Sin fila", "Matemáticas", ""))
                    }
                }
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private suspend fun <T> withDatabase(
        context: Context,
        name: String,
        block: suspend (DeliveryDao) -> T,
    ): T {
        val database = Room.databaseBuilder(context, AgendaDatabase::class.java, name).build()
        return try {
            block(database.deliveries())
        } finally {
            database.close()
        }
    }
}
