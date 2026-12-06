package c2cw.bymusic.feature.settings.presentation

import android.content.ActivityNotFoundException
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import c2cw.bymusic.BuildConfig
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.BYMUSIC_GITHUB
import com.sosauce.chocola.app.displayedLauncherIcon
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
internal fun ByMusicAboutScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val launcherIcon = displayedLauncherIcon(context)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    fun open(url: String) {
        try {
            uriHandler.openUri(url)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, R.string.about_link_unavailable, Toast.LENGTH_SHORT).show()
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.about_link_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        Modifier.fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.about),
                modifier = Modifier.padding(horizontal = 56.dp, vertical = 10.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
            ) {
                Icon(
                    painterResource(R.drawable.back),
                    contentDescription = stringResource(R.string.about_back),
                    modifier = Modifier.scale(scaleX = if (rtl) -1f else 1f, scaleY = 1f),
                )
            }
        }

        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val viewportHeight = maxHeight
            AboutBody(
                modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp),
                details = {
                    AboutHero(launcherArt = { LauncherArtPreview(launcherIcon, 52.dp) })
                    AboutGroup {
                        AboutRow(
                            R.drawable.info_rounded,
                            stringResource(R.string.about_build_number),
                            BuildConfig.VERSION_CODE.toString(),
                        )
                        AboutDivider()
                        AboutRow(
                            R.drawable.headphones,
                            stringResource(R.string.about_system),
                            stringResource(
                                R.string.about_system_value,
                                Build.MODEL,
                                Build.VERSION.RELEASE,
                                Build.VERSION.SDK_INT,
                            ),
                        )
                    }
                    AboutGroup {
                        AboutRow(R.drawable.github, stringResource(R.string.github), BYMUSIC_GITHUB.removePrefix("https://github.com/")) {
                            open(BYMUSIC_GITHUB)
                        }
                        AboutDivider()
                        AboutRow(
                            R.drawable.shield,
                            stringResource(R.string.about_license),
                            stringResource(R.string.about_gpl_v3),
                        ) { open("$BYMUSIC_GITHUB/blob/main/LICENSE") }
                        AboutDivider()
                        AboutRow(
                            R.drawable.favorite,
                            stringResource(R.string.about_upstream),
                            stringResource(R.string.about_upstream_value),
                        ) { open("https://github.com/sosauce/Chocola") }
                    }
                },
                footer = { AboutVinylSide() },
            )
        }
    }
}

/** Fill the available viewport on tall phones without constraining smaller screens or large type. */
@Composable
private fun AboutBody(
    modifier: Modifier,
    details: @Composable ColumnScope.() -> Unit,
    footer: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = details)
            footer()
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 12.dp.roundToPx()
        val detailsPlaceable = measurables[0].measure(Constraints.fixedWidth(width))
        val footerPlaceable = measurables[1].measure(
            Constraints(
                minWidth = width,
                maxWidth = width,
                minHeight = (constraints.minHeight - detailsPlaceable.height - gap)
                    .coerceAtLeast(148.dp.roundToPx()),
            )
        )
        layout(width, detailsPlaceable.height + gap + footerPlaceable.height) {
            detailsPlaceable.placeRelative(0, 0)
            footerPlaceable.placeRelative(0, detailsPlaceable.height + gap)
        }
    }
}

@Composable
private fun AboutHero(launcherArt: @Composable () -> Unit) {
    val heroText = colorResource(R.color.about_hero_text)
    val gradient = Brush.linearGradient(
        listOf(
            colorResource(R.color.about_hero_start),
            colorResource(R.color.about_hero_mid),
            colorResource(R.color.about_hero_end),
        )
    )
    val version = BuildConfig.VERSION_NAME.let {
        if (it.startsWith("v", ignoreCase = true)) it else "v$it"
    }
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(gradient)
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        launcherArt()
        Text(
            stringResource(R.string.app_name),
            color = heroText,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(version, color = heroText, style = MaterialTheme.typography.labelLarge)
        Text(
            stringResource(R.string.about_bymusic_tagline),
            color = heroText.copy(alpha = 0.82f),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AboutGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(COUITheme.colorScheme.cardBackground),
        content = content,
    )
}

@Composable
private fun AboutDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 48.dp, end = 14.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.46f),
    )
}

@Composable
private fun AboutRow(icon: Int, title: String, value: String, onClick: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), tint = colors.primary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(value, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        if (onClick != null) {
            Icon(
                painterResource(R.drawable.arrow_right),
                null,
                Modifier.size(18.dp).scale(scaleX = if (rtl) -1f else 1f, scaleY = 1f),
                tint = colors.onSurfaceVariant,
            )
        }
    }
}

/** A local sleeve reveal; no audio playback, permissions, or continuous animation. */
@Composable
private fun AboutVinylSide() {
    var flipped by rememberSaveable { mutableStateOf(false) }
    val angle by animateFloatAsState(
        targetValue = if (flipped) 34f else -12f,
        animationSpec = tween(230),
        label = "About record sleeve",
    )
    val colors = MaterialTheme.colorScheme
    val metallic = if (flipped) colors.tertiary else colors.primary
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surfaceContainer)
            .clickable(role = Role.Button) { flipped = !flipped }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Canvas(Modifier.size(68.dp)) {
            val r = size.minDimension * 0.45f
            drawCircle(colors.surfaceContainerHighest, radius = r)
            for (fraction in listOf(0.55f, 0.68f, 0.81f, 0.94f)) {
                drawCircle(metallic.copy(alpha = 0.28f), radius = r * fraction, style = Stroke(1.dp.toPx()))
            }
            rotate(angle) {
                drawArc(
                    color = metallic.copy(alpha = 0.76f),
                    startAngle = 214f,
                    sweepAngle = 48f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * .86f, center.y - r * .86f),
                    size = androidx.compose.ui.geometry.Size(r * 1.72f, r * 1.72f),
                    style = Stroke(1.5.dp.toPx()),
                )
                drawLine(
                    metallic,
                    start = center + Offset(r * .21f, -r * .15f),
                    end = center + Offset(r * .37f, -r * .28f),
                    strokeWidth = 1.5.dp.toPx(),
                )
            }
            drawCircle(metallic.copy(alpha = 0.22f), radius = r * 0.34f)
            drawCircle(metallic, radius = r * 0.08f)
        }
        Text(
            stringResource(if (flipped) R.string.about_vinyl_b else R.string.about_vinyl_a),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(if (flipped) R.string.about_vinyl_note else R.string.about_vinyl_hint),
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}
