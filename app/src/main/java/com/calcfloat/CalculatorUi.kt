package com.calcfloat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CloseButtonRed = Color(0xFFE53935)

private enum class ActiveOverlayPanel {
    NONE,
    CONTRIBUTE
}

private fun contrastContentColor(background: Color): Color {
    return if (background.luminance() > 0.5f) Color(0xFF1B242B) else Color(0xFFF4F6FA)
}

@Composable
fun FloatingCalculatorContent(
    state: CalcState,
    themeConfig: CalculatorThemeConfig,
    language: AppLanguage,
    transparency: Float,
    minimized: Boolean,
    isMaximized: Boolean,
    copied: Boolean,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Operator) -> Unit,
    onEquals: () -> Unit,
    onPercent: () -> Unit,
    onToggleSign: () -> Unit,
    onClear: () -> Unit,
    onClearHistory: () -> Unit,
    onSelectHistoryItem: (HistoryItem) -> Unit,
    onBackspace: () -> Unit,
    onCopy: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onResize: (dx: Float, dy: Float) -> Unit,
    onResizeEdge: (dx: Float, dy: Float, fromLeft: Boolean, fromTop: Boolean) -> Unit,
    onToggleMaximize: () -> Unit,
    onMinimize: () -> Unit,
    onRestore: () -> Unit,
    onClose: () -> Unit,
    availableUpdate: UpdateInfo?,
    checkingUpdate: Boolean,
    downloadingUpdate: Boolean,
    downloadProgress: Int,
    updateFeedback: String?,
    autoUpdateEnabled: Boolean,
    onAutoUpdateEnabledChange: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: (UpdateInfo) -> Unit,
    onDismissUpdate: () -> Unit,
    onOpenContribute: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onReportFeedback: () -> Unit,
    onTransparencyChange: (Float) -> Unit,
    onThemeChange: (CalculatorThemeConfig) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val strings = remember(language) { AppLocalization.strings(language) }
    var menuExpanded by remember { mutableStateOf(false) }
    var activePanel by remember { mutableStateOf(ActiveOverlayPanel.NONE) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (activePanel == ActiveOverlayPanel.CONTRIBUTE) {
            ContributePanel(
                themeConfig = themeConfig,
                language = language,
                onOpenMercadoPago = onOpenContribute,
                onDrag = onDrag,
                onMinimize = onMinimize,
                onClose = onClose,
                onDismiss = { activePanel = ActiveOverlayPanel.NONE }
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = themeConfig.background.copy(alpha = (1f - transparency).coerceIn(0f, 1f)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { menuExpanded = !menuExpanded }) {
                        Icon(Icons.Default.MoreVert, contentDescription = strings.menuOptions)
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = strings.close, tint = CloseButtonRed)
                    }
                }
            }
        }

        if (menuExpanded) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 46.dp)
                    .widthIn(min = 180.dp),
                shape = RoundedCornerShape(12.dp),
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                menuExpanded = false
                                activePanel = ActiveOverlayPanel.CONTRIBUTE
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.VolunteerActivism, contentDescription = null)
                        Text(strings.menuContribute, fontSize = 14.sp)
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { menuExpanded = false }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null)
                        Text(strings.menuAbout, fontSize = 14.sp)
                    }
                }
            }
        }

        // Alça de redimensionamento deslocada para fora da tecla '=' em tamanhos pequenos
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 4.dp, y = 4.dp)
                .size(18.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onResize(dragAmount.x, dragAmount.y)
                    }
                }
        )
    }
}

@Composable
private fun ContributePanel(
    themeConfig: CalculatorThemeConfig,
    language: AppLanguage,
    onOpenMercadoPago: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = remember(language) { AppLocalization.strings(language) }
    val headerContentColor = contrastContentColor(themeConfig.header)
    val contentColor = contrastContentColor(themeConfig.background)
    val secondaryTextColor = contentColor.copy(alpha = 0.78f)
    var pixCopied by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeConfig.background.copy(alpha = 0.98f))
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(themeConfig.header)
                .padding(horizontal = 10.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.contributeTitle,
                color = headerContentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMinimize, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Remove, contentDescription = strings.minimize, tint = headerContentColor)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backToCalculator, tint = headerContentColor)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = strings.close, tint = CloseButtonRed)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = contentColor.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, contentColor.copy(alpha = 0.14f))
            ) {
                Text(
                    text = strings.contributePrompt,
                    color = contentColor,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = contentColor.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, contentColor.copy(alpha = 0.14f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MercadoPagoLogoIcon(modifier = Modifier.size(28.dp))
                        Text(strings.mercadoPagoLabel, color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onOpenMercadoPago,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00B1EA),
                            contentColor = Color(0xFF081822)
                        )
                    ) {
                        Text(strings.mercadoPagoAction, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = contentColor.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, contentColor.copy(alpha = 0.14f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PixLogoIcon(modifier = Modifier.size(28.dp))
                        Column {
                            Text(strings.pixLabel, color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(strings.pixKeyLabel, color = secondaryTextColor, fontSize = 11.sp)
                        }
                    }
                    Text(
                        text = AppLocalization.PIX_KEY,
                        color = contentColor,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(contentColor.copy(alpha = 0.08f))
                            .padding(8.dp)
                    )
                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(
                                android.content.ClipData.newPlainText("CalcFloat Pix", AppLocalization.PIX_KEY)
                            )
                            pixCopied = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF32BCAD),
                            contentColor = Color(0xFF07211E)
                        )
                    ) {
                        Icon(
                            imageVector = if (pixCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (pixCopied) strings.pixCopiedFeedback else strings.pixCopyAction,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MercadoPagoLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = Color(0xFF00B1EA))
        drawArc(
            color = Color.White,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(size.width * 0.20f, size.height * 0.34f),
            size = Size(size.width * 0.60f, size.height * 0.34f),
            style = Stroke(width = size.minDimension * 0.11f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun PixLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val diamond = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.92f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.92f)
            lineTo(w * 0.08f, h * 0.50f)
            close()
        }
        drawPath(path = diamond, color = Color(0xFF32BCAD))
        val inner = Path().apply {
            moveTo(w * 0.33f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.33f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.67f)
            close()
        }
        drawPath(path = inner, color = Color.White, style = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
