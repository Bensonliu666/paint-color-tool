package com.benson.colortool.ui.colorcard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benson.colortool.data.local.AppDatabase
import com.benson.colortool.data.local.ColorCardEntity
import com.benson.colortool.data.local.ColorLibraryRepository
import com.benson.colortool.data.model.ColorRGB
import com.benson.colortool.data.model.OnlineColor
import kotlinx.coroutines.launch

/** 色卡顶部标签 */
private enum class CardTab { MY, DULUX, PANTONE, LIBANG, RGB }

/** 全局搜索结果条目 */
private data class SearchResultItem(
    val color: ColorRGB,
    val name: String,
    val source: String,
    val online: OnlineColor? = null,
    val localName: String? = null
)

/**
 * 色卡页面
 * 五个标签：我的色卡 / 多乐士 / PANTONE / 立邦 / RGB
 * 多乐士分 CP5调色系统、哑光系列；PANTONE 分 TPG、TPX、XG；立邦、RGB 单系列
 * 搜索框为全局搜索（涵盖我的色卡 + 全部在线色号）
 */
@Composable
fun ColorCardScreen(
    onColorSelected: (ColorRGB, String?) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context) }
    val colorCards by db.colorCardDao().getAllColorCards().collectAsState(initial = emptyList())
    var showAddDialog by remember { mutableStateOf(false) }

    var currentTab by remember { mutableStateOf(CardTab.MY) }

    // 在线色卡数据
    val libraryRepo = remember { ColorLibraryRepository(context) }
    var onlineColors by remember { mutableStateOf<List<OnlineColor>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    // 全局搜索框（所有标签共用）
    var searchQuery by remember { mutableStateOf("") }
    // 子分类选中（null = 全部）
    var duluxSeries by remember { mutableStateOf<String?>(null) }
    var pantoneSeries by remember { mutableStateOf<String?>(null) }

    // 加载函数
    fun loadColors(forceRefresh: Boolean) {
        scope.launch {
            isLoading = true
            loadError = null
            try {
                onlineColors = libraryRepo.fetchAll(forceRefresh)
                if (onlineColors.isEmpty()) {
                    loadError = "没有拉到数据，请检查网络后重试"
                }
            } catch (e: Exception) {
                loadError = "加载失败：${e.message}"
            }
            isLoading = false
        }
    }

    // 首次进入：先读缓存
    LaunchedEffect(Unit) {
        loadColors(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        // 顶部栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "色卡",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row {
                if (currentTab != CardTab.MY) {
                    // 刷新按钮（在线色卡）
                    IconButton(
                        onClick = { loadColors(true) },
                        enabled = !isLoading
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "刷新",
                            tint = if (isLoading) MaterialTheme.colorScheme.outline
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (currentTab == CardTab.MY) {
                    OutlinedButton(onClick = { showAddDialog = true }) {
                        Text("添加", fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Button(onClick = onBack) {
                    Text("返回", fontSize = 12.sp)
                }
            }
        }

        // 标签栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TabButton("我的色卡", currentTab == CardTab.MY, Modifier.weight(1f)) { currentTab = CardTab.MY }
            TabButton("多乐士", currentTab == CardTab.DULUX, Modifier.weight(1f)) { currentTab = CardTab.DULUX }
            TabButton("PANTONE", currentTab == CardTab.PANTONE, Modifier.weight(1f)) { currentTab = CardTab.PANTONE }
            TabButton("立邦", currentTab == CardTab.LIBANG, Modifier.weight(1f)) { currentTab = CardTab.LIBANG }
            TabButton("RGB", currentTab == CardTab.RGB, Modifier.weight(1f)) { currentTab = CardTab.RGB }
        }

        // 全局搜索框（所有标签共用）
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            placeholder = { Text("搜索色号 / 颜色名称 / RGB（全局搜索）", fontSize = 13.sp) },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
        )

        // 搜索模式：显示全局搜索结果（我的色卡 + 所有在线色号）
        if (searchQuery.isNotBlank()) {
            val searchResults = buildSearchResults(
                colorCards = colorCards,
                onlineColors = onlineColors,
                query = searchQuery.trim()
            )
            if (searchResults.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "没有找到匹配的颜色",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 12.dp, vertical = 8.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(searchResults, key = { "${it.source}-${it.name}-${it.color.r}-${it.color.g}-${it.color.b}" }) { item ->
                        SearchResultRow(
                            item = item,
                            onClick = {
                                onColorSelected(item.color, item.name)
                                onBack()
                            }
                        )
                    }
                }
            }
        } else {
            // 常规模式：显示当前标签内容
            when (currentTab) {
                CardTab.MY -> {
                    if (colorCards.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "还没有保存的颜色\n在主页面点击颜色旁边的保存按钮添加",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(colorCards) { card ->
                                ColorCardItem(
                                    card = card,
                                    onClick = {
                                        onColorSelected(ColorRGB(card.r, card.g, card.b), card.name.ifEmpty { null })
                                        onBack()
                                    },
                                    onDelete = {
                                        scope.launch {
                                            db.colorCardDao().deleteColorCard(card)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                CardTab.DULUX, CardTab.PANTONE -> {
                    OnlineColorCardList(
                        isLoading = isLoading,
                        loadError = loadError,
                        colors = onlineColors,
                        brand = if (currentTab == CardTab.DULUX) "DULUX" else "PANTONE",
                        selectedSeries = if (currentTab == CardTab.DULUX) duluxSeries else pantoneSeries,
                        onSeriesSelected = { s ->
                            if (currentTab == CardTab.DULUX) duluxSeries = s else pantoneSeries = s
                        },
                        onRetry = { loadColors(false) },
                        onColorClick = { color ->
                            onColorSelected(color.colorRGB, color.code)
                            onBack()
                        }
                    )
                }

                CardTab.LIBANG, CardTab.RGB -> {
                    // 单系列：立邦 / RGB 直接显示全部
                    OnlineColorCardList(
                        isLoading = isLoading,
                        loadError = loadError,
                        colors = onlineColors,
                        brand = if (currentTab == CardTab.LIBANG) "立邦" else "RGB",
                        selectedSeries = null,
                        onSeriesSelected = {},
                        onRetry = { loadColors(false) },
                        onColorClick = { color ->
                            onColorSelected(color.colorRGB, color.code)
                            onBack()
                        }
                    )
                }
            }
        }
    }

    // 添加色卡弹窗
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加色卡") },
            text = {
                Text("请在主页面取好色后，点击颜色旁边的保存按钮添加到色卡。", fontSize = 14.sp)
            },
            confirmButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("知道了")
                }
            }
        )
    }
}

/** 构建全局搜索结果：我的色卡 + 全部在线色号 */
private fun buildSearchResults(
    colorCards: List<ColorCardEntity>,
    onlineColors: List<OnlineColor>,
    query: String
): List<SearchResultItem> {
    val q = query.lowercase()
    val results = mutableListOf<SearchResultItem>()

    // 我的色卡
    for (card in colorCards) {
        val rgbText = "${card.r}, ${card.g}, ${card.b}"
        if (card.name.contains(query, ignoreCase = true) || rgbText.contains(query)) {
            results.add(
                SearchResultItem(
                    color = ColorRGB(card.r, card.g, card.b),
                    name = card.name.ifEmpty { "我的色卡" },
                    source = "我的色卡",
                    localName = card.name.ifEmpty { null }
                )
            )
        }
    }

    // 在线色号
    for (c in onlineColors) {
        if (c.code.contains(query, ignoreCase = true) || c.hex.contains(query, ignoreCase = true)) {
            results.add(
                SearchResultItem(
                    color = c.colorRGB,
                    name = c.code,
                    source = "${c.brand}·${c.series}",
                    online = c
                )
            )
        }
    }
    return results
}

@Composable
private fun TabButton(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
            .padding(4.dp)
            .height(38.dp)
    ) {
        Text(text, fontSize = 12.sp)
    }
}

/**
 * 在线色卡列表（多乐士 / PANTONE / 立邦 / RGB 共用）
 * @param brand 品牌标识
 * @param selectedSeries 选中的子系列（null = 全部；立邦/RGB 传 null 且不显示子分类）
 */
@Composable
private fun OnlineColorCardList(
    isLoading: Boolean,
    loadError: String?,
    colors: List<OnlineColor>,
    brand: String,
    selectedSeries: String?,
    onSeriesSelected: (String?) -> Unit,
    onRetry: () -> Unit,
    onColorClick: (OnlineColor) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // 子分类行（仅多乐士 / PANTONE 有子分类）
        val hasSeries = brand == "DULUX" || brand == "PANTONE"
        if (hasSeries) {
            val seriesList = if (brand == "DULUX") listOf("CP5调色系统", "哑光系列")
            else listOf("TPG", "TPX", "XG")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SeriesChip("全部", selectedSeries == null) { onSeriesSelected(null) }
                seriesList.forEach { s ->
                    SeriesChip(s, selectedSeries == s) { onSeriesSelected(s) }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("正在加载色卡…", fontSize = 13.sp)
                    }
                }
            }

            loadError != null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(loadError!!, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onRetry) {
                            Text("重试", fontSize = 13.sp)
                        }
                    }
                }
            }

            else -> {
                // 过滤：按品牌+子分类
                val filtered = remember(colors, brand, selectedSeries) {
                    colors.filter { c ->
                        c.brand == brand && (selectedSeries == null || c.series == selectedSeries)
                    }
                }
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "该分类暂无数据",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 12.dp, vertical = 8.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.uid }) { color ->
                            OnlineColorRow(color = color, onClick = { onColorClick(color) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeriesChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surface,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.height(32.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp)
    ) {
        Text(text, fontSize = 11.sp)
    }
}

@Composable
private fun OnlineColorRow(color: OnlineColor, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(color.r, color.g, color.b))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = color.code,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
            Text(
                text = "${color.series}  ·  #${color.hex}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 全局搜索结果行（带来源标注） */
@Composable
private fun SearchResultRow(item: SearchResultItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(item.color.r, item.color.g, item.color.b))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
            Text(
                text = "${item.source}  ·  RGB ${item.color.r}, ${item.color.g}, ${item.color.b}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ColorCardItem(
    card: ColorCardEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 颜色块
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(card.r, card.g, card.b))
        )
        Spacer(modifier = Modifier.width(12.dp))
        // 颜色信息
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = card.name.ifEmpty { "未命名" },
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
            Text(
                text = "RGB: ${card.r}, ${card.g}, ${card.b}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // 删除按钮
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "删除",
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}
