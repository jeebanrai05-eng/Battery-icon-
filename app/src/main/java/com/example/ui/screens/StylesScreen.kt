package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MashaIconStyle
import com.example.model.StyleCategory
import com.example.ui.components.MashaAvatarPortrait
import com.example.ui.components.MashaStyledBatteryGraphic
import com.example.ui.theme.FredokaFontFamily
import com.example.viewmodel.BatteryUiState

@Composable
fun StylesScreen(
    uiState: BatteryUiState,
    onSelectCategory: (StyleCategory) -> Unit,
    onSelectStyle: (MashaIconStyle) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onResetToMasha: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredStyles = remember(uiState.selectedCategory) {
        if (uiState.selectedCategory == StyleCategory.ALL) {
            MashaIconStyle.entries
        } else {
            MashaIconStyle.entries.filter { it.category == uiState.selectedCategory }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Screen Header
        item(span = { GridItemSpan(2) }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Masha Icon Styles",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${MashaIconStyle.entries.size} live styles that react to ${uiState.displayedBattery.level}% battery",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Photo Picker Bar (Masha doll default + zero-permission custom photo!)
        item(span = { GridItemSpan(2) }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MashaAvatarPortrait(
                        mood = uiState.displayedBattery.mood,
                        customPhotoUri = uiState.prefs.customPhotoUri,
                        useFullBody = false,
                        size = 48.dp,
                        borderColor = MaterialTheme.colorScheme.primary,
                        borderWidth = 2.dp,
                        showMoodBadge = false,
                        animateMotion = false
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.prefs.customPhotoUri == null) "Masha Doll Active" else "Custom Photo Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Switch photo anytime with zero permissions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (uiState.prefs.customPhotoUri != null) {
                        OutlinedButton(
                            onClick = onResetToMasha,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("reset_masha_photo_button")
                        ) {
                            Text("Masha", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPickCustomPhoto,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("pick_custom_photo_button")
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_photo),
                                contentDescription = "Pick photo",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Photo", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Category Filter Chips (inspired by Screenshot 3!)
        item(span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StyleCategory.entries.forEach { category ->
                    val selected = category == uiState.selectedCategory
                    Surface(
                        onClick = { onSelectCategory(category) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                    ) {
                        Text(
                            text = category.label,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // 2-Column Live Style Grid
        items(filteredStyles, key = { it.id }) { style ->
            val isSelected = uiState.prefs.selectedStyle == style
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.0f else 0.985f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
                label = "card_scale"
            )
            val startCol = Color(style.startColor)
            val endCol = Color(style.endColor)
            val titleColor = if (style.isDarkCard) Color.White else Color(0xFF2B1221)
            val subColor = if (style.isDarkCard) Color(0xFFD6C3E0) else Color(0xFF6B475C)

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(style.surfaceBg)),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(scale)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) endCol else startCol.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable { onSelectStyle(style) }
                    .testTag("style_card_${style.id}")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MashaStyledBatteryGraphic(
                            snapshot = uiState.displayedBattery,
                            style = style,
                            customPhotoUri = uiState.prefs.customPhotoUri,
                            compact = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(128.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = style.displayName,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = style.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = subColor
                        )
                    }

                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(endCol)
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Active style",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(2) }) {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
