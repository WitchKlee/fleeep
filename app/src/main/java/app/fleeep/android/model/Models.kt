package app.fleeep.android.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ItemType(val label: String, val pluralLabel: String) {
    NOTE("笔记", "笔记"),
    LIST("清单", "清单"),
    IMAGE("图片", "图片"),
    LINK("链接", "链接"),
    PALETTE("色卡", "色卡"),
    QUOTE("摘录", "摘录"),
    VOICE("语音", "语音"),
    SKETCH("手绘", "手绘");

    companion object {
        fun fromName(name: String): ItemType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NOTE
    }
}

enum class BoardViewMode {
    GRID, CANVAS;

    companion object {
        fun fromName(name: String): BoardViewMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: GRID
    }
}

enum class SortOrder(val label: String) {
    NEWEST("最新优先"),
    OLDEST("最早优先"),
    PINNED_FIRST("置顶优先")
}

data class ChecklistEntry(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val checked: Boolean = false
)

data class SketchPoint(val x: Float, val y: Float)

data class SketchStroke(
    val colorHex: String = "#111111",
    val width: Float = 6f,
    val points: List<SketchPoint> = emptyList()
)

data class IdeaItem(
    val id: String = UUID.randomUUID().toString(),
    val type: ItemType,
    val title: String = "",
    val content: String = "",
    val extraJson: String = "{}",
    val dominantColors: List<String> = emptyList(),
    val pinned: Boolean = false,
    val boardIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    private val extraObj: JSONObject
        get() = try {
            JSONObject(extraJson.ifBlank { "{}" })
        } catch (_: Exception) {
            JSONObject()
        }

    // Checklist helpers
    fun checklistEntries(): List<ChecklistEntry> {
        val arr = extraObj.optJSONArray("entries") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ChecklistEntry(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        text = o.optString("text", ""),
                        checked = o.optBoolean("checked", false)
                    )
                )
            }
        }
    }

    // Link helpers
    fun linkUrl(): String = extraObj.optString("url", "")
    fun linkDomain(): String = extraObj.optString("domain", "").ifBlank {
        val url = linkUrl()
        url.removePrefix("https://").removePrefix("http://").removePrefix("www.")
            .substringBefore("/").substringBefore("?")
    }

    // Quote helpers
    fun quoteAuthor(): String = extraObj.optString("author", "")
    fun quoteBgHex(): String = extraObj.optString("bgHex", "#F7CCD4")

    // Palette helpers
    fun paletteColors(): List<String> {
        val arr = extraObj.optJSONArray("colors") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val hex = arr.optString(i, "").trim()
                if (hex.isNotEmpty()) add(hex)
            }
        }
    }

    // Media helpers (Image / Voice / Sketch)
    fun mediaPath(): String = extraObj.optString("mediaPath", "")
    fun audioDurationMs(): Long = extraObj.optLong("durationMs", 0L)
    fun audioWaveform(): List<Float> {
        val arr = extraObj.optJSONArray("waveform") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                add(arr.optDouble(i, 0.3).toFloat().coerceIn(0.08f, 1f))
            }
        }
    }

    // Sketch strokes
    fun sketchStrokes(): List<SketchStroke> {
        val arr = extraObj.optJSONArray("strokes") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ptsArr = o.optJSONArray("points") ?: continue
                val pts = buildList {
                    for (j in 0 until ptsArr.length()) {
                        val p = ptsArr.optJSONArray(j) ?: continue
                        if (p.length() >= 2) {
                            add(SketchPoint(p.optDouble(0).toFloat(), p.optDouble(1).toFloat()))
                        }
                    }
                }
                add(
                    SketchStroke(
                        colorHex = o.optString("color", "#111111"),
                        width = o.optDouble("width", 6.0).toFloat(),
                        points = pts
                    )
                )
            }
        }
    }

    companion object {
        fun encodeChecklist(entries: List<ChecklistEntry>): String {
            val arr = JSONArray()
            entries.forEach { e ->
                arr.put(JSONObject().apply {
                    put("id", e.id)
                    put("text", e.text)
                    put("checked", e.checked)
                })
            }
            return JSONObject().put("entries", arr).toString()
        }

        fun encodeLink(url: String, domain: String = "", mediaPath: String = ""): String {
            return JSONObject().apply {
                put("url", url.trim())
                if (domain.isNotBlank()) put("domain", domain.trim())
                if (mediaPath.isNotBlank()) put("mediaPath", mediaPath)
            }.toString()
        }

        fun encodeQuote(author: String, bgHex: String): String {
            return JSONObject().apply {
                put("author", author.trim())
                put("bgHex", bgHex)
            }.toString()
        }

        fun encodePalette(colors: List<String>): String {
            val arr = JSONArray()
            colors.forEach { arr.put(it.uppercase()) }
            return JSONObject().put("colors", arr).toString()
        }

        fun encodeMedia(
            mediaPath: String,
            durationMs: Long = 0L,
            waveform: List<Float> = emptyList()
        ): String {
            return JSONObject().apply {
                put("mediaPath", mediaPath)
                if (durationMs > 0L) put("durationMs", durationMs)
                if (waveform.isNotEmpty()) {
                    val arr = JSONArray()
                    waveform.forEach { arr.put(it.toDouble()) }
                    put("waveform", arr)
                }
            }.toString()
        }

        fun encodeSketch(mediaPath: String, strokes: List<SketchStroke>): String {
            val arr = JSONArray()
            strokes.forEach { s ->
                val pts = JSONArray()
                s.points.forEach { p ->
                    pts.put(JSONArray().put(p.x.toDouble()).put(p.y.toDouble()))
                }
                arr.put(JSONObject().apply {
                    put("color", s.colorHex)
                    put("width", s.width.toDouble())
                    put("points", pts)
                })
            }
            return JSONObject().apply {
                put("mediaPath", mediaPath)
                put("strokes", arr)
            }.toString()
        }
    }
}

data class Board(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val viewMode: BoardViewMode = BoardViewMode.GRID,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CanvasPlacement(
    val boardId: String,
    val itemId: String,
    val x: Float = 24f,
    val y: Float = 24f,
    val widthDp: Float = 175f,
    val zIndex: Int = 0
)
