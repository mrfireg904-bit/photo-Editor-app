package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.BackgroundConfig
import com.example.model.EditorScreen
import com.example.model.EditorTool
import com.example.model.OverlayLayer
import com.example.ui.EditorViewModel
import com.example.ui.canvas.CollageEditorCanvas
import com.example.ui.canvas.PhotoEditorCanvas
import com.example.ui.components.AddPhotoToolTray
import com.example.ui.components.BackgroundRemoveTray
import com.example.ui.components.CollageToolTray
import com.example.ui.components.CropToolTray
import com.example.ui.components.ExportBottomSheet
import com.example.ui.components.TextInputDialog
import com.example.ui.components.TextToolTray
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.StudioDivider
import com.example.ui.theme.StudioMuted
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOffWhite
import com.example.ui.theme.StudioSlate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MyApplicationTheme {
                LuminaCutApp()
            }
        }
    }
}

@Composable
fun LuminaCutApp(
    viewModel: EditorViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Zero-permission Android 15 Photo Pickers
    val pickSinglePhoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(viewModel::openPhotoFromUri) }

    val pickCollagePhotos = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris -> if (uris.isNotEmpty()) viewModel.openCollageFromUris(uris) }

    val pickOverlayPhoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(viewModel::addImageOverlayFromUri) }

    val pickCustomBgPhoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(viewModel::setCustomBackgroundFromUri) }

    val pickCellReplacement = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val idx = state.collageState.selectedCellIndex
        if (uri != null && idx >= 0) {
            viewModel.replaceCollageCellFromUri(idx, uri)
        }
    }

    // Predictive Back Handling across screens & contextual tools
    BackHandler(enabled = state.screen != EditorScreen.HOME) {
        if (state.screen == EditorScreen.PHOTO_EDITOR && state.activeTool != EditorTool.NONE) {
            viewModel.selectTool(EditorTool.NONE)
        } else {
            viewModel.navigateHome()
        }
    }

    Scaffold(
        containerColor = StudioObsidian,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        when (state.screen) {
            EditorScreen.HOME -> {
                StudioHomeScreen(
                    onEditPhotoClick = {
                        pickSinglePhoto.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onCreateCollageClick = {
                        pickCollagePhotos.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onDemoPortraitClick = viewModel::openDemoPortrait,
                    onDemoCollageClick = viewModel::openDemoCollage
                )
            }

            EditorScreen.PHOTO_EDITOR, EditorScreen.COLLAGE_EDITOR -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(StudioObsidian)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .navigationBarsPadding()
                ) {
                    // Top Minimal Studio Toolbar
                    EditorTopBar(
                        isCollage = state.screen == EditorScreen.COLLAGE_EDITOR,
                        canUndo = state.canUndo,
                        canRedo = state.canRedo,
                        onBack = {
                            if (state.screen == EditorScreen.PHOTO_EDITOR && state.activeTool != EditorTool.NONE) {
                                viewModel.selectTool(EditorTool.NONE)
                            } else {
                                viewModel.navigateHome()
                            }
                        },
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onCompareStart = { viewModel.setComparingOriginal(true) },
                        onCompareEnd = { viewModel.setComparingOriginal(false) },
                        onExport = { viewModel.setExportDialogVisible(true) }
                    )

                    // Center Interactive Canvas
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (state.screen == EditorScreen.PHOTO_EDITOR) {
                            state.baseBitmap?.let { base ->
                                PhotoEditorCanvas(
                                    baseBitmap = base,
                                    maskBitmap = state.maskBitmap,
                                    blurredBitmap = state.blurredBaseBitmap,
                                    backgroundConfig = state.backgroundConfig,
                                    activeTool = state.activeTool,
                                    bgMode = state.bgMode,
                                    cropState = state.cropState,
                                    layers = state.layers,
                                    selectedLayerId = state.selectedLayerId,
                                    isComparingOriginal = state.isComparingOriginal,
                                    isProcessingCutout = state.isProcessingCutout,
                                    onSelectLayer = viewModel::selectLayer,
                                    onTransformLayer = viewModel::transformLayer,
                                    onDeleteSelectedLayer = viewModel::deleteSelectedLayer,
                                    onEditTextLayer = viewModel::openEditTextDialog,
                                    onCropChange = viewModel::updateCropRect,
                                    onBrushStrokeStart = viewModel::beginBrushStroke,
                                    onBrushPaint = viewModel::paintRefineBrush
                                )
                            }
                        } else {
                            CollageEditorCanvas(
                                collageState = state.collageState,
                                layers = state.layers,
                                selectedLayerId = state.selectedLayerId,
                                onCellTap = viewModel::selectOrSwapCollageCell,
                                onSelectLayer = viewModel::selectLayer,
                                onTransformLayer = viewModel::transformLayer,
                                onDeleteSelectedLayer = viewModel::deleteSelectedLayer,
                                onEditTextLayer = viewModel::openEditTextDialog
                            )
                        }
                    }

                    // Contextual Tool Tray
                    AnimatedVisibility(
                        visible = state.activeTool != EditorTool.NONE,
                        enter = fadeIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + slideOutVertically { it / 2 }
                    ) {
                        when (state.activeTool) {
                            EditorTool.CROP -> CropToolTray(
                                cropState = state.cropState,
                                onSelectRatio = viewModel::setCropAspectRatio,
                                onRotate = viewModel::rotateCrop90,
                                onFlipH = viewModel::toggleCropFlipH,
                                onFlipV = viewModel::toggleCropFlipV,
                                onCancel = { viewModel.selectTool(EditorTool.NONE) },
                                onApply = viewModel::applyCrop
                            )
                            EditorTool.TEXT -> TextToolTray(
                                selectedTextLayer = state.selectedLayer as? OverlayLayer.TextLayer,
                                onAddNewText = viewModel::openNewTextDialog,
                                onEditText = viewModel::openEditTextDialog,
                                onUpdateStyle = viewModel::updateSelectedTextStyle,
                                onBringForward = viewModel::bringSelectedForward,
                                onSendBackward = viewModel::sendSelectedBackward,
                                onDelete = viewModel::deleteSelectedLayer
                            )
                            EditorTool.ADD_PHOTO -> AddPhotoToolTray(
                                selectedImageLayer = state.selectedLayer as? OverlayLayer.ImageLayer,
                                onPickOverlayPhoto = {
                                    pickOverlayPhoto.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onUpdateStyle = viewModel::updateSelectedImageStyle,
                                onBringForward = viewModel::bringSelectedForward,
                                onSendBackward = viewModel::sendSelectedBackward,
                                onDelete = viewModel::deleteSelectedLayer
                            )
                            EditorTool.BG_REMOVE -> BackgroundRemoveTray(
                                bgMode = state.bgMode,
                                backgroundConfig = state.backgroundConfig,
                                hasMask = state.maskBitmap != null,
                                edgeFeather = state.edgeFeather,
                                brushMode = state.brushMode,
                                brushSizeFraction = state.brushSizeFraction,
                                onSelectMode = viewModel::setBgMode,
                                onAutoCutout = { viewModel.runAutoBackgroundRemove() },
                                onPickSolid = viewModel::setSolidBackground,
                                onPickGradient = viewModel::setGradientBackground,
                                onPickCustomImage = {
                                    pickCustomBgPhoto.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onBlurStrengthChange = viewModel::setBlurStrength,
                                onEdgeFeatherChange = viewModel::setEdgeFeather,
                                onBrushModeChange = viewModel::setBrushMode,
                                onBrushSizeChange = viewModel::setBrushSize
                            )
                            EditorTool.COLLAGE -> CollageToolTray(
                                collageState = state.collageState,
                                onSelectTemplate = viewModel::setCollageTemplate,
                                onSelectAspectRatio = viewModel::setCollageAspectRatio,
                                onSpacingChange = viewModel::setCollageSpacing,
                                onCornerRadiusChange = viewModel::setCollageCornerRadius,
                                onBorderColorChange = viewModel::setCollageBorderColor,
                                onReplaceSelectedCell = {
                                    pickCellReplacement.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                            EditorTool.NONE -> Unit
                        }
                    }

                    // Bottom Anchored Tool Dock (5 Core Tools)
                    EditorToolDock(
                        isCollageScreen = state.screen == EditorScreen.COLLAGE_EDITOR,
                        activeTool = state.activeTool,
                        onSelectTool = { tool ->
                            if (tool == EditorTool.COLLAGE && state.screen == EditorScreen.PHOTO_EDITOR) {
                                pickCollagePhotos.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } else {
                                viewModel.selectTool(
                                    if (state.activeTool == tool) EditorTool.NONE else tool
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    if (state.showTextInputDialog) {
        val editing = state.layers
            .filterIsInstance<OverlayLayer.TextLayer>()
            .firstOrNull { it.id == state.editingTextLayerId }
        TextInputDialog(
            initialText = editing?.text.orEmpty(),
            onDismiss = viewModel::dismissTextDialog,
            onConfirm = viewModel::commitTextDialog
        )
    }

    if (state.showExportDialog) {
        val defaultPng = state.backgroundConfig is BackgroundConfig.Transparent
        ExportBottomSheet(
            defaultPng = defaultPng,
            isExporting = state.isExporting,
            onSave = viewModel::exportAndSave,
            onShare = { fmt, q ->
                viewModel.exportAndShare(fmt, q) { intent ->
                    context.startActivity(intent)
                }
            },
            onDismiss = { viewModel.setExportDialogVisible(false) }
        )
    }
}

@Composable
private fun EditorTopBar(
    isCollage: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCompareStart: () -> Unit,
    onCompareEnd: () -> Unit,
    onExport: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = StudioOffWhite)
        }

        if (!isCollage) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("undo_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.cd_undo),
                        tint = if (canUndo) StudioOffWhite else StudioMuted.copy(alpha = 0.35f)
                    )
                }
                IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("redo_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = stringResource(R.string.cd_redo),
                        tint = if (canRedo) StudioOffWhite else StudioMuted.copy(alpha = 0.35f)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    onCompareStart()
                                    tryAwaitRelease()
                                    onCompareEnd()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Compare,
                        contentDescription = stringResource(R.string.cd_compare),
                        tint = StudioOffWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        } else {
            Text(
                text = "Collage Studio",
                style = MaterialTheme.typography.titleMedium,
                color = StudioOffWhite
            )
        }

        Button(
            onClick = onExport,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .padding(end = 4.dp)
                .height(42.dp)
                .testTag("export_button")
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.action_export), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun EditorToolDock(
    isCollageScreen: Boolean,
    activeTool: EditorTool,
    onSelectTool: (EditorTool) -> Unit
) {
    Surface(
        color = StudioObsidian,
        border = BorderStroke(1.dp, StudioDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isCollageScreen) {
                DockItem("Crop", Icons.Rounded.Crop, activeTool == EditorTool.CROP, "dock_crop") {
                    onSelectTool(EditorTool.CROP)
                }
                DockItem("BG Remove", Icons.Rounded.AutoFixHigh, activeTool == EditorTool.BG_REMOVE, "dock_bg_remove") {
                    onSelectTool(EditorTool.BG_REMOVE)
                }
            } else {
                DockItem("Layout", Icons.Rounded.GridView, activeTool == EditorTool.COLLAGE, "dock_collage_layout") {
                    onSelectTool(EditorTool.COLLAGE)
                }
            }
            DockItem("Text", Icons.Rounded.TextFields, activeTool == EditorTool.TEXT, "dock_text") {
                onSelectTool(EditorTool.TEXT)
            }
            DockItem("Add Photo", Icons.Rounded.AddPhotoAlternate, activeTool == EditorTool.ADD_PHOTO, "dock_add_photo") {
                onSelectTool(EditorTool.ADD_PHOTO)
            }
            if (!isCollageScreen) {
                DockItem("Collage", Icons.Rounded.GridView, false, "dock_collage") {
                    onSelectTool(EditorTool.COLLAGE)
                }
            }
        }
    }
}

@Composable
private fun DockItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val tint = if (selected) ElectricCyan else StudioMuted
    Column(
        modifier = Modifier
            .height(58.dp)
            .width(68.dp)
            .clickable(onClick = onClick)
            .background(
                if (selected) ElectricCyan.copy(alpha = 0.12f) else Color.Transparent,
                RoundedCornerShape(14.dp)
            )
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}
