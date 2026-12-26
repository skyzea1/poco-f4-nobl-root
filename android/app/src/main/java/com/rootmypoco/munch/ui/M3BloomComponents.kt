package com.rootmypoco.munch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppScreen(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    LIVE("Live", Icons.Rounded.Bolt),
    CHECKS("Checks", Icons.Rounded.CheckCircle),
    INTEGRITY("Integrity", Icons.Rounded.CheckCircle),
    HISTORY("History", Icons.Rounded.History),
    SETTINGS("Settings", Icons.Rounded.Settings),
    RECOVERY("Recovery", Icons.Rounded.CheckCircle),
}

val BottomDestinations = listOf(AppScreen.HOME, AppScreen.LIVE, AppScreen.CHECKS, AppScreen.HISTORY, AppScreen.SETTINGS)

@Composable
fun BloomMark(size: Dp = 30.dp) {
    Box(
        modifier = Modifier.size(size).background(Brush.linearGradient(listOf(Color(0xFFD0BCFF), Color(0xFFFFB3D0), Color(0xFFFFBE9D))), RoundedCornerShape(size * 0.36f)),
        contentAlignment = Alignment.Center,
    ) { Text("✓", color = Color(0xFF281747), fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.52f).sp) }
}

@Composable
fun BloomPill(text: String, background: Color, foreground: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = background, contentColor = foreground) {
        Text(text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
fun BloomHeader(colors: BloomPalette, eyebrow: String, title: String, subtitle: String, onBack: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Surface(onClick = onBack, shape = CircleShape, color = colors.lavender, contentColor = colors.onLavender, modifier = Modifier.size(40.dp)) {
                    Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(21.dp)) }
                }
                Spacer(Modifier.width(10.dp))
            } else BloomMark()
            Text("RootMyPoco", style = MaterialTheme.typography.titleMedium, color = colors.ink)
            Spacer(Modifier.weight(1f))
            BloomPill(eyebrow, colors.lavender, colors.onLavender)
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.displaySmall, color = colors.ink)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.muted)
    }
}

@Composable
fun TonalCard(background: Color, contentColor: Color, modifier: Modifier = Modifier, padding: Dp = 17.dp, spacing: Dp = 8.dp, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, color = background, contentColor = contentColor) {
            Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
        }
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = background, contentColor = contentColor) {
            Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
        }
    }
}

@Composable
fun PrimaryAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, background: Color? = null, foreground: Color? = null, icon: ImageVector? = null) {
    val colors = BloomTheme.colors
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = background ?: colors.primary, contentColor = foreground ?: colors.onPrimary, disabledContainerColor = colors.surfaceRaised, disabledContentColor = colors.muted),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp, disabledElevation = 0.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (icon != null) { Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
fun BloomToggle(checked: Boolean, colors: BloomPalette) {
    Box(
        Modifier.width(46.dp).height(27.dp).background(if (checked) colors.success else colors.outline.copy(alpha = 0.55f), CircleShape).padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) { Box(Modifier.size(21.dp).background(if (colors.dark && checked) Color(0xFF0D2B23) else Color.White, CircleShape)) }
}

@Composable
fun InfoRow(title: String, subtitle: String, colors: BloomPalette, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.muted)
        }
        if (trailing != null) { Spacer(Modifier.width(8.dp)); trailing() }
    }
}

@Composable
fun BloomDock(selected: AppScreen, onSelect: (AppScreen) -> Unit) {
    val colors = BloomTheme.colors
    Surface(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), shape = RoundedCornerShape(36.dp), color = colors.dock, shadowElevation = 10.dp) {
        Row(Modifier.fillMaxWidth().height(70.dp).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            BottomDestinations.forEach { item ->
                val active = item == selected
                val bg = if (active) colors.lavender else Color.Transparent
                val fg = if (active) colors.onLavender else colors.dockInactive
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(28.dp)).background(bg).clickable { onSelect(item) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(item.icon, contentDescription = item.label, tint = fg, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(item.label, color = fg, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}
