package com.lynn224.wgoffline.core

import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object OoxmlStreamer {

    fun generateWorkbook(
        templateStream: InputStream,
        outputStream: OutputStream,
        config: GenerationConfig,
        onProgress: (Int, String) -> Unit
    ) {
        ZipInputStream(templateStream.buffered()).use { zis ->
            ZipOutputStream(outputStream.buffered()).use { zos ->
                var entry: ZipEntry? = zis.nextEntry
                var processedEntries = 0

                while (entry != null) {
                    val name = entry.name
                    val newEntry = ZipEntry(name)
                    zos.putNextEntry(newEntry)

                    if (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml")) {
                        val xmlText = zis.readBytes().toString(Charsets.UTF_8)
                        val updatedXml = xmlText.replace("{{SITE_ID}}", escapeXml(config.siteId))
                            .replace("{{WORKFLOW}}", escapeXml(config.workflow.displayName))
                            .replace("{{PHOTO_COUNT}}", config.photos.size.toString())
                        zos.write(updatedXml.toByteArray(Charsets.UTF_8))
                    } else {
                        zis.copyTo(zos)
                    }

                    zos.closeEntry()
                    processedEntries++
                    val pct = (processedEntries * 3).coerceAtMost(70)
                    onProgress(pct, "Memproses struktur template: $name")
                    entry = zis.nextEntry
                }

                config.photos.forEachIndexed { index, photo ->
                    val ext = photo.fileName.substringAfterLast('.', "jpg")
                    val mediaPath = "xl/media/injected_${index + 1}.$ext"
                    zos.putNextEntry(ZipEntry(mediaPath))
                    zos.write(photo.bytes)
                    zos.closeEntry()

                    val pct = 70 + (((index + 1).toFloat() / config.photos.size.coerceAtLeast(1)) * 30).toInt()
                    onProgress(pct.coerceAtMost(99), "Menyisipkan foto ${index + 1}/${config.photos.size}")
                }
            }
        }
        onProgress(100, "Selesai! Workbook berhasil dibuat.")
    }

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
