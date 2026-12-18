package com.example.model

import android.graphics.Bitmap
import androidx.annotation.FontRes
import androidx.compose.ui.graphics.Color
import com.example.R
import java.util.UUID

enum class EditorScreen {
    HOME,
    PHOTO_EDITOR,
    COLLAGE_EDITOR
}

enum class EditorTool(val label: String) {
    NONE("None"),
    CROP("Crop"),
    TEXT("Text"),
    ADD_PHOTO("Add Photo"),
    BG_REMOVE("BG Remove"),
    COLLAGE("Collage")
}

enum class CropAspectRatio(val label: String, val ratio: Float?) {
    FREE("Free", null),
    SQUARE("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    PORTRAIT_3_4("3:4", 3f / 4f),
    STORY_9_16("9:16", 9f / 16f),
    WIDE_16_9("16:9", 16f / 9f)
}

data class CropState(
    val left: Float = 0.06f,
    val top: Float = 0.06f,
    val right: Float = 0.94f,
    val bottom: Float = 0.94f,
    val aspectRatio: CropAspectRatio = CropAspectRatio.FREE,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false
)

enum class EditorFontChoice(
    val displayName: String,
    @FontRes val fontRes: Int
) {
    SANS("Jakarta", R.font.plus_jakarta_sans),
    DISPLAY("Grotesk", R.font.space_grotesk),
    SERIF("Playfair", R.font.playfair_display),
    SCRIPT("Pacifico", R.font.pacifico),
    CONDENSED("Bebas", R.font.bebas_neue),
    MONO("Mono", R.font.roboto_mono)
}

enum class TextAlignOption {
    LEFT,
    CENTER,
    RIGHT
}

sealed interface OverlayLayer {
    val id: String
    val normX: Float // 0..1 relative to canvas width
    val normY: Float // 0..1 relative to canvas height
    val scale: Float
    val rotation: Float

    data class TextLayer(
        override val id: String = UUID.randomUUID().toString(),
        val text: String,
        override val normX: Float = 0.5f,
        override val normY: Float = 0.5f,
        override val scale: Float = 1f,
        override val rotation: Float = 0f,
        val fontChoice: EditorFontChoice = EditorFontChoice.DISPLAY,
        val colorArgb: Int = 0xFFFFFFFF.toInt(),
        val bgPillAlpha: Float = 0f,
        val bgPillColorArgb: Int = 0xFF0A0B0F.toInt(),
        val strokeEnabled: Boolean = false,
        val bold: Boolean = true,
        val italic: Boolean = false,
        val align: TextAlignOption = TextAlignOption.CENTER
    ) : OverlayLayer

    data class ImageLayer(
        override val id: String = UUID.randomUUID().toString(),
        val bitmap: Bitmap,
        override val normX: Float = 0.5f,
        override val normY: Float = 0.5f,
        override val scale: Float = 0.48f,
        override val rotation: Float = 0f,
        val opacity: Float = 1f,
        val cornerRadiusFraction: Float = 0.06f,
        val flipHorizontal: Boolean = false
    ) : OverlayLayer
}

enum class BgMode(val label: String) {
    ORIGINAL("Original"),
    TRANSPARENT("Transparent"),
    SOLID("Color"),
    GRADIENT("Gradient"),
    BLUR("Blur"),
    IMAGE("Image"),
    REFINE("Refine")
}

sealed interface BackgroundConfig {
    data object Original : BackgroundConfig
    data object Transparent : BackgroundConfig
    data class SolidColor(val colorArgb: Int) : BackgroundConfig
    data class LinearGradientBg(val startArgb: Int, val endArgb: Int) : BackgroundConfig
    data class BlurOriginal(val blurStrength: Float = 0.65f) : BackgroundConfig
    data class CustomImage(val bitmap: Bitmap) : BackgroundConfig
}

enum class BrushMode {
    ERASE,
    RESTORE
}

enum class CollageTemplate(val label: String, val cellCount: Int) {
    TWO_VERTICAL("2 Split V", 2),
    TWO_HORIZONTAL("2 Split H", 2),
    THREE_LEFT("3 Hero L", 3),
    THREE_TOP("3 Hero T", 3),
    FOUR_GRID("4 Grid", 4),
    SIX_GRID("6 Grid", 6)
}

enum class CollageAspectRatio(val label: String, val ratio: Float) {
    SQUARE("1:1", 1f),
    PORTRAIT("4:5", 4f / 5f),
    STORY("9:16", 9f / 16f),
    LANDSCAPE("16:9", 16f / 9f)
}

data class CollageCell(
    val id: String = UUID.randomUUID().toString(),
    val bitmap: Bitmap,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f
)

data class CollageState(
    val template: CollageTemplate = CollageTemplate.TWO_VERTICAL,
    val cells: List<CollageCell> = emptyList(),
    val selectedCellIndex: Int = -1,
    val spacingDp: Float = 6f,
    val cornerRadiusDp: Float = 14f,
    val borderColorArgb: Int = 0xFF0A0B0F.toInt(),
    val aspectRatio: CollageAspectRatio = CollageAspectRatio.SQUARE
)

enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
    PNG("png", "image/png", "PNG (Transparent)"),
    JPEG("jpg", "image/jpeg", "JPEG (Compact)")
}

