package vn.udn.ute.quanlyphongkham.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import vn.udn.ute.quanlyphongkham.model.DonThuoc
import java.io.File
import java.io.FileOutputStream

data class PdfExportResult(
    val file: File,
    val savedToPublicDownloads: Boolean,
    val previewBitmap: Bitmap?
)

/**
 * Tiện ích xuất Đơn thuốc điện tử ra file PDF chuẩn y khoa (khổ A4),
 * đồng thời lưu bản sao vào thư mục Downloads công khai & kết xuất ảnh xem trước (PdfRenderer).
 */
object PrescriptionPdfExporter {

    fun exportToPdf(context: Context, dt: DonThuoc): PdfExportResult? {
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // Chuẩn A4
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E3A8A")
            }
            canvas.drawRect(0f, 0f, 595f, 108f, headerBgPaint)

            val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DBEAFE")
                textSize = 12f
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E3A8A")
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 12.5f
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1.2f
            }

            canvas.drawText("PHÒNG KHÁM ĐA KHOA HEALTHMATE", 40f, 48f, headerTitlePaint)
            canvas.drawText("Hệ thống Quản lý Phòng khám & Hồ sơ Y tế Điện tử", 40f, 72f, headerSubPaint)
            canvas.drawText("Hotline hỗ trợ 24/7: 1900 1234 • Đà Nẵng, Việt Nam", 40f, 92f, headerSubPaint)

            var y = 146f
            canvas.drawText("ĐƠN THUỐC ĐIỆN TỬ #${dt.maDonThuoc}", 40f, y, titlePaint)
            y += 26f
            canvas.drawText("Ngày kê đơn: ${dt.ngayKe}", 40f, y, bodyPaint)
            y += 22f
            canvas.drawText("Bác sĩ kê đơn: ${dt.tenBacSi} (Chuyên khoa: ${dt.tenKhoa})", 40f, y, bodyPaint)
            y += 22f
            canvas.drawText("Bệnh nhân: ${dt.tenBenhNhan.ifBlank { "Bệnh nhân" }}  |  SĐT: ${dt.soDienThoaiBn}", 40f, y, bodyPaint)
            y += 26f
            canvas.drawText("Triệu chứng lâm sàng: ${dt.trieuChung.ifBlank { "Theo dõi tại phòng khám" }}", 40f, y, bodyPaint)
            y += 22f
            canvas.drawText("Chẩn đoán: ${dt.chanDoan}", 40f, y, sectionPaint)

            y += 26f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 28f
            canvas.drawText("DANH MỤC THUỐC ĐIỀU TRỊ (${dt.danhSachThuoc.size} loại):", 40f, y, sectionPaint)
            y += 26f

            dt.danhSachThuoc.forEachIndexed { index, med ->
                canvas.drawText(
                    "${index + 1}. ${med.tenThuoc}  —  Số lượng: ${med.soLuong} (${med.loaiThuoc})",
                    48f,
                    y,
                    sectionPaint
                )
                y += 20f
                canvas.drawText("   • Liều lượng: ${med.lieuLuong}  |  Cách dùng: ${med.cachDung}", 48f, y, bodyPaint)
                y += 28f
            }

            y += 10f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 26f
            canvas.drawText("Lời dặn của Bác sĩ:", 40f, y, sectionPaint)
            y += 20f
            canvas.drawText(dt.ghiChu.ifBlank { "Uống thuốc đúng giờ, tái khám nếu có dấu hiệu bất thường." }, 40f, y, bodyPaint)

            y += 58f
            canvas.drawText("Xác nhận của Bác sĩ điều trị", 355f, y, sectionPaint)
            y += 22f
            canvas.drawText(dt.tenBacSi, 375f, y, bodyPaint)

            document.finishPage(page)

            val fileName = "DonThuoc_HealthMate_${dt.maDonThuoc}.pdf"
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }

            // Lưu thêm bản sao vào thư mục Downloads công khai trên Android 10+ để dễ tìm trong trình quản lý file
            var savedPublic = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            outFile.inputStream().use { it.copyTo(os) }
                        }
                        savedPublic = true
                    }
                } catch (_: Exception) {
                }
            }

            val previewBitmap = renderFirstPagePreview(outFile)
            return PdfExportResult(outFile, savedPublic, previewBitmap)
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        } finally {
            document.close()
        }
    }

    private fun renderFirstPagePreview(pdfFile: File): Bitmap? {
        return try {
            val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val page = renderer.openPage(0)
            val bmp = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            renderer.close()
            pfd.close()
            bmp
        } catch (_: Exception) {
            null
        }
    }
}
