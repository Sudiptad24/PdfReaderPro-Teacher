package com.rejowan.pdfreaderpro.presentation.components

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rejowan.pdfreaderpro.R
import com.rejowan.pdfreaderpro.domain.model.GithubRelease
import com.rejowan.pdfreaderpro.util.ApkDownloadManager
import com.rejowan.pdfreaderpro.util.ReleaseNotes
import java.util.Locale

private val HeroGradientStart = Color(0xFF0F172A)
private val HeroGradientMid = Color(0xFF1D4ED8)
private val HeroGradientEnd = Color(0xFF0284C7)
private val EmeraldSuccess = Color(0xFF10B981)

/**
 * Premium floating modal pop-card displayed automatically when a newer GitHub release is detected.
 * Morphs smoothly across Available -> Downloading -> Completed/Installing -> Error inside one card.
 */
@Composable
fun PremiumAppUpdateDialog(
    release: GithubRelease,
    currentVersion: String,
    downloadState: ApkDownloadManager.DownloadState,
    canInstall: Boolean,
    onUpdateNow: () -> Unit,
    onRetry: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onRequestPermission: () -> Unit,
    onSkipVersion: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasInstallPermission by remember(canInstall) { mutableStateOf(canInstall) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasInstallPermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.packageManager.canRequestPackageInstalls()
                } else {
                    true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val apkAsset = remember(release) { release.assets.firstOrNull { it.isApk } }
    val sizeText = apkAsset?.formattedSize.orEmpty()
    val hasApk = apkAsset != null

    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        )
    }

    val openGithubPage: () -> Unit = {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, release.htmlUrl.toUri()))
        }
    }

    val isDownloading = downloadState is ApkDownloadManager.DownloadState.Starting ||
        downloadState is ApkDownloadManager.DownloadState.Downloading

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f * enter.value.coerceIn(0f, 1f)))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 24.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 430.dp)
                    .graphicsLayer {
                        val t = enter.value
                        val s = 0.88f + 0.12f * t
                        scaleX = s
                        scaleY = s
                        alpha = t.coerceIn(0f, 1f)
                    }
                    .testTag("premium_update_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Rich Hero Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(HeroGradientStart, HeroGradientMid, HeroGradientEnd)
                                )
                            )
                            .drawBehind {
                                drawCircle(
                                    color = Color(0xFF38BDF8).copy(alpha = 0.24f),
                                    radius = size.width * 0.36f,
                                    center = Offset(size.width * 0.92f, size.height * 0.12f)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.08f),
                                    radius = size.width * 0.24f,
                                    center = Offset(size.width * 0.06f, size.height * 1.05f)
                                )
                            }
                            .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    val icon = when (downloadState) {
                                        is ApkDownloadManager.DownloadState.Completed -> Icons.Rounded.CheckCircle
                                        is ApkDownloadManager.DownloadState.Failed -> Icons.Rounded.ErrorOutline
                                        is ApkDownloadManager.DownloadState.Downloading,
                                        is ApkDownloadManager.DownloadState.Starting -> Icons.Rounded.CloudDownload
                                        else -> Icons.Rounded.SystemUpdate
                                    }
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (downloadState is ApkDownloadManager.DownloadState.Completed) {
                                            Color(0xFF6EE7B7)
                                        } else {
                                            Color.White
                                        },
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF38BDF8).copy(alpha = 0.28f),
                                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.30f))
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (release.isCommitUpdate) R.string.update_badge_github_commit
                                            else R.string.update_badge_github
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp
                                        ),
                                        color = Color(0xFFE0F2FE),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = when (downloadState) {
                                        is ApkDownloadManager.DownloadState.Starting,
                                        is ApkDownloadManager.DownloadState.Downloading -> stringResource(R.string.downloading_update)
                                        is ApkDownloadManager.DownloadState.Completed -> stringResource(R.string.download_complete)
                                        is ApkDownloadManager.DownloadState.Failed -> stringResource(R.string.download_failed)
                                        else -> stringResource(R.string.update_available_title)
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (release.isCommitUpdate) {
                                        stringResource(R.string.commit_label, release.commitShaShort)
                                    } else {
                                        stringResource(R.string.version_label, release.version)
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("update_popup_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.close),
                                    tint = Color.White.copy(alpha = 0.86f)
                                )
                            }
                        }
                    }

                    // Morphing Card Body
                    AnimatedContent(
                        targetState = downloadState,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f)) togetherWith fadeOut(tween(150))
                        },
                        label = "update_card_state"
                    ) { state ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            when (state) {
                                is ApkDownloadManager.DownloadState.Idle,
                                is ApkDownloadManager.DownloadState.Cancelled -> {
                                    // Version transition + prominent update size pill
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "v$currentVersion",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = if (release.isCommitUpdate) "#${release.commitShaShort}" else "v${release.version}",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }

                                            if (sizeText.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DataUsage,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = sizeText,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Scrollable release notes preview
                                    val notes = remember(release.body) { ReleaseNotes.whatsNew(release.body) }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = stringResource(R.string.whats_new),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 56.dp, max = 180.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .verticalScroll(rememberScrollState())
                                                    .padding(12.dp)
                                            ) {
                                                if (notes.isBlank()) {
                                                    Text(
                                                        text = stringResource(R.string.no_release_notes),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                } else {
                                                    val parsed = remember(notes) { ReleaseNotes.parse(notes) }
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        parsed.forEach { block ->
                                                            when (block) {
                                                                is ReleaseNotes.Block.Heading -> Text(
                                                                    text = block.text.joinToString("") { it.plainText() },
                                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                                is ReleaseNotes.Block.Bullet -> Text(
                                                                    text = "• ${block.text.joinToString("") { it.plainText() }}",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                                is ReleaseNotes.Block.Paragraph -> Text(
                                                                    text = block.text.joinToString("") { it.plainText() },
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Primary Update Button
                                    Button(
                                        onClick = { if (hasApk) onUpdateNow() else openGithubPage() },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HeroGradientMid,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 18.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("update_popup_update_now")
                                    ) {
                                        Icon(
                                            imageVector = if (hasApk) Icons.Rounded.CloudDownload else Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        val ctaLabel = when {
                                            hasApk && sizeText.isNotBlank() -> stringResource(R.string.update_now_with_size, sizeText)
                                            hasApk -> stringResource(R.string.update_now)
                                            release.isCommitUpdate -> stringResource(R.string.open_github_commit)
                                            else -> stringResource(R.string.open_github_release)
                                        }
                                        Text(
                                            text = ctaLabel,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = onSkipVersion,
                                            modifier = Modifier.testTag("update_popup_skip")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.skip_version),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(
                                            onClick = onDismiss,
                                            modifier = Modifier.testTag("update_popup_later")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.later),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                    }
                                }

                                is ApkDownloadManager.DownloadState.Starting,
                                is ApkDownloadManager.DownloadState.Downloading -> {
                                    val isStarting = state is ApkDownloadManager.DownloadState.Starting
                                    val progress = (state as? ApkDownloadManager.DownloadState.Downloading)?.progress ?: 0
                                    val downloadedBytes = (state as? ApkDownloadManager.DownloadState.Downloading)?.downloadedBytes ?: 0L
                                    val totalBytes = (state as? ApkDownloadManager.DownloadState.Downloading)?.totalBytes?.takeIf { it > 0L }
                                        ?: (apkAsset?.size ?: 0L)

                                    val animatedProgress by animateFloatAsState(
                                        targetValue = (progress / 100f).coerceIn(0f, 1f),
                                        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
                                        label = "update_dl_progress"
                                    )

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (isStarting) {
                                            CircularProgressIndicator(
                                                strokeWidth = 4.dp,
                                                strokeCap = StrokeCap.Round,
                                                modifier = Modifier.size(46.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.starting_download),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Text(
                                                text = "$progress%",
                                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = HeroGradientMid
                                            )
                                            LinearProgressIndicator(
                                                progress = { animatedProgress },
                                                color = HeroGradientMid,
                                                trackColor = HeroGradientMid.copy(alpha = 0.16f),
                                                strokeCap = StrokeCap.Round,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                            )
                                            Text(
                                                text = "${formatUpdateBytes(downloadedBytes)} / ${formatUpdateBytes(totalBytes)}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Text(
                                            text = stringResource(R.string.update_smooth_auto_install_hint),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )

                                        OutlinedButton(
                                            onClick = onCancelDownload,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("update_popup_cancel_download")
                                        ) {
                                            Text(stringResource(R.string.cancel_download))
                                        }
                                    }
                                }

                                is ApkDownloadManager.DownloadState.Completed -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.version_ready_to_install, release.displayVersion),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )

                                        if (hasInstallPermission) {
                                            Button(
                                                onClick = onInstallNow,
                                                shape = RoundedCornerShape(16.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = EmeraldSuccess,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .testTag("update_popup_install_now")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.InstallMobile,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = stringResource(R.string.install_update),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Security,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.allow_install_apps),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            Button(
                                                onClick = onRequestPermission,
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .testTag("update_popup_grant_permission")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Security,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = stringResource(R.string.grant_permission),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }

                                        TextButton(onClick = onDismiss) {
                                            Text(stringResource(R.string.later))
                                        }
                                    }
                                }

                                is ApkDownloadManager.DownloadState.Failed -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = state.reason,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = openGithubPage,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text(stringResource(R.string.open_github_release), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Button(
                                                onClick = onRetry,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("update_popup_retry")
                                            ) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(stringResource(R.string.retry))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ReleaseNotes.Span.plainText(): String = when (this) {
    is ReleaseNotes.Span.Plain -> text
    is ReleaseNotes.Span.Bold -> text
    is ReleaseNotes.Span.Code -> text
    is ReleaseNotes.Span.Link -> text
}

private fun formatUpdateBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format(Locale.getDefault(), "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.getDefault(), "%.0f KB", kb)
        else -> "$bytes B"
    }
}