enum class ExportQuality(val label: String, val jpegQuality: Int) {
    STANDARD("Standard", 82),
    HIGH("High", 92),
    MAXIMUM("Max", 100)
}

data class EditorSnapshot(
    val baseBitmap: Bitmap,
    val maskBitmap: Bitmap?,
    val backgroundConfig: BackgroundConfig,
    val layers: List<OverlayLayer>
)

data class StudioSwatches(
    val solids: List<Color>,
    val gradients: List<Pair<Color, Color>>,
    val textColors: List<Color>
)

object EditorPresets {
    val swatches = StudioSwatches(
        solids = listOf(
            Color(0xFFFFFFFF),
            Color(0xFF0A0B0F),
            Color(0xFF00D4FF),
            Color(0xFF7C6CFF),
            Color(0xFFFF5C7A),
            Color(0xFF22D3A6),
            Color(0xFFFFC857),
            Color(0xFFE9E2D7),
            Color(0xFF1F2A44),
            Color(0xFF2D1E2F)
        ),
        gradients = listOf(
            Color(0xFF00D4FF) to Color(0xFF7C6CFF),
            Color(0xFFFF5C7A) to Color(0xFFFFC857),
            Color(0xFF12C2E9) to Color(0xFFF64F59),
            Color(0xFF0F2027) to Color(0xFF2C5364),
            Color(0xFF232526) to Color(0xFF414345),
            Color(0xFF06D6A0) to Color(0xFF118AB2),
            Color(0xFF654EA3) to Color(0xFFEAAFC8)
        ),
        textColors = listOf(
            Color(0xFFFFFFFF),
            Color(0xFF0A0B0F),
            Color(0xFF00D4FF),
            Color(0xFFFFC857),
            Color(0xFFFF5C7A),
            Color(0xFF22D3A6),
            Color(0xFF7C6CFF),
            Color(0xFFFFE5A3)
        )
    )
}

data class EditorUiState(
    val screen: EditorScreen = EditorScreen.HOME,
    val activeTool: EditorTool = EditorTool.NONE,
    val baseBitmap: Bitmap? = null,
    val maskBitmap: Bitmap? = null,
    val blurredBaseBitmap: Bitmap? = null,
    val backgroundConfig: BackgroundConfig = BackgroundConfig.Original,
    val bgMode: BgMode = BgMode.ORIGINAL,
    val edgeFeather: Float = 0.25f,
    val brushMode: BrushMode = BrushMode.ERASE,
    val brushSizeFraction: Float = 0.065f,
    val cropState: CropState = CropState(),
    val layers: List<OverlayLayer> = emptyList(),
    val selectedLayerId: String? = null,
    val collageState: CollageState = CollageState(),
    val isComparingOriginal: Boolean = false,
    val isProcessingCutout: Boolean = false,
    val isExporting: Boolean = false,
    val showExportDialog: Boolean = false,
    val showTextInputDialog: Boolean = false,
    val editingTextLayerId: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val statusMessage: String? = null,
    val lastSavedUriString: String? = null
) {
    val selectedLayer: OverlayLayer?
        get() = layers.firstOrNull { it.id == selectedLayerId }
}
