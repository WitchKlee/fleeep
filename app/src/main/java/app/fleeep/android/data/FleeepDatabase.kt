package app.fleeep.android.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import app.fleeep.android.model.Board
import app.fleeep.android.model.BoardViewMode
import app.fleeep.android.model.CanvasPlacement
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import org.json.JSONArray
import org.json.JSONObject

class FleeepDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE items (
                id TEXT PRIMARY KEY,
                type TEXT NOT NULL,
                title TEXT NOT NULL DEFAULT '',
                content TEXT NOT NULL DEFAULT '',
                extra_json TEXT NOT NULL DEFAULT '{}',
                dominant_colors TEXT NOT NULL DEFAULT '[]',
                pinned INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE boards (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                view_mode TEXT NOT NULL DEFAULT 'GRID',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE board_items (
                board_id TEXT NOT NULL,
                item_id TEXT NOT NULL,
                pos_x REAL NOT NULL DEFAULT 24.0,
                pos_y REAL NOT NULL DEFAULT 24.0,
                width_dp REAL NOT NULL DEFAULT 175.0,
                z_index INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY (board_id, item_id),
                FOREIGN KEY (board_id) REFERENCES boards(id) ON DELETE CASCADE,
                FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_items_updated ON items(updated_at DESC)")
        db.execSQL("CREATE INDEX idx_board_items_board ON board_items(board_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Initial version 1
    }

    fun getAllItems(): List<IdeaItem> {
        val db = readableDatabase
        val boardMap = mutableMapOf<String, MutableList<String>>()
        db.rawQuery("SELECT board_id, item_id FROM board_items", null).use { c ->
            while (c.moveToNext()) {
                boardMap.getOrPut(c.getString(1)) { mutableListOf() }.add(c.getString(0))
            }
        }

        val list = mutableListOf<IdeaItem>()
        db.rawQuery(
            "SELECT id, type, title, content, extra_json, dominant_colors, pinned, created_at, updated_at FROM items ORDER BY updated_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val colors = decodeStringList(c.getString(5))
                list.add(
                    IdeaItem(
                        id = id,
                        type = ItemType.fromName(c.getString(1)),
                        title = c.getString(2),
                        content = c.getString(3),
                        extraJson = c.getString(4),
                        dominantColors = colors,
                        pinned = c.getInt(6) == 1,
                        boardIds = boardMap[id].orEmpty(),
                        createdAt = c.getLong(7),
                        updatedAt = c.getLong(8)
                    )
                )
            }
        }
        return list
    }

    fun upsertItem(item: IdeaItem) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("id", item.id)
                put("type", item.type.name)
                put("title", item.title)
                put("content", item.content)
                put("extra_json", item.extraJson)
                put("dominant_colors", encodeStringList(item.dominantColors))
                put("pinned", if (item.pinned) 1 else 0)
                put("created_at", item.createdAt)
                put("updated_at", item.updatedAt)
            }
            db.insertWithOnConflict("items", null, cv, SQLiteDatabase.CONFLICT_REPLACE)

            // Synchronize board memberships without losing existing canvas positions
            val existingBoards = mutableSetOf<String>()
            db.rawQuery("SELECT board_id FROM board_items WHERE item_id = ?", arrayOf(item.id)).use { c ->
                while (c.moveToNext()) existingBoards.add(c.getString(0))
            }
            val desired = item.boardIds.toSet()
            (existingBoards - desired).forEach { removedBoard ->
                db.delete("board_items", "board_id = ? AND item_id = ?", arrayOf(removedBoard, item.id))
            }
            (desired - existingBoards).forEach { addedBoard ->
                insertBoardItemDefault(db, addedBoard, item.id)
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteItem(itemId: String) {
        writableDatabase.delete("items", "id = ?", arrayOf(itemId))
    }

    fun getAllBoards(): List<Board> {
        val list = mutableListOf<Board>()
        readableDatabase.rawQuery(
            "SELECT id, name, description, view_mode, created_at, updated_at FROM boards ORDER BY updated_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Board(
                        id = c.getString(0),
                        name = c.getString(1),
                        description = c.getString(2),
                        viewMode = BoardViewMode.fromName(c.getString(3)),
                        createdAt = c.getLong(4),
                        updatedAt = c.getLong(5)
                    )
                )
            }
        }
        return list
    }

    fun upsertBoard(board: Board) {
        val cv = ContentValues().apply {
            put("id", board.id)
            put("name", board.name)
            put("description", board.description)
            put("view_mode", board.viewMode.name)
            put("created_at", board.createdAt)
            put("updated_at", board.updatedAt)
        }
        writableDatabase.insertWithOnConflict("boards", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteBoard(boardId: String) {
        writableDatabase.delete("boards", "id = ?", arrayOf(boardId))
    }

    fun addItemToBoard(boardId: String, itemId: String, placement: CanvasPlacement? = null) {
        val db = writableDatabase
        if (placement != null) {
            saveCanvasPlacement(placement)
        } else {
            insertBoardItemDefault(db, boardId, itemId)
        }
    }

    fun removeItemFromBoard(boardId: String, itemId: String) {
        writableDatabase.delete("board_items", "board_id = ? AND item_id = ?", arrayOf(boardId, itemId))
    }

    fun getAllPlacements(): List<CanvasPlacement> {
        val list = mutableListOf<CanvasPlacement>()
        readableDatabase.rawQuery(
            "SELECT board_id, item_id, pos_x, pos_y, width_dp, z_index FROM board_items",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    CanvasPlacement(
                        boardId = c.getString(0),
                        itemId = c.getString(1),
                        x = c.getFloat(2),
                        y = c.getFloat(3),
                        widthDp = c.getFloat(4),
                        zIndex = c.getInt(5)
                    )
                )
            }
        }
        return list
    }

    fun saveCanvasPlacement(placement: CanvasPlacement) {
        val cv = ContentValues().apply {
            put("board_id", placement.boardId)
            put("item_id", placement.itemId)
            put("pos_x", placement.x)
            put("pos_y", placement.y)
            put("width_dp", placement.widthDp)
            put("z_index", placement.zIndex)
        }
        writableDatabase.insertWithOnConflict("board_items", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun insertBoardItemDefault(db: SQLiteDatabase, boardId: String, itemId: String) {
        var count = 0
        db.rawQuery("SELECT COUNT(*) FROM board_items WHERE board_id = ?", arrayOf(boardId)).use { c ->
            if (c.moveToFirst()) count = c.getInt(0)
        }
        val col = count % 2
        val row = count / 2
        val cv = ContentValues().apply {
            put("board_id", boardId)
            put("item_id", itemId)
            put("pos_x", 20f + col * 188f)
            put("pos_y", 20f + row * 215f)
            put("width_dp", 172f)
            put("z_index", count + 1)
        }
        db.insertWithOnConflict("board_items", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun exportAllAsJson(): String {
        val root = JSONObject()
        root.put("app", "FleeepAndroid")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val boardsArr = JSONArray()
        getAllBoards().forEach { b ->
            boardsArr.put(JSONObject().apply {
                put("id", b.id)
                put("name", b.name)
                put("description", b.description)
                put("viewMode", b.viewMode.name)
                put("createdAt", b.createdAt)
                put("updatedAt", b.updatedAt)
            })
        }
        root.put("boards", boardsArr)

        val itemsArr = JSONArray()
        getAllItems().forEach { item ->
            itemsArr.put(JSONObject().apply {
                put("id", item.id)
                put("type", item.type.name)
                put("title", item.title)
                put("content", item.content)
                put("extraJson", item.extraJson)
                put("dominantColors", JSONArray(item.dominantColors))
                put("pinned", item.pinned)
                put("createdAt", item.createdAt)
                put("updatedAt", item.updatedAt)
            })
        }
        root.put("items", itemsArr)

        val placementsArr = JSONArray()
        getAllPlacements().forEach { p ->
            placementsArr.put(JSONObject().apply {
                put("boardId", p.boardId)
                put("itemId", p.itemId)
                put("x", p.x.toDouble())
                put("y", p.y.toDouble())
                put("widthDp", p.widthDp.toDouble())
                put("zIndex", p.zIndex)
            })
        }
        root.put("placements", placementsArr)
        return root.toString(2)
    }

    fun importFromJson(jsonStr: String): Int {
        val root = JSONObject(jsonStr)
        val db = writableDatabase
        var imported = 0
        db.beginTransaction()
        try {
            val boards = root.optJSONArray("boards") ?: JSONArray()
            for (i in 0 until boards.length()) {
                val o = boards.optJSONObject(i) ?: continue
                upsertBoard(
                    Board(
                        id = o.getString("id"),
                        name = o.optString("name", "未命名看板"),
                        description = o.optString("description", ""),
                        viewMode = BoardViewMode.fromName(o.optString("viewMode", "GRID")),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            val items = root.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val o = items.optJSONObject(i) ?: continue
                val colArr = o.optJSONArray("dominantColors") ?: JSONArray()
                val cols = buildList {
                    for (j in 0 until colArr.length()) add(colArr.optString(j))
                }
                val cv = ContentValues().apply {
                    put("id", o.getString("id"))
                    put("type", o.optString("type", "NOTE"))
                    put("title", o.optString("title", ""))
                    put("content", o.optString("content", ""))
                    put("extra_json", o.optString("extraJson", "{}"))
                    put("dominant_colors", encodeStringList(cols))
                    put("pinned", if (o.optBoolean("pinned", false)) 1 else 0)
                    put("created_at", o.optLong("createdAt", System.currentTimeMillis()))
                    put("updated_at", o.optLong("updatedAt", System.currentTimeMillis()))
                }
                db.insertWithOnConflict("items", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                imported++
            }
            val placements = root.optJSONArray("placements") ?: JSONArray()
            for (i in 0 until placements.length()) {
                val o = placements.optJSONObject(i) ?: continue
                saveCanvasPlacement(
                    CanvasPlacement(
                        boardId = o.getString("boardId"),
                        itemId = o.getString("itemId"),
                        x = o.optDouble("x", 24.0).toFloat(),
                        y = o.optDouble("y", 24.0).toFloat(),
                        widthDp = o.optDouble("widthDp", 175.0).toFloat(),
                        zIndex = o.optInt("zIndex", 0)
                    )
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return imported
    }

    private fun encodeStringList(list: List<String>): String = JSONArray(list).toString()

    private fun decodeStringList(raw: String): List<String> {
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i, "")
                    if (s.isNotBlank()) add(s)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val DB_NAME = "fleeep_local.db"
        private const val DB_VERSION = 1
    }
}
