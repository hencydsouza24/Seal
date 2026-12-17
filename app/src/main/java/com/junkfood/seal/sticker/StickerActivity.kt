package com.junkfood.seal.sticker

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.junkfood.seal.R
import com.junkfood.seal.ui.common.LocalDarkTheme
import com.junkfood.seal.ui.common.SettingsProvider
import com.junkfood.seal.ui.theme.SealTheme
import kotlinx.coroutines.CancellationException

private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")

private sealed interface StickerState {
    data object Working : StickerState

    data class Ready(val pack: Int, val alreadyAdded: Boolean) : StickerState

    data class Failed(val message: String) : StickerState
}

class StickerActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra(EXTRA_PATH) ?: return finish()
        setContent {
            SettingsProvider(calculateWindowSizeClass(this).widthSizeClass) {
                SealTheme(
                    darkTheme = LocalDarkTheme.current.isDarkTheme(),
                    isHighContrastModeEnabled = LocalDarkTheme.current.isHighContrastModeEnabled,
                ) {
                    StickerDialog(path)
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun StickerDialog(path: String) {
        var state by remember { mutableStateOf<StickerState>(StickerState.Working) }
        var rejection by remember { mutableStateOf<String?>(null) }
        var inWhatsApp by remember { mutableStateOf(false) }
        val whatsApp = remember {
            WHATSAPP_PACKAGES.firstOrNull { packageManager.getLaunchIntentForPackage(it) != null }
        }
        val launcher =
            rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                val error = it.data?.getStringExtra("validation_error")
                if (it.resultCode == Activity.RESULT_OK || error == null) {
                    return@rememberLauncherForActivityResult finish()
                }
                rejection = error
                inWhatsApp = false
            }

        fun addPack(index: Int) {
            inWhatsApp = true
            launcher.launch(
                Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK")
                    .setPackage(whatsApp)
                    .putExtra("sticker_pack_id", Stickers.packId(index))
                    .putExtra("sticker_pack_authority", authority(this))
                    .putExtra("sticker_pack_name", Stickers.packName(index))
            )
        }

        LaunchedEffect(path) {
            if (whatsApp == null) {
                state = StickerState.Failed(getString(R.string.sticker_no_whatsapp))
                return@LaunchedEffect
            }
            state =
                try {
                    val index = Stickers.create(applicationContext, path)
                    contentResolver.notifyChange(Uri.parse("content://${authority(this@StickerActivity)}"), null)
                    val added = isAdded(whatsApp, index)
                    // Also when already added: that screen is where WhatsApp offers to update.
                    addPack(index)
                    StickerState.Ready(index, added)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    StickerState.Failed(e.message ?: e.toString())
                }
        }

        // WhatsApp's sheet is translucent, so our dialog would show behind it.
        if (inWhatsApp) return

        val current = state
        AlertDialog(
            onDismissRequest = { if (current !is StickerState.Working) finish() },
            icon = {
                when (current) {
                    StickerState.Working -> CircularWavyProgressIndicator()
                    is StickerState.Ready ->
                        Icon(
                            if (current.alreadyAdded) Icons.Outlined.CheckCircle
                            else Icons.Outlined.EmojiEmotions,
                            null,
                        )
                    is StickerState.Failed -> Icon(Icons.Outlined.ErrorOutline, null)
                }
            },
            title = {
                Text(
                    stringResource(
                        when (current) {
                            StickerState.Working -> R.string.sticker_working
                            is StickerState.Ready ->
                                if (current.alreadyAdded) R.string.sticker_added
                                else R.string.sticker_ready
                            is StickerState.Failed -> R.string.sticker_failed
                        }
                    )
                )
            },
            text = {
                Text(
                    when (current) {
                        StickerState.Working -> stringResource(R.string.sticker_working_desc)
                        is StickerState.Ready ->
                            rejection
                                ?: stringResource(
                                    if (current.alreadyAdded) R.string.sticker_added_desc
                                    else R.string.sticker_ready_desc,
                                    Stickers.packName(current.pack),
                                )
                        is StickerState.Failed -> current.message
                    }
                )
            },
            confirmButton = {
                if (current is StickerState.Ready && whatsApp != null) {
                    Button(
                        onClick = {
                            if (current.alreadyAdded) {
                                packageManager.getLaunchIntentForPackage(whatsApp)?.let {
                                    startActivity(it)
                                }
                                finish()
                            } else addPack(current.pack)
                        }
                    ) {
                        Text(
                            stringResource(
                                if (current.alreadyAdded) R.string.sticker_open_whatsapp
                                else R.string.sticker_add
                            )
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { finish() }) {
                    Text(
                        stringResource(
                            if (current is StickerState.Working) R.string.cancel
                            else R.string.sticker_close
                        )
                    )
                }
            },
        )
    }

    private fun isAdded(whatsApp: String, index: Int): Boolean =
        runCatching {
                val uri =
                    Uri.Builder()
                        .scheme("content")
                        .authority("$whatsApp.provider.sticker_whitelist_check")
                        .appendPath("is_whitelisted")
                        .appendQueryParameter("authority", authority(this))
                        .appendQueryParameter("identifier", Stickers.packId(index))
                        .build()
                contentResolver.query(uri, null, null, null, null)?.use {
                    it.moveToFirst() && it.getInt(it.getColumnIndexOrThrow("result")) == 1
                } ?: false
            }
            .getOrDefault(false)

    companion object {
        private const val EXTRA_PATH = "path"

        fun authority(context: Context) = "${context.packageName}.stickers"

        fun intent(context: Context, path: String): Intent =
            Intent(context, StickerActivity::class.java)
                .putExtra(EXTRA_PATH, path)
                // Distinct data keeps each download's PendingIntent separate.
                .setData(Uri.fromParts("selkie-sticker", path, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
    }
}
