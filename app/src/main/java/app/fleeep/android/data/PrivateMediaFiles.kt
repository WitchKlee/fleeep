package app.fleeep.android.data

import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

internal object PrivateMediaFiles {
    private val namePattern = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,127}")

    fun nameOf(relative: String): String? {
        if (!relative.startsWith("media/")) return null
        return relative.substring(6).takeIf(namePattern::matches)
    }

    fun resolve(filesDir: File, relative: String): File? {
        val name = nameOf(relative) ?: return null
        return try {
            val base = File(filesDir.canonicalFile, "media")
            val file = File(base, name)
            if (base.canonicalFile != base || file.canonicalFile != file || !file.isFile) null else file
        } catch (_: java.io.IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    fun allocate(filesDir: File, prefix: String, ext: String): File {
        require(prefix.matches(Regex("[A-Za-z0-9_]{1,20}")) && ext.matches(Regex("[a-z0-9]{1,8}")))
        val dir = File(filesDir.canonicalFile, "media")
        check(dir.canonicalFile == dir && (dir.isDirectory || dir.mkdirs()))
        return File(dir, "${prefix}_${UUID.randomUUID()}.$ext")
    }

    fun write(target: File, writer: (OutputStream) -> Boolean) {
        val tmp = File.createTempFile(".pending-", ".part", target.parentFile)
        try {
            FileOutputStream(tmp).use { stream ->
                check(writer(stream))
                stream.fd.sync()
            }
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } finally {
            tmp.delete()
        }
    }
}
