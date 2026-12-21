package vn.udn.ute.quanlyphongkham.ui.patient

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ScrollView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityPrescriptionDetailBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAdminCardBinding
import vn.udn.ute.quanlyphongkham.model.DonThuoc
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.util.MedicationAlarmScheduler
import vn.udn.ute.quanlyphongkham.util.MedicationReminderReceiver
import vn.udn.ute.quanlyphongkham.util.PrescriptionPdfExporter
import vn.udn.ute.quanlyphongkham.util.SessionManager
import java.util.Locale

/**
 * Màn hình Chi tiết đơn thuốc + Hẹn giờ nhắc uống thuốc thật (AlarmManager + NotificationManager)
 * và Xuất + Xem trước trực tiếp Đơn thuốc điện tử PDF chuẩn A4 ngay trong giao diện màn hình.
 */
class PrescriptionDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPrescriptionDetailBinding
    private var prescriptionId: Int = 1
    private var currentPrescription: DonThuoc? = null
    private var selectedMedicineForAlarm: String = "Paracetamol 500mg"
    private var pendingNotifyAction: (() -> Unit)? = null

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        val action = pendingNotifyAction
        pendingNotifyAction = null
        action?.invoke()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPrescriptionDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prescriptionId = intent.getIntExtra("EXTRA_PRESCRIPTION_ID", 1)
        binding.btnBack.setOnClickListener { finish() }

        binding.btnExportPdf.setOnClickListener {
            exportCurrentPrescriptionPdf()
        }

        binding.btnClosePdfPreview.setOnClickListener {
            binding.cardPdfPreview.visibility = View.GONE
        }

        binding.btnTestAlarmNotification.setOnClickListener {
            val firstMed = currentPrescription?.danhSachThuoc?.firstOrNull()?.tenThuoc ?: "Paracetamol 500mg"
            ensurePermissionAndRun {
                triggerImmediateReminderDemo("REM_TEST_$prescriptionId", firstMed, "08:00")
            }
        }

        binding.btnDismissAlarmBanner.setOnClickListener {
            binding.cardAlarmBanner.visibility = View.GONE
        }

        binding.btnAlarmGoMedications.setOnClickListener {
            startActivity(Intent(this, MedicationsActivity::class.java))
        }

        // Inline Time Picker preset buttons
        binding.btnPreset07.setOnClickListener { setInlineTime("07", "00") }
        binding.btnPreset08.setOnClickListener { setInlineTime("08", "00") }
        binding.btnPreset12.setOnClickListener { setInlineTime("12", "00") }
        binding.btnPreset20.setOnClickListener { setInlineTime("20", "00") }

        binding.btnCancelInlinePicker.setOnClickListener {
            binding.cardInlineTimePicker.visibility = View.GONE
        }

        binding.btnConfirmSaveAlarm.setOnClickListener {
            saveInlineAlarm()
        }

        loadPrescriptionDetail()
    }

    private fun setInlineTime(h: String, m: String) {
        binding.etAlarmHour.setText(h)
        binding.etAlarmMinute.setText(m)
    }

    private fun scrollToTop() {
        val parentScroll = binding.cardAlarmBanner.parent?.parent as? ScrollView
        parentScroll?.post { parentScroll.smoothScrollTo(0, 0) }
    }

    private fun ensurePermissionAndRun(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !MedicationReminderReceiver.hasNotificationPermission(this)
        ) {
            pendingNotifyAction = action
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    private fun triggerImmediateReminderDemo(remId: String, medicineName: String, timeStr: String) {
        val postedToSystemBar = MedicationReminderReceiver.showMedicationNotification(
            context = this,
            reminderId = remId,
            medicineName = medicineName,
            timeStr = timeStr,
            playImmediateChime = true
        )
        val statusNote = if (postedToSystemBar) {
            "✅ Đã phát âm thanh chuông & đẩy thông báo lên thanh trạng thái Android!"
        } else {
            "🔔 Đã phát chuông nhắc trực tiếp trong ứng dụng (cấp quyền Thông báo để hiện thêm trên thanh trạng thái)."
        }

        binding.tvAlarmBannerTitle.text = "⏰ ĐẾN GIỜ UỐNG THUỐC ($timeStr)"
        binding.tvAlarmBannerBody.text =
            "• Thuốc cần uống: $medicineName\n" +
                "• Hướng dẫn: Uống đúng liều lượng sau ăn theo chỉ định bác sĩ.\n" +
                statusNote
        binding.cardAlarmBanner.visibility = View.VISIBLE
        scrollToTop()
    }

    private fun loadPrescriptionDetail() {
        val dt = PatientRepository.getPrescriptionById(prescriptionId)
            ?: PatientRepository.fallbackPrescriptions.firstOrNull()
            ?: return
        currentPrescription = dt
        binding.tvPrescriptionTitle.text = "Đơn thuốc #${dt.maDonThuoc} • Ngày kê: ${dt.ngayKe}"
        binding.tvDiagnosis.text = "Chẩn đoán: ${dt.chanDoan}"
        binding.tvDoctorAndNote.text =
            "Bác sĩ kê: ${dt.tenBacSi} (Khoa ${dt.tenKhoa})\nTriệu chứng: ${dt.trieuChung}\nLời dặn: ${dt.ghiChu}"

        binding.layoutMedicineItems.removeAllViews()
        dt.danhSachThuoc.forEachIndexed { index, med ->
            val medCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutMedicineItems, false)
            medCard.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_teal)
            medCard.tvAvatarText.text = "#${index + 1}"
            medCard.tvItemTitle.text = med.tenThuoc
            medCard.tvItemSubtitle.text = "Dạng bào chế: ${med.loaiThuoc}"
            medCard.tvItemBadge.text = "SL: ${med.soLuong}"
            medCard.tvItemDetails.text = "Liều lượng: ${med.lieuLuong}\nCách dùng: ${med.cachDung}"
            medCard.layoutActions.visibility = View.VISIBLE
            medCard.btnPrimary.text = "⏰ Đặt báo thức nhắc uống"
            medCard.btnPrimary.setOnClickListener {
                selectedMedicineForAlarm = med.tenThuoc
                binding.tvPickerMedTitle.text = "⏰ Đặt giờ nhắc hằng ngày: ${med.tenThuoc}"
                binding.cardInlineTimePicker.visibility = View.VISIBLE
                scrollToTop()
            }
            medCard.btnSecondary.visibility = View.VISIBLE
            medCard.btnSecondary.text = "🔔 Nhắc thử ngay"
            medCard.btnSecondary.setOnClickListener {
                ensurePermissionAndRun {
                    triggerImmediateReminderDemo("REM_MED_$index", "${med.tenThuoc} (${med.lieuLuong})", "Ngay bây giờ")
                }
            }
            binding.layoutMedicineItems.addView(medCard.root)
        }
    }

    private fun saveInlineAlarm() {
        val hour = binding.etAlarmHour.text?.toString()?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val minute = binding.etAlarmMinute.text?.toString()?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val timeStr = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }

        ensurePermissionAndRun {
            val remId = PatientRepository.addMedicationReminder(phone, selectedMedicineForAlarm, timeStr, "DAILY")
            MedicationAlarmScheduler.scheduleDailyReminder(this, remId, selectedMedicineForAlarm, timeStr)
            MedicationReminderReceiver.showMedicationNotification(this, remId, selectedMedicineForAlarm, timeStr, playImmediateChime = true)

            binding.cardInlineTimePicker.visibility = View.GONE
            binding.tvAlarmBannerTitle.text = "✅ Đã kích hoạt Báo thức lúc $timeStr hằng ngày!"
            binding.tvAlarmBannerBody.text =
                "• Thuốc: $selectedMedicineForAlarm\n" +
                    "• Mã lịch nhắc: $remId (đã lưu vào bảng dbo.NhacThuoc)\n" +
                    "• AlarmManager đã lên lịch nhắc tự động mỗi ngày lúc $timeStr."
            binding.cardAlarmBanner.visibility = View.VISIBLE
            scrollToTop()
        }
    }

    private fun exportCurrentPrescriptionPdf() {
        val dt = currentPrescription ?: return
        val result = PrescriptionPdfExporter.exportToPdf(this, dt)
        if (result == null) {
            Toast.makeText(this, "Không thể xuất file PDF!", Toast.LENGTH_SHORT).show()
            return
        }

        val pubNote = if (result.savedToPublicDownloads) {
            "Đã lưu bản sao vào thư mục Downloads của điện thoại!"
        } else {
            "Đã lưu vào: ${result.file.absolutePath}"
        }
        binding.tvPdfStatusTitle.text = "✅ Đã xuất Đơn thuốc #${dt.maDonThuoc} ra PDF (A4)!"
        binding.tvPdfFileInfo.text = "• File: ${result.file.name} (${(result.file.length() / 1024).coerceAtLeast(1)} KB)\n• $pubNote"
        if (result.previewBitmap != null) {
            binding.imgPdfPreview.setImageBitmap(result.previewBitmap)
            binding.imgPdfPreview.visibility = View.VISIBLE
        } else {
            binding.imgPdfPreview.visibility = View.GONE
        }
        binding.cardPdfPreview.visibility = View.VISIBLE
        scrollToTop()
    }
}
