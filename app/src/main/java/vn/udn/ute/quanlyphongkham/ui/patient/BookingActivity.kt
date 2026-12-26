package vn.udn.ute.quanlyphongkham.ui.patient

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import vn.udn.ute.quanlyphongkham.databinding.ActivityBookingBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetSuccessReceiptBinding
import vn.udn.ute.quanlyphongkham.model.BacSi
import vn.udn.ute.quanlyphongkham.model.LichTruc
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.util.SessionManager

/**
 * Màn hình Đặt lịch khám chi tiết với Bác sĩ:
 * - Đọc ca trực của bác sĩ từ dbo.LichTruc
 * - Chia khung giờ 30 phút (08:00 - 08:30, 08:30 - 09:00...)
 * - Kiểm tra dbo.LichHen để khóa các khung giờ đã có người đặt (isEnabled = false)
 * - Hỗ trợ SwitchMaterial "Đặt hộ người thân"
 * - Lưu lịch hẹn vào dbo.LichHen và tạo thông báo dbo.ThongBao
 */
class BookingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookingBinding
    private var doctorId: Int = 1
    private var currentDoctor: BacSi? = null
    private var schedules: List<LichTruc> = emptyList()
    private var selectedSchedule: LichTruc? = null
    private var selectedTimeSlot: String = ""
    private var lastClickTime: Long = 0L

    private val morningSlots = listOf(
        "08:00 - 08:30", "08:30 - 09:00", "09:00 - 09:30", "09:30 - 10:00",
        "10:00 - 10:30", "10:30 - 11:00", "11:00 - 11:30"
    )
    private val afternoonSlots = listOf(
        "13:30 - 14:00", "14:00 - 14:30", "14:30 - 15:00", "15:00 - 15:30",
        "15:30 - 16:00", "16:00 - 16:30", "16:30 - 17:00"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        doctorId = intent.getIntExtra("EXTRA_DOCTOR_ID", 1)
        val preselectedDate = intent.getStringExtra("EXTRA_PRESELECTED_DATE").orEmpty()

        binding.btnBack.setOnClickListener { finish() }

        currentDoctor = PatientRepository.getDoctorById(doctorId)
        currentDoctor?.let { doc ->
            val formattedName = vn.udn.ute.quanlyphongkham.util.DoctorFormatter.formatName(doc.hocVi, doc.hoTen)
            binding.tvDoctorName.text = "👨‍⚕️ $formattedName"
            binding.tvDoctorSpecialty.text = "Khoa ${doc.tenKhoa} • ${doc.kinhNghiem} • ⭐ ${doc.danhGia}"
            binding.tvDoctorBio.text = doc.chiTietChuyenMon
            val fee = estimateFeeByDegree(doc.hocVi)
            binding.tvConsultationFee.text = "💳 Phí khám niêm yết (${doc.hocVi}): $fee • Hỗ trợ BHYT & VietQR"
        }

        schedules = PatientRepository.getApprovedSchedulesByDoctor(doctorId)
        selectedSchedule = schedules.find { it.ngayTruc == preselectedDate } ?: schedules.firstOrNull()

        renderDateButtons()
        renderTimeSlots()

        binding.swBookForRelative.setOnCheckedChangeListener { _, isChecked ->
            binding.layoutRelativeInfo.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        vn.udn.ute.quanlyphongkham.util.VietnameseTelex.attach(binding.etSymptoms)
        vn.udn.ute.quanlyphongkham.util.VietnameseTelex.attach(binding.etRelativeName)
        binding.etSymptoms.doAfterTextChanged { binding.tilSymptoms.error = null }
        binding.etRelativeName.doAfterTextChanged { binding.tilRelativeName.error = null }
        binding.etRelativeAge.doAfterTextChanged { binding.tilRelativeAge.error = null }

        binding.btnConfirmBooking.setOnClickListener {
            if (SystemClock.elapsedRealtime() - lastClickTime < 600L) return@setOnClickListener
            lastClickTime = SystemClock.elapsedRealtime()
            submitBooking()
        }
    }

    private fun estimateFeeByDegree(degree: String): String {
        val u = degree.uppercase()
        return when {
            u.contains("GS") -> "350.000 VNĐ"
            u.contains("TS") || u.contains("CKII") -> "250.000 VNĐ"
            else -> "180.000 VNĐ"
        }
    }

    private fun renderDateButtons() {
        binding.layoutDateButtons.removeAllViews()
        val density = resources.displayMetrics.density
        for (sc in schedules) {
            val isSelected = sc.maLichTruc == selectedSchedule?.maLichTruc
            val btn = MaterialButton(this).apply {
                text = "${sc.ngayTruc} (${sc.caTruc} - ${sc.tenPhong})"
                isAllCaps = false
                textSize = 13f
                insetTop = 0
                insetBottom = 0
                minHeight = (44 * density).toInt()
                minimumHeight = 0
                setPadding((14 * density).toInt(), (10 * density).toInt(), (14 * density).toInt(), (10 * density).toInt())
                setBackgroundColor(if (isSelected) Color.parseColor("#2563EB") else Color.parseColor("#E2E8F0"))
                setTextColor(if (isSelected) Color.WHITE else Color.parseColor("#0F172A"))
                cornerRadius = (16 * density).toInt()
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 0, (10 * density).toInt(), 0)
                layoutParams = params
                setOnClickListener {
                    selectedSchedule = sc
                    selectedTimeSlot = ""
                    renderDateButtons()
                    renderTimeSlots()
                }
            }
            binding.layoutDateButtons.addView(btn)
        }
    }

    private fun renderTimeSlots() {
        binding.layoutTimeSlots.removeAllViews()
        val sc = selectedSchedule ?: return
        val slots = if (sc.caTruc.contains("Chiều", ignoreCase = true)) afternoonSlots else morningSlots
        val bookedSlots = PatientRepository.getBookedTimeSlots(doctorId, sc.ngayTruc)
        val density = resources.displayMetrics.density

        var currentRow: LinearLayout? = null
        slots.forEachIndexed { index, slot ->
            if (index % 2 == 0) {
                currentRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }
                binding.layoutTimeSlots.addView(currentRow)
            }

            val isBooked = bookedSlots.any { it.trim().equals(slot, ignoreCase = true) }
            val isSelected = slot == selectedTimeSlot

            val btn = MaterialButton(this).apply {
                text = if (isBooked) "🔒 $slot (Đã đặt)" else "⏰ $slot"
                isAllCaps = false
                isEnabled = !isBooked
                textSize = 12f
                insetTop = 0
                insetBottom = 0
                minHeight = (46 * density).toInt()
                minimumHeight = 0
                setPadding((10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt())
                cornerRadius = (14 * density).toInt()
                when {
                    isBooked -> {
                        setBackgroundColor(Color.parseColor("#CBD5E1"))
                        setTextColor(Color.parseColor("#64748B"))
                    }
                    isSelected -> {
                        setBackgroundColor(Color.parseColor("#10B981"))
                        setTextColor(Color.WHITE)
                    }
                    else -> {
                        setBackgroundColor(Color.WHITE)
                        setTextColor(Color.parseColor("#1D4ED8"))
                    }
                }
                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                val m = (4 * density).toInt()
                params.setMargins(m, m, m, m)
                layoutParams = params
                setOnClickListener {
                    selectedTimeSlot = slot
                    renderTimeSlots()
                }
            }
            currentRow?.addView(btn)
        }
    }

    private fun submitBooking() {
        val sc = selectedSchedule
        if (sc == null) {
            Toast.makeText(this, "Vui lòng chọn ngày khám!", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedTimeSlot.isEmpty()) {
            Toast.makeText(this, "Vui lòng chọn một khung giờ khám 30 phút!", Toast.LENGTH_SHORT).show()
            return
        }
        // =========================================================================
        // NHIỆM VỤ 1 (Văn Thanh Hoàng): KIỂM TRA ĐẶT LỊCH HỢP LỆ
        // =========================================================================

        // 1. Kiểm tra Bác sĩ & Chuyên khoa hợp lệ
        if (currentDoctor == null || currentDoctor?.tenKhoa.isNullOrBlank()) {
            Toast.makeText(this, "Bác sĩ hoặc chuyên khoa không hợp lệ!", Toast.LENGTH_SHORT).show()
            return
        }

        // 2. Kiểm tra Bệnh nhân (tài khoản người dùng) hợp lệ
        val phoneCheck = SessionManager.currentPhone.ifBlank { "0912345678" }
        val patient = vn.udn.ute.quanlyphongkham.repository.AuthRepository.getUserByPhone(phoneCheck)
        if (patient == null) {
            Toast.makeText(this, "Bệnh nhân không hợp lệ hoặc chưa đăng nhập!", Toast.LENGTH_SHORT).show()
            return
        }

        // 3. Kiểm tra Ngày & Giờ hợp lệ (không được ở trong quá khứ)
        try {
            val startTimeStr = selectedTimeSlot.split("-").firstOrNull()?.trim() ?: ""
            if (startTimeStr.isNotEmpty()) {
                val format = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                val bookingDateTime = format.parse("${sc.ngayTruc} $startTimeStr")

                if (bookingDateTime != null && bookingDateTime.before(java.util.Date())) {
                    Toast.makeText(this, "Không thể đặt lịch vào ngày/giờ đã qua!", Toast.LENGTH_SHORT).show()
                    return
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        // =========================================================================
        val symptoms = binding.etSymptoms.text?.toString().orEmpty().trim()
        if (symptoms.length < 3) {
            binding.tilSymptoms.error = "Vui lòng nhập triệu chứng / lý do khám (ít nhất 3 ký tự)"
            binding.etSymptoms.requestFocus()
            return
        }

        var relativeName: String? = null
        var relativeAge: Int? = null
        if (binding.swBookForRelative.isChecked) {
            relativeName = binding.etRelativeName.text?.toString().orEmpty().trim()
            val ageStr = binding.etRelativeAge.text?.toString().orEmpty().trim()
            if (relativeName.length < 2) {
                binding.tilRelativeName.error = "Vui lòng nhập họ tên người thân"
                binding.etRelativeName.requestFocus()
                return
            }
            relativeAge = ageStr.toIntOrNull()
            if (relativeAge == null || relativeAge <= 0 || relativeAge > 120) {
                binding.tilRelativeAge.error = "Tuổi không hợp lệ"
                binding.etRelativeAge.requestFocus()
                return
            }
        }

        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
        val ok = PatientRepository.createAppointment(
            patientPhone = phone,
            doctorId = doctorId,
            dateStr = sc.ngayTruc,
            timeSlot = selectedTimeSlot,
            roomId = sc.maPhong,
            symptoms = symptoms,
            relativeName = relativeName,
            relativeAge = relativeAge
        )

        if (ok) {
            val formattedDocName = currentDoctor?.let {
                vn.udn.ute.quanlyphongkham.util.DoctorFormatter.formatName(it.hocVi, it.hoTen)
            } ?: "Bác sĩ"
            val sheetBinding = BottomSheetSuccessReceiptBinding.inflate(layoutInflater)
            sheetBinding.tvReceiptTitle.text = "Đặt lịch khám thành công!"
            sheetBinding.tvReceiptSubtitle.text = "Phiếu hẹn của bạn đã được ghi nhận vào hệ thống HealthMate."

            val rows = listOf(
                "Bác sĩ phụ trách" to formattedDocName,
                "Ngày khám" to sc.ngayTruc,
                "Khung giờ" to selectedTimeSlot,
                "Phòng khám" to sc.tenPhong
            )
            sheetBinding.layoutReceiptRows.removeAllViews()
            for ((label, value) in rows) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, 6, 0, 6)
                }
                val tvL = android.widget.TextView(this).apply {
                    text = label
                    setTextColor(Color.parseColor("#475569"))
                    textSize = 13f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                val tvV = android.widget.TextView(this).apply {
                    text = value
                    setTextColor(Color.parseColor("#0F172A"))
                    textSize = 13f
                    setTypeface(null, android.graphics.Typeface.BOLD)
                }
                row.addView(tvL)
                row.addView(tvV)
                sheetBinding.layoutReceiptRows.addView(row)
            }

            val dialog = BottomSheetDialog(this)
            dialog.setContentView(sheetBinding.root)
            dialog.setCancelable(false)
            dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            dialog.behavior.skipCollapsed = true

            sheetBinding.btnReceiptSecondary.visibility = View.VISIBLE
            sheetBinding.btnReceiptSecondary.text = "Về trang chủ"
            sheetBinding.btnReceiptSecondary.setOnClickListener {
                dialog.dismiss()
                finish()
            }
            sheetBinding.btnReceiptPrimary.text = "Xem lịch hẹn →"
            sheetBinding.btnReceiptPrimary.setOnClickListener {
                dialog.dismiss()
                startActivity(Intent(this, AppointmentsActivity::class.java))
                finish()
            }
            dialog.show()
        } else {
            Toast.makeText(this, "Có lỗi xảy ra khi lưu lịch hẹn!", Toast.LENGTH_SHORT).show()
        }
    }
}

