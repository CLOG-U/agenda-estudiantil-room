package com.clogu.agendaroom.data

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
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
