package vn.udn.ute.quanlyphongkham.ui.admin


import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.appck.apphealthmate.R
import vn.udn.ute.appck.apphealthmate.databinding.ActivityAdminAppointmentsBinding
import vn.udn.ute.appck.apphealthmate.databinding.ItemAppointmentCardBinding
import vn.udn.ute.appck.apphealthmate.model.LichHen
import vn.udn.ute.appck.apphealthmate.repository.AdminRepository
import vn.udn.ute.appck.apphealthmate.repository.DoctorRepository
import vn.udn.ute.appck.apphealthmate.repository.PatientRepository
import vn.udn.ute.appck.apphealthmate.util.DoctorFormatter
import vn.udn.ute.appck.apphealthmate.util.VietnameseTelex

/**
 * Màn hình Giám sát toàn bộ lịch hẹn trên hệ thống (dbo.LichHen):
 * - Tìm kiếm theo tên BN, Bác sĩ, SĐT, Chuyên khoa, Mã lịch
 * - 4 Tab lọc trạng thái (Tất cả, Sắp tới, Đã khám, Đã hủy)
 * - Cho phép Admin xác nhận Đã khám hoặc Hủy lịch hộ có ghi lý do
 */
class AdminAppointmentsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminAppointmentsBinding
    private var currentStatusTab = "ALL"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminAppointmentsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        VietnameseTelex.attach(binding.etSearchAdminAppt)
        binding.etSearchAdminAppt.doAfterTextChanged { loadAllAppointments() }

        binding.btnAdminApptAll.setOnClickListener { selectStatusTab("ALL") }
        binding.btnAdminApptUpcoming.setOnClickListener { selectStatusTab("UPCOMING") }
        binding.btnAdminApptCompleted.setOnClickListener { selectStatusTab("COMPLETED") }
        binding.btnAdminApptCancelled.setOnClickListener { selectStatusTab("CANCELLED") }

        selectStatusTab("ALL")
    }

    private fun selectStatusTab(tab: String) {
        currentStatusTab = tab
        val map = mapOf(
            "ALL" to binding.btnAdminApptAll,
            "UPCOMING" to binding.btnAdminApptUpcoming,
            "COMPLETED" to binding.btnAdminApptCompleted,
            "CANCELLED" to binding.btnAdminApptCancelled
        )
        for ((k, btn) in map) {
            if (k == tab) {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2563EB"))
                btn.setTextColor(Color.WHITE)
            } else {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
                btn.setTextColor(Color.parseColor("#1E40AF"))
            }
        }
        loadAllAppointments()
    }

    private fun loadAllAppointments() {
        binding.layoutAdminAppointments.removeAllViews()
        val all = AdminRepository.getAllAppointments()
        val byTab = when (currentStatusTab) {
            "UPCOMING" -> all.filter { it.trangThai == "Sắp tới" || it.trangThai == "Đang chờ" }
            "COMPLETED" -> all.filter { it.trangThai == "Đã khám" }
            "CANCELLED" -> all.filter { it.trangThai == "Đã hủy" || it.trangThai == "Đã vắng" }
            else -> all
        }
        val q = binding.etSearchAdminAppt.text?.toString().orEmpty().trim()
        val normQ = VietnameseTelex.removeAccents(q)
        val list = if (normQ.isEmpty()) {
            byTab
        } else {
            byTab.filter { ap ->
                val bn = VietnameseTelex.removeAccents(ap.tenNguoiKham ?: ap.tenBenhNhan)
                val bs = VietnameseTelex.removeAccents(ap.tenBacSi)
                val khoa = VietnameseTelex.removeAccents(ap.tenKhoa)
                val sym = VietnameseTelex.removeAccents(ap.trieuChung)
                bn.contains(normQ) || bs.contains(normQ) || khoa.contains(normQ) ||
                        sym.contains(normQ) || ap.soDienThoaiBn.contains(q) || ap.maLichHen.toString() == q
            }
        }

        if (list.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không có lịch hẹn nào khớp bộ lọc hiện tại."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutAdminAppointments.addView(tvEmpty)
            return
        }

        for (ap in list) {
            val apptCard = ItemAppointmentCardBinding.inflate(layoutInflater, binding.layoutAdminAppointments, false)
            apptCard.tvApptDateTime.text = "#${ap.maLichHen} • ${ap.ngayKham} (${ap.khungGio})"
            apptCard.tvApptStatusBadge.text = ap.trangThai
            when (ap.trangThai) {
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
            apptCard.tvApptTitle.text = "BS: ${DoctorFormatter.formatName(ap.hocViBacSi, ap.tenBacSi)} (Khoa ${ap.tenKhoa})"
            apptCard.tvApptSubtitle.text = "BN: ${ap.tenNguoiKham ?: ap.tenBenhNhan} (${ap.soDienThoaiBn}) • ${ap.tenPhong}"
            val cancelInfo = if (!ap.lyDoHuy.isNullOrBlank()) "\nLý do hủy: ${ap.lyDoHuy}" else ""
            apptCard.tvApptNotes.text = "Triệu chứng: ${ap.trieuChung}$cancelInfo"

            if (ap.trangThai == "Sắp tới" || ap.trangThai == "Đang chờ") {
                apptCard.btnApptAction.visibility = View.VISIBLE
                apptCard.btnApptAction.text = "✓ Xác nhận Đã khám"
                apptCard.btnApptAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#ECFDF5"))
                apptCard.btnApptAction.setTextColor(Color.parseColor("#059669"))
                apptCard.btnApptAction.setOnClickListener {
                    DoctorRepository.updateAppointmentStatus(ap.maLichHen, "Đã khám")
                    Toast.makeText(this, "Đã chuyển lịch #${ap.maLichHen} sang Đã khám!", Toast.LENGTH_SHORT).show()
                    loadAllAppointments()
                }

                apptCard.btnApptSecondaryAction.visibility = View.VISIBLE
                apptCard.btnApptSecondaryAction.text = "✕ Hủy lịch (Admin)"
                apptCard.btnApptSecondaryAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF2F2"))
                apptCard.btnApptSecondaryAction.setTextColor(Color.parseColor("#DC2626"))
                apptCard.btnApptSecondaryAction.setOnClickListener {
                    showAdminCancelDialog(ap)
                }
            }

            binding.layoutAdminAppointments.addView(apptCard.root)
        }
    }

    private fun showAdminCancelDialog(ap: LichHen) {
        val etReason = EditText(this).apply {
            hint = "Lý do Admin hủy lịch hẹn..."
            setText("Điều chỉnh lịch phòng khám bởi Quản trị viên")
            setPadding(48, 32, 48, 32)
        }
        VietnameseTelex.attach(etReason)
        MaterialAlertDialogBuilder(this)
            .setTitle("Hủy lịch hẹn #${ap.maLichHen}")
            .setMessage("Xác nhận hủy lịch khám của BN ${ap.tenNguoiKham ?: ap.tenBenhNhan} với ${ap.tenBacSi}?")
            .setView(etReason)
            .setPositiveButton("Xác nhận hủy") { _, _ ->
                val reason = etReason.text.toString().trim().ifEmpty { "Hủy bởi Quản trị viên" }
                PatientRepository.cancelAppointment(ap.maLichHen, reason)
                Toast.makeText(this, "Đã hủy lịch hẹn #${ap.maLichHen}!", Toast.LENGTH_SHORT).show()
                loadAllAppointments()
            }
            .setNegativeButton("Đóng", null)
            .show()
    }
}
