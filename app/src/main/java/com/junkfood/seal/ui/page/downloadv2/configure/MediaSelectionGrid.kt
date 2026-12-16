package com.junkfood.seal.ui.page.downloadv2.configure

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.junkfood.seal.ui.common.AsyncImageImpl
import com.junkfood.seal.util.PlaylistEntry
import com.junkfood.seal.util.toDurationText
import kotlin.math.roundToInt

/** Thumbnail picker for the videos/GIFs of a single post. Indices are 1-based. */
@Composable
fun MediaSelectionGrid(
    entries: List<PlaylistEntry>,
    selectedItems: MutableList<Int>,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(entries) { indexFromZero, entry ->
            val index = indexFromZero + 1
            val isSelected = selectedItems.contains(index)
            Surface(
                onClick = {
                    if (isSelected) selectedItems.remove(index) else selectedItems.add(index)
                },
                modifier = Modifier.aspectRatio(1f).semantics { selected = isSelected },
                shape =
                    if (isSelected) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border =
                    if (isSelected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
            ) {
                Box {
                    AsyncImageImpl(
                        model = entry.thumbnails?.lastOrNull()?.url ?: "",
                        contentDescription = entry.title ?: index.toString(),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier =
                                Modifier.align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                    .padding(4.dp)
                                    .size(20.dp),
                        )
                    }
                    Text(
                        text =
                            listOfNotNull(
                                    "#$index",
                                    entry.duration?.roundToInt()?.takeIf { it > 0 }?.toDurationText(),
                                )
                                .joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier =
                            Modifier.align(Alignment.BottomStart)
                                .padding(10.dp)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
