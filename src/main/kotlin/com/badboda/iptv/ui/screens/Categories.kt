package com.badboda.iptv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.badboda.iptv.data.Item
import com.badboda.iptv.ui.S
import com.badboda.iptv.ui.SearchField
import com.badboda.iptv.ui.interactive
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.LocalAppStyle
import com.badboda.iptv.ui.theme.glass

/** Special category ids. */
const val GROUP_ALL = "\u0000all"
const val GROUP_FAVORITES = "\u0000fav"
const val GROUP_RECENT = "\u0000recent"

data class Category(val id: String, val name: String, val count: Int)

/** Categories in the playlist's own order, with how many items each has. */
fun categoriesOf(items: List<Item>): List<Category> {
    val counts = LinkedHashMap<String, Int>()
    for (it in items) counts[it.group] = (counts[it.group] ?: 0) + 1
    return counts.map { (g, n) -> Category(g, g.ifBlank { S.other }, n) }
}

fun filterByCategory(items: List<Item>, group: String?, favorites: Set<String>, keyOf: (Item) -> String): List<Item> =
    when (group) {
        null, GROUP_ALL -> items
        GROUP_FAVORITES -> items.filter { keyOf(it) in favorites }
        else -> items.filter { it.group == group }
    }

/** Words in any order, accents and case ignored. */
fun matches(name: String, query: String): Boolean {
    if (query.isBlank()) return true
    val n = name.lowercase()
    return query.lowercase().split(' ').filter { it.isNotBlank() }.all { it in n }
}

@Composable
fun CategoryColumn(
    categories: List<Category>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(categories, query) {
        if (query.isBlank()) categories else categories.filter { it.id.startsWith("\u0000") || matches(it.name, query) }
    }
    Column(
        modifier.width(270.dp).fillMaxHeight()
            .padding(start = 22.dp, top = 14.dp, bottom = 22.dp)
            .glass(RoundedCornerShape(24.dp))
            .padding(top = 16.dp),
    ) {
        Text(
            S.categories,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 18.dp),
        )
        Spacer(Modifier.height(10.dp))
        SearchField(query, { query = it }, S.searchCategories, Modifier.fillMaxWidth().padding(horizontal = 12.dp))
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            items(shown, key = { it.id }) { c ->
                val on = c.id == (selected ?: GROUP_ALL)
                val shape = RoundedCornerShape(12.dp)
                Row(
                    Modifier.fillMaxWidth()
                        .interactive(shape, { onSelect(c.id) }, scaleOnHover = false)
                        .background(
                            if (on) Brush.linearGradient(listOf(Color(0xFFA48BFF), Accent)) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
                            shape,
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        c.name,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (on) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "%,d".format(c.count),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (on) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
