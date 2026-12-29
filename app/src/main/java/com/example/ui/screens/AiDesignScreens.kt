package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiDesignIdea
import com.example.data.SavedDesignEntity
import com.example.ui.components.FurnitureImage
import com.example.ui.components.ShowroomChip
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenLight
import com.example.ui.theme.SoftGoldWash
import com.example.ui.theme.StockOutRed
import com.example.util.ExportUtils
import com.example.util.LocalAppStrings
import com.example.viewmodel.AiDiscoveryState
import com.example.viewmodel.AiImageState
import com.example.viewmodel.PrefillItemDraft

private val DESIGN_CATEGORIES = listOf(
    "All",
    "Latest Almirah Designs",
    "Modern Sofa Designs",
    "Luxury Beds",
    "L Shape Sofas",
    "Modern Dining Tables",
    "Dressing Table Designs",
    "Wooden Furniture",
    "Steel Furniture",
    "Office Furniture",
    "Trending Indian Furniture"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiDesignsScreen(
    savedDesigns: List<SavedDesignEntity>,
    discoveryState: AiDiscoveryState,
    imageState: AiImageState,
    isOnline: Boolean,
    onDiscover: (String, String) -> Unit,
    onGenerateVisual: (AiDesignIdea) -> Unit,
    onClearImageState: () -> Unit,
    onSaveIdea: (AiDesignIdea) -> Unit,
    onToggleFavorite: (SavedDesignEntity) -> Unit,
    onAddToCatalog: (PrefillItemDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var showOnlySaved by remember { mutableStateOf(false) }

    var activeIdea by remember { mutableStateOf<AiDesignIdea?>(null) }
    var activeSavedDesign by remember { mutableStateOf<SavedDesignEntity?>(null) }

    val displayedSaved = remember(savedDesigns, selectedCategory, showOnlySaved) {
        savedDesigns.filter { d ->
            val matchFav = !showOnlySaved || d.isFavorite
            val matchCat = selectedCategory == "All" ||
                d.categoryTag.contains(selectedCategory, true) ||
                selectedCategory.contains(d.categoryTag, true)
            matchFav && matchCat
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.aiDesignsTitle, style = MaterialTheme.typography.headlineSmall, color = ForestGreen)
                }
                Text(strings.aiSeparateNotice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ShowroomChip(
                label = strings.savedDesigns,
                selected = showOnlySaved,
                onClick = { showOnlySaved = !showOnlySaved }
            )
        }

        // Manual Search + Discover with AI
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.aiSearchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("ai_search_input")
            )
            Button(
                onClick = {
                    val cat = if (selectedCategory == "All") "Trending Indian Furniture" else selectedCategory
                    onDiscover(searchQuery.trim(), cat)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                modifier = Modifier.height(54.dp).testTag("ai_discover_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = strings.aiDiscoverBtn, modifier = Modifier.size(20.dp))
            }
        }

        if (!isOnline) {
            Surface(
                color = SoftGoldWash,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.WifiOff, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Offline: showing saved inspiration designs. Internet needed for live AI discovery.", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Category Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DESIGN_CATEGORIES) { cat ->
                ShowroomChip(
                    label = cat,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        // AI Discovery Status & Fresh Results Banner
        when (discoveryState) {
            is AiDiscoveryState.Loading -> {
                Surface(
                    color = ForestGreenLight,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = ForestGreen, strokeWidth = 2.5.dp)
                        Text("Discovering fresh Indian furniture ideas...", style = MaterialTheme.typography.bodyMedium, color = ForestGreen)
                    }
                }
            }
            is AiDiscoveryState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("AI Discovery Error", style = MaterialTheme.typography.titleSmall, color = StockOutRed)
                        Text(discoveryState.message, style = MaterialTheme.typography.bodySmall, color = StockOutRed)
                    }
                }
            }
            is AiDiscoveryState.Success -> {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Text(
                        "AI Curated Ideas · \"${discoveryState.queryUsed}\"",
                        style = MaterialTheme.typography.titleSmall,
                        color = ForestGreen
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(discoveryState.ideas) { idea ->
                            Card(
                                onClick = { activeIdea = idea },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                                modifier = Modifier.width(210.dp)
                            ) {
                                Column {
                                    FurnitureImage(
                                        uri = idea.localVisualKey,
                                        contentDescription = idea.title,
                                        modifier = Modifier.fillMaxWidth().height(110.dp)
                                    )
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(idea.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${idea.categoryTag} · ${idea.style}", style = MaterialTheme.typography.labelSmall, color = AntiqueGold, maxLines = 1)
                                        Text(idea.whyTrending, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            AiDiscoveryState.Idle -> {}
        }

        // Pinterest-Style Staggered Masonry Grid of Curated / Saved Designs
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 106.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalItemSpacing = 12.dp,
            modifier = Modifier.weight(1f)
        ) {
            items(displayedSaved, key = { it.id }) { design ->
                Card(
                    onClick = { activeSavedDesign = design },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box {
                            FurnitureImage(
                                uri = design.imageUri,
                                contentDescription = design.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f / design.aspectHeightRatio.coerceIn(0.8f, 1.35f))
                            )
                            Surface(
                                onClick = { onToggleFavorite(design) },
                                color = Color.White.copy(alpha = 0.88f),
                                shape = CircleShape,
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (design.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Save favorite",
                                        tint = if (design.isFavorite) StockOutRed else ForestGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(design.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(design.style, style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                            Text(design.sourceLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    // Detail Sheet for an AI Discovered Idea
    activeIdea?.let { idea ->
        ModalBottomSheet(onDismissRequest = {
            activeIdea = null
            onClearImageState()
        }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(idea.title, style = MaterialTheme.typography.headlineSmall, color = ForestGreen)
                Text("${idea.categoryTag} · ${idea.style}", style = MaterialTheme.typography.labelLarge, color = AntiqueGold)

                when (val imgState = imageState) {
                    is AiImageState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .background(ForestGreenLight, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = ForestGreen)
                                Spacer(Modifier.height(8.dp))
                                Text("Generating concept photo (30–60s)...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    is AiImageState.Success -> {
                        Image(
                            bitmap = imgState.bitmap.asImageBitmap(),
                            contentDescription = imgState.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .background(ForestGreenLight, RoundedCornerShape(16.dp))
                        )
                    }
                    is AiImageState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Visual generation note: ${imgState.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StockOutRed,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    AiImageState.Idle -> {
                        FurnitureImage(
                            uri = idea.localVisualKey,
                            contentDescription = idea.title,
                            modifier = Modifier.fillMaxWidth().height(190.dp)
                        )
                    }
                }

                Text(idea.whyTrending, style = MaterialTheme.typography.bodyMedium)
                if (idea.materialNote.isNotBlank()) {
                    Text("Material Guide: ${idea.materialNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (idea.finishColor.isNotBlank()) {
                    Text("Popular Finish: ${idea.finishColor}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (idea.dimensionsHint.isNotBlank()) {
                    Text("Typical Size: ${idea.dimensionsHint}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Surface(color = SoftGoldWash, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(strings.aiNoPriceNotice, style = MaterialTheme.typography.labelSmall, color = ForestGreen, modifier = Modifier.padding(10.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onGenerateVisual(idea) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.aiGenerateImageBtn, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onSaveIdea(idea)
                            activeIdea = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Design", maxLines = 1)
                    }
                }

                Button(
                    onClick = {
                        val imagePath = (imageState as? AiImageState.Success)?.localPath?.takeIf { it.isNotBlank() }
                            ?: idea.localVisualKey
                        activeIdea = null
                        onClearImageState()
                        onAddToCatalog(
                            PrefillItemDraft(
                                name = idea.title,
                                categoryName = idea.categoryTag,
                                material = idea.materialNote,
                                color = idea.finishColor,
                                dimensions = idea.dimensionsHint,
                                description = idea.whyTrending,
                                imageUri = imagePath
                            )
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.addToCatalog)
                }
            }
        }
    }

    // Detail Sheet for Saved Design
    activeSavedDesign?.let { design ->
        ModalBottomSheet(onDismissRequest = { activeSavedDesign = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FurnitureImage(
                    uri = design.imageUri,
                    contentDescription = design.title,
                    modifier = Modifier.fillMaxWidth().height(230.dp)
                )
                Text(design.title, style = MaterialTheme.typography.headlineSmall, color = ForestGreen)
                Text("${design.categoryTag} · ${design.style}", style = MaterialTheme.typography.labelLarge, color = AntiqueGold)
                if (design.materialNote.isNotBlank()) {
                    Text(design.materialNote, style = MaterialTheme.typography.bodyMedium)
                }
                Text("Source: ${design.sourceLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            onToggleFavorite(design)
                            activeSavedDesign = design.copy(isFavorite = !design.isFavorite)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(if (design.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (design.isFavorite) "Saved" else "Save")
                    }
                    OutlinedButton(
                        onClick = {
                            ExportUtils.shareTextWhatsApp(
                                context,
                                "${design.title}\nStyle: ${design.style}\nMaterial: ${design.materialNote}\n— Shared by Krishna Furniture",
                                "Share Design"
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.share)
                    }
                }

                Button(
                    onClick = {
                        activeSavedDesign = null
                        onAddToCatalog(
                            PrefillItemDraft(
                                name = design.title,
                                categoryName = design.categoryTag,
                                material = design.materialNote,
                                imageUri = design.imageUri
                            )
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.addToCatalog)
                }
            }
        }
    }
}
