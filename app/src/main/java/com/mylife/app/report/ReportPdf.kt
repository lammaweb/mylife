package com.mylife.app.report

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/** تقرير PDF بسيط (جدول). مثال: ساعات العمل الشهرية أو قراءات الضغط والسكر. */
object ReportPdf {
    fun write(ctx: Context, title: String, header: List<String>, rows: List<List<String>>): File {
        val w = 595; val h = 842; val margin = 40f
        val doc = PdfDocument()
        val text = Paint().apply { textSize = 11f; textAlign = Paint.Align.CENTER; isAntiAlias = true }
        val bold = Paint(text).apply { isFakeBoldText = true }
        val big = Paint(bold).apply { textSize = 18f; textAlign = Paint.Align.RIGHT }
        val colW = (w - 2 * margin) / header.size
        var n = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, n).create())
        var y = 60f
        fun head() {
            page.canvas.drawText(title, w - margin, y, big); y += 30f
            header.forEachIndexed { i, t -> page.canvas.drawText(t, w - margin - colW * (i + 0.5f), y, bold) }
            y += 20f
        }
        head()
        for (r in rows) {
            if (y > h - 60) {
                page.canvas.drawText("© 2027 Mahmood Talaat", w / 2f, h - 24f, text)
                doc.finishPage(page); n++
                page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, n).create()); y = 60f; head()
            }
            r.forEachIndexed { i, t -> page.canvas.drawText(t, w - margin - colW * (i + 0.5f), y, text) }
            y += 18f
        }
        page.canvas.drawText("© 2027 Mahmood Talaat", w / 2f, h - 24f, text)
        doc.finishPage(page)
        val f = File(ctx.cacheDir, "report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(f).use { doc.writeTo(it) }; doc.close()
        return f
    }

    fun share(ctx: Context, f: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }, "مشاركة التقرير"))
    }
}
