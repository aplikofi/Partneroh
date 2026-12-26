package com.personalvault.ui.screens.money

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.OverviewCardConfigEntity
import com.personalvault.data.local.entity.OverviewCardKey
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.theme.BorderOutline
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.ElevatedSurface
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.OnPrimaryMint
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

@Composable
fun CustomizeOverviewScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }
    val viewModel: CustomizeOverviewViewModel = viewModel(
        factory = CustomizeOverviewViewModel.provideFactory(container.moneyRepository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var localConfigs by remember { mutableStateOf(uiState.configs) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeights = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(uiState.configs) {
        if (draggingKey == null) {
            localConfigs = uiState.configs
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DeepObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepObsidian)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = CrispWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Text(
                    text = "Customize overview",
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                // Balance right space to keep title centered
                Spacer(modifier = Modifier.size(48.dp))
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepObsidian)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = { viewModel.onRestoreDefaults() },
                    enabled = !uiState.isDefault,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElevatedSteel,
                        contentColor = CrispWhite,
                        disabledContainerColor = SlateGraphite,
                        disabledContentColor = SlateGray
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderOutline, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = "Restore defaults",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Drag to reorder. Switch a card off to hide it. New cards are added at the end for everyone who already uses the app.",
                color = SlateGray,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SlateGraphite)
                    .border(1.dp, BorderOutline, RoundedCornerShape(18.dp))
            ) {
                localConfigs.forEachIndexed { index, config ->
                    val cardMeta = OverviewCardKey.fromKey(config.cardKey)
                    if (cardMeta != null) {
                        key(config.cardKey) {
                            val isDragging = draggingKey == config.cardKey
                            CustomizeCardRow(
                                config = config,
                                title = cardMeta.title,
                                description = cardMeta.description,
                                isDragging = isDragging,
                                dragTranslationY = if (isDragging) dragOffsetY else 0f,
                                onMeasuredHeight = { height ->
                                    rowHeights[config.cardKey] = height
                                },
                                onDragStart = {
                                    draggingKey = config.cardKey
                                    dragOffsetY = 0f
                                },
                                onDrag = { deltaY ->
                                    dragOffsetY += deltaY
                                    val currentIndex = localConfigs.indexOfFirst { it.cardKey == config.cardKey }
                                    if (currentIndex != -1) {
                                        val currH = (rowHeights[config.cardKey] ?: 160).toFloat()
                                        if (dragOffsetY > currH * 0.55f && currentIndex < localConfigs.lastIndex) {
                                            val nextKey = localConfigs[currentIndex + 1].cardKey
                                            val nextH = (rowHeights[nextKey] ?: 160).toFloat()
                                            localConfigs = localConfigs.toMutableList().apply {
                                                val moved = removeAt(currentIndex)
                                                add(currentIndex + 1, moved)
                                            }
                                            dragOffsetY -= nextH
                                        } else if (dragOffsetY < -currH * 0.55f && currentIndex > 0) {
                                            val prevKey = localConfigs[currentIndex - 1].cardKey
                                            val prevH = (rowHeights[prevKey] ?: 160).toFloat()
                                            localConfigs = localConfigs.toMutableList().apply {
                                                val moved = removeAt(currentIndex)
                                                add(currentIndex - 1, moved)
                                            }
                                            dragOffsetY += prevH
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggingKey = null
                                    dragOffsetY = 0f
                                    viewModel.onSaveOrder(localConfigs)
                                },
                                onToggle = { checked ->
                                    localConfigs = localConfigs.map {
                                        if (it.cardKey == config.cardKey) it.copy(isVisible = checked) else it
                                    }
                                    viewModel.onToggleVisibility(config.cardKey, checked)
                                }
                            )

                            if (index < localConfigs.lastIndex) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = BorderOutline
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CustomizeCardRow(
    config: OverviewCardConfigEntity,
    title: String,
    description: String,
    isDragging: Boolean,
    dragTranslationY: Float,
    onMeasuredHeight: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                translationY = dragTranslationY
            }
            .background(if (isDragging) ElevatedSurface else SlateGraphite)
            .onGloballyPositioned { coords ->
                onMeasuredHeight(coords.size.height)
            }
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .pointerInput(config.cardKey) {
                    detectDragGestures(
                        onDragStart = { currentOnDragStart() },
                        onDragEnd = { currentOnDragEnd() },
                        onDragCancel = { currentOnDragEnd() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            currentOnDrag(dragAmount.y)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = FormIcons.DragHandle,
                contentDescription = "Reorder $title",
                tint = if (isDragging) FocusEmerald else SlateGray,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                color = SlateGray,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Switch(
            checked = config.isVisible,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnPrimaryMint,
                checkedTrackColor = FocusEmerald,
                checkedBorderColor = FocusEmerald,
                uncheckedThumbColor = SlateGray,
                uncheckedTrackColor = ElevatedSteel,
                uncheckedBorderColor = BorderOutline
            )
        )
    }
}

