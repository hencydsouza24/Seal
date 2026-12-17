package com.junkfood.seal.sticker

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Animated WebP stickers kept in app storage and served to WhatsApp by [StickerProvider]. */
object Stickers {
    // WhatsApp's limits: https://github.com/WhatsApp/stickers/tree/main/Android
    private const val MIN_PER_PACK = 3
    private const val MAX_PER_PACK = 30
    private const val MAX_BYTES = 500 * 1024
    private const val PAD = "pad"
    private val VIDEO_EXTENSIONS = setOf("mp4", "webm", "mkv", "mov", "gif", "m4v")

    // fps to quality, tried in order until the result fits MAX_BYTES
    private val ATTEMPTS = listOf(12 to 50, 10 to 30, 8 to 15, 6 to 5)
    private val mutex = Mutex()

    fun canConvert(path: String?): Boolean =
        path != null &&
            Uri.decode(path).substringAfterLast('.', "").lowercase() in VIDEO_EXTENSIONS

    fun dir(context: Context) = File(context.filesDir, "stickers").apply { mkdirs() }

    fun packId(index: Int) = "selkie_$index"

    fun packName(index: Int) = if (index == 0) "Selkie" else "Selkie ${index + 1}"

    fun packs(context: Context): List<List<String>> =
        chunk(dir(context).list().orEmpty().filter { it.endsWith(".webp") })

    fun chunk(files: List<String>): List<List<String>> = files.sorted().chunked(MAX_PER_PACK)

    /** WhatsApp rejects packs under three stickers, so early packs repeat what they have. */
    fun padded(files: List<String>): List<String> =
        files +
            (files.size until MIN_PER_PACK).map {
                "$PAD${it}_${files[it % files.size]}"
            }

    fun realName(name: String): String =
        if (name.startsWith(PAD)) name.substringAfter('_') else name

    fun tray(context: Context, index: Int) = File(dir(context), "tray_${packId(index)}.png")

    /** Converts [path] (file path or content uri) and returns the index of its pack. */
    suspend fun create(context: Context, path: String): Int =
        mutex.withLock {
            val suffix = "_${path.hashCode().toUInt()}.webp"
            val existing = packs(context).indexOfFirst { pack -> pack.any { it.endsWith(suffix) } }
            if (existing >= 0) return@withLock existing

            var temp: File? = null
            val work = File(context.cacheDir, "sticker_work.webp")
            try {
                val input =
                    if (path.startsWith("content://")) {
                        File(context.cacheDir, "sticker_input").also { file ->
                            temp = file
                            runInterruptible(Dispatchers.IO) {
                                context.contentResolver.openInputStream(Uri.parse(path))!!.use {
                                    source ->
                                    file.outputStream().use { source.copyTo(it) }
                                }
                            }
                        }
                    } else File(path)
                check(input.exists()) { "File not found" }

                val fits =
                    ATTEMPTS.any { (fps, quality) ->
                        ffmpeg(
                            context,
                            "-i", input.absolutePath, "-t", "9.9", "-an",
                            "-vf",
                            "fps=$fps,scale=512:512:force_original_aspect_ratio=decrease," +
                                "format=rgba,pad=512:512:(ow-iw)/2:(oh-ih)/2:color=0x00000000",
                            "-c:v", "libwebp_anim", "-loop", "0",
                            "-quality", "$quality", "-compression_level", "4",
                            "-pix_fmt", "yuva420p", work.absolutePath,
                        )
                        work.length() in 1..MAX_BYTES
                    }
                check(fits) { "This video is too detailed to fit in a WhatsApp sticker" }

                val target = File(dir(context), "${System.currentTimeMillis()}$suffix")
                work.copyTo(target)
                val index = packs(context).indexOfFirst { target.name in it }
                val tray = tray(context, index)
                if (!tray.exists()) {
                    try {
                        ffmpeg(
                            context,
                            "-i", input.absolutePath, "-frames:v", "1",
                            "-vf", "scale=96:96:force_original_aspect_ratio=increase,crop=96:96",
                            tray.absolutePath,
                        )
                    } catch (e: Throwable) {
                        target.delete()
                        tray.delete()
                        throw e
                    }
                }
                index
            } finally {
                temp?.delete()
                work.delete()
            }
        }

    private suspend fun ffmpeg(context: Context, vararg args: String) =
        runInterruptible(Dispatchers.IO) {
            val packages = File(context.noBackupFilesDir, "youtubedl-android/packages")
            val log = File(context.cacheDir, "sticker_ffmpeg.log")
            val binary = File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so")
            val process =
                ProcessBuilder(listOf(binary.absolutePath, "-y", "-nostdin") + args)
                    .redirectErrorStream(true)
                    .redirectOutput(log)
                    .apply {
                        environment()["LD_LIBRARY_PATH"] =
                            listOf("python", "ffmpeg", "aria2c").joinToString(":") {
                                File(packages, "$it/usr/lib").absolutePath
                            }
                    }
                    .start()
            try {
                check(process.waitFor(120, TimeUnit.SECONDS)) { "Conversion timed out" }
                check(process.exitValue() == 0) {
                    log.readLines().lastOrNull { it.isNotBlank() } ?: "ffmpeg failed"
                }
            } finally {
                process.destroy()
                log.delete()
            }
        }
}
