package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppItem
import com.example.data.IconShapeOption
import com.example.ui.theme.AetherColors

/**
 * Iconic Google Pixel bottom section: floating 4-icon favorites row (no labels)
 * directly above the rounded Material You search pill.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickDock(
    dockApps: List<AppItem>,
    iconShape: IconShapeOption,
    iconScale: Float,
    monochrome: Boolean,
    hapticsEnabled: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    getCachedIcon: (String) -> ImageBitmap?,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCamera: () -> Unit,
    currentPage: Int = 0,
    pageCount: Int = 2,
    onPageDotClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = AetherColors.palette
    val iconSize = (54f * iconScale).dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Subtle Pixel page indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(bottom = 10.dp)
                .clip(CircleShape)
                .clickable { onPageDotClick(if (currentPage == 0) 1 else 0) }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            repeat(pageCount) { index ->
                val active = index == currentPage
                Box(
                    modifier = Modifier
                        .size(if (active) 7.dp else 5.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) palette.heroText else palette.heroSubText.copy(alpha = 0.45f)
                        )
                )
            }
        }

        // Classic Pixel 4-icon floating dock (no container box, no labels)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            dockApps.take(4).forEach { app ->
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .pixelPressScale(hapticsEnabled = hapticsEnabled)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) },
                        )
                        .testTag("dock_app_${app.packageName}"),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIconView(
                        app = app,
                        iconShape = iconShape,
                        monochrome = monochrome,
                        size = iconSize,
                        loadIcon = loadIcon,
                        getCachedIcon = getCachedIcon,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Iconic Pixel bottom search pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .pixelPressScale(pressedScale = 0.97f, hapticsEnabled = hapticsEnabled)
                .shadow(
                    elevation = if (palette.isDark) 2.dp else 3.dp,
                    shape = RoundedCornerShape(100.dp),
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.14f),
                )
                .clip(RoundedCornerShape(100.dp))
                .background(palette.searchPillBg)
                .clickable(onClick = onOpenSearch)
                .height(54.dp)
                .testTag("pixel_search_bar"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.content_desc_search),
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Search apps & web",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Quick search",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onOpenCamera,
                    modifier = Modifier.size(48.dp).testTag("dock_camera_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = stringResource(R.string.content_desc_camera),
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.size(48.dp).testTag("open_drawer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = stringResource(R.string.content_desc_drawer),
                        tint = palette.accent,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}
