package app.fleeep.android.data

import app.fleeep.android.model.IdeaItem

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.nio.file.Files

private fun row(id: String = "sample", extra: String = "{}") = JSONObject()
    .put("id", id).put("type", "NOTE").put("title", "初稿").put("content", "中文🐳\r\n第二行")
    .put("extraJson", extra).put("dominantColors", JSONArray()).put("pinned", false)
    .put("createdAt", 1L).put("updatedAt", 2L)

private fun pack(rows: JSONArray = JSONArray().put(row())) = JSONObject()
    .put("app", "FleeepAndroid").put("version", 1).put("boards", JSONArray())
    .put("items", rows).put("placements", JSONArray())

private fun mustFail(work: () -> Unit) {
    try {
        work()
    } catch (_: Exception) {
        return
    }
    error("Expected rejection")
}

private class FixedBytes(private var remaining: Int) : InputStream() {
    override fun read() = error("Expected bounded bulk read")
    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (remaining == 0) return -1
        val n = minOf(remaining, len, 511)
        b.fill('x'.code.toByte(), off, off + n)
        remaining -= n
        return n
    }
}

internal fun checkBackupCodecContract() {
    val canonical = pack().toString()
    val bom = byteArrayOf(0xef.toByte(), 0xbb.toByte(), 0xbf.toByte())
    val valid = BackupCodec.parse(BackupCodec.read(ByteArrayInputStream(bom + canonical.toByteArray())))
    check(valid.items.single().content == "中文🐳\r\n第二行" && valid.boards.isEmpty())
    check(BackupCodec.read(FixedBytes(BackupCodec.MAX_BYTES)).length == BackupCodec.MAX_BYTES)
    mustFail { BackupCodec.read(FixedBytes(BackupCodec.MAX_BYTES + 1)) }
    mustFail { BackupCodec.read(ByteArrayInputStream(byteArrayOf(0xc3.toByte(), 0x28))) }
    mustFail { BackupCodec.parse(canonical + "{}") }
    mustFail { BackupCodec.parse(pack().put("version", 99).toString()) }
    mustFail { BackupCodec.parse(pack(JSONArray().put(row()).put(row())).toString()) }
    mustFail { BackupCodec.parse(pack(JSONArray().put("not a record")).toString()) }
    mustFail { BackupCodec.parse(pack(JSONArray().put(row(extra = "{\"child\":" + "[".repeat(50) + "0" + "]".repeat(50) + "}"))).toString()) }
    val noMedia = JSONArray().put(row("voice-empty", IdeaItem.encodeMedia("")).put("type", "VOICE"))
        .put(row("sketch-empty", IdeaItem.encodeSketch("", emptyList())).put("type", "SKETCH"))
    check(BackupCodec.parse(pack(noMedia).toString()).items.all { it.mediaPath().isEmpty() })
    mustFail { BackupCodec.parse(pack(JSONArray().put(row(extra = IdeaItem.encodeMedia("wrong-directory/sample.png")))).toString()) }
    val orphan = JSONObject().put("boardId", "missing").put("itemId", "sample")
        .put("x", 1).put("y", 2).put("widthDp", 100).put("zIndex", 0)
    mustFail { BackupCodec.parse(pack().put("placements", JSONArray().put(orphan)).toString()) }

}

internal fun checkPrivateMediaContract() {
    val root = Files.createTempDirectory("fleeep-data-fixture").toFile()
    try {
        val pending = PrivateMediaFiles.allocate(root, "img", "png")
        val relative = "media/${pending.name}"
        check(PrivateMediaFiles.resolve(root, relative) == null)
        mustFail { PrivateMediaFiles.write(pending) { out -> out.write(42); false } }
        check(!pending.exists() && pending.parentFile?.list()?.isEmpty() == true)
        val bytes = byteArrayOf(2, 3, 5, 7)
        PrivateMediaFiles.write(pending) { out -> out.write(bytes); true }
        check(PrivateMediaFiles.resolve(root, relative)?.readBytes()?.contentEquals(bytes) == true)
        check(PrivateMediaFiles.resolve(root, "media/") == null)
        check(PrivateMediaFiles.resolve(root, "unrelated.png") == null)
        check(PrivateMediaFiles.resolve(root, "media/subfolder/photo.png") == null)
        check(PrivateMediaFiles.resolve(root, "media/missing.png") == null)
        val metadata = JSONObject().put("mediaPath", relative).toString()
        check(BackupCodec.parse(pack(JSONArray().put(row(extra = metadata))).toString())
            .items.single().mediaPath() == relative)
    } finally {
        root.deleteRecursively()
    }
}

fun main() {
    checkBackupCodecContract()
    checkPrivateMediaContract()
    println("Fleeep data JVM: backup v1, UTF-8/byte bounds, rollback before publish, and private media passed")
}
