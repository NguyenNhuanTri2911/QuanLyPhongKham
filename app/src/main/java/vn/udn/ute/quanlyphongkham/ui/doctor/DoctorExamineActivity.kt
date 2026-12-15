package vn.udn.ute.quanlyphongkham.ui.doctor

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityDoctorExamineBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAdminCardBinding
import vn.udn.ute.quanlyphongkham.model.LichHen
import vn.udn.ute.quanlyphongkham.repository.AuthRepository
import vn.udn.ute.quanlyphongkham.repository.DoctorRepository
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.util.ClinicalVitals
import vn.udn.ute.quanlyphongkham.util.MedicalPrefsManager
import vn.udn.ute.quanlyphongkham.util.VietnameseTelex

/**
 * Màn hình Khám bệnh chi tiết, Cảnh báo Dị ứng/Bệnh nền (Medical ID), Ghi nhận Sinh hiệu & Xem bệnh sử.
 */
class DoctorExamineActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorExamineBinding
    private var appointmentId: Int = 1
    private var currentAppointment: LichHen? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorExamineBinding.inflate(layoutInflater)
        setContentView(binding.root)

        appointmentId = intent.getIntExtra("EXTRA_APPOINTMENT_ID", 1)
        binding.btnBack.setOnClickListener { finish() }

        binding.btnUpdateVitals.setOnClickListener {
            showUpdateVitalsDialog()
        }

        binding.btnMarkCompleted.setOnClickListener {
            DoctorRepository.updateAppointmentStatus(appointmentId, "Đã khám")
            Toast.makeText(this, "Đã cập nhật trạng thái: Đã khám!", Toast.LENGTH_SHORT).show()
            loadExamineDetails()
        }

        binding.btnMarkAbsent.setOnClickListener {
            DoctorRepository.updateAppointmentStatus(appointmentId, "Đã vắng")
            Toast.makeText(this, "Đã đánh dấu: Bệnh nhân vắng mặt!", Toast.LENGTH_SHORT).show()
            loadExamineDetails()
        }

        binding.btnOpenPrescription.setOnClickListener {
            val ap = currentAppointment ?: return@setOnClickListener
            val vitals = MedicalPrefsManager.getClinicalVitals(appointmentId)
            val intent = Intent(this, DoctorPrescriptionActivity::class.java)
            intent.putExtra("EXTRA_APPOINTMENT_ID", ap.maLichHen)
            intent.putExtra("EXTRA_PATIENT_PHONE", ap.soDienThoaiBn)
            intent.putExtra("EXTRA_PATIENT_NAME", ap.tenNguoiKham ?: ap.tenBenhNhan)
            intent.putExtra("EXTRA_SYMPTOMS", "${ap.trieuChung} (HA: ${vitals.bloodPressure}, Mạch: ${vitals.heartRate}, T: ${vitals.temperature})")
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        loadExamineDetails()
    }

    private fun loadExamineDetails() {
        val ap = DoctorRepository.getAppointmentById(appointmentId)
            ?: PatientRepository.fallbackAppointments.firstOrNull()
            ?: return
        currentAppointment = ap

        val patientUser = AuthRepository.getUserByPhone(ap.soDienThoaiBn)
        binding.tvPatientName.text = "BN: ${ap.tenNguoiKham ?: ap.tenBenhNhan} (${ap.trangThai})"

        if (patientUser != null && patientUser.anThongTin) {
            binding.tvPatientVitals.text = "🔒 Bệnh nhân đang bật chế độ Ẩn thông tin cá nhân nhạy cảm"
        } else {
            val h = patientUser?.chieuCao?.toDoubleOrNull() ?: 170.0
            val w = patientUser?.canNang?.toDoubleOrNull() ?: 65.0
            val bmi = if (h > 0) String.format("%.1f", w / ((h / 100.0) * (h / 100.0))) else "22.5"
            binding.tvPatientVitals.text =
                "SĐT: ${ap.soDienThoaiBn} • Nhóm máu: ${patientUser?.nhomMau ?: "O+"} • Cao: ${h.toInt()}cm • Nặng: ${w.toInt()}kg (BMI: $bmi)"
        }

        val medExtra = MedicalPrefsManager.getMedicalExtra(this, ap.soDienThoaiBn)
        binding.tvMedicalIdAlert.text =
            "⚠️ CẢNH BÁO Y TẾ (MEDICAL ID):\n" +
                "• Dị ứng thuốc: ${medExtra.allergies}\n" +
                "• Bệnh nền: ${medExtra.chronicConditions}\n" +
                "• Liên hệ SOS: ${medExtra.emergencyContactName} (${medExtra.emergencyContactPhone.ifBlank { "Chưa cập nhật" }})"

        val vitals = MedicalPrefsManager.getClinicalVitals(appointmentId)
        binding.tvClinicalVitalsBox.text =
            "🩺 SINH HIỆU LÂM SÀNG:\n" +
                "• Huyết áp: ${vitals.bloodPressure} • Nhịp tim: ${vitals.heartRate} • Nhiệt độ: ${vitals.temperature}\n" +
                "• Ghi chú khám: ${vitals.clinicalNote}"

        binding.tvAppointmentSymptoms.text = "Ngày khám: ${ap.ngayKham} (${ap.khungGio}) • ${ap.tenPhong}\nTriệu chứng: ${ap.trieuChung}"

        binding.layoutHistoryPrescriptions.removeAllViews()
        val history = PatientRepository.getPrescriptionsByPatient(ap.soDienThoaiBn)
        if (history.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Bệnh nhân chưa có đơn thuốc cũ."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 13f
            }
            binding.layoutHistoryPrescriptions.addView(tvEmpty)
            return
        }

        for (dt in history) {
            val rxCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutHistoryPrescriptions, false)
            rxCard.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_blue)
            rxCard.tvAvatarText.text = "Rx"
            rxCard.tvItemTitle.text = dt.chanDoan
            rxCard.tvItemSubtitle.text = "Đơn #${dt.maDonThuoc} (${dt.ngayKe}) • BS: ${dt.tenBacSi}"
            rxCard.tvItemBadge.text = "${dt.danhSachThuoc.size} thuốc"
            val meds = dt.danhSachThuoc.joinToString("\n") { "• ${it.tenThuoc} (${it.soLuong} ${it.loaiThuoc}) - ${it.lieuLuong}" }
            rxCard.tvItemDetails.text = "$meds\nLời dặn: ${dt.ghiChu}"
            binding.layoutHistoryPrescriptions.addView(rxCard.root)
        }
    }

    private fun showUpdateVitalsDialog() {
        val current = MedicalPrefsManager.getClinicalVitals(appointmentId)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etBp = EditText(this).apply {
            hint = "Huyết áp (VD: 125/80 mmHg)"
            setText(current.bloodPressure)
        }
        val etHr = EditText(this).apply {
            hint = "Nhịp tim (VD: 78 nhịp/phút)"
            setText(current.heartRate)
        }
        val etTemp = EditText(this).apply {
            hint = "Nhiệt độ cơ thể (VD: 37.2 °C)"
            setText(current.temperature)
        }
        val etNote = EditText(this).apply {
            hint = "Ghi chú khám lâm sàng..."
            setText(current.clinicalNote)
        }
        VietnameseTelex.attach(etNote)
        container.addView(etBp)
        container.addView(etHr)
        container.addView(etTemp)
        container.addView(etNote)

        MaterialAlertDialogBuilder(this)
            .setTitle("🩺 Ghi nhận Sinh hiệu & Khám lâm sàng")
            .setView(container)
            .setPositiveButton("Lưu sinh hiệu") { _, _ ->
                MedicalPrefsManager.saveClinicalVitals(
                    appointmentId,
                    ClinicalVitals(
                        bloodPressure = etBp.text.toString().trim().ifEmpty { "120/80 mmHg" },
                        heartRate = etHr.text.toString().trim().ifEmpty { "76 nhịp/phút" },
                        temperature = etTemp.text.toString().trim().ifEmpty { "37.0 °C" },
                        clinicalNote = etNote.text.toString().trim().ifEmpty { "Tỉnh táo, sinh hiệu ổn định" }
                    )
                )
                Toast.makeText(this, "Đã lưu chỉ số sinh hiệu buổi khám!", Toast.LENGTH_SHORT).show()
                loadExamineDetails()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }
}
