package com.example.ui.components

import com.example.ui.theme.ThingsMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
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
        // Восстановленная из корзины задача не должна остаться серой
        assertFalse(batch.isDeleting("a"))
    }

    @Test
    fun dateChangeAfterPauseAndNotLostWithScreen() = runBlocking {
        var changed = 0
        CompletionBatch(this).afterPause { changed++ }
        delay(ThingsMotion.FAST.toLong())
        assertEquals(0, changed)
        delay(ThingsMotion.LONG.toLong())
        assertEquals(1, changed)
        // Экран закрыли до конца паузы — дата всё равно записана
        val screen = Job()
        CompletionBatch(CoroutineScope(coroutineContext + screen)).afterPause { changed++ }
        delay(ThingsMotion.FAST.toLong())
        screen.cancelAndJoin()
        assertEquals(2, changed)
    }
}
