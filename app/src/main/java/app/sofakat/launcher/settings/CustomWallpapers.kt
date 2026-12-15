package app.sofakat.launcher.settings

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import app.sofakat.launcher.home.Wallpapers
import app.sofakat.launcher.theme.Palettes
import app.sofakat.launcher.theme.SchemeMaker
import app.sofakat.launcher.theme.WallpaperPalettes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pictures already on the box, and the ones the user made wallpapers from. Getting a picture
 * onto the box is up to the user (LocalSend, a USB stick); Sofakat only picks from what's there.
 */
object CustomWallpapers {
    private const val WIDTH = 1920
    private const val HEIGHT = 1080

    private val _list = MutableStateFlow<List<String>?>(null)

    /** The user's wallpapers, newest first, as [Choices.wallpaper] values. */
    fun list(context: Context): StateFlow<List<String>?> {
        if (_list.value == null) _list.value = Wallpapers.custom(context)
        return _list
    }

    fun hasPhotoAccess(context: Context) =
        context.checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED

    /** Pictures on the box, including a USB stick's, newest first. */
    fun picturesOnBox(context: Context, limit: Int = 300): List<Uri> {
        val found = mutableListOf<Pair<Uri, Long>>()
        for (volume in MediaStore.getExternalVolumeNames(context)) {
            val collection = MediaStore.Images.Media.getContentUri(volume)
            val columns = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_MODIFIED)
            context.contentResolver.query(collection, columns, null, null, "${MediaStore.Images.Media.DATE_MODIFIED} DESC")
                ?.use { c ->
                    while (c.moveToNext() && found.size < limit * 2) {
                        found += ContentUris.withAppendedId(collection, c.getLong(0)) to c.getLong(1)
                    }
                }
        }
        return found.sortedByDescending { it.second }.take(limit).map { it.first }
    }

    /**
     * Crops [uri] to fill the screen, saves it with its colour schemes, and returns its
     * [Choices.wallpaper] value, or null if it couldn't be read. Slow: call off the main thread.
     */
    fun add(context: Context, uri: Uri): String? = try {
        // ImageDecoder turns phone photos the right way up, which BitmapFactory doesn't.
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val full = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val scale = max(WIDTH.toFloat() / info.size.width, HEIGHT.toFloat() / info.size.height)
            decoder.setTargetSize((info.size.width * scale).roundToInt().coerceAtLeast(WIDTH), (info.size.height * scale).roundToInt().coerceAtLeast(HEIGHT))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE // so its pixels can be read
        }
        val x = (full.width - WIDTH) / 2
        val y = (full.height - HEIGHT) / 2
        val cropped = Bitmap.createBitmap(full, x, y, WIDTH, HEIGHT)

        val id = UUID.randomUUID().toString()
        val dir = Wallpapers.customDir(context)
        File(dir, "$id.jpg").outputStream().use { cropped.compress(Bitmap.CompressFormat.JPEG, 90, it) }

        val small = Bitmap.createScaledBitmap(cropped, 128, 72, true)
        val pixels = IntArray(small.width * small.height).also { small.getPixels(it, 0, small.width, 0, 0, small.width, small.height) }
        File(dir, "$id.json").writeText(Palettes.toJson(SchemeMaker.fromPixels(pixels)).toString())

        _list.value = Wallpapers.custom(context)
        Choices.CUSTOM_PREFIX + id
    } catch (e: Exception) {
        Log.w("Sofakat", "Couldn't make a wallpaper from $uri", e)
        null
    }

    fun remove(context: Context, wallpaper: String) {
        val id = Choices.customId(wallpaper)
        val dir = Wallpapers.customDir(context)
        File(dir, "$id.jpg").delete()
        File(dir, "$id.json").delete()
        _list.value = Wallpapers.custom(context)
    }

    /** The schemes made when the picture was added, or null if they're missing. */
    fun palettes(context: Context, wallpaper: String): WallpaperPalettes? = try {
        val file = File(Wallpapers.customDir(context), Choices.customId(wallpaper) + ".json")
        Palettes.parseEntry(JSONObject(file.readText()))
    } catch (e: Exception) {
        null
    }
}
