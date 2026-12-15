package com.rejowan.pdfreaderpro.presentation.screens.home.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.data.local.database.entity.CategoryEntity

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryChipRow(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    onAddCategoryClick: () -> Unit,
    onDeleteCategoryClick: (CategoryEntity) -> Unit,
    onAddPdfsToCategoryClick: ((CategoryEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // "All" chip
        val isAllSelected = selectedCategoryId == null
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isAllSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable { onSelectCategory(null) }
                .testTag("category_chip_all")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_category_all),
                    color = if (isAllSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp
                    )
                )
            }
        }

        // Custom Categories (Tap to toggle filter, X to clear filter, Long-press for delete confirmation)
        categories.forEach { category ->
            val isSelected = selectedCategoryId == category.id
            val chipColor = Color(category.colorHex)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) chipColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, chipColor) else null,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .combinedClickable(
                        onClick = { onSelectCategory(if (isSelected) null else category.id) },
                        onLongClick = { onDeleteCategoryClick(category) }
                    )
                    .testTag("category_chip_${category.id}")
            ) {
                Row(
                    modifier = Modifier.padding(
                        start = 10.dp,
                        end = if (isSelected) 6.dp else 10.dp,
                        top = 6.dp,
                        bottom = 6.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(chipColor, CircleShape)
                    )
                    Text(
                        text = category.name,
                        color = if (isSelected) chipColor else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    )

                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { onSelectCategory(null) }
                                .padding(2.dp)
                                .testTag("category_clear_filter_${category.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.category_clear_filter),
                                tint = chipColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Contextual "+ Add PDFs" pill when a custom category is active
        if (selectedCategory != null && onAddPdfsToCategoryClick != null) {
            val catColor = Color(selectedCategory.colorHex)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = catColor.copy(alpha = 0.16f),
                border = androidx.compose.foundation.BorderStroke(1.dp, catColor.copy(alpha = 0.55f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onAddPdfsToCategoryClick(selectedCategory) }
                    .testTag("category_add_pdfs_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.category_add_pdfs),
                        color = catColor,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    )
                }
            }
        }

        // Add Category Button
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onAddCategoryClick)
                .testTag("category_chip_add")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.home_category_add),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                )
            }
        }
    }
}
