package com.rejowan.pdfreaderpro.presentation.screens.reader.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CastForEducation
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.rejowan.pdfreaderpro.R
import androidx.compose.ui.unit.dp

private val AccentPurple = Color(0xFF9575CD)

@Composable
fun ReaderTopBar(
    title: String,
    isVisible: Boolean,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkMode: Boolean = true,
    currentPage: Int = 0,
    totalPages: Int = 0,
    onPageJumpClick: (() -> Unit)? = null,
    onClassModeClick: (() -> Unit)? = null,
    isBookMode: Boolean = false,
    onBookModeClick: (() -> Unit)? = null
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ),
        exit = slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = if (isDarkMode) {
                            listOf(
                                Color.Black.copy(alpha = 0.7f),
                                Color.Black.copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.9f),
                                Color.White.copy(alpha = 0.7f),
                                Color.Transparent
                            )
                        }
                    )
                )
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            TopBarContent(
                title = title,
                onBackClick = onBackClick,
                onSearchClick = onSearchClick,
                onMenuClick = onMenuClick,
                isDarkMode = isDarkMode,
                currentPage = currentPage,
                totalPages = totalPages,
                onPageJumpClick = onPageJumpClick,
                onClassModeClick = onClassModeClick,
                isBookMode = isBookMode,
                onBookModeClick = onBookModeClick
            )
        }
    }
}

@Composable
private fun TopBarContent(
    title: String,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onMenuClick: () -> Unit,
    isDarkMode: Boolean,
    currentPage: Int,
    totalPages: Int,
    onPageJumpClick: (() -> Unit)?,
    onClassModeClick: (() -> Unit)? = null,
    isBookMode: Boolean = false,
    onBookModeClick: (() -> Unit)? = null
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f)
    val contentColor = MaterialTheme.colorScheme.onSurface
    val jumpCd = stringResource(R.string.jump_to_page)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = AccentPurple.copy(alpha = 0.1f),
                spotColor = AccentPurple.copy(alpha = 0.15f)
            ),
        shape = RoundedCornerShape(16.dp),
        color = surfaceColor,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Back button
            TopBarIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBackClick,
                contentColor = contentColor
            )

            // Title
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )

            if (onPageJumpClick != null && totalPages > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPageJumpClick)
                        .semantics { contentDescription = jumpCd }
                        .testTag("topbar_page_jump_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${currentPage + 1}/$totalPages",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }

            if (onBookModeClick != null) {
                TopBarIconButton(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = stringResource(R.string.book_mode_toggle_cd),
                    onClick = onBookModeClick,
                    contentColor = if (isBookMode) Color(0xFFF59E0B) else contentColor.copy(alpha = 0.78f),
                    modifier = Modifier.testTag("topbar_book_mode_button")
                )
            }

            if (onClassModeClick != null) {
                TopBarIconButton(
                    icon = Icons.Rounded.CastForEducation,
                    contentDescription = stringResource(R.string.teacher_class_mode),
                    onClick = onClassModeClick,
                    contentColor = Color(0xFF4DB6AC),
                    modifier = Modifier.testTag("topbar_teacher_mode_button")
                )
            }

            // Search button
            TopBarIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.cd_search),
                onClick = onSearchClick,
                contentColor = contentColor
            )

            // More button - opens slide panel
            TopBarIconButton(
                icon = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.cd_control_more_options),
                onClick = onMenuClick,
                contentColor = contentColor
            )
        }
    }
}

@Composable
private fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
    }
}
