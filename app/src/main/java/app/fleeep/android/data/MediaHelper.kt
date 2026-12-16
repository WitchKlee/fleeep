package app.fleeep.android.data

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import app.fleeep.android.model.Board
import app.fleeep.android.model.CanvasPlacement
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.model.SketchStroke
import app.fleeep.android.util.ColorUtils
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

class MediaHelper(private val context: Context) {

    private val exportDir: File
        get() = File(context.cacheDir, "exports").apply { mkdirs() }

    fun resolveMediaFile(relativePath: String): File? {
        return PrivateMediaFiles.resolve(context.filesDir, relativePath)
    }

    fun newAudioFile(): Pair<String, File> {
        val file = PrivateMediaFiles.allocate(context.filesDir, "voice", "m4a")
        return "media/${file.name}" to file
    }

    /**
     * Copies an imported image Uri into app-private storage (scaled down to max 1600px)
     * and returns Pair(relativePath, extractedDominantColors).
     */
    fun importImageFromUri(uri: Uri): Pair<String, List<String>>? {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return null
        var staged: File? = null
        return try {
            val sample = File.createTempFile("fleeep-photo-", ".part", context.cacheDir)
            staged = sample
            val stream = context.contentResolver.openInputStream(uri) ?: return null
            stream.use { input ->
                FileOutputStream(sample).use { output ->
                    val buf = ByteArray(8192)
                    var copied = 0
                    while (true) {
                        val n = input.read(buf)
                        if (n == -1) break
                        require(n > 0 && n <= MAX_IMAGE_INPUT - copied)
                        output.write(buf, 0, n)
                        copied += n
                    }
                }
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sample.path, bounds)
            require(bounds.outWidth in 1..32768 && bounds.outHeight in 1..32768)
            val largest = max(bounds.outWidth, bounds.outHeight)
            val options = BitmapFactory.Options().apply {
                inSampleSize = 1
                while (largest / inSampleSize > 2048) inSampleSize *= 2
            }
            val raw = BitmapFactory.decodeFile(sample.path, options) ?: return null
            try {
                saveBitmapAsMedia(raw, "img")
            } finally {
                raw.recycle()
            }
        } catch (_: Exception) {
            null
        } finally {
            staged?.delete()
        }
    }

    fun saveBitmapAsMedia(bitmap: Bitmap, prefix: String = "img"): Pair<String, List<String>> {
        val maxDim = 1600
        val scale = min(1f, maxDim.toFloat() / max(bitmap.width, bitmap.height).coerceAtLeast(1))
        val target = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        try {
            val colors = ColorUtils.extractPaletteFromBitmap(target, 5)
            val file = PrivateMediaFiles.allocate(context.filesDir, prefix, "png")
            PrivateMediaFiles.write(file) { target.compress(Bitmap.CompressFormat.PNG, 92, it) }
            return "media/${file.name}" to colors
        } finally {
            if (target != bitmap) target.recycle()
        }
    }

