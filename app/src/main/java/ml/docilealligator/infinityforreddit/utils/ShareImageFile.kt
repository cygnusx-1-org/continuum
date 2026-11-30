package ml.docilealligator.infinityforreddit.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.R
import java.io.File

/** Hands a picture saved in the app's cache to the share sheet. */
object ShareImageFile {

    @JvmStatic
    fun share(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, BuildConfig.APPLICATION_ID + ".provider", file)
        val intent = Intent(Intent.ACTION_SEND)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .setType(mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
    }
}
