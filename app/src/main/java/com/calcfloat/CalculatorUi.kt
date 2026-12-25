package com.calcfloat

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CloseButtonRed = Color(0xFFE53935)
private val PixActionColor = Color(0xFF00B2D6)
private val MercadoPagoActionColor = Color(0xFF009EE3)

private enum class ActiveOverlayPanel {
    NONE,
    THEME,
    SUPPORT,
    ABOUT
}

private fun contrastContentColor(background: Color): Color {
    return if (background.luminance() > 0.5f) {
        Color(0xFF1B242B)
    } else {
        Color(0xFFF4F6FA)
    }
}

private fun outlineColorFor(textColor: Color): Color {
    return if (textColor.luminance() > 0.5f) {
        Color.Black
    } else {
        Color.White
    }
}

@Composable
fun BubbleDismissZone(
    label: String,
    highlighted: Boolean
) {
    val containerColor = if (highlighted) {
        CloseButtonRed.copy(alpha = 0.94f)
    } else {
        Color(0xFF1E2229).copy(alpha = 0.92f)
    }
    val borderColor = if (highlighted) {
        Color.White.copy(alpha = 0.72f)
    } else {
        Color.White.copy(alpha = 0.22f)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        shadowElevation = if (highlighted) 10.dp else 6.dp,
        border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (highlighted) 22.dp else 18.dp,
                vertical = if (highlighted) 12.dp else 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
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
    pixCopied: Boolean,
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
    onCopyPixKey: () -> Unit,
    onOpenMercadoPago: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onBubbleDragStart: () -> Unit,
    onBubbleDragEnd: () -> Unit,
    onBubbleDragCancel: () -> Unit,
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
    onOpenGitHub: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onReportFeedback: () -> Unit,
    onTransparencyChange: (Float) -> Unit,
    onThemeChange: (CalculatorThemeConfig) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val strings = remember(language) { AppLocalization.strings(language) }
    val clampedTransparency = transparency.coerceIn(0f, 1f)
    val windowAlpha = (1f - clampedTransparency).coerceIn(0f, 1f)
    val keyAlpha = windowAlpha
    val hasTransparency = clampedTransparency > 0.05f
    val isFullTransparency = clampedTransparency >= 0.85f
    val isDarkBackdrop = isSystemInDarkTheme()
    val fullTransparencyTextColor = if (isDarkBackdrop) Color.White else Color(0xFF111318)
    val effectiveDisplayText = if (isFullTransparency) fullTransparencyTextColor else themeConfig.displayText
    val effectiveNumberText = if (isFullTransparency) fullTransparencyTextColor else themeConfig.keyNumberText
    val effectiveFunctionText = if (isFullTransparency) fullTransparencyTextColor else themeConfig.keyFunctionText
    val effectiveOperatorText = if (isFullTransparency) fullTransparencyTextColor else themeConfig.keyOperatorText
    val effectiveAccentText = if (isFullTransparency) fullTransparencyTextColor else themeConfig.keyAccentText
    val headerAlpha = windowAlpha.coerceAtLeast(0.88f)
    val headerContentColor = contrastContentColor(themeConfig.header)
    val backgroundContentColor = contrastContentColor(themeConfig.background)

    if (minimized) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { onBubbleDragStart() },
                        onDragEnd = { onBubbleDragEnd() },
                        onDragCancel = { onBubbleDragCancel() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    )
                }
                .clickable { onRestore() }
                .border(1.5.dp, themeConfig.keyAccent, CircleShape),
            shape = CircleShape,
            color = themeConfig.background.copy(alpha = windowAlpha.coerceAtLeast(0.25f)),
            shadowElevation = if (windowAlpha > 0.2f) 6.dp else 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "=",
                    color = themeConfig.keyAccent,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        return
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var languageSubmenuOpen by remember { mutableStateOf(false) }
    var paperTapeVisible by remember { mutableStateOf(false) }
    var activePanel by remember { mutableStateOf(ActiveOverlayPanel.NONE) }
    val historyScroll = rememberScrollState()

    val surfaceAlpha = if (activePanel == ActiveOverlayPanel.NONE) windowAlpha else 0.98f

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    1.dp,
                    backgroundContentColor.copy(alpha = if (surfaceAlpha > 0.05f) 0.16f else 0.24f),
                    RoundedCornerShape(18.dp)
                ),
            shape = RoundedCornerShape(18.dp),
            color = themeConfig.background.copy(alpha = surfaceAlpha),
            shadowElevation = if (surfaceAlpha > 0.2f) 8.dp else 0.dp
        ) {
            when (activePanel) {
                ActiveOverlayPanel.NONE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(themeConfig.header.copy(alpha = headerAlpha))
                                .padding(horizontal = 4.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        onDrag(dragAmount.x, dragAmount.y)
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    paperTapeVisible = false
                                    menuExpanded = !menuExpanded
                                    if (!menuExpanded) languageSubmenuOpen = false
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = strings.menuOptions,
                                    tint = headerContentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            CompactOpacitySlider(
                                opacity = windowAlpha,
                                activeColor = themeConfig.keyAccent,
                                inactiveColor = headerContentColor.copy(alpha = 0.35f),
                                onOpacityChange = { newOpacity ->
                                    onTransparencyChange((1f - newOpacity).coerceIn(0f, 1f))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        menuExpanded = false
                                        languageSubmenuOpen = false
                                        onToggleMaximize()
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMaximized) {
                                            Icons.Default.FullscreenExit
                                        } else {
                                            Icons.Default.Fullscreen
                                        },
                                        contentDescription = if (isMaximized) {
                                            strings.restoreWindow
                                        } else {
                                            strings.expandMax
                                        },
                                        tint = headerContentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        menuExpanded = false
                                        languageSubmenuOpen = false
                                        paperTapeVisible = false
                                        onMinimize()
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = strings.minimize,
                                        tint = headerContentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        menuExpanded = false
                                        languageSubmenuOpen = false
                                        onClose()
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.close,
                                        tint = CloseButtonRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.32f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(themeConfig.display.copy(alpha = windowAlpha))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            val displayInnerHeight = maxHeight
                            val isCompactDisplay = displayInnerHeight < 72.dp
                            val actionBtnSize = if (isCompactDisplay) 18.dp else 22.dp
                            val actionIconSize = if (isCompactDisplay) 13.dp else 14.dp
                            val exprFontSizeSp = (displayInnerHeight.value * 0.14f).coerceIn(10f, 14f)
                            val exprLineHeightSp = exprFontSizeSp * 1.15f
                            val reservedExprHeight = if (state.expression.isNotEmpty()) {
                                with(LocalDensity.current) { exprLineHeightSp.sp.toDp() } + 2.dp
                            } else {
                                0.dp
                            }
                            val reservedMainHeight = (displayInnerHeight * 0.48f).coerceAtLeast(24.dp)
                            val historyMaxHeight = (displayInnerHeight - reservedExprHeight - reservedMainHeight - 2.dp)
                                .coerceAtLeast(actionBtnSize)

                            LaunchedEffect(state.history.size, historyMaxHeight, historyScroll.maxValue) {
                                if (historyScroll.maxValue > 0) {
                                    historyScroll.animateScrollTo(historyScroll.maxValue)
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = if (isCompactDisplay) 0.dp else 2.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isCompactDisplay) 1.dp else 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    DisplayHistoryFlow(
                                        history = state.history,
                                        textColor = effectiveDisplayText.copy(alpha = if (hasTransparency) 0.92f else 0.65f),
                                        outlined = hasTransparency,
                                        scrollState = historyScroll,
                                        onSelectHistoryItem = onSelectHistoryItem,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(max = historyMaxHeight)
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 4.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                menuExpanded = false
                                                languageSubmenuOpen = false
                                                paperTapeVisible = !paperTapeVisible
                                            },
                                            modifier = Modifier.size(actionBtnSize)
                                        ) {
                                            ContrastOutlinedIcon(
                                                imageVector = Icons.Outlined.ReceiptLong,
                                                contentDescription = strings.paperTapeButtonDesc,
                                                tint = effectiveDisplayText.copy(alpha = if (hasTransparency) 0.95f else 0.70f),
                                                outlined = hasTransparency,
                                                iconSize = actionIconSize
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        IconButton(
                                            onClick = onCopy,
                                            modifier = Modifier.size(actionBtnSize)
                                        ) {
                                            ContrastOutlinedIcon(
                                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                contentDescription = strings.copyResult,
                                                tint = effectiveDisplayText.copy(alpha = if (hasTransparency) 0.95f else 0.70f),
                                                outlined = hasTransparency,
                                                iconSize = actionIconSize
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        IconButton(
                                            onClick = onClearHistory,
                                            modifier = Modifier.size(actionBtnSize)
                                        ) {
                                            ContrastOutlinedIcon(
                                                imageVector = Icons.Default.DeleteSweep,
                                                contentDescription = strings.clearHistory,
                                                tint = effectiveDisplayText.copy(alpha = if (hasTransparency) 0.95f else 0.70f),
                                                outlined = hasTransparency,
                                                iconSize = actionIconSize
                                            )
                                        }
                                    }
                                }

                                if (state.expression.isNotEmpty()) {
                                    ContrastOutlinedText(
                                        text = state.expression,
                                        color = effectiveDisplayText.copy(alpha = if (hasTransparency) 0.95f else 0.75f),
                                        outlined = hasTransparency,
                                        fontSizeSp = exprFontSizeSp,
                                        lineHeightSp = exprLineHeightSp,
                                        fontWeight = FontWeight.Normal,
                                        fontFamily = FontFamily.Monospace,
                                        strokeWidthPx = 2.8f,
                                        textAlign = TextAlign.End,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(end = 6.dp)
                                    )
                                }

                                AutoSizingDisplayText(
                                    text = state.display,
                                    color = effectiveDisplayText,
                                    hasTransparency = hasTransparency,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(end = 6.dp, bottom = if (isCompactDisplay) 0.dp else 2.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.68f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                CalcKey("C", themeConfig.keyFunction, effectiveFunctionText, keyAlpha, hasTransparency, Modifier.weight(1f), onClear)
                                CalcKey("%", themeConfig.keyFunction, effectiveFunctionText, keyAlpha, hasTransparency, Modifier.weight(1f), onPercent)
                                Button(
                                    onClick = onBackspace,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    elevation = ButtonDefaults.buttonElevation(
                                        defaultElevation = 0.dp,
                                        pressedElevation = 0.dp
                                    ),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = themeConfig.keyFunction.copy(alpha = keyAlpha),
                                        contentColor = effectiveFunctionText
                                    )
                                ) {
                                    ContrastOutlinedIcon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = strings.backspace,
                                        tint = effectiveFunctionText,
                                        outlined = hasTransparency,
                                        iconSize = 18.dp
                                    )
                                }
                                CalcKey("÷", themeConfig.keyOperator, effectiveOperatorText, keyAlpha, hasTransparency, Modifier.weight(1f)) {
                                    onOperator(Operator.DIVIDE)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                CalcKey("7", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f)) { onDigit('7') }
                                CalcKey("8", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f)) { onDigit('8') }
                                CalcKey("9", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f)) { onDigit('9') }
                                CalcKey("×", themeConfig.keyOperator, effectiveOperatorText, keyAlpha, hasTransparency, Modifier.weight(1f)) {
                                    onOperator(Operator.MULTIPLY)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                CalcKey("4", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f)) { onDigit('4') }
                                CalcKey("5", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f)) { onDigit('5') }
                                CalcKey("6", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f)) { onDigit('6') }
                                CalcKey("−", themeConfig.keyOperator, effectiveOperatorText, keyAlpha, hasTransparency, Modifier.weight(1f)) {
                                    onOperator(Operator.SUBTRACT)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                CalcKey("1", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f)) { onDigit('1') }
                                CalcKey("2", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f)) { onDigit('2') }
                                CalcKey("3", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f)) { onDigit('3') }
                                CalcKey("+", themeConfig.keyOperator, effectiveOperatorText, keyAlpha, hasTransparency, Modifier.weight(1f)) {
                                    onOperator(Operator.ADD)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                CalcKey("±", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f), onToggleSign)
                                CalcKey("0", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f)) { onDigit('0') }
                                CalcKey(".", themeConfig.keyNumber, effectiveNumberText, keyAlpha, hasTransparency, Modifier.weight(1f), onDecimal)
                                CalcKey("=", themeConfig.keyAccent, effectiveAccentText, keyAlpha, hasTransparency, Modifier.weight(1f), onEquals)
                            }
                        }
                    }
                }

                ActiveOverlayPanel.THEME -> {
                    ThemePanel(
                        currentTheme = themeConfig,
                        language = language,
                        onSelectTheme = onThemeChange,
                        onDrag = onDrag,
                        onDismiss = { activePanel = ActiveOverlayPanel.NONE }
                    )
                }

                ActiveOverlayPanel.SUPPORT -> {
                    SupportPanel(
                        themeConfig = themeConfig,
                        language = language,
                        pixCopied = pixCopied,
                        onCopyPixKey = onCopyPixKey,
                        onOpenMercadoPago = onOpenMercadoPago,
                        onDrag = onDrag,
                        onMinimize = onMinimize,
                        onClose = onClose,
                        onDismiss = { activePanel = ActiveOverlayPanel.NONE }
                    )
                }

                ActiveOverlayPanel.ABOUT -> {
                    AboutPanel(
                        themeConfig = themeConfig,
                        language = language,
                        availableUpdate = availableUpdate,
                        checkingUpdate = checkingUpdate,
                        downloadingUpdate = downloadingUpdate,
                        downloadProgress = downloadProgress,
                        updateFeedback = updateFeedback,
                        autoUpdateEnabled = autoUpdateEnabled,
                        onAutoUpdateEnabledChange = onAutoUpdateEnabledChange,
                        onCheckUpdate = onCheckUpdate,
                        onInstallUpdate = onInstallUpdate,
                        onDismissUpdate = onDismissUpdate,
                        onOpenGitHub = onOpenGitHub,
                        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                        onReportFeedback = onReportFeedback,
                        onDrag = onDrag,
                        onMinimize = onMinimize,
                        onClose = onClose,
                        onDismiss = { activePanel = ActiveOverlayPanel.NONE }
                    )
                }
            }
        }

        // Menu interno renderizado no próprio overlay (evita BadTokenException de Popup em Service)
        if (menuExpanded && activePanel == ActiveOverlayPanel.NONE) {
            val menuBgColor = if (themeConfig.background == Color.Black) {
                Color(0xFF101216)
            } else {
                themeConfig.header.copy(alpha = 0.98f)
            }
            val menuTextColor = contrastContentColor(menuBgColor)
            val menuDividerColor = menuTextColor.copy(alpha = 0.16f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        menuExpanded = false
                        languageSubmenuOpen = false
                    }
            ) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 42.dp)
                        .widthIn(min = 172.dp, max = 230.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = menuBgColor,
                    shadowElevation = 10.dp,
                    border = BorderStroke(
                        1.dp,
                        menuTextColor.copy(alpha = 0.22f)
                    )
                ) {
                    if (!languageSubmenuOpen) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            OverlayMenuOptionRow(
                                icon = Icons.Outlined.Palette,
                                label = strings.menuColors,
                                textColor = menuTextColor,
                                onClick = {
                                    menuExpanded = false
                                    languageSubmenuOpen = false
                                    activePanel = ActiveOverlayPanel.THEME
                                }
                            )
                            HorizontalDivider(color = menuDividerColor)
                            OverlayMenuOptionRow(
                                icon = Icons.Outlined.Language,
                                label = strings.menuLanguage,
                                textColor = menuTextColor,
                                onClick = {
                                    languageSubmenuOpen = true
                                }
                            )
                            HorizontalDivider(color = menuDividerColor)
                            OverlayMenuOptionRow(
                                icon = Icons.Outlined.FavoriteBorder,
                                label = strings.menuSupport,
                                textColor = menuTextColor,
                                onClick = {
                                    menuExpanded = false
                                    languageSubmenuOpen = false
                                    activePanel = ActiveOverlayPanel.SUPPORT
                                }
                            )
                            HorizontalDivider(color = menuDividerColor)
                            OverlayMenuOptionRow(
                                icon = Icons.Outlined.Info,
                                label = strings.menuAbout,
                                textColor = menuTextColor,
                                onClick = {
                                    menuExpanded = false
                                    languageSubmenuOpen = false
                                    activePanel = ActiveOverlayPanel.ABOUT
                                }
                            )
                        }
                    } else {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { languageSubmenuOpen = false }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.backToCalculator,
                                    tint = menuTextColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.changeLanguageTitle,
                                    color = menuTextColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            HorizontalDivider(color = menuDividerColor)
                            AppLanguage.entries.forEachIndexed { idx, langOption ->
                                val isSelected = langOption == language
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onLanguageChange(langOption)
                                            languageSubmenuOpen = false
                                            menuExpanded = false
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = langOption.nativeName,
                                        color = if (isSelected) themeConfig.keyAccent else menuTextColor,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = themeConfig.keyAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (idx < AppLanguage.entries.lastIndex) {
                                    HorizontalDivider(color = menuDividerColor)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Janela sobreposta estilo bobina/fita impressa de calculadora antiga (interna ao overlay)
        if (paperTapeVisible && activePanel == ActiveOverlayPanel.NONE) {
            PaperTapeOverlay(
                state = state,
                language = language,
                strings = strings,
                copied = copied,
                onCopy = onCopy,
                onDismiss = { paperTapeVisible = false }
            )
        }

        // Borda inferior dedicada para redimensionamento vertical (abaixo da área das teclas)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(16.dp)
                .padding(horizontal = 28.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onResizeEdge(0f, dragAmount.y, false, false)
                    }
                }
        )

        // Alça de canto inferior direito estritamente abaixo do botão '=' (zero sobreposição mesmo em tamanho mínimo)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .width(26.dp)
                .height(19.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onResize(dragAmount.x, dragAmount.y)
                    }
                },
            contentAlignment = Alignment.BottomEnd
        ) {
            Canvas(
                modifier = Modifier
                    .padding(end = 6.dp, bottom = 5.dp)
                    .size(10.dp)
            ) {
                val gripColor = backgroundContentColor.copy(alpha = 0.55f)
                drawLine(
                    color = gripColor,
                    start = Offset(size.width * 0.35f, size.height),
                    end = Offset(size.width, size.height * 0.35f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = gripColor,
                    start = Offset(size.width * 0.72f, size.height),
                    end = Offset(size.width, size.height * 0.72f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private val PaperTapeBackground = Color(0xFFF6F1E3)
private val PaperTapeTotalBarBackground = Color(0xFFEAE2CE)
private val PaperTapeBorderColor = Color(0xFFC9BEA5)
private val PaperTapeInkDark = Color(0xFF1E1E1B)
private val PaperTapeInkMuted = Color(0xFF6B6558)
private val PaperTapeInkRed = Color(0xFFC62828)

private data class PaperTapeLine(
    val operatorSymbol: String,
    val valueText: String,
    val isNegative: Boolean
)

private fun parsePaperTapeLine(expression: String): PaperTapeLine {
    val trimmed = expression.trim()
    val operatorSymbols = listOf("+", "−", "-", "×", "÷")
    val matchedOp = operatorSymbols.firstOrNull { op ->
        trimmed.startsWith("$op ")
    }
    val op = matchedOp ?: ""
    val value = if (matchedOp != null) {
        trimmed.removePrefix("$matchedOp ").trim()
    } else {
        trimmed
    }
    val numericIsNegative = value.startsWith("-") || value.startsWith("−")
    val isSubtraction = op == "−" || op == "-"
    return PaperTapeLine(
        operatorSymbol = op,
        valueText = value,
        isNegative = numericIsNegative || isSubtraction
    )
}

@Composable
private fun PaperTapeOverlay(
    state: CalcState,
    language: AppLanguage,
    strings: AppStrings,
    copied: Boolean,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    val tapeEntries = remember(state.history, state.pending, state.replaceDisplay, state.display, state.error, state.expression) {
        val list = mutableListOf<PaperTapeLine>()
        state.history.forEach { item ->
            val parsed = parsePaperTapeLine(item.expression)
            if (parsed.valueText.isNotEmpty() || parsed.operatorSymbol.isNotEmpty()) {
                list.add(parsed)
            }
        }
        if (state.pending != null && !state.replaceDisplay && !state.error) {
            list.add(parsePaperTapeLine("${state.pending.symbol} ${state.display}"))
        } else if (list.isEmpty() && !state.error && (state.display != "0" || state.expression.isNotEmpty())) {
            list.add(parsePaperTapeLine(state.display))
        }
        list.toList()
    }

    val tapeTotalText = remember(state, language) {
        when {
            state.error -> state.display
            state.history.isEmpty() -> state.display
            else -> CalculatorEngine.formatCopyText(state, language)
                .substringAfterLast(" = ", missingDelimiterValue = state.display)
        }
    }
    val isTotalNegative = tapeTotalText.trim().startsWith("-") || tapeTotalText.trim().startsWith("−")

    val tapeScroll = rememberScrollState()
    val totalHorizontalScroll = rememberScrollState()

    LaunchedEffect(tapeEntries.size, tapeScroll.maxValue) {
        if (tapeScroll.maxValue > 0) {
            tapeScroll.scrollTo(tapeScroll.maxValue)
        }
    }

    LaunchedEffect(tapeTotalText, totalHorizontalScroll.maxValue) {
        if (totalHorizontalScroll.maxValue > 0) {
            totalHorizontalScroll.scrollTo(totalHorizontalScroll.maxValue)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        val isCompactOverlay = maxWidth < 210.dp || maxHeight < 300.dp
        val outerHPad = if (isCompactOverlay) 10.dp else 18.dp
        val outerVPad = if (isCompactOverlay) 14.dp else 24.dp
        val entryFontSize = if (isCompactOverlay) 13.sp else 15.sp
        val totalFontSize = if (isCompactOverlay) 15.sp else 17.sp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = outerHPad, vertical = outerVPad)
                .widthIn(max = 310.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VintageTapeSerratedEdge(
                isTop = true,
                paperColor = PaperTapeBackground,
                borderColor = PaperTapeBorderColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                color = PaperTapeBackground,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, PaperTapeBorderColor)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (isCompactOverlay) 6.dp else 8.dp,
                                end = 4.dp,
                                top = 4.dp,
                                bottom = 4.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = !state.error, onClick = onCopy)
                                .padding(horizontal = 4.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = strings.paperTapeTitle,
                                tint = if (copied) PaperTapeInkDark else PaperTapeInkMuted,
                                modifier = Modifier.size(if (isCompactOverlay) 12.dp else 13.dp)
                            )
                            Text(
                                text = if (copied) strings.paperTapeCopiedLabel else strings.paperTapeTitle,
                                color = if (copied) PaperTapeInkDark else PaperTapeInkMuted,
                                fontSize = if (isCompactOverlay) 10.sp else 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close,
                                tint = PaperTapeInkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .height(1.dp)
                    ) {
                        drawLine(
                            color = PaperTapeBorderColor,
                            start = Offset(0f, 0.5f),
                            end = Offset(size.width, 0.5f),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(tapeScroll)
                            .padding(
                                horizontal = if (isCompactOverlay) 8.dp else 12.dp,
                                vertical = 8.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (tapeEntries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.paperTapeEmpty,
                                    color = PaperTapeInkMuted,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            tapeEntries.forEach { entry ->
                                val inkColor = if (entry.isNegative) {
                                    PaperTapeInkRed
                                } else {
                                    PaperTapeInkDark
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.valueText,
                                        color = inkColor,
                                        style = TextStyle(
                                            fontSize = entryFontSize,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = FontFamily.Monospace,
                                            fontFeatureSettings = "tnum",
                                            letterSpacing = 0.5.sp,
                                            textAlign = TextAlign.End
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = entry.operatorSymbol.ifEmpty { " " },
                                        color = inkColor,
                                        style = TextStyle(
                                            fontSize = entryFontSize,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            textAlign = TextAlign.Center
                                        ),
                                        modifier = Modifier.width(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Dupla linha impressa característica antes do total da bobina
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                    ) {
                        val stroke = 1.dp.toPx()
                        drawLine(
                            color = PaperTapeInkDark.copy(alpha = 0.45f),
                            start = Offset(0f, stroke * 0.5f),
                            end = Offset(size.width, stroke * 0.5f),
                            strokeWidth = stroke
                        )
                        drawLine(
                            color = PaperTapeInkDark.copy(alpha = 0.45f),
                            start = Offset(0f, size.height - stroke * 0.5f),
                            end = Offset(size.width, size.height - stroke * 0.5f),
                            strokeWidth = stroke
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PaperTapeTotalBarBackground)
                            .padding(
                                horizontal = if (isCompactOverlay) 8.dp else 12.dp,
                                vertical = if (isCompactOverlay) 6.dp else 8.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.paperTapeTotalLabel,
                            color = PaperTapeInkDark,
                            style = TextStyle(
                                fontSize = if (isCompactOverlay) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(totalHorizontalScroll),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tapeTotalText,
                                color = if (isTotalNegative) PaperTapeInkRed else PaperTapeInkDark,
                                style = TextStyle(
                                    fontSize = totalFontSize,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum",
                                    letterSpacing = 0.5.sp,
                                    textAlign = TextAlign.End
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "=",
                                color = if (isTotalNegative) PaperTapeInkRed else PaperTapeInkDark,
                                style = TextStyle(
                                    fontSize = totalFontSize,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            )
                        }
                    }
                }
            }

            VintageTapeSerratedEdge(
                isTop = false,
                paperColor = PaperTapeTotalBarBackground,
                borderColor = PaperTapeBorderColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
            )
        }
    }
}

@Composable
private fun VintageTapeSerratedEdge(
    isTop: Boolean,
    paperColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val toothWidth = 8.dp.toPx().coerceAtLeast(6f)
        val teethCount = (size.width / toothWidth).toInt().coerceAtLeast(4)
        val step = size.width / teethCount.toFloat()
        val fillPath = Path()
        val edgePath = Path()

        if (isTop) {
            fillPath.moveTo(0f, size.height)
            edgePath.moveTo(0f, size.height)
            for (i in 0 until teethCount) {
                val startX = i * step
                val midX = startX + step * 0.5f
                val endX = (i + 1) * step
                fillPath.lineTo(midX, 0f)
                fillPath.lineTo(endX, size.height)
                edgePath.lineTo(midX, 0f)
                edgePath.lineTo(endX, size.height)
            }
            fillPath.close()
        } else {
            fillPath.moveTo(0f, 0f)
            edgePath.moveTo(0f, 0f)
            for (i in 0 until teethCount) {
                val startX = i * step
                val midX = startX + step * 0.5f
                val endX = (i + 1) * step
                fillPath.lineTo(midX, size.height)
                fillPath.lineTo(endX, 0f)
                edgePath.lineTo(midX, size.height)
                edgePath.lineTo(endX, 0f)
            }
            fillPath.close()
        }

        drawPath(path = fillPath, color = paperColor)
        drawPath(
            path = edgePath,
            color = borderColor,
            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Miter)
        )
    }
}

@Composable
private fun OverlayMenuOptionRow(
    icon: ImageVector,
    label: String,
    textColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactOpacitySlider(
    opacity: Float,
    activeColor: Color,
    inactiveColor: Color,
    onOpacityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = opacity.coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = modifier.height(24.dp),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxWidth < 56.dp
        val canvasWidth = maxWidth.coerceAtMost(120.dp)

        Canvas(
            modifier = Modifier
                .width(canvasWidth)
                .height(22.dp)
                .pointerInput(isCompact) {
                    detectTapGestures { offset ->
                        if (isCompact) {
                            onOpacityChange(1f)
                        } else {
                            val thumbRadius = 6.dp.toPx()
                            val usable = (size.width - 2f * thumbRadius).coerceAtLeast(1f)
                            val fraction = ((offset.x - thumbRadius) / usable).coerceIn(0f, 1f)
                            onOpacityChange(fraction)
                        }
                    }
                }
                .pointerInput(isCompact) {
                    if (!isCompact) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val thumbRadius = 6.dp.toPx()
                            val usable = (size.width - 2f * thumbRadius).coerceAtLeast(1f)
                            val fraction = ((change.position.x - thumbRadius) / usable).coerceIn(0f, 1f)
                            onOpacityChange(fraction)
                        }
                    }
                }
        ) {
            val thumbRadius = 6.dp.toPx().coerceAtMost(size.width / 2f)
            val centerY = size.height / 2f
            if (isCompact) {
                val trackStart = thumbRadius
                val trackEnd = (size.width - thumbRadius).coerceAtLeast(trackStart)
                if (trackEnd > trackStart + 2f) {
                    val strokeWidth = 2.6.dp.toPx()
                    val thumbX = trackStart + (trackEnd - trackStart) * clamped
                    drawLine(
                        color = inactiveColor,
                        start = Offset(trackStart, centerY),
                        end = Offset(trackEnd, centerY),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = activeColor,
                        start = Offset(trackStart, centerY),
                        end = Offset(thumbX, centerY),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White,
                        radius = thumbRadius,
                        center = Offset(thumbX, centerY)
                    )
                    drawCircle(
                        color = activeColor,
                        radius = (thumbRadius - 1.5.dp.toPx()).coerceAtLeast(1f),
                        center = Offset(thumbX, centerY)
                    )
                } else {
                    val centerX = size.width / 2f
                    drawCircle(
                        color = Color.White,
                        radius = thumbRadius,
                        center = Offset(centerX, centerY)
                    )
                    drawCircle(
                        color = activeColor,
                        radius = (thumbRadius - 1.5.dp.toPx()).coerceAtLeast(1f),
                        center = Offset(centerX, centerY)
                    )
                }
            } else {
                val trackStart = thumbRadius
                val trackEnd = (size.width - thumbRadius).coerceAtLeast(trackStart)
                val thumbX = trackStart + (trackEnd - trackStart) * clamped
                val strokeWidth = 3.dp.toPx()

                drawLine(
                    color = inactiveColor,
                    start = Offset(trackStart, centerY),
                    end = Offset(trackEnd, centerY),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = activeColor,
                    start = Offset(trackStart, centerY),
                    end = Offset(thumbX, centerY),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color.White,
                    radius = thumbRadius,
                    center = Offset(thumbX, centerY)
                )
                drawCircle(
                    color = activeColor,
                    radius = (thumbRadius - 1.7.dp.toPx()).coerceAtLeast(1f),
                    center = Offset(thumbX, centerY)
                )
            }
        }
    }
}

@Composable
private fun ContrastOutlinedText(
    text: String,
    color: Color,
    outlined: Boolean,
    fontSizeSp: Float,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null,
    lineHeightSp: Float? = null,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
    overflow: TextOverflow = TextOverflow.Clip,
    strokeWidthPx: Float = 3.6f
) {
    val baseStyle = TextStyle(
        fontSize = fontSizeSp.sp,
        lineHeight = lineHeightSp?.sp ?: TextStyle.Default.lineHeight,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        textAlign = textAlign ?: TextAlign.Unspecified
    )

    if (!outlined) {
        Text(
            text = text,
            color = color,
            style = baseStyle,
            maxLines = 1,
            softWrap = softWrap,
            overflow = overflow,
            modifier = modifier
        )
    } else {
        val borderColor = outlineColorFor(color)
        val contentAlignment = when (textAlign) {
            TextAlign.End -> Alignment.CenterEnd
            TextAlign.Start -> Alignment.CenterStart
            else -> Alignment.Center
        }
        Box(
            modifier = modifier,
            contentAlignment = contentAlignment
        ) {
            Text(
                text = text,
                color = borderColor.copy(alpha = 0.92f),
                style = baseStyle.copy(
                    drawStyle = Stroke(
                        width = strokeWidthPx,
                        join = StrokeJoin.Round
                    ),
                    shadow = Shadow(
                        color = borderColor.copy(alpha = 0.80f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 6f
                    )
                ),
                maxLines = 1,
                softWrap = softWrap,
                overflow = overflow
            )
            Text(
                text = text,
                color = color,
                style = baseStyle,
                maxLines = 1,
                softWrap = softWrap,
                overflow = overflow
            )
        }
    }
}

@Composable
private fun ContrastOutlinedIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
    outlined: Boolean,
    iconSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    if (!outlined) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier.size(iconSize)
        )
    } else {
        val borderColor = outlineColorFor(tint).copy(alpha = 0.88f)
        Box(
            modifier = modifier.size(iconSize + 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                tint = borderColor,
                modifier = Modifier
                    .size(iconSize)
                    .offset(x = (-1).dp, y = 0.dp)
            )
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                tint = borderColor,
                modifier = Modifier
                    .size(iconSize)
                    .offset(x = 1.dp, y = 0.dp)
            )
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                tint = borderColor,
                modifier = Modifier
                    .size(iconSize)
                    .offset(x = 0.dp, y = (-1).dp)
            )
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                tint = borderColor,
                modifier = Modifier
                    .size(iconSize)
                    .offset(x = 0.dp, y = 1.dp)
            )
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DisplayHistoryFlow(
    history: List<HistoryItem>,
    textColor: Color,
    outlined: Boolean,
    scrollState: ScrollState,
    onSelectHistoryItem: (HistoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.verticalScroll(scrollState)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            history.forEach { item ->
                ContrastOutlinedText(
                    text = item.expression,
                    color = textColor,
                    outlined = outlined,
                    fontSizeSp = 11f,
                    lineHeightSp = 13f,
                    fontWeight = FontWeight.Normal,
                    fontFamily = FontFamily.Monospace,
                    strokeWidthPx = 2.5f,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSelectHistoryItem(item) }
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun AutoSizingDisplayText(
    text: String,
    color: Color,
    hasTransparency: Boolean = false,
    modifier: Modifier = Modifier,
    minFontSizeSp: Float = 10f,
    minWidthFontSizeSp: Float = 20f,
    maxFontSizeSp: Float = 48f
) {
    val safeText = text.ifEmpty { "0" }
    val displayScroll = rememberScrollState()
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.BottomEnd
    ) {
        val strokePadPx = if (hasTransparency) 6 else 0
        val availWidthPx = (constraints.maxWidth - strokePadPx).coerceAtLeast(1)
        val availHeightPx = (constraints.maxHeight - strokePadPx).coerceAtLeast(1)

        LaunchedEffect(safeText, availWidthPx, displayScroll.maxValue) {
            if (displayScroll.maxValue > 0) {
                displayScroll.scrollTo(displayScroll.maxValue)
            }
        }

        val fittedFontSizeSp = remember(
            safeText,
            availWidthPx,
            availHeightPx,
            density.density,
            density.fontScale
        ) {
            val baseStyle = TextStyle(
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            val rawHeightSp = with(density) {
                (availHeightPx * 0.88f).toSp().value
            }.coerceIn(minFontSizeSp, maxFontSizeSp)

            var heightFittedSp = rawHeightSp
            val heightMeasure = textMeasurer.measure(
                text = safeText,
                style = baseStyle.copy(
                    fontSize = heightFittedSp.sp,
                    lineHeight = (heightFittedSp * 1.06f).sp
                ),
                maxLines = 1,
                softWrap = false
            )
            if (heightMeasure.size.height > availHeightPx && heightMeasure.size.height > 0) {
                val hRatio = availHeightPx.toFloat() / heightMeasure.size.height.toFloat()
                heightFittedSp = (heightFittedSp * hRatio * 0.96f)
                    .coerceIn(minFontSizeSp, maxFontSizeSp)
                var hAttempts = 0
                while (hAttempts < 6 && heightFittedSp > minFontSizeSp) {
                    val mH = textMeasurer.measure(
                        text = safeText,
                        style = baseStyle.copy(
                            fontSize = heightFittedSp.sp,
                            lineHeight = (heightFittedSp * 1.06f).sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    ).size.height
                    if (mH <= availHeightPx) break
                    heightFittedSp = (heightFittedSp - 1.5f).coerceAtLeast(minFontSizeSp)
                    hAttempts++
                }
            }

            val effectiveMinWidthSp = minOf(minWidthFontSizeSp, heightFittedSp)
            var candidateSp = heightFittedSp
            val initialWidth = textMeasurer.measure(
                text = safeText,
                style = baseStyle.copy(
                    fontSize = candidateSp.sp,
                    lineHeight = (candidateSp * 1.06f).sp
                ),
                maxLines = 1,
                softWrap = false
            ).size.width

            if (initialWidth > availWidthPx && initialWidth > 0) {
                val wRatio = availWidthPx.toFloat() / initialWidth.toFloat()
                candidateSp = (candidateSp * wRatio * 0.96f)
                    .coerceIn(effectiveMinWidthSp, heightFittedSp)

                var wAttempts = 0
                while (wAttempts < 6 && candidateSp > effectiveMinWidthSp) {
                    val measuredWidth = textMeasurer.measure(
                        text = safeText,
                        style = baseStyle.copy(
                            fontSize = candidateSp.sp,
                            lineHeight = (candidateSp * 1.06f).sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    ).size.width
                    if (measuredWidth <= availWidthPx) break
                    candidateSp = (candidateSp - 1.5f).coerceAtLeast(effectiveMinWidthSp)
                    wAttempts++
                }
            }
            candidateSp
        }

        val displayStrokePx = (fittedFontSizeSp * 0.13f).coerceIn(2.6f, 5.8f)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(displayScroll)
                .padding(horizontal = if (hasTransparency) 2.dp else 0.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.Bottom
        ) {
            ContrastOutlinedText(
                text = safeText,
                color = color,
                outlined = hasTransparency,
                fontSizeSp = fittedFontSizeSp,
                lineHeightSp = fittedFontSizeSp * 1.06f,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.End,
                softWrap = false,
                strokeWidthPx = displayStrokePx
            )
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    bgColor: Color,
    textColor: Color,
    keyAlpha: Float,
    hasTransparency: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(0.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = bgColor.copy(alpha = keyAlpha),
            contentColor = textColor
        )
    ) {
        ContrastOutlinedText(
            text = label,
            color = textColor,
            outlined = hasTransparency,
            fontSizeSp = 17f,
            fontWeight = FontWeight.SemiBold,
            strokeWidthPx = 3.8f
        )
    }
}

@Composable
private fun SupportPanel(
    themeConfig: CalculatorThemeConfig,
    language: AppLanguage,
    pixCopied: Boolean,
    onCopyPixKey: () -> Unit,
    onOpenMercadoPago: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = remember(language) { AppLocalization.strings(language) }
    val headerContentColor = contrastContentColor(themeConfig.header)
    val contentColor = contrastContentColor(themeConfig.background)
    val secondaryTextColor = contentColor.copy(alpha = 0.78f)
    val cardColor = if (themeConfig.background.luminance() > 0.5f) {
        themeConfig.header.copy(alpha = 0.92f)
    } else {
        Color(0xFF1A1E24).copy(alpha = 0.94f)
    }
    val cardBorderColor = contentColor.copy(alpha = 0.16f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeConfig.background.copy(alpha = 0.96f))
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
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
                text = strings.supportTitle,
                color = headerContentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = strings.minimize,
                        tint = headerContentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backToCalculator,
                        tint = headerContentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.close,
                        tint = CloseButtonRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card introdutório
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = cardColor,
                border = BorderStroke(1.dp, cardBorderColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = contentColor.copy(alpha = 0.88f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = strings.supportHeroTitle,
                        color = contentColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.supportIntroText,
                        color = secondaryTextColor,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Card Pix
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = cardColor,
                border = BorderStroke(1.dp, cardBorderColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_pix_logo),
                            contentDescription = "Pix",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.supportPixTitle,
                            color = contentColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = strings.supportPixKeyLabel,
                        color = secondaryTextColor,
                        fontSize = 11.sp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(themeConfig.background.copy(alpha = 0.72f))
                            .border(1.dp, cardBorderColor, RoundedCornerShape(10.dp))
                            .clickable(onClick = onCopyPixKey)
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = FloatingCalculatorService.SUPPORT_PIX_KEY,
                            color = contentColor,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (pixCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = strings.supportCopyPixAction,
                            tint = if (pixCopied) PixActionColor else secondaryTextColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Button(
                        onClick = onCopyPixKey,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PixActionColor,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (pixCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (pixCopied) strings.supportPixCopiedFeedback else strings.supportCopyPixAction,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Card Mercado Pago
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = cardColor,
                border = BorderStroke(1.dp, cardBorderColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_mercadopago_logo),
                            contentDescription = "Mercado Pago",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = strings.supportMercadoPagoTitle,
                            color = contentColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = strings.supportMercadoPagoDesc,
                        color = secondaryTextColor,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    Button(
                        onClick = onOpenMercadoPago,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MercadoPagoActionColor,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.supportMercadoPagoAction,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = strings.supportFooterNote,
                color = secondaryTextColor,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ThemePanel(
    currentTheme: CalculatorThemeConfig,
    language: AppLanguage,
    onSelectTheme: (CalculatorThemeConfig) -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = remember(language) { AppLocalization.strings(language) }
    val headerContentColor = contrastContentColor(currentTheme.header)
    val contentColor = contrastContentColor(currentTheme.background)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(currentTheme.header)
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
                text = strings.colorsTitle,
                color = headerContentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.backToCalculator,
                    tint = headerContentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalculatorThemeRepository.presets.forEach { preset ->
                    val config = preset.config
                    val selected = config == currentTheme
                    val presetTextColor = contrastContentColor(config.background)
                    val localizedPresetName = AppLocalization.presetName(preset.id, preset.name, language)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTheme(config) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) config.keyAccent else contentColor.copy(alpha = 0.25f)
                        ),
                        color = config.background
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(config.keyOperator)
                            )
                            Text(
                                text = localizedPresetName,
                                color = presetTextColor,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            ColorSwatchGroup(
                title = strings.windowBackground,
                colors = CalculatorThemeRepository.backgroundSwatches,
                selectedColor = currentTheme.background,
                labelColor = contentColor,
                onSelect = { selected ->
                    val adjustedHeader = if (selected == Color.Black) {
                        Color.Black
                    } else if (selected.luminance() > 0.5f) {
                        Color(
                            red = (selected.red * 0.94f).coerceIn(0f, 1f),
                            green = (selected.green * 0.94f).coerceIn(0f, 1f),
                            blue = (selected.blue * 0.94f).coerceIn(0f, 1f),
                            alpha = 1f
                        )
                    } else {
                        Color(
                            red = (selected.red * 0.80f).coerceIn(0f, 1f),
                            green = (selected.green * 0.80f).coerceIn(0f, 1f),
                            blue = (selected.blue * 0.80f).coerceIn(0f, 1f),
                            alpha = 1f
                        )
                    }
                    onSelectTheme(
                        currentTheme.copy(
                            background = selected,
                            header = adjustedHeader
                        )
                    )
                }
            )

            ColorSwatchGroup(
                title = strings.displayLabel,
                colors = CalculatorThemeRepository.displaySwatches,
                selectedColor = currentTheme.display,
                labelColor = contentColor,
                onSelect = { selected ->
                    onSelectTheme(
                        currentTheme.copy(
                            display = selected,
                            displayText = contrastContentColor(selected)
                        )
                    )
                }
            )

            ColorSwatchGroup(
                title = strings.numericKeys,
                colors = CalculatorThemeRepository.numberKeySwatches,
                selectedColor = currentTheme.keyNumber,
                labelColor = contentColor,
                onSelect = { selected ->
                    onSelectTheme(
                        currentTheme.copy(
                            keyNumber = selected,
                            keyNumberText = contrastContentColor(selected)
                        )
                    )
                }
            )

            ColorSwatchGroup(
                title = strings.functionKeys,
                colors = CalculatorThemeRepository.functionKeySwatches,
                selectedColor = currentTheme.keyFunction,
                labelColor = contentColor,
                onSelect = { selected ->
                    onSelectTheme(
                        currentTheme.copy(
                            keyFunction = selected,
                            keyFunctionText = contrastContentColor(selected)
                        )
                    )
                }
            )

            ColorSwatchGroup(
                title = strings.operatorKeys,
                colors = CalculatorThemeRepository.operatorKeySwatches,
                selectedColor = currentTheme.keyOperator,
                labelColor = contentColor,
                onSelect = { selected ->
                    onSelectTheme(
                        currentTheme.copy(
                            keyOperator = selected,
                            keyOperatorText = contrastContentColor(selected)
                        )
                    )
                }
            )

            ColorSwatchGroup(
                title = strings.equalsKey,
                colors = CalculatorThemeRepository.accentKeySwatches,
                selectedColor = currentTheme.keyAccent,
                labelColor = contentColor,
                onSelect = { selected ->
                    onSelectTheme(
                        currentTheme.copy(
                            keyAccent = selected,
                            keyAccentText = contrastContentColor(selected)
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun ColorSwatchGroup(
    title: String,
    colors: List<Color>,
    selectedColor: Color,
    labelColor: Color,
    onSelect: (Color) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = labelColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            colors.forEach { swatch ->
                val isSelected = swatch == selectedColor
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) labelColor else labelColor.copy(alpha = 0.28f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(swatch) }
                )
            }
        }
    }
}

@Composable
private fun AboutPanel(
    themeConfig: CalculatorThemeConfig,
    language: AppLanguage,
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
    onOpenGitHub: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onReportFeedback: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = remember(language) { AppLocalization.strings(language) }
    val formattedVersion = remember(context, BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME) {
        context.formatAppVersionNameAndCode()
    }
    val headerContentColor = contrastContentColor(themeConfig.header)
    val contentColor = contrastContentColor(themeConfig.background)
    val secondaryTextColor = contentColor.copy(alpha = 0.78f)

    var historyExpanded by remember { mutableStateOf(false) }
    var loadingHistory by remember { mutableStateOf(false) }
    var changelogEntries by remember(language) {
        mutableStateOf(UpdateChecker.loadCachedVersionHistory(context, language))
    }

    LaunchedEffect(historyExpanded, language) {
        if (historyExpanded) {
            loadingHistory = true
            changelogEntries = UpdateChecker.fetchVersionHistory(context, language)
            loadingHistory = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeConfig.background.copy(alpha = 0.96f))
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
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
                text = strings.aboutTitle,
                color = headerContentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = strings.minimize,
                        tint = headerContentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backToCalculator,
                        tint = headerContentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.close,
                        tint = CloseButtonRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_about_logo),
                    contentDescription = strings.appLogoDesc,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(92.dp)
                )
                Text(
                    text = "CalcFloat",
                    color = contentColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${strings.versionPrefix} $formattedVersion",
                    color = secondaryTextColor,
                    fontSize = 12.sp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AboutActionRow(
                    label = strings.githubLabel,
                    textColor = contentColor,
                    iconTint = secondaryTextColor,
                    onClick = onOpenGitHub,
                    leadingIcon = { tint -> GitHubOutlineIcon(tint = tint) }
                )

                AboutActionRow(
                    label = strings.sendFeedbackLabel,
                    textColor = contentColor,
                    iconTint = secondaryTextColor,
                    onClick = onReportFeedback,
                    vector = Icons.Outlined.Email
                )

                AboutActionRow(
                    label = strings.privacyPolicyLabel,
                    textColor = contentColor,
                    iconTint = secondaryTextColor,
                    onClick = onOpenPrivacyPolicy,
                    vector = Icons.Outlined.Policy
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onAutoUpdateEnabledChange(!autoUpdateEnabled) }
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.autoCheckLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = contentColor,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoUpdateEnabled,
                        onCheckedChange = onAutoUpdateEnabledChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = contrastContentColor(themeConfig.keyAccent),
                            checkedTrackColor = themeConfig.keyAccent
                        )
                    )
                }

                AboutActionRow(
                    label = when {
                        downloadingUpdate -> String.format(strings.downloadingUpdateFormat, downloadProgress)
                        checkingUpdate -> strings.checkingUpdatesLabel
                        else -> strings.checkUpdateLabel
                    },
                    textColor = contentColor,
                    iconTint = secondaryTextColor,
                    enabled = !checkingUpdate && !downloadingUpdate,
                    onClick = onCheckUpdate,
                    vector = Icons.Outlined.SystemUpdate
                )
            }

            if (availableUpdate != null && !downloadingUpdate) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(themeConfig.keyAccent.copy(alpha = 0.22f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(strings.newVersionFormat, availableUpdate.latestVersion),
                        color = contentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.updateAction,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeConfig.keyAccent,
                            modifier = Modifier
                                .clickable { onInstallUpdate(availableUpdate) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                        Text(
                            text = strings.ignoreAction,
                            fontSize = 12.sp,
                            color = secondaryTextColor,
                            modifier = Modifier
                                .clickable { onDismissUpdate() }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (updateFeedback != null) {
                Text(
                    text = updateFeedback,
                    fontSize = 12.sp,
                    color = themeConfig.keyAccent
                )
            }

            HorizontalDivider(color = contentColor.copy(alpha = 0.20f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { historyExpanded = !historyExpanded }
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.versionHistoryTitle,
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Icon(
                    imageVector = if (historyExpanded) {
                        Icons.Default.ExpandLess
                    } else {
                        Icons.Default.ExpandMore
                    },
                    contentDescription = strings.versionHistoryTitle,
                    tint = secondaryTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (historyExpanded) {
                if (loadingHistory) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = themeConfig.keyAccent
                        )
                        Text(
                            text = strings.loadingVersionHistory,
                            color = secondaryTextColor,
                            fontSize = 11.sp
                        )
                    }
                }
                changelogEntries.forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = entry.version,
                            color = contentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        entry.notes.forEach { note ->
                            Text(
                                text = "• $note",
                                color = secondaryTextColor,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = contentColor.copy(alpha = 0.20f))

            Text(
                text = strings.otherAppsTitle,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
            )

            val otherAppsCardBg = if (themeConfig.background.luminance() > 0.5f) {
                themeConfig.header.copy(alpha = 0.90f)
            } else {
                Color(0xFF1A1E24).copy(alpha = 0.92f)
            }
            val otherAppsCardBorder = contentColor.copy(alpha = 0.16f)
            val accentBtnTextColor = contrastContentColor(themeConfig.keyAccent)

            val otherApps = remember(strings) {
                listOf(
                    Triple("Corte Rápido", strings.otherAppCorteRapidoDesc, R.drawable.ic_other_app_corterapido) to
                        "https://github.com/amsi72/CorteRapido/releases/latest",
                    Triple("ClipFloat", strings.otherAppClipFloatDesc, R.drawable.ic_other_app_clipfloat) to
                        "https://github.com/amsi72/ClipFloat/releases/latest",
                    Triple("WiFiDB", strings.otherAppWifiDbDesc, R.drawable.ic_other_app_wifidb) to
                        "https://github.com/amsi72/WiFiDB/releases/latest",
                    Triple("NotchKey", strings.otherAppNotchKeyDesc, R.drawable.ic_other_app_notchkey) to
                        "https://github.com/amsi72/NotchKey/releases/latest",
                    Triple("TraceX", strings.otherAppTraceXDesc, R.drawable.ic_other_app_tracex) to
                        "https://github.com/amsi72/TraceX/releases/latest"
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                otherApps.forEach { (meta, url) ->
                    val (appName, appDesc, iconRes) = meta
                    val openUrl: () -> Unit = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = openUrl),
                        shape = RoundedCornerShape(12.dp),
                        color = otherAppsCardBg,
                        border = BorderStroke(1.dp, otherAppsCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = iconRes),
                                contentDescription = appName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = appName,
                                    color = contentColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = appDesc,
                                    color = secondaryTextColor,
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = openUrl),
                                shape = RoundedCornerShape(999.dp),
                                color = themeConfig.keyAccent
                            ) {
                                Text(
                                    text = strings.otherAppsDownload,
                                    color = accentBtnTextColor,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.amsi72),
                    contentDescription = "Amsi72",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = strings.madeWithLoveForCommunityBy,
                    color = contentColor,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "AMSI72",
                    color = contentColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    color = contentColor.copy(alpha = 0.55f)
                )
                Text(
                    text = "© 2026 Amsi72.",
                    color = secondaryTextColor,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.allRightsReserved,
                    color = secondaryTextColor,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AboutActionRow(
    label: String,
    textColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    vector: ImageVector? = null,
    leadingIcon: (@Composable (Color) -> Unit)? = null
) {
    val effectiveTextColor = if (enabled) {
        textColor
    } else {
        textColor.copy(alpha = 0.45f)
    }
    val effectiveIconTint = if (enabled) {
        iconTint
    } else {
        iconTint.copy(alpha = 0.45f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon(effectiveIconTint)
        } else if (vector != null) {
            Icon(
                imageVector = vector,
                contentDescription = null,
                tint = effectiveIconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = effectiveTextColor
        )
    }
}

@Composable
private fun GitHubOutlineIcon(tint: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
        val path = Path().apply {
            moveTo(w * 0.36f, h * 0.86f)
            lineTo(w * 0.36f, h * 0.72f)
            cubicTo(w * 0.22f, h * 0.75f, w * 0.19f, h * 0.65f, w * 0.19f, h * 0.65f)
            cubicTo(w * 0.16f, h * 0.59f, w * 0.13f, h * 0.57f, w * 0.13f, h * 0.57f)
            moveTo(w * 0.36f, h * 0.72f)
            cubicTo(w * 0.24f, h * 0.69f, w * 0.20f, h * 0.59f, w * 0.20f, h * 0.48f)
            cubicTo(w * 0.20f, h * 0.41f, w * 0.23f, h * 0.35f, w * 0.27f, h * 0.31f)
            lineTo(w * 0.25f, h * 0.19f)
            lineTo(w * 0.37f, h * 0.24f)
            cubicTo(w * 0.45f, h * 0.22f, w * 0.55f, h * 0.22f, w * 0.63f, h * 0.24f)
            lineTo(w * 0.75f, h * 0.19f)
            lineTo(w * 0.73f, h * 0.31f)
            cubicTo(w * 0.77f, h * 0.35f, w * 0.80f, h * 0.41f, w * 0.80f, h * 0.48f)
            cubicTo(w * 0.80f, h * 0.59f, w * 0.76f, h * 0.69f, w * 0.64f, h * 0.72f)
            lineTo(w * 0.64f, h * 0.86f)
        }
        drawPath(path = path, color = tint, style = stroke)
    }
}
