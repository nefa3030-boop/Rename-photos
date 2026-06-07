package ir.shamsirenamer

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

data class RenameResult(
    val originalName: String,
    val newName: String,
    val success: Boolean,
    val error: String? = null
)

object FileRenamer {

    fun renameFile(
        context: Context,
        uri: Uri,
        usePersianDigits: Boolean = false,
        addTime: Boolean = true,
        isVideo: Boolean = false
    ): RenameResult {
        val originalName = getFileName(context, uri) ?: "unknown"

        return try {
            val dateTaken = if (isVideo) getDateVideo(context, uri) else getDateImage(context, uri)
            val newName = buildShamsiName(dateTaken, originalName, usePersianDigits, addTime)
            renameViaMediaStore(context, uri, newName, isVideo)
            RenameResult(originalName, newName, true)
        } catch (e: Exception) {
            RenameResult(originalName, "", false, e.message ?: "خطای ناشناخته")
        }
    }

    private fun getFileName(context: Context, uri: Uri): String? {
        return try {
            val col = if (uri.toString().contains("video"))
                MediaStore.Video.Media.DISPLAY_NAME
            else
                MediaStore.Images.Media.DISPLAY_NAME
            context.contentResolver.query(uri, arrayOf(col), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (e: Exception) {
            uri.lastPathSegment
        }
    }

    private fun getDateImage(context: Context, uri: Uri): Date {
        // EXIF
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val dateStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                if (!dateStr.isNullOrEmpty()) {
                    SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).parse(dateStr)?.let { return it }
                }
            }
        } catch (e: IOException) { /* skip */ }

        // MediaStore
        return getDateFromMediaStore(context, uri,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_MODIFIED)
    }

    private fun getDateVideo(context: Context, uri: Uri): Date {
        return getDateFromMediaStore(context, uri,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.DATE_MODIFIED)
    }

    private fun getDateFromMediaStore(context: Context, uri: Uri, colTaken: String, colModified: String): Date {
        try {
            context.contentResolver.query(uri, arrayOf(colTaken, colModified), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val taken = cursor.getLong(0)
                    if (taken > 0) return Date(taken)
                    val modified = cursor.getLong(1)
                    if (modified > 0) return Date(modified * 1000)
                }
            }
        } catch (e: Exception) { /* skip */ }
        return Date()
    }

    private fun buildShamsiName(
        date: Date,
        originalName: String,
        usePersianDigits: Boolean,
        addTime: Boolean
    ): String {
        val cal = Calendar.getInstance()
        cal.time = date

        val (jYear, jMonth, jDay) = JalaliCalendar.toJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )

        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        val ext = originalName.substringAfterLast('.', "jpg").lowercase()

        return if (usePersianDigits) {
            val p = JalaliCalendar::toPersianDigits
            val datePart = "${p(jYear,4)}-${p(jMonth,2)}-${p(jDay,2)}"
            if (addTime) "$datePart _ ${p(hour,2)}.${p(minute,2)}.${p(second,2)}.$ext"
            else "$datePart.$ext"
        } else {
            val datePart = "$jYear-${jMonth.toString().padStart(2,'0')}-${jDay.toString().padStart(2,'0')}"
            if (addTime) "$datePart _ ${hour.toString().padStart(2,'0')}.${minute.toString().padStart(2,'0')}.${second.toString().padStart(2,'0')}.$ext"
            else "$datePart.$ext"
        }
    }

    private fun renameViaMediaStore(context: Context, uri: Uri, newName: String, isVideo: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                val col = if (isVideo) MediaStore.Video.Media.DISPLAY_NAME
                          else MediaStore.Images.Media.DISPLAY_NAME
                put(col, newName)
            }
            val updated = context.contentResolver.update(uri, values, null, null)
            if (updated == 0) throw Exception("تغییر نام انجام نشد")
        } else {
            throw Exception("نسخه اندروید پشتیبانی نمی‌شود")
        }
    }
}