    /**
     * Renders vector sketch strokes onto a crisp white PNG bitmap and saves to media/.
     */
    fun renderAndSaveSketch(
        strokes: List<SketchStroke>,
        width: Int = 960,
        height: Int = 720
    ): Pair<String, List<String>> {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(AndroidColor.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val usedColors = LinkedHashSet<String>()
        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val argb = ColorUtils.parseHexOrNull(stroke.colorHex) ?: AndroidColor.BLACK
            usedColors.add(ColorUtils.intToHex(argb))
            paint.color = argb
            paint.strokeWidth = stroke.width * 2f

            if (stroke.points.size == 1) {
                val p = stroke.points.first()
                canvas.drawPoint(p.x * width, p.y * height, paint)
            } else {
                val path = Path()
                val first = stroke.points.first()
                path.moveTo(first.x * width, first.y * height)
                for (i in 1 until stroke.points.size) {
                    val prev = stroke.points[i - 1]
                    val curr = stroke.points[i]
                    val midX = ((prev.x + curr.x) / 2f) * width
                    val midY = ((prev.y + curr.y) / 2f) * height
                    path.quadTo(prev.x * width, prev.y * height, midX, midY)
                }
                val last = stroke.points.last()
                path.lineTo(last.x * width, last.y * height)
                canvas.drawPath(path, paint)
            }
        }

        try {
            val file = PrivateMediaFiles.allocate(context.filesDir, "sketch", "png")
            PrivateMediaFiles.write(file) { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
            return "media/${file.name}" to usedColors.toList().ifEmpty { listOf("#111111") }
        } finally {
            bmp.recycle()
        }
    }

    /**
     * Generates a tasteful sample foggy landscape photo on first launch so the starter feed looks authentic.
     */
    fun createStarterSampleImage(variant: Int): Pair<String, List<String>> {
        val w = 800
        val h = if (variant == 0) 560 else 760
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        if (variant == 0) {
            // Misty architectural bridge / fog aesthetic
            val skyColors = intArrayOf(0xFFEAECE8.toInt(), 0xFFC5CCC6.toInt(), 0xFF8B968F.toInt(), 0xFF47524C.toInt())
            val bandH = h / 4f
            skyColors.forEachIndexed { idx, col ->
                paint.color = col
                canvas.drawRect(0f, idx * bandH, w.toFloat(), (idx + 1) * bandH + 4f, paint)
            }
            // Soft misty hills
            paint.color = 0xFF66706A.toInt()
            val hill = Path().apply {
                moveTo(0f, h * 0.65f)
                cubicTo(w * 0.25f, h * 0.48f, w * 0.6f, h * 0.72f, w.toFloat(), h * 0.56f)
                lineTo(w.toFloat(), h.toFloat())
                lineTo(0f, h.toFloat())
                close()
            }
            canvas.drawPath(hill, paint)
            // Minimalist horizon line & reflection
            paint.color = 0xFF2F3530.toInt()
            canvas.drawRect(0f, h * 0.72f, w.toFloat(), h * 0.76f, paint)
            paint.color = 0x55FFFFFF
            canvas.drawCircle(w * 0.72f, h * 0.26f, 52f, paint)
        } else {
            // Warm studio minimal poster aesthetic
            paint.color = 0xFFDFE9EC.toInt()
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            paint.color = 0xFF9EBAC2.toInt()
            canvas.drawCircle(w * 0.5f, h * 0.44f, 185f, paint)
            paint.color = 0xFF4F7682.toInt()
            canvas.drawRoundRect(RectF(w * 0.16f, h * 0.40f, w * 0.84f, h * 0.54f), 24f, 24f, paint)
            paint.color = 0xFFEFECE6.toInt()
            canvas.drawRoundRect(RectF(w * 0.28f, h * 0.60f, w * 0.72f, h * 0.92f), 80f, 80f, paint)
        }

        val res = saveBitmapAsMedia(bmp, "sample$variant")
        bmp.recycle()
        return res
    }

    /**
     * Exports a Palette card as a shareable high-res PNG image.
     */
    fun exportPaletteBitmap(title: String, colors: List<String>): Bitmap {
        val w = 1080
        val stripH = 190
        val headerH = 150
        val h = headerH + colors.size.coerceAtLeast(1) * stripH + 80
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(AndroidColor.parseColor("#FAFAFA"))

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#111111")
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(title.ifBlank { "色卡" }, 64f, 96f, titlePaint)

        val cardLeft = 64f
        val cardRight = w - 64f
        val topY = headerH.toFloat()
        val rect = RectF(cardLeft, topY, cardRight, topY + colors.size * stripH)
        val clipPath = Path().apply { addRoundRect(rect, 44f, 44f, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(clipPath)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val hexPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 36f
            typeface = Typeface.MONOSPACE
        }
        colors.forEachIndexed { idx, hex ->
            val argb = ColorUtils.parseHexOrNull(hex) ?: AndroidColor.LTGRAY
            fillPaint.color = argb
            val y0 = topY + idx * stripH
            canvas.drawRect(cardLeft, y0, cardRight, y0 + stripH, fillPaint)
            hexPaint.color = if (ColorUtils.relativeLuminance(argb) > 0.34) {
                AndroidColor.parseColor("#1A1A1A")
            } else {
                AndroidColor.parseColor("#FAFAFA")
            }
            canvas.drawText(hex.uppercase(), cardLeft + 44f, y0 + stripH * 0.62f, hexPaint)
        }
        canvas.restore()

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#999999")
            textSize = 28f
        }
        canvas.drawText("Fleeep · 灵感色卡", 64f, h - 28f, footerPaint)
        return bmp
    }

    /**
     * Exports a Board moodboard canvas as a clean high-res PNG image.
     */
    fun exportMoodboardBitmap(
        board: Board,
        items: List<IdeaItem>,
        placements: Map<String, CanvasPlacement>
    ): Bitmap {
        val scale = 2.6f
        val padding = 80f
        var maxX = 420f
        var maxY = 580f
        items.forEachIndexed { idx, item ->
            val p = placements[item.id] ?: CanvasPlacement(
                boardId = board.id,
                itemId = item.id,
                x = 24f + (idx % 2) * 195f,
                y = 24f + (idx / 2) * 220f,
                widthDp = 175f
            )
            maxX = max(maxX, p.x + p.widthDp + 40f)
            maxY = max(maxY, p.y + 240f)
        }

        val w = ((maxX * scale) + padding * 2).toInt().coerceIn(1080, 2400)
        val h = ((maxY * scale) + padding * 2 + 120).toInt().coerceIn(1350, 3200)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(AndroidColor.parseColor("#FAFAFA"))

        // Subtle dot grid
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#DCDCDC")
        }
        val step = 56f
        var gx = step
        while (gx < w) {
            var gy = step
            while (gy < h) {
                canvas.drawCircle(gx, gy, 3f, dotPaint)
                gy += step
            }
            gx += step
        }

        // Title header
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#111111")
            textSize = 56f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(board.name, padding, padding + 42f, titlePaint)

        val sorted = items.sortedBy { placements[it.id]?.zIndex ?: 0 }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = AndroidColor.parseColor("#EAEAEA")
        }
        val cardTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#111111")
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cardBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#555555")
            textSize = 26f
        }

        val topOffset = padding + 90f
        sorted.forEachIndexed { idx, item ->
            val p = placements[item.id] ?: CanvasPlacement(
                boardId = board.id,
                itemId = item.id,
                x = 24f + (idx % 2) * 195f,
                y = 24f + (idx / 2) * 220f,
                widthDp = 175f
            )
            val left = padding + p.x * scale
            val top = topOffset + p.y * scale
            val cardW = p.widthDp * scale
            val cardH = when (item.type) {
                ItemType.PALETTE -> (item.paletteColors().size.coerceAtLeast(3) * 68f) + 96f
                ItemType.IMAGE, ItemType.SKETCH -> cardW * 0.88f + 72f
                else -> 280f
            }
            val rect = RectF(left, top, left + cardW, top + cardH)
            cardBgPaint.color = if (item.type == ItemType.QUOTE) {
                ColorUtils.parseHexOrNull(item.quoteBgHex()) ?: AndroidColor.parseColor("#F7CCD4")
            } else {
                AndroidColor.WHITE
            }
            canvas.drawRoundRect(rect, 36f, 36f, cardBgPaint)
            canvas.drawRoundRect(rect, 36f, 36f, borderPaint)

            val clip = Path().apply { addRoundRect(rect, 36f, 36f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clip)

            when (item.type) {
                ItemType.PALETTE -> {
                    val cols = item.paletteColors()
                    val rowH = 68f
                    cols.forEachIndexed { ci, hex ->
                        val cp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = ColorUtils.parseHexOrNull(hex) ?: AndroidColor.GRAY
                        }
                        canvas.drawRect(left, top + ci * rowH, left + cardW, top + (ci + 1) * rowH, cp)
                    }
                    canvas.drawText(
                        item.title.ifBlank { "色卡" }.take(18),
                        left + 26f,
                        top + cols.size * rowH + 58f,
                        cardTitlePaint
                    )
                }
                ItemType.IMAGE, ItemType.SKETCH -> {
                    val file = resolveMediaFile(item.mediaPath())
                    val imgH = cardW * 0.85f
                    if (file != null) {
                        val imgBmp = BitmapFactory.decodeFile(file.absolutePath)
                        if (imgBmp != null) {
                            canvas.drawBitmap(
                                imgBmp,
                                null,
                                RectF(left, top, left + cardW, top + imgH),
                                null
                            )
                            imgBmp.recycle()
                        }
                    }
                    if (item.title.isNotBlank()) {
                        canvas.drawText(item.title.take(18), left + 24f, top + imgH + 46f, cardTitlePaint)
                    }
                }
                else -> {
                    val heading = item.title.ifBlank { item.type.label }
                    canvas.drawText(heading.take(18), left + 28f, top + 56f, cardTitlePaint)
                    val body = item.content.ifBlank { item.linkDomain() }
                    val lines = body.chunked(18).take(4)
                    lines.forEachIndexed { li, line ->
                        canvas.drawText(line, left + 28f, top + 104f + li * 36f, cardBodyPaint)
                    }
                }
            }
            canvas.restore()
        }

        return bmp
    }

    /**
     * Saves a Bitmap to the Android Gallery (Pictures/Fleeep) and returns whether it succeeded.
     */
    fun saveBitmapToGallery(bitmap: Bitmap, displayName: String): Boolean {
        val resolver = context.contentResolver
        var created: Uri? = null
        return try {
            val filename = "${displayName.replace(Regex("[^a-zA-Z0-9\\u4e00-\\u9fa5_-]"), "_")}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Fleeep")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            created = uri
            val output = resolver.openOutputStream(uri, "wt") ?: error("Gallery output unavailable")
            output.use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 95, it)) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                check(resolver.update(uri, values, null, null) > 0)
            }
            true
        } catch (_: Exception) {
            created?.let { runCatching { resolver.delete(it, null, null) } }
            false
        }
    }

    /**
     * Shares a Bitmap via Android's native Share Sheet using FileProvider.
     */
    fun shareBitmap(bitmap: Bitmap, namePrefix: String) {
        val prefix = namePrefix.replace(Regex("[^A-Za-z0-9_]"), "_").take(40)
        val file = File(exportDir, "${prefix}_${UUID.randomUUID()}.png")
        PrivateMediaFiles.write(file) { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "分享图片").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private companion object {
        const val MAX_IMAGE_INPUT = 24 * 1024 * 1024
    }
}
