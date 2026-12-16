package com.junkfood.seal.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

private val OuterCorner = 24.dp
private val InnerCorner = 4.dp

/** Shape of row [index] in a group of [count] rows: large outer corners, small inner ones. */
fun groupedShape(index: Int, count: Int): Shape {
    val top = if (index == 0) OuterCorner else InnerCorner
    val bottom = if (index == count - 1) OuterCorner else InnerCorner
    return RoundedCornerShape(top, top, bottom, bottom)
}

class GroupScope {
    internal class Entry(
        val grouped: Boolean,
        val content: @Composable LazyItemScope.() -> Unit,
    )

    internal val entries = mutableListOf<Entry>()

    /** A row of the surrounding card. Consecutive rows share one card. */
    fun item(content: @Composable LazyItemScope.() -> Unit) {
        entries += Entry(true, content)
    }

    /** A header, banner or anything else that sits outside a card and splits groups. */
    fun plain(content: @Composable LazyItemScope.() -> Unit) {
        entries += Entry(false, content)
    }
}

fun LazyListScope.grouped(build: GroupScope.() -> Unit) {
    val entries = GroupScope().apply(build).entries
    var start = 0
    while (start < entries.size) {
        if (!entries[start].grouped) {
            val content = entries[start].content
            item { content() }
            start++
            continue
        }
        var end = start
        while (end < entries.size && entries[end].grouped) end++
        val count = end - start
        for (i in 0 until count) {
            val content = entries[start + i].content
            item {
                Box(
                    modifier =
                        Modifier.padding(horizontal = 16.dp)
                            .padding(top = if (i == 0) 0.dp else 2.dp)
                            .clip(groupedShape(i, count))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    content()
                }
            }
        }
        start = end
    }
}
