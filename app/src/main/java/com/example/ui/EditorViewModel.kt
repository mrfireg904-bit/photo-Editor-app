package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.BackgroundSegmenter
import com.example.engine.BitmapEngine
import com.example.engine.ExportRenderer
import com.example.model.BackgroundConfig
import com.example.model.BgMode
import com.example.model.BrushMode
import com.example.model.CollageAspectRatio
import com.example.model.CollageCell
import com.example.model.CollageState
import com.example.model.CollageTemplate
import com.example.model.CropAspectRatio
import com.example.model.CropState
import com.example.model.EditorFontChoice
import com.example.model.EditorScreen
import com.example.model.EditorSnapshot
import com.example.model.EditorTool
import com.example.model.EditorUiState
import com.example.model.ExportFormat
import com.example.model.ExportQuality
import com.example.model.OverlayLayer
import com.example.model.TextAlignOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()
    private val maxHistory = 15

    private fun appContext() = getApplication<Application>().applicationContext

    // --- Entry Points ---

    fun openPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val decoded = BitmapEngine.decodeFromUri(appContext(), uri)
            if (decoded != null) {
                loadPhotoIntoEditor(decoded)
            } else {
                showMessage("Could not load selected image")
            }
        }
    }

    fun openDemoPortrait() {
        viewModelScope.launch {
            val decoded = BitmapEngine.decodeFromDrawable(appContext(), R.drawable.img_studio_demo_portrait_1797610101769)
            if (decoded != null) {
                loadPhotoIntoEditor(decoded)
            } else {
                showMessage("Could not load studio demo portrait")
            }
        }
    }

    fun openCollageFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val bitmaps = uris.take(6).mapNotNull { uri ->
                BitmapEngine.decodeFromUri(appContext(), uri, maxDim = 1280)
            }
            if (bitmaps.isEmpty()) {
                showMessage("Could not load selected collage photos")
                return@launch
            }
            val filled = if (bitmaps.size == 1) listOf(bitmaps.first(), bitmaps.first()) else bitmaps
            val template = BitmapEngine.pickTemplateForCount(filled.size)
            undoStack.clear()
            redoStack.clear()
            _uiState.update {
                EditorUiState(
                    screen = EditorScreen.COLLAGE_EDITOR,
                    activeTool = EditorTool.COLLAGE,
                    collageState = CollageState(
                        template = template,
                        cells = filled.map { bmp -> CollageCell(bitmap = bmp) }
                    )
                )
            }
        }
    }

    fun openDemoCollage() {
        viewModelScope.launch {
            val portrait = BitmapEngine.decodeFromDrawable(appContext(), R.drawable.img_studio_demo_portrait_1797610101769, 1024)
            val backdrop = BitmapEngine.decodeFromDrawable(appContext(), R.drawable.img_studio_hero_backdrop_1797610102794, 1024)
            if (portrait == null || backdrop == null) return@launch
            undoStack.clear()
            redoStack.clear()
            _uiState.update {
                EditorUiState(
                    screen = EditorScreen.COLLAGE_EDITOR,
                    activeTool = EditorTool.COLLAGE,
                    collageState = CollageState(
                        template = CollageTemplate.TWO_VERTICAL,
                        cells = listOf(
                            CollageCell(bitmap = portrait),
                            CollageCell(bitmap = backdrop)
                        )
                    )
                )
            }
        }
    }

    private fun loadPhotoIntoEditor(bitmap: Bitmap) {
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            EditorUiState(
                screen = EditorScreen.PHOTO_EDITOR,
                activeTool = EditorTool.NONE,
                baseBitmap = bitmap
            )
        }
    }

    fun navigateHome() {
        undoStack.clear()
        redoStack.clear()
        _uiState.value = EditorUiState(screen = EditorScreen.HOME)
    }

    fun selectTool(tool: EditorTool) {
        _uiState.update { state ->
            if (tool == EditorTool.CROP && state.activeTool != EditorTool.CROP) {
                state.copy(
                    activeTool = tool,
                    cropState = CropState(),
                    selectedLayerId = null
                )
            } else if (tool == EditorTool.NONE) {
                state.copy(activeTool = EditorTool.NONE)
            } else {
                state.copy(activeTool = tool)
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun showMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    // --- Undo / Redo History ---

    private fun pushSnapshot() {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        undoStack.addLast(
            EditorSnapshot(
                baseBitmap = base,
                maskBitmap = state.maskBitmap,
                backgroundConfig = state.backgroundConfig,
                layers = state.layers
            )
        )
        while (undoStack.size > maxHistory) undoStack.removeFirst()
        redoStack.clear()
        syncHistoryFlags()
    }

    fun undo() {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(
            EditorSnapshot(
                baseBitmap = base,
                maskBitmap = state.maskBitmap,
                backgroundConfig = state.backgroundConfig,
                layers = state.layers
            )
        )
        _uiState.update {
            it.copy(
                baseBitmap = prev.baseBitmap,
                maskBitmap = prev.maskBitmap,
                backgroundConfig = prev.backgroundConfig,
                layers = prev.layers,
                selectedLayerId = null
            )
        }
        syncHistoryFlags()
    }

    fun redo() {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(
            EditorSnapshot(
                baseBitmap = base,
                maskBitmap = state.maskBitmap,
                backgroundConfig = state.backgroundConfig,
                layers = state.layers
            )
        )
        _uiState.update {
            it.copy(
                baseBitmap = next.baseBitmap,
                maskBitmap = next.maskBitmap,
                backgroundConfig = next.backgroundConfig,
                layers = next.layers,
                selectedLayerId = null
            )
        }
        syncHistoryFlags()
    }

    private fun syncHistoryFlags() {
        _uiState.update {
            it.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun setComparingOriginal(comparing: Boolean) {
        _uiState.update { it.copy(isComparingOriginal = comparing) }
    }

    // --- Crop Tool ---

    fun updateCropRect(left: Float, top: Float, right: Float, bottom: Float) {
        _uiState.update { state ->
            state.copy(
                cropState = state.cropState.copy(
                    left = left.coerceIn(0f, 0.9f),
                    top = top.coerceIn(0f, 0.9f),
                    right = right.coerceIn(left + 0.1f, 1f),
                    bottom = bottom.coerceIn(top + 0.1f, 1f)
                )
            )
        }
    }

    fun setCropAspectRatio(ratio: CropAspectRatio) {
        val base = _uiState.value.baseBitmap ?: return
        val imgAspect = base.width.toFloat() / base.height.coerceAtLeast(1).toFloat()
        val cropState = if (ratio.ratio == null) {
            _uiState.value.cropState.copy(aspectRatio = ratio, left = 0.05f, top = 0.05f, right = 0.95f, bottom = 0.95f)
        } else {
            val targetNormalizedAspect = ratio.ratio / imgAspect
            var w = 0.9f
            var h = w / targetNormalizedAspect
            if (h > 0.9f) {
                h = 0.9f
                w = h * targetNormalizedAspect
            }
            val cx = 0.5f
            val cy = 0.5f
            _uiState.value.cropState.copy(
                aspectRatio = ratio,
                left = (cx - w / 2f).coerceIn(0f, 0.9f),
                top = (cy - h / 2f).coerceIn(0f, 0.9f),
                right = (cx + w / 2f).coerceIn(0.1f, 1f),
                bottom = (cy + h / 2f).coerceIn(0.1f, 1f)
            )
        }
        _uiState.update { it.copy(cropState = cropState) }
    }

    fun rotateCrop90() {
        _uiState.update { state ->
            state.copy(
                cropState = state.cropState.copy(
                    rotationDegrees = (state.cropState.rotationDegrees + 90) % 360
                )
            )
        }
    }

    fun toggleCropFlipH() {
        _uiState.update { state ->
            state.copy(cropState = state.cropState.copy(flipHorizontal = !state.cropState.flipHorizontal))
        }
    }

    fun toggleCropFlipV() {
        _uiState.update { state ->
            state.copy(cropState = state.cropState.copy(flipVertical = !state.cropState.flipVertical))
        }
    }

    fun applyCrop() {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        val crop = state.cropState
        viewModelScope.launch {
            val cropped = withContext(Dispatchers.Default) {
                BitmapEngine.applyCropAndTransform(base, crop)
            }
            val croppedMask = state.maskBitmap?.let { mask ->
                withContext(Dispatchers.Default) {
                    BitmapEngine.applyCropAndTransform(mask, crop)
                }
            }
            pushSnapshot()
            _uiState.update {
                it.copy(
                    baseBitmap = cropped,
                    maskBitmap = croppedMask,
                    blurredBaseBitmap = null,
                    cropState = CropState(),
                    activeTool = EditorTool.NONE
                )
            }
            showMessage("Crop applied")
        }
    }

    // --- Background Remove & Change (Offline ML Kit + Refine Brush) ---

    fun setBgMode(mode: BgMode) {
        val state = _uiState.value
        if (mode == BgMode.ORIGINAL) {
            pushSnapshot()
            _uiState.update {
                it.copy(
                    bgMode = BgMode.ORIGINAL,
                    backgroundConfig = BackgroundConfig.Original
                )
            }
            return
        }
        if (mode == BgMode.TRANSPARENT) {
            if (state.maskBitmap == null) {
                runAutoBackgroundRemove()
            } else {
                pushSnapshot()
                _uiState.update {
                    it.copy(
                        bgMode = BgMode.TRANSPARENT,
                        backgroundConfig = BackgroundConfig.Transparent
                    )
                }
            }
            return
        }
        if (mode == BgMode.BLUR) {
            ensureMaskThen {
                viewModelScope.launch {
                    val base = _uiState.value.baseBitmap ?: return@launch
                    val blurred = _uiState.value.blurredBaseBitmap ?: withContext(Dispatchers.Default) {
                        BitmapEngine.createBlurredCopy(base, 0.65f)
                    }
                    pushSnapshot()
                    _uiState.update {
                        it.copy(
                            bgMode = BgMode.BLUR,
                            blurredBaseBitmap = blurred,
                            backgroundConfig = BackgroundConfig.BlurOriginal(0.65f)
                        )
                    }
                }
            }
            return
        }
        if (mode == BgMode.REFINE) {
            val base = state.baseBitmap ?: return
            if (state.maskBitmap == null) {
                runAutoBackgroundRemove(switchToMode = BgMode.REFINE)
            } else {
                _uiState.update {
                    it.copy(
                        bgMode = BgMode.REFINE,
                        backgroundConfig = if (it.backgroundConfig == BackgroundConfig.Original) {
                            BackgroundConfig.Transparent
                        } else {
                            it.backgroundConfig
                        }
                    )
                }
            }
            return
        }
        _uiState.update { it.copy(bgMode = mode) }
    }

    private fun ensureMaskThen(block: () -> Unit) {
        if (_uiState.value.maskBitmap != null) {
            block()
        } else {
            runAutoBackgroundRemove(onReady = block)
        }
    }

    fun runAutoBackgroundRemove(
        switchToMode: BgMode = BgMode.TRANSPARENT,
        onReady: (() -> Unit)? = null
    ) {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        if (state.isProcessingCutout) return

        _uiState.update { it.copy(isProcessingCutout = true) }
        viewModelScope.launch {
            val mask = BackgroundSegmenter.generateSubjectMask(base, state.edgeFeather)
            pushSnapshot()
            _uiState.update {
                it.copy(
                    maskBitmap = mask,
                    isProcessingCutout = false,
                    bgMode = switchToMode,
                    backgroundConfig = if (it.backgroundConfig == BackgroundConfig.Original) {
                        BackgroundConfig.Transparent
                    } else {
                        it.backgroundConfig
                    }
                )
            }
            onReady?.invoke()
            showMessage("Background removed offline")
        }
    }

    fun setSolidBackground(colorArgb: Int) {
        ensureMaskThen {
            pushSnapshot()
            _uiState.update {
                it.copy(
                    bgMode = BgMode.SOLID,
                    backgroundConfig = BackgroundConfig.SolidColor(colorArgb)
                )
            }
        }
    }

    fun setGradientBackground(startArgb: Int, endArgb: Int) {
        ensureMaskThen {
            pushSnapshot()
            _uiState.update {
                it.copy(
                    bgMode = BgMode.GRADIENT,
                    backgroundConfig = BackgroundConfig.LinearGradientBg(startArgb, endArgb)
                )
            }
        }
    }

    fun setCustomBackgroundFromUri(uri: Uri) {
        viewModelScope.launch {
            val bmp = BitmapEngine.decodeFromUri(appContext(), uri, maxDim = 1600)
            if (bmp == null) {
                showMessage("Could not load background image")
                return@launch
            }
            ensureMaskThen {
                pushSnapshot()
                _uiState.update {
                    it.copy(
                        bgMode = BgMode.IMAGE,
                        backgroundConfig = BackgroundConfig.CustomImage(bmp)
                    )
                }
            }
        }
    }

    fun setBlurStrength(strength: Float) {
        val base = _uiState.value.baseBitmap ?: return
        _uiState.update {
            it.copy(backgroundConfig = BackgroundConfig.BlurOriginal(strength))
        }
        viewModelScope.launch {
            val blurred = withContext(Dispatchers.Default) {
                BitmapEngine.createBlurredCopy(base, strength)
            }
            _uiState.update { it.copy(blurredBaseBitmap = blurred) }
        }
    }

    fun setEdgeFeather(feather: Float) {
        _uiState.update { it.copy(edgeFeather = feather.coerceIn(0f, 1f)) }
    }

    fun setBrushMode(mode: BrushMode) {
        _uiState.update { it.copy(brushMode = mode) }
    }

    fun setBrushSize(fraction: Float) {
        _uiState.update { it.copy(brushSizeFraction = fraction.coerceIn(0.02f, 0.16f)) }
    }

    fun beginBrushStroke() {
        pushSnapshot()
    }

    fun paintRefineBrush(normX: Float, normY: Float) {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        val currentMask = state.maskBitmap ?: BitmapEngine.createSolidWhiteMask(base.width, base.height)
        val updated = BitmapEngine.paintMaskBrush(
            mask = currentMask,
            normX = normX,
            normY = normY,
            radiusFraction = state.brushSizeFraction,
            isErase = state.brushMode == BrushMode.ERASE
        )
        _uiState.update {
            it.copy(
                maskBitmap = updated,
                backgroundConfig = if (it.backgroundConfig == BackgroundConfig.Original) {
                    BackgroundConfig.Transparent
                } else {
                    it.backgroundConfig
                }
            )
        }
    }

    // --- Text Layers ---

    fun openNewTextDialog() {
        _uiState.update {
            it.copy(showTextInputDialog = true, editingTextLayerId = null)
        }
    }

    fun openEditTextDialog(layerId: String) {
        _uiState.update {
            it.copy(showTextInputDialog = true, editingTextLayerId = layerId)
        }
    }

    fun dismissTextDialog() {
        _uiState.update {
            it.copy(showTextInputDialog = false, editingTextLayerId = null)
        }
    }

    fun commitTextDialog(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            dismissTextDialog()
            return
        }
        val state = _uiState.value
        val editingId = state.editingTextLayerId
        pushSnapshot()
        if (editingId != null) {
            _uiState.update { cur ->
                cur.copy(
                    layers = cur.layers.map { layer ->
                        if (layer is OverlayLayer.TextLayer && layer.id == editingId) {
                            layer.copy(text = cleaned)
                        } else {
                            layer
                        }
                    },
                    selectedLayerId = editingId,
                    showTextInputDialog = false,
                    editingTextLayerId = null
                )
            }
        } else {
            val layer = OverlayLayer.TextLayer(text = cleaned)
            _uiState.update { cur ->
                cur.copy(
                    layers = cur.layers + layer,
                    selectedLayerId = layer.id,
                    activeTool = EditorTool.TEXT,
                    showTextInputDialog = false,
                    editingTextLayerId = null
                )
            }
        }
    }

    fun updateSelectedTextStyle(transform: (OverlayLayer.TextLayer) -> OverlayLayer.TextLayer) {
        val selectedId = _uiState.value.selectedLayerId ?: return
        _uiState.update { cur ->
            cur.copy(
                layers = cur.layers.map { layer ->
                    if (layer is OverlayLayer.TextLayer && layer.id == selectedId) {
                        transform(layer)
                    } else {
                        layer
                    }
                }
            )
        }
    }

    // --- Add Picture Overlay Layers ---

    fun addImageOverlayFromUri(uri: Uri) {
        viewModelScope.launch {
            val bmp = BitmapEngine.decodeFromUri(appContext(), uri, maxDim = 1280)
            if (bmp == null) {
                showMessage("Could not load overlay image")
                return@launch
            }
            pushSnapshot()
            val newLayer = OverlayLayer.ImageLayer(bitmap = bmp)
            _uiState.update { cur ->
                cur.copy(
                    layers = cur.layers + newLayer,
                    selectedLayerId = newLayer.id,
                    activeTool = EditorTool.ADD_PHOTO
                )
            }
        }
    }

    fun updateSelectedImageStyle(transform: (OverlayLayer.ImageLayer) -> OverlayLayer.ImageLayer) {
        val selectedId = _uiState.value.selectedLayerId ?: return
        _uiState.update { cur ->
            cur.copy(
                layers = cur.layers.map { layer ->
                    if (layer is OverlayLayer.ImageLayer && layer.id == selectedId) {
                        transform(layer)
                    } else {
                        layer
                    }
                }
            )
        }
    }

    // --- Layer Selection & Manipulation ---

    fun selectLayer(layerId: String?) {
        _uiState.update { state ->
            val layer = state.layers.firstOrNull { it.id == layerId }
            val nextTool = when (layer) {
                is OverlayLayer.TextLayer -> EditorTool.TEXT
                is OverlayLayer.ImageLayer -> EditorTool.ADD_PHOTO
                null -> state.activeTool
            }
            state.copy(selectedLayerId = layerId, activeTool = nextTool)
        }
    }

    fun transformLayer(layerId: String, deltaNormX: Float, deltaNormY: Float, zoomFactor: Float, deltaRotation: Float) {
        _uiState.update { cur ->
            cur.copy(
                layers = cur.layers.map { layer ->
                    if (layer.id != layerId) return@map layer
                    val nx = (layer.normX + deltaNormX).coerceIn(0.05f, 0.95f)
                    val ny = (layer.normY + deltaNormY).coerceIn(0.05f, 0.95f)
                    val ns = (layer.scale * zoomFactor).coerceIn(0.18f, 2.8f)
                    val nr = layer.rotation + deltaRotation
                    when (layer) {
                        is OverlayLayer.TextLayer -> layer.copy(normX = nx, normY = ny, scale = ns, rotation = nr)
                        is OverlayLayer.ImageLayer -> layer.copy(normX = nx, normY = ny, scale = ns, rotation = nr)
                    }
                }
            )
        }
    }

    fun bringSelectedForward() {
        val id = _uiState.value.selectedLayerId ?: return
        pushSnapshot()
        _uiState.update { cur ->
            val list = cur.layers.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx in 0 until list.lastIndex) {
                val item = list.removeAt(idx)
                list.add(idx + 1, item)
            }
            cur.copy(layers = list)
        }
    }

    fun sendSelectedBackward() {
        val id = _uiState.value.selectedLayerId ?: return
        pushSnapshot()
        _uiState.update { cur ->
            val list = cur.layers.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx > 0) {
                val item = list.removeAt(idx)
                list.add(idx - 1, item)
            }
            cur.copy(layers = list)
        }
    }

    fun deleteSelectedLayer() {
        val id = _uiState.value.selectedLayerId ?: return
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                layers = cur.layers.filterNot { it.id == id },
                selectedLayerId = null
            )
        }
    }

    // --- Collage Controls ---

    fun setCollageTemplate(template: CollageTemplate) {
        _uiState.update { cur ->
            val currentCells = cur.collageState.cells
            val adjusted = if (currentCells.size < template.cellCount && currentCells.isNotEmpty()) {
                val extras = List(template.cellCount - currentCells.size) { idx ->
                    CollageCell(bitmap = currentCells[idx % currentCells.size].bitmap)
                }
                currentCells + extras
            } else {
                currentCells
            }
            cur.copy(
                collageState = cur.collageState.copy(
                    template = template,
                    cells = adjusted,
                    selectedCellIndex = -1
                )
            )
        }
    }

    fun setCollageAspectRatio(ratio: CollageAspectRatio) {
        _uiState.update { cur ->
            cur.copy(collageState = cur.collageState.copy(aspectRatio = ratio))
        }
    }

    fun setCollageSpacing(spacingDp: Float) {
        _uiState.update { cur ->
            cur.copy(collageState = cur.collageState.copy(spacingDp = spacingDp.coerceIn(0f, 24f)))
        }
    }

    fun setCollageCornerRadius(radiusDp: Float) {
        _uiState.update { cur ->
            cur.copy(collageState = cur.collageState.copy(cornerRadiusDp = radiusDp.coerceIn(0f, 36f)))
        }
    }

    fun setCollageBorderColor(colorArgb: Int) {
        _uiState.update { cur ->
            cur.copy(collageState = cur.collageState.copy(borderColorArgb = colorArgb))
        }
    }

    fun selectOrSwapCollageCell(index: Int) {
        _uiState.update { cur ->
            val selected = cur.collageState.selectedCellIndex
            if (selected == -1) {
                cur.copy(collageState = cur.collageState.copy(selectedCellIndex = index))
            } else if (selected == index) {
                cur.copy(collageState = cur.collageState.copy(selectedCellIndex = -1))
            } else {
                val mutable = cur.collageState.cells.toMutableList()
                if (selected in mutable.indices && index in mutable.indices) {
                    val tmp = mutable[selected]
                    mutable[selected] = mutable[index]
                    mutable[index] = tmp
                }
                cur.copy(collageState = cur.collageState.copy(cells = mutable, selectedCellIndex = -1))
            }
        }
    }

    fun replaceCollageCellFromUri(index: Int, uri: Uri) {
        viewModelScope.launch {
            val bmp = BitmapEngine.decodeFromUri(appContext(), uri, maxDim = 1280) ?: return@launch
            _uiState.update { cur ->
                val mutable = cur.collageState.cells.toMutableList()
                if (index in mutable.indices) {
                    mutable[index] = CollageCell(bitmap = bmp)
                } else {
                    mutable.add(CollageCell(bitmap = bmp))
                }
                cur.copy(collageState = cur.collageState.copy(cells = mutable, selectedCellIndex = -1))
            }
        }
    }

    // --- Export & Share ---

    fun setExportDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showExportDialog = visible) }
    }

    fun exportAndSave(format: ExportFormat, quality: ExportQuality) {
        val state = _uiState.value
        _uiState.update { it.copy(isExporting = true) }
        viewModelScope.launch {
            val output = renderCurrentOutput(state)
            if (output == null) {
                _uiState.update { it.copy(isExporting = false, statusMessage = "Nothing to export") }
                return@launch
            }
            val savedUri = ExportRenderer.saveToGallery(appContext(), output, format, quality)
            _uiState.update {
                it.copy(
                    isExporting = false,
                    showExportDialog = false,
                    lastSavedUriString = savedUri?.toString(),
                    statusMessage = if (savedUri != null) {
                        "Saved to Pictures/LuminaCut"
                    } else {
                        "Could not save image"
                    }
                )
            }
        }
    }

    fun exportAndShare(format: ExportFormat, quality: ExportQuality, onShareReady: (Intent) -> Unit) {
        val state = _uiState.value
        _uiState.update { it.copy(isExporting = true) }
        viewModelScope.launch {
            val output = renderCurrentOutput(state)
            if (output == null) {
                _uiState.update { it.copy(isExporting = false) }
                return@launch
            }
            val shareUri = ExportRenderer.createShareCacheUri(appContext(), output, format, quality)
            _uiState.update { it.copy(isExporting = false, showExportDialog = false) }
            if (shareUri != null) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = format.mimeType
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                onShareReady(Intent.createChooser(intent, "Share Edited Image"))
            } else {
                showMessage("Could not prepare share image")
            }
        }
    }

    private suspend fun renderCurrentOutput(state: EditorUiState): Bitmap? =
        withContext(Dispatchers.Default) {
            when (state.screen) {
                EditorScreen.PHOTO_EDITOR -> {
                    val base = state.baseBitmap ?: return@withContext null
                    ExportRenderer.renderPhotoComposition(
                        context = appContext(),
                        baseBitmap = base,
                        maskBitmap = state.maskBitmap,
                        blurredBitmap = state.blurredBaseBitmap,
                        backgroundConfig = state.backgroundConfig,
                        layers = state.layers
                    )
                }
                EditorScreen.COLLAGE_EDITOR -> {
                    if (state.collageState.cells.isEmpty()) return@withContext null
                    ExportRenderer.renderCollageComposition(
                        context = appContext(),
                        collage = state.collageState,
                        layers = state.layers
                    )
                }
                EditorScreen.HOME -> null
            }
        }
}
