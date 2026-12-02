package com.unityhub.app.data

import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import com.unityhub.app.domain.chordpro.ChordProDocument
import java.io.IOException

/**
 * Streams a chart PDF into Android's native print pipeline so the user sees
 * the printer picker and print preview before choosing a destination.
 */
class SongChartPrintAdapter(
    private val title: String,
    private val artist: String,
    private val key: String?,
    private val tempo: Int?,
    private val timeSignature: String?,
    private val document: ChordProDocument,
    private val transpose: Int
) : PrintDocumentAdapter() {

    override fun onLayout(
        oldAttributes: PrintAttributes,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(printFileName())
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
            .build()
        callback.onLayoutFinished(info, oldAttributes != newAttributes)
    }

    override fun onWrite(
        pages: Array<PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onWriteCancelled()
            return
        }
        try {
            ParcelFileDescriptor.AutoCloseOutputStream(destination).use { output ->
                SongPdfExporter.write(
                    title = title,
                    artist = artist,
                    key = key,
                    tempo = tempo,
                    timeSignature = timeSignature,
                    document = document,
                    transpose = transpose,
                    output = output
                )
                output.flush()
            }
            if (cancellationSignal.isCanceled) {
                callback.onWriteCancelled()
            } else {
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            }
        } catch (failure: IOException) {
            callback.onWriteFailed(failure.message ?: "The song chart could not be printed.")
        } catch (failure: Exception) {
            callback.onWriteFailed(failure.message ?: "The song chart could not be printed.")
        }
    }

    private fun printFileName(): String =
        title.trim().replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_')
            .ifBlank { "UnityHub_Song_Chart" }
            .take(80) + ".pdf"
}
