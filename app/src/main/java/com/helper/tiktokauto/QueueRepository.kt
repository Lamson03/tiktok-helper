package com.helper.tiktokauto

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.util.zip.ZipInputStream

data class PostJob(
    val fileName: String,
    val imageUri: Uri,
    val caption: String
)

object QueueRepository {
    private val queue = ArrayDeque<PostJob>()

    fun getCount(): Int = queue.size

    fun clear() {
        queue.clear()
    }

    fun peekNext(): PostJob? = queue.firstOrNull()

    fun popNext(): PostJob? = if (queue.isNotEmpty()) queue.removeFirst() else null

    fun loadFromFolder(context: Context, folderUri: Uri): Int {
        queue.clear()
        val rootDoc = DocumentFile.fromTreeUri(context, folderUri) ?: return 0
        val captionsMap = mutableMapOf<String, String>()

        // Cari data_post.xlsx jika ada di folder yang dipilih atau folder induknya
        val excelDoc = rootDoc.findFile("data_post.xlsx")
        if (excelDoc != null) {
            try {
                context.contentResolver.openInputStream(excelDoc.uri)?.use { stream ->
                    captionsMap.putAll(parseXlsxCaptions(stream))
                }
            } catch (_: Exception) {}
        }

        // Cek subfolder 'assets' atau langsung file gambar di folder terpilih
        val targetFolder = rootDoc.findFile("assets")?.takeIf { it.isDirectory } ?: rootDoc
        val imageFiles = targetFolder.listFiles()
            .filter { it.isFile && (it.name?.lowercase()?.endsWith(".jpg") == true || it.name?.lowercase()?.endsWith(".jpeg") == true || it.name?.lowercase()?.endsWith(".png") == true) }
            .sortedBy { it.name?.substringBefore(".")?.toIntOrNull() ?: 9999 }

        for (file in imageFiles) {
            val fname = file.name ?: continue
            val rawCap = captionsMap[fname]?.trim().orEmpty()
            if (SafetyFilter.isViolating(rawCap)) continue
            val finalCap = if (rawCap.isNotBlank()) rawCap else SafetyFilter.getRandomHashtags()
            queue.addLast(PostJob(fname, file.uri, finalCap))
        }
        return queue.size
    }

    fun prepareJobForPosting(context: Context, job: PostJob): Boolean {
        val saved = ImageStealthProcessor.processAndSaveToGallery(context, job.imageUri)
        if (saved) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("TikTok Caption", job.caption))
        }
        return saved
    }

    private fun parseXlsxCaptions(inputStream: InputStream): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val sharedStrings = mutableListOf<String>()
        var sheetXmlBytes: ByteArray? = null

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "xl/sharedStrings.xml" -> {
                        val bytes = zis.readBytes()
                        sharedStrings.addAll(parseSharedStrings(bytes.inputStream()))
                    }
                    "xl/worksheets/sheet1.xml" -> {
                        sheetXmlBytes = zis.readBytes()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sheetBytes = sheetXmlBytes ?: return result
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(sheetBytes.inputStream(), "UTF-8")

        var currentCol = ""
        var currentType = ""
        var fotoVal = ""
        var captionVal = ""
        var inTextTag = false

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            fotoVal = ""
                            captionVal = ""
                        }
                        "c" -> {
                            val ref = parser.getAttributeValue(null, "r") ?: ""
                            currentCol = ref.takeWhile { it.isLetter() }
                            currentType = parser.getAttributeValue(null, "t") ?: ""
                        }
                        "v", "t" -> inTextTag = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inTextTag) {
                        val raw = parser.text ?: ""
                        val resolved = if (currentType == "s") {
                            sharedStrings.getOrNull(raw.toIntOrNull() ?: -1) ?: ""
                        } else {
                            raw
                        }
                        if (currentCol == "B") fotoVal += resolved
                        if (currentCol == "C") captionVal += resolved
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "v" || parser.name == "t") inTextTag = false
                    if (parser.name == "row" && fotoVal.isNotBlank() && fotoVal != "Foto") {
                        result[fotoVal.trim()] = captionVal.trim()
                    }
                }
            }
            eventType = parser.next()
        }
        return result
    }

    private fun parseSharedStrings(inputStream: InputStream): List<String> {
        val list = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(inputStream, "UTF-8")

        var sb = StringBuilder()
        var inT = false
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") sb = StringBuilder()
                    if (parser.name == "t") inT = true
                }
                XmlPullParser.TEXT -> {
                    if (inT) sb.append(parser.text ?: "")
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "t") inT = false
                    if (parser.name == "si") list.add(sb.toString())
                }
            }
            eventType = parser.next()
        }
        return list
    }
}