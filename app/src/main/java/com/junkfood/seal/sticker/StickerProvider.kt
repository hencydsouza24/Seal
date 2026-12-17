package com.junkfood.seal.sticker

import android.content.ContentProvider
import android.content.ContentValues
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

/** Read-only provider in the shape WhatsApp's third-party sticker API expects. */
class StickerProvider : ContentProvider() {
    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val context = context ?: return null
        val packs = Stickers.packs(context)
        val path = uri.pathSegments
        val cursor =
            when (path.firstOrNull()) {
                "metadata" ->
                    MatrixCursor(METADATA_COLUMNS).apply {
                        packs.forEachIndexed { index, files ->
                            val id = Stickers.packId(index)
                            if (path.size > 1 && path[1] != id) return@forEachIndexed
                            addRow(
                                arrayOf<Any>(
                                    id, Stickers.packName(index), "Selkie",
                                    Stickers.tray(context, index).name,
                                    "", "", "", "", "", "",
                                    "${files.size}_${files.last().substringBefore('_')}", 0, 1,
                                )
                            )
                        }
                    }
                "stickers" ->
                    MatrixCursor(STICKER_COLUMNS).apply {
                        packs
                            .withIndex()
                            .firstOrNull { Stickers.packId(it.index) == path.getOrNull(1) }
                            ?.let { (_, files) ->
                                Stickers.padded(files).forEach {
                                    addRow(arrayOf(it, "😀", "Sticker made with Selkie"))
                                }
                            }
                    }
                else -> return null
            }
        cursor.setNotificationUri(context.contentResolver, uri)
        return cursor
    }

    override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor {
        val context = context ?: throw FileNotFoundException()
        val path = uri.pathSegments
        if (path.size != 3 || path[0] != "stickers_asset") throw FileNotFoundException("$uri")
        val packs = Stickers.packs(context)
        val index = packs.indices.firstOrNull { Stickers.packId(it) == path[1] }
            ?: throw FileNotFoundException("$uri")
        val tray = Stickers.tray(context, index)
        val name = Stickers.realName(path[2])
        // Only names we listed ourselves are served; the provider is exported.
        val file =
            when {
                path[2] == tray.name -> tray
                name in packs[index] -> File(Stickers.dir(context), name)
                else -> throw FileNotFoundException("$uri")
            }
        return AssetFileDescriptor(
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY),
            0,
            AssetFileDescriptor.UNKNOWN_LENGTH,
        )
    }

    override fun getType(uri: Uri): String? {
        val authority = uri.authority
        val path = uri.pathSegments
        return when (path.firstOrNull()) {
            "metadata" ->
                "vnd.android.cursor.${if (path.size > 1) "item" else "dir"}/vnd.$authority.metadata"
            "stickers" -> "vnd.android.cursor.dir/vnd.$authority.stickers"
            "stickers_asset" ->
                if (path.last().endsWith(".png")) "image/png" else "image/webp"
            else -> null
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException()

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException()

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException()

    private companion object {
        val METADATA_COLUMNS =
            arrayOf(
                "sticker_pack_identifier", "sticker_pack_name", "sticker_pack_publisher",
                "sticker_pack_icon", "android_play_store_link", "ios_app_download_link",
                "sticker_pack_publisher_email", "sticker_pack_publisher_website",
                "sticker_pack_privacy_policy_website", "sticker_pack_license_agreement_website",
                "image_data_version", "whatsapp_will_not_cache_stickers", "animated_sticker_pack",
            )
        val STICKER_COLUMNS =
            arrayOf("sticker_file_name", "sticker_emoji", "sticker_accessibility_text")
    }
}
