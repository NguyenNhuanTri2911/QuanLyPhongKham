package vn.udn.ute.quanlyphongkham.ui.patient

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityAppointmentsBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetRescheduleBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAppointmentCardBinding
import vn.udn.ute.quanlyphongkham.model.LichHen
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.util.DoctorFormatter
import vn.udn.ute.quanlyphongkham.util.MedicalPrefsManager
import vn.udn.ute.quanlyphongkham.util.SessionManager
import vn.udn.ute.quanlyphongkham.util.VietnameseTelex

/**
 * Màn hình Quản lý Lịch hẹn của Bệnh nhân:
 * - 4 Tab lọc trạng thái
 * - Đổi ngày/giờ khám (Reschedule) + Hủy lịch hẹn cho lịch sắp tới
 * - Xem đơn thuốc trực tiếp + Đánh giá sao kèm nhận xét (chống đánh giá trùng lặp) cho lịch đã khám
 */
class AppointmentsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppointmentsBinding
    private var currentTab: String = "UPCOMING"

    private val allTimeSlots = listOf(
        "08:00 - 08:30", "08:30 - 09:00", "09:00 - 09:30", "09:30 - 10:00",
        "10:00 - 10:30", "10:30 - 11:00", "13:30 - 14:00", "14:00 - 14:30",
        "14:30 - 15:00", "15:00 - 15:30", "15:30 - 16:00", "16:00 - 16:30"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppointmentsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        VietnameseTelex.attach(binding.etSearchAppointment)
        binding.etSearchAppointment.doAfterTextChanged {
            selectTab(currentTab)
        }

        binding.btnTabUpcoming.setOnClickListener { selectTab("UPCOMING") }
        binding.btnTabCompleted.setOnClickListener { selectTab("COMPLETED") }
        binding.btnTabCancelled.setOnClickListener { selectTab("CANCELLED") }
        binding.btnTabAll.setOnClickListener { selectTab("ALL") }

        selectTab("UPCOMING")
    }

    private fun updateTabButtonStyles(activeTab: String) {
        val map = mapOf(
            "UPCOMING" to binding.btnTabUpcoming,
            "COMPLETED" to binding.btnTabCompleted,
            "CANCELLED" to binding.btnTabCancelled,
            "ALL" to binding.btnTabAll
        )
        for ((key, btn: MaterialButton) in map) {
            if (key == activeTab) {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2563EB"))
                btn.setTextColor(Color.WHITE)
            } else {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
                btn.setTextColor(Color.parseColor("#1E40AF"))
            }
        }
    }

    private fun selectTab(tab: String) {
        currentTab = tab
        updateTabButtonStyles(tab)

        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
        val all = PatientRepository.getAppointmentsByPatient(phone)

        val filtered = when (tab) {
            "UPCOMING" -> all.filter { it.trangThai == "Sắp tới" || it.trangThai == "Đang chờ" }
            "COMPLETED" -> all.filter { it.trangThai == "Đã khám" }
            "CANCELLED" -> all.filter { it.trangThai == "Đã hủy" || it.trangThai == "Đã vắng" }
            else -> all
        }

        val keyword = binding.etSearchAppointment.text?.toString().orEmpty()
        val searched = PatientRepository.searchAppointmentsByPatientOrDoctor(filtered, keyword)
        renderAppointments(searched)
    }

    private fun renderAppointments(list: List<LichHen>) {
        binding.layoutAppointmentsList.removeAllViews()
        if (list.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không có lịch hẹn nào trong mục này."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutAppointmentsList.addView(tvEmpty)
            return
        }

        for (item in list) {
            val apptCard = ItemAppointmentCardBinding.inflate(layoutInflater, binding.layoutAppointmentsList, false)
            apptCard.tvApptDateTime.text = "${item.ngayKham} • ${item.khungGio}"
            apptCard.tvApptStatusBadge.text = item.trangThai

            when (item.trangThai) {
                "Đã khám" -> {
                    apptCard.tvApptStatusBadge.setBackgroundResource(R.drawable.bg_badge_green)
                    apptCard.tvApptStatusBadge.setTextColor(Color.parseColor("#059669"))
                }
                "Đã hủy", "Đã vắng" -> {
                    apptCard.tvApptStatusBadge.setBackgroundResource(R.drawable.bg_badge_red)
                    apptCard.tvApptStatusBadge.setTextColor(Color.parseColor("#DC2626"))
                }
                else -> {
                    apptCard.tvApptStatusBadge.setBackgroundResource(R.drawable.bg_badge_blue)
                    apptCard.tvApptStatusBadge.setTextColor(Color.parseColor("#1E40AF"))
                }
            }

            apptCard.tvApptTitle.text = DoctorFormatter.formatName(item.hocViBacSi, item.tenBacSi)
            apptCard.tvApptSubtitle.text = "Khoa ${item.tenKhoa} • ${item.tenPhong}"

            val relativeLine = if (!item.tenNguoiKham.isNullOrBlank()) {
                "\nKhám hộ: ${item.tenNguoiKham} (${item.tuoiNguoiKham ?: ""} tuổi)"
            } else ""

            val cancelLine = if (!item.lyDoHuy.isNullOrBlank()) {
                "\nLý do hủy: ${item.lyDoHuy}"
            } else ""

            val ratingInfo = MedicalPrefsManager.getAppointmentRating(item.maLichHen)
            val ratingLine = if (ratingInfo != null) {
                "\nĐánh giá của bạn: ⭐ ${ratingInfo.first}/5.0 — \"${ratingInfo.second}\""
            } else ""

            apptCard.tvApptNotes.text = "Triệu chứng: ${item.trieuChung}$relativeLine$cancelLine$ratingLine"

            if (item.trangThai == "Sắp tới" || item.trangThai == "Đang chờ") {
                apptCard.btnApptAction.visibility = View.VISIBLE
                apptCard.btnApptAction.text = "📅 Đổi ngày/giờ"
                apptCard.btnApptAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
                apptCard.btnApptAction.setTextColor(Color.parseColor("#1D4ED8"))
                apptCard.btnApptAction.setOnClickListener {
                    showRescheduleDialog(item)
                }

                apptCard.btnApptSecondaryAction.visibility = View.VISIBLE
                apptCard.btnApptSecondaryAction.text = "✕ Hủy lịch hẹn"
                apptCard.btnApptSecondaryAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF2F2"))
                apptCard.btnApptSecondaryAction.setTextColor(Color.parseColor("#DC2626"))
                apptCard.btnApptSecondaryAction.setOnClickListener {
                    showCancelDialog(item)
                }
            } else if (item.trangThai == "Đã khám") {
                apptCard.btnApptAction.visibility = View.VISIBLE
                apptCard.btnApptAction.text = "💊 Xem đơn thuốc"
                apptCard.btnApptAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E0F2FE"))
                apptCard.btnApptAction.setTextColor(Color.parseColor("#0369A1"))
                apptCard.btnApptAction.setOnClickListener {
                    val rx = PatientRepository.getPrescriptionsByPatient(item.soDienThoaiBn).firstOrNull()
                    val intent = Intent(this, PrescriptionDetailActivity::class.java)
                    intent.putExtra("EXTRA_PRESCRIPTION_ID", rx?.maDonThuoc ?: 1)
                    startActivity(intent)
                }

                apptCard.btnApptSecondaryAction.visibility = View.VISIBLE
                if (ratingInfo != null) {
                    apptCard.btnApptSecondaryAction.text = "★ Đã đánh giá (${ratingInfo.first})"
                    apptCard.btnApptSecondaryAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#ECFDF5"))
                    apptCard.btnApptSecondaryAction.setTextColor(Color.parseColor("#059669"))
                    apptCard.btnApptSecondaryAction.setOnClickListener {
                        Toast.makeText(this, "Bạn đã đánh giá ca khám này (${ratingInfo.first} sao)!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    apptCard.btnApptSecondaryAction.text = "★ Đánh giá Bác sĩ"
                    apptCard.btnApptSecondaryAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FFFBEB"))
                    apptCard.btnApptSecondaryAction.setTextColor(Color.parseColor("#D97706"))
                    apptCard.btnApptSecondaryAction.setOnClickListener {
                        showRatingDialog(item)
                    }
                }
            }

            binding.layoutAppointmentsList.addView(apptCard.root)
        }
    }

    private fun showRescheduleDialog(item: LichHen) {
        val sheetBinding = BottomSheetRescheduleBinding.inflate(layoutInflater)
        sheetBinding.tvRescheduleTitle.text = "Đổi lịch hẹn khám #${item.maLichHen}"
        sheetBinding.tvRescheduleDoctorInfo.text =
            "${DoctorFormatter.formatName(item.hocViBacSi, item.tenBacSi)} • ${item.tenPhong}"
        sheetBinding.etRescheduleDate.setText(item.ngayKham)

        fun refreshSlotsForDate(dateStr: String) {
            val booked = PatientRepository.getBookedTimeSlots(item.maBacSi, dateStr)
                .filter { dateStr != item.ngayKham || it != item.khungGio }
            val availableSlots = allTimeSlots.filter { it !in booked }
            sheetBinding.spRescheduleSlot.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                availableSlots
            )
            val idx = availableSlots.indexOf(item.khungGio)
            if (idx >= 0) sheetBinding.spRescheduleSlot.setSelection(idx)
        }

        refreshSlotsForDate(item.ngayKham)

        sheetBinding.etRescheduleDate.setOnClickListener {
            val cal = java.util.Calendar.getInstance()
            android.app.DatePickerDialog(
                this,
                { _, y, m, d ->
                    val newDate = String.format(java.util.Locale.getDefault(), "%04d-%02d-%02d", y, m + 1, d)
                    sheetBinding.etRescheduleDate.setText(newDate)
                    refreshSlotsForDate(newDate)
                },
                cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH),
                cal.get(java.util.Calendar.DAY_OF_MONTH)
            ).apply {
                datePicker.minDate = System.currentTimeMillis() - 1000
            }.show()
        }

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true

        sheetBinding.btnCancelReschedule.setOnClickListener { dialog.dismiss() }
        sheetBinding.btnSaveReschedule.setOnClickListener {
            val newDate = sheetBinding.etRescheduleDate.text?.toString().orEmpty().trim().ifEmpty { item.ngayKham }
            val newSlot = sheetBinding.spRescheduleSlot.selectedItem?.toString() ?: item.khungGio
            PatientRepository.rescheduleAppointment(item.maLichHen, newDate, newSlot)
            dialog.dismiss()
            Toast.makeText(this, "Đã đổi lịch khám sang $newSlot ngày $newDate!", Toast.LENGTH_LONG).show()
            selectTab(currentTab)
        }
        dialog.show()
    }

    private fun showCancelDialog(item: LichHen) {
        val etReason = EditText(this).apply {
            hint = "Nhập lý do hủy lịch hẹn (VD: Bận công tác đột xuất)..."
            setPadding(48, 32, 48, 32)
        }
        VietnameseTelex.attach(etReason)

        MaterialAlertDialogBuilder(this)
            .setTitle("Xác nhận hủy lịch hẹn")
            .setMessage("Bạn có chắc chắn muốn hủy lịch khám với ${item.tenBacSi} lúc ${item.khungGio} ngày ${item.ngayKham}?")
            .setView(etReason)
            .setPositiveButton("Xác nhận hủy") { _, _ ->
                val reason = etReason.text.toString().trim().ifEmpty { "Bệnh nhân chủ động hủy lịch" }
                PatientRepository.cancelAppointment(item.maLichHen, reason)
                Toast.makeText(this, "Đã hủy lịch hẹn thành công!", Toast.LENGTH_SHORT).show()
                selectTab(currentTab)
            }
            .setNegativeButton("Đóng", null)
            .show()
    }

    private fun showRatingDialog(item: LichHen) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 20, 48, 8)
        }
        val options = arrayOf(
            "⭐⭐⭐⭐⭐ 5.0 - Rất tận tâm & chuyên nghiệp",
            "⭐⭐⭐⭐ 4.0 - Hài lòng",
            "⭐⭐⭐ 3.0 - Bình thường"
        )
        val spStars = Spinner(this).apply {
            adapter = ArrayAdapter(this@AppointmentsActivity, android.R.layout.simple_spinner_dropdown_item, options)
        }
        val etComment = EditText(this).apply {
            hint = "Nhận xét về bác sĩ và chất lượng buổi khám..."
            setText("Bác sĩ tư vấn kỹ, kê đơn hiệu quả")
        }
        VietnameseTelex.attach(etComment)
        container.addView(spStars)
        container.addView(etComment)

        MaterialAlertDialogBuilder(this)
            .setTitle("★ Đánh giá ${DoctorFormatter.formatName(item.hocViBacSi, item.tenBacSi)}")
            .setView(container)
            .setPositiveButton("Gửi đánh giá") { _, _ ->
                val score = when (spStars.selectedItemPosition) {
                    0 -> 5.0
                    1 -> 4.0
                    else -> 3.0
                }
                val comment = etComment.text.toString().trim().ifEmpty { "Hài lòng với buổi khám" }
                PatientRepository.rateDoctor(item.maBacSi, score)
                MedicalPrefsManager.markAppointmentRated(item.maLichHen, score, comment)
                Toast.makeText(this, "Cảm ơn bạn đã đánh giá $score sao cho bác sĩ!", Toast.LENGTH_SHORT).show()
                selectTab(currentTab)
            }
            .setNegativeButton("Đóng", null)
            .show()
    }
}
