package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.extension.toSpeedString
import com.v2ray.ang.extension.toTrafficString
import com.v2ray.ang.ui.mobile.main.JaghStats
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.vm.MainViewModel
import java.util.Locale

private val JaghCyan = Color(0xFF00E5FF)
private val JaghPink = Color(0xFFFF0099)
private val JaghCardBackground = Color(0xFF14131A)

/**
 * Jagh VPN home screen: one big connect button, a small change-config button
 * under it, a 2-per-row info grid, and the credit line. Nothing else.
 */
@Composable
fun JaghHomeScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val stats = uiState.jaghStats
    val isRunning = uiState.isRunning
    val connecting = uiState.jaghConnecting
    val enabled = uiState.jaghEnabled
    val startRequestId = uiState.jaghStartRequestId
    val rankedCount = uiState.jaghRankedCount
    val displayLocale = ConfigurationCompat.getLocales(LocalConfiguration.current).get(0)
        ?: Locale.getDefault()

    LaunchedEffect(startRequestId, isRunning) {
        if (startRequestId != null && !isRunning) {
            onAction(MainAction.StartService)
        }
    }

    val background = MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            // The activity is edge-to-edge, so the content draws behind the
            // status and navigation bars; keep the header below the status
            // bar instead of letting it sit high under it.
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        JaghHeader()
        Spacer(modifier = Modifier.height(28.dp))
        JaghConnectButton(
            isRunning = isRunning,
            connecting = connecting,
            enabled = enabled,
            onClick = { onAction(MainAction.JaghConnect) }
        )
        Spacer(modifier = Modifier.height(16.dp))
        JaghChangeConfigButton(
            enabled = isRunning && rankedCount > 1 && !connecting,
            onClick = { onAction(MainAction.JaghChangeConfig) }
        )
        Spacer(modifier = Modifier.height(20.dp))
        JaghInfoGrid(stats = stats, isRunning = isRunning, displayLocale = displayLocale)
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.jagh_footer, BuildConfig.VERSION_NAME),
            color = JaghCyan.copy(alpha = 0.6f),
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.jagh_credit),
            color = JaghPink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun JaghHeader() {
    // Latin title with the icon on the left, like the mockup.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                // Foreground PNG directly: the adaptive-icon wrapper
                // (R.mipmap.ic_launcher) crashes painterResource on launch;
                // the old drawer used the foreground PNG too.
                painter = painterResource(R.mipmap.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Jagh VPN",
                style = TextStyle(
                    brush = Brush.linearGradient(listOf(JaghCyan, JaghPink)),
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun JaghConnectButton(
    isRunning: Boolean,
    connecting: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val label = when {
        !enabled -> stringResource(R.string.jagh_status_disconnected)
        connecting -> stringResource(R.string.jagh_connecting)
        isRunning -> stringResource(R.string.jagh_disconnect)
        else -> stringResource(R.string.jagh_connect)
    }
    val ringBrush = when {
        !enabled -> Brush.sweepGradient(listOf(Color.Gray, Color.Gray))
        isRunning -> Brush.sweepGradient(listOf(JaghCyan, JaghCyan))
        else -> Brush.sweepGradient(listOf(JaghCyan, JaghPink, JaghCyan))
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(232.dp)
    ) {
        // Soft neon glow behind the button.
        Box(
            modifier = Modifier
                .size(232.dp)
                .background(
                    brush = Brush.radialGradient(
                        listOf(
                            JaghCyan.copy(alpha = 0.20f),
                            JaghPink.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(200.dp)
                .border(3.dp, ringBrush, CircleShape)
                .background(Color(0xFF0A0A0F), CircleShape)
                .clickable(enabled = !connecting && enabled, onClick = onClick)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                JaghPowerIcon(modifier = Modifier.size(84.dp), enabled = enabled)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = label,
                    color = if (enabled) JaghCyan else Color.Gray,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Small discreet button under the connect button: switches to the next config in the ping ranking. */
@Composable
private fun JaghChangeConfigButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(44.dp)
            .border(1.dp, Brush.linearGradient(listOf(JaghCyan, JaghPink)), RoundedCornerShape(22.dp))
            .background(
                color = if (enabled) JaghCardBackground else Color(0xFF0A0A0F),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp)
    ) {
        Text(
            text = stringResource(R.string.jagh_change_config),
            color = if (enabled) JaghCyan else Color.Gray,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Power symbol drawn with canvas: an arc with a gap at the top plus a vertical line. */
@Composable
private fun JaghPowerIcon(modifier: Modifier = Modifier, enabled: Boolean = true) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f * 0.82f
        val strokeWidth = size.minDimension * 0.085f
        val center = Offset(size.width / 2f, size.height / 2f)
        val gradient = if (enabled) {
            Brush.linearGradient(
                colors = listOf(JaghCyan, JaghPink),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color.Gray, Color.Gray),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }
        drawArc(
            brush = gradient,
            startAngle = 300f,
            sweepAngle = 300f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        drawLine(
            brush = gradient,
            start = Offset(center.x, center.y - radius * 1.08f),
            end = Offset(center.x, center.y - radius * 0.08f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun JaghInfoGrid(stats: JaghStats, isRunning: Boolean, displayLocale: Locale) {
    val borderBrush = Brush.linearGradient(listOf(JaghCyan, JaghPink))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            JaghInfoCard(
                label = stringResource(R.string.jagh_ip),
                value = stats.ip ?: "--.--.--.--",
                borderBrush = borderBrush,
                modifier = Modifier.weight(1f)
            )
            JaghInfoCard(
                label = stringResource(R.string.jagh_ping),
                value = stats.pingMs?.let { "$it ms" } ?: "-- ms",
                borderBrush = borderBrush,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            JaghInfoCard(
                label = stringResource(R.string.jagh_upload),
                value = stats.upBytesPerSec.toLong().toSpeedString(),
                borderBrush = borderBrush,
                modifier = Modifier.weight(1f)
            )
            JaghInfoCard(
                label = stringResource(R.string.jagh_download),
                value = stats.downBytesPerSec.toLong().toSpeedString(),
                borderBrush = borderBrush,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            JaghInfoCard(
                label = stringResource(R.string.jagh_conn_time),
                value = formatDuration(stats.connectedSeconds),
                borderBrush = borderBrush,
                modifier = Modifier.weight(1f)
            )
            JaghInfoCard(
                label = stringResource(R.string.jagh_ip_country),
                value = formatJaghCountry(stats.country, displayLocale),
                borderBrush = borderBrush,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            JaghInfoCard(
                label = stringResource(R.string.jagh_total_usage),
                value = (stats.totalUpBytes + stats.totalDownBytes).toTrafficString(),
                borderBrush = borderBrush,
                modifier = Modifier.weight(1f)
            )
            JaghInfoCard(
                label = stringResource(R.string.jagh_status),
                value = if (isRunning) stringResource(R.string.jagh_status_connected)
                else stringResource(R.string.jagh_status_disconnected),
                borderBrush = borderBrush,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun JaghInfoCard(
    label: String,
    value: String,
    borderBrush: Brush,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(88.dp)
            .border(1.dp, borderBrush, RoundedCornerShape(16.dp))
            .background(JaghCardBackground, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                color = JaghPink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = JaghCyan,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

/**
 * Shows the full country name with its flag emoji. The IP lookup usually
 * returns a two-letter country code (for example "DE"); the name is resolved
 * in the given locale and the flag is built from regional indicator symbols.
 * A value that is already a name (or anything else) is shown as-is.
 */
internal fun formatJaghCountry(raw: String?, locale: Locale): String {
    if (raw.isNullOrBlank()) return "--"
    val code = raw.trim().uppercase(locale)
    if (code.length == 2 && code.all { it in 'A'..'Z' }) {
        val flag = code.map { ch ->
            String(Character.toChars(0x1F1E6 + (ch - 'A')))
        }.joinToString("")
        val name = try {
            Locale("", code).getDisplayCountry(locale)
                .takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) }
        } catch (_: Exception) {
            null
        }
        return if (name != null) "$flag $name" else "$flag $code"
    }
    return raw
}
