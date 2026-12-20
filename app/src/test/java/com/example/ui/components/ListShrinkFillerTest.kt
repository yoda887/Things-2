package com.example.ui.components

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class ListShrinkFillerTest {
    private class Item(override val index: Int, override val offset: Int, override val size: Int) : LazyListItemInfo {
        override val key: Any = "k$index"
        override val contentType: Any? = null
    }

    private class Info(
        override val visibleItemsInfo: List<LazyListItemInfo>,
        override val totalItemsCount: Int,
        override val viewportEndOffset: Int
    ) : LazyListLayoutInfo {
        override val viewportStartOffset = 0
        override val viewportSize = IntSize(0, viewportEndOffset)
        override val orientation = Orientation.Vertical
        override val reverseLayout = false
        override val beforeContentPadding = 0
        override val afterContentPadding = 0
        override val mainAxisItemSpacing = 0
    }

    // Пять строк по 100 px в окне 400 px, список прокручен до конца
    private val atEnd = Info((1..4).map { Item(it, (it - 1) * 100, 100) }, totalItemsCount = 5, viewportEndOffset = 400)

    @Test
    fun removedVisibleRowsAtEndNeedFiller() {
        assertEquals(200, missingHeightPx(atEnd, setOf("k2", "k3"), scrolledPx = Int.MAX_VALUE))
    }

    @Test
    fun fillerNeverExceedsScrollBack() {
        assertEquals(50, missingHeightPx(atEnd, setOf("k2", "k3"), scrolledPx = 50))
    }

    @Test
    fun noFillerWhenRowsBelowRemain() {
        val notAtEnd = Info(atEnd.visibleItemsInfo, totalItemsCount = 9, viewportEndOffset = 400)
        assertEquals(0, missingHeightPx(notAtEnd, setOf("k2"), scrolledPx = Int.MAX_VALUE))
    }

    @Test
    fun rowsHiddenBelowEdgeCoverPartOfRemoval() {
        // Последняя строка на 60 px за нижним краем — столько убранного список переживёт без отката
        val overflow = Info((1..4).map { Item(it, (it - 1) * 100, 100) }, totalItemsCount = 5, viewportEndOffset = 340)
        assertEquals(140, missingHeightPx(overflow, setOf("k2", "k3"), scrolledPx = Int.MAX_VALUE))
    }
}
