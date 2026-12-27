package com.example.ui.components

import com.example.ui.theme.ThingsMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompletionBatchTest {
    @Test
    fun selectedCompleteAfterPauseWithoutUnchecked() = runBlocking {
        val batch = CompletionBatch(this)
        var done: Set<String>? = null
        batch.complete(listOf("a", "b")) { done = it }
        assertTrue(batch.isCompleting("a"))
        // Галочку сняли до конца паузы — задача не завершается
        batch.remove("b")
        assertNull(done)
        delay(ThingsMotion.LONG * 2L)
        assertEquals(setOf("a"), done)
        assertFalse(batch.isCompleting("a"))
    }

    @Test
    fun selectedDeleteAfterPause() = runBlocking {
        val batch = CompletionBatch(this)
        var deleted = false
        batch.delete(listOf("a")) { deleted = true }
        assertTrue(batch.isDeleting("a"))
        assertFalse(deleted)
        delay(ThingsMotion.LONG * 2L)
        assertTrue(deleted)
    }
}
