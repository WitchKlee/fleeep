package app.fleeep.android.data

import app.fleeep.android.model.Board
import app.fleeep.android.model.BoardViewMode
import app.fleeep.android.model.CanvasPlacement
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

data class BackupImportResult(
    val importedItems: Int,
    val missingAttachments: Int,
    val conflictsPreserved: Int = 0,
    val refreshPending: Boolean = false,
)

internal data class BackupRows(
    val boards: List<Board>,
    val items: List<IdeaItem>,
    val placements: List<CanvasPlacement>,
)

internal object BackupCodec {
    const val MAX_BYTES = 16 * 1024 * 1024
    private const val MAX_ROWS = 20_000
    private const val MAX_TEXT = 1_048_576

    fun read(input: InputStream): String {
        val sink = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val remaining = MAX_BYTES + 1 - sink.size()
            val n = input.read(buffer, 0, minOf(remaining, buffer.size))
            if (n == -1) break
            require(n > 0 && n < remaining)
            sink.write(buffer, 0, n)
        }
        return Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(sink.toByteArray()))
            .toString().removePrefix("\uFEFF")
    }

    fun parse(text: String): BackupRows {
        // Keep the platform JSON parser's call stack bounded. Outside strings this backup is JSON,
        // not the platform tokener's permissive extensions (comments/single quoted strings).
        require(text.length <= MAX_BYTES)
        checkJsonStructure(text)
        val tokener = JSONTokener(text)
        val root = tokener.nextValue() as? JSONObject ?: error("Invalid backup")
        require(tokener.nextClean() == '\u0000')
        require(root.text("app") == "FleeepAndroid" && root.integer("version") == 1L)
        val boards = root.rows("boards") { o ->
            Board(o.id("id"), o.text("name"), o.text("description"),
                BoardViewMode.valueOf(o.text("viewMode")), o.integer("createdAt"), o.integer("updatedAt"))
        }
        val items = root.rows("items") { o ->
            val colors = o.getJSONArray("dominantColors")
            require(colors.length() <= 256)
            val extra = o.text("extraJson")
            checkJsonStructure(extra)
            val extraTokener = JSONTokener(extra)
            val metadata = extraTokener.nextValue() as? JSONObject ?: error("Invalid item metadata")
            require(extraTokener.nextClean() == '\u0000')
            if (metadata.has("mediaPath")) {
                val path = metadata.text("mediaPath")
                require(path.isEmpty() || PrivateMediaFiles.nameOf(path) != null)
            }
            IdeaItem(o.id("id"), ItemType.valueOf(o.text("type")), o.text("title"), o.text("content"),
                extra, List(colors.length()) { colors.get(it) as? String ?: error("Invalid color") },
                o.get("pinned") as? Boolean ?: error("Invalid pin"), emptyList(),
                o.integer("createdAt"), o.integer("updatedAt"))
        }
        val placements = root.rows("placements") { o ->
            val z = o.integer("zIndex")
            require(z in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong())
            CanvasPlacement(o.id("boardId"), o.id("itemId"), o.decimal("x"), o.decimal("y"),
                o.decimal("widthDp").also { require(it > 0f) }, z.toInt())
        }
        val boardIds = boards.mapTo(HashSet()) { it.id }
        val itemIds = items.mapTo(HashSet()) { it.id }
        require(boardIds.size == boards.size && itemIds.size == items.size)
        require(placements.mapTo(HashSet()) { it.boardId to it.itemId }.size == placements.size)
        require(placements.all { it.boardId in boardIds && it.itemId in itemIds })
        return BackupRows(boards, items, placements)
    }

    private fun checkJsonStructure(text: String) {
        var depth = 0
        var string = false
        var escaped = false
        for (c in text) {
            if (string) {
                if (escaped) escaped = false
                else if (c == '\\') escaped = true
                else if (c == '"') string = false
                else require(c >= ' ')
            } else {
                when (c) {
                    '"' -> string = true
                    '{', '[' -> { depth++; require(depth <= 48) }
                    '}', ']' -> { depth--; require(depth >= 0) }
                    '\'', '/', '#', '=', ';', '\u0000' -> error("Invalid JSON")
                }
            }
        }
        require(!string && depth == 0)
    }

    private inline fun <T> JSONObject.rows(key: String, transform: (JSONObject) -> T): List<T> {
        val rows: JSONArray = getJSONArray(key)
        require(rows.length() <= MAX_ROWS)
        return List(rows.length()) { transform(rows.getJSONObject(it)) }
    }

    private fun JSONObject.text(key: String): String =
        (get(key) as? String ?: error("Invalid text")).also { require(it.length <= MAX_TEXT) }

    private fun JSONObject.id(key: String): String = text(key).also {
        require(it.length in 1..128 && it.isNotBlank() && it.none { c -> c < ' ' })
    }

    private fun JSONObject.integer(key: String): Long = when (val value = get(key)) {
        is Int -> value.toLong()
        is Long -> value
        else -> error("Invalid integer")
    }

    private fun JSONObject.decimal(key: String): Float = ((get(key) as? Number)?.toFloat()
        ?: error("Invalid number")).also { require(it.isFinite()) }.let { if (it == 0f) 0f else it }
}
