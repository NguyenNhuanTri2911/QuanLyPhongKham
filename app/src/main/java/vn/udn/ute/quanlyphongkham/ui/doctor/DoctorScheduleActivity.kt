package vn.udn.ute.quanlyphongkham.ui.doctor

import android.app.DatePickerDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityDoctorScheduleBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAdminCardBinding
import vn.udn.ute.quanlyphongkham.repository.DoctorRepository
import vn.udn.ute.quanlyphongkham.util.SessionManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Màn hình Quản lý lịch trực & Đăng ký ca trực Sáng/Chiều của Bác sĩ (dbo.LichTruc):
 * - Chọn ngày bằng DatePickerDialog (khóa ngày quá khứ)
 * - Tùy chỉnh số bệnh nhân tối đa/ca & Chống đăng ký trùng ca
 * - Cho phép Hủy đăng ký ca trực đang chờ Admin duyệt
 */
class DoctorScheduleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorScheduleBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorScheduleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        binding.etShiftDate.setText(today)
        binding.etShiftDate.setOnClickListener { openDatePicker() }

        binding.btnSubmitShift.setOnClickListener {
            val dateStr = binding.etShiftDate.text?.toString().orEmpty().trim()
            if (dateStr.isEmpty()) {
                Toast.makeText(this, "Vui lòng chọn ngày trực!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val maxPatients = binding.etMaxPatients.text?.toString()?.toIntOrNull()?.coerceIn(5, 50) ?: 15
            val shift = if (binding.rbAfternoon.isChecked) "Chiều" else "Sáng"
            val docId = SessionManager.currentDoctorId ?: 1

            if (DoctorRepository.isShiftAlreadyRegistered(docId, dateStr, shift)) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("⚠️ Ca trực đã tồn tại")
                    .setMessage("Bạn đã đăng ký Ca $shift ngày $dateStr rồi. Vui lòng chọn ngày hoặc ca trực khác.")
                    .setPositiveButton("Đã hiểu", null)
                    .show()
                return@setOnClickListener
            }

            DoctorRepository.registerShift(docId, dateStr, shift, maxPatients)
            Toast.makeText(this, "Đã gửi đăng ký Ca $shift ($dateStr) chờ Admin duyệt!", Toast.LENGTH_LONG).show()
            loadSchedules()
        }

        loadSchedules()
    }

    private fun openDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val picked = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                binding.etShiftDate.setText(picked)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000L
        }.show()
    }

    private fun loadSchedules() {
        binding.layoutShiftList.removeAllViews()
        val docId = SessionManager.currentDoctorId ?: 1
        val list = DoctorRepository.getDoctorSchedules(docId)

        for (sc in list) {
            val shiftCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutShiftList, false)
            shiftCard.boxAvatar.setBackgroundResource(
                if (sc.trangThai) R.drawable.bg_squircle_green else R.drawable.bg_squircle_amber
            )
            shiftCard.tvAvatarText.text = sc.caTruc.take(1).uppercase()
            shiftCard.tvItemTitle.text = "Ngày trực: ${sc.ngayTruc} (Ca ${sc.caTruc})"
            shiftCard.tvItemSubtitle.text = "Khung giờ: ${sc.gioBatDau} - ${sc.gioKetThuc} • ${sc.tenPhong}"
            shiftCard.tvItemBadge.text = sc.trangThaiDuyet
            shiftCard.tvItemBadge.setBackgroundResource(
                if (sc.trangThai) R.drawable.bg_badge_green else R.drawable.bg_badge_amber
            )
            shiftCard.tvItemBadge.setTextColor(
                Color.parseColor(if (sc.trangThai) "#059669" else "#D97706")
            )
            shiftCard.tvItemDetails.text = "Số lượng bệnh nhân tối đa nhận khám: ${sc.soLuongToiDa} BN/ca"

            if (!sc.trangThai) {
                shiftCard.layoutActions.visibility = View.VISIBLE
                shiftCard.btnPrimary.text = "✕ Hủy đăng ký ca trực này"
                shiftCard.btnPrimary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF2F2"))
                shiftCard.btnPrimary.setTextColor(Color.parseColor("#DC2626"))
                shiftCard.btnPrimary.setOnClickListener {
                    MaterialAlertDialogBuilder(this)
                        .setTitle("Hủy đăng ký ca trực?")
                        .setMessage("Bạn muốn rút lại đăng ký Ca ${sc.caTruc} ngày ${sc.ngayTruc}?")
                        .setPositiveButton("Hủy đăng ký") { _, _ ->
                            DoctorRepository.cancelPendingShift(sc.maLichTruc)
                            Toast.makeText(this, "Đã hủy đăng ký ca trực!", Toast.LENGTH_SHORT).show()
                            loadSchedules()
                        }
                        .setNegativeButton("Đóng", null)
                        .show()
                }
            }
            binding.layoutShiftList.addView(shiftCard.root)
        }
    }
}
