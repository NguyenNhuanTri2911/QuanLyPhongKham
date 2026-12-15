package vn.udn.ute.quanlyphongkham.ui.admin

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityAdminPatientsBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetPatientSummaryBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAdminCardBinding
import vn.udn.ute.quanlyphongkham.model.NguoiDung
import vn.udn.ute.quanlyphongkham.repository.AdminRepository
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.util.MedicalPrefsManager
import vn.udn.ute.quanlyphongkham.util.VietnameseTelex

/**
 * Màn hình Quản lý Bệnh nhân (dbo.NguoiDung):
 * - Tìm kiếm theo họ tên, SĐT, email, địa chỉ + 3 Tab lọc trạng thái (Tất cả, Hoạt động, Đã khóa)
 * - Xem nhanh Hồ sơ sức khỏe & Lịch sử khám/đơn thuốc của bệnh nhân
 * - Xác nhận trước khi Khóa/Mở khóa (bảo toàn mật khẩu gốc khi mở khóa)
 */
class AdminPatientsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminPatientsBinding
    private var currentFilter = "ALL"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminPatientsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        VietnameseTelex.attach(binding.etSearchAdminPatient)
        binding.etSearchAdminPatient.doAfterTextChanged { loadPatients() }

        binding.btnPatFilterAll.setOnClickListener { selectFilter("ALL") }
        binding.btnPatFilterActive.setOnClickListener { selectFilter("ACTIVE") }
        binding.btnPatFilterLocked.setOnClickListener { selectFilter("LOCKED") }

        selectFilter("ALL")
    }

    private fun selectFilter(filter: String) {
        currentFilter = filter
        val map = mapOf(
            "ALL" to binding.btnPatFilterAll,
            "ACTIVE" to binding.btnPatFilterActive,
            "LOCKED" to binding.btnPatFilterLocked
        )
        for ((k, btn) in map) {
            if (k == filter) {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2563EB"))
                btn.setTextColor(Color.WHITE)
            } else {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
                btn.setTextColor(Color.parseColor("#1E40AF"))
            }
        }
        loadPatients()
    }

    private fun loadPatients() {
        binding.layoutAdminPatients.removeAllViews()
        val allPatients = AdminRepository.getAllPatients()
        val byStatus = when (currentFilter) {
            "ACTIVE" -> allPatients.filter { it.matKhau != "LOCKED" }
            "LOCKED" -> allPatients.filter { it.matKhau == "LOCKED" }
            else -> allPatients
        }

        val q = binding.etSearchAdminPatient.text?.toString().orEmpty().trim()
        val normQ = VietnameseTelex.removeAccents(q)
        val patients = if (normQ.isEmpty()) {
            byStatus
        } else {
            byStatus.filter { p ->
                VietnameseTelex.removeAccents(p.hoTen).contains(normQ) ||
                        p.soDienThoai.contains(q) ||
                        VietnameseTelex.removeAccents(p.email.orEmpty()).contains(normQ) ||
                        VietnameseTelex.removeAccents(p.diaChi.orEmpty()).contains(normQ)
            }
        }

        if (patients.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không có bệnh nhân nào khớp bộ lọc."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutAdminPatients.addView(tvEmpty)
            return
        }

        for (p in patients) {
            val isLocked = p.matKhau == "LOCKED"
            val appts = PatientRepository.getAppointmentsByPatient(p.soDienThoai)
            val rxs = PatientRepository.getPrescriptionsByPatient(p.soDienThoai)

            val itemCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutAdminPatients, false)
            val initials = p.hoTen.trim().split(" ").takeLast(2).joinToString("") { it.take(1).uppercase() }
            itemCard.boxAvatar.setBackgroundResource(
                if (isLocked) R.drawable.bg_squircle_red else R.drawable.bg_squircle_blue
            )
            itemCard.tvAvatarText.text = initials.ifEmpty { "BN" }
            itemCard.tvItemTitle.text = p.hoTen
            itemCard.tvItemSubtitle.text = "SĐT: ${p.soDienThoai} • ${appts.size} Lịch hẹn • ${rxs.size} Đơn thuốc"
            itemCard.tvItemBadge.text = if (isLocked) "Đã khóa" else "Hoạt động"
            itemCard.tvItemBadge.setBackgroundResource(
                if (isLocked) R.drawable.bg_badge_red else R.drawable.bg_badge_green
            )
            itemCard.tvItemBadge.setTextColor(
                Color.parseColor(if (isLocked) "#DC2626" else "#059669")
            )
            itemCard.tvItemDetails.text =
                "Email: ${p.email ?: "Chưa cập nhật"} • Giới tính: ${p.gioiTinh} • Nhóm máu: ${p.nhomMau ?: "O+"}\n" +
                        "Địa chỉ: ${p.diaChi ?: "Chưa cập nhật"}"
            itemCard.layoutActions.visibility = View.VISIBLE

            itemCard.btnPrimary.text = "📋 Xem bệnh sử"
            itemCard.btnPrimary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
            itemCard.btnPrimary.setTextColor(Color.parseColor("#1D4ED8"))
            itemCard.btnPrimary.setOnClickListener {
                showPatientMedicalSummaryDialog(p)
            }

            itemCard.btnSecondary.visibility = View.VISIBLE
            if (isLocked) {
                itemCard.btnSecondary.text = "🔓 Mở khóa"
                itemCard.btnSecondary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#ECFDF5"))
                itemCard.btnSecondary.setTextColor(Color.parseColor("#059669"))
            } else {
                itemCard.btnSecondary.text = "🔒 Khóa TK"
                itemCard.btnSecondary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF2F2"))
                itemCard.btnSecondary.setTextColor(Color.parseColor("#DC2626"))
            }

            itemCard.btnSecondary.setOnClickListener {
                MaterialAlertDialogBuilder(this)
                    .setTitle(if (isLocked) "Mở khóa tài khoản bệnh nhân?" else "Khóa tài khoản bệnh nhân?")
                    .setMessage(
                        if (isLocked) {
                            "Mở khóa cho ${p.hoTen} (${p.soDienThoai})? Mật khẩu trước khi khóa của bệnh nhân sẽ được khôi phục nguyên vẹn."
                        } else {
                            "Bạn có chắc chắn muốn tạm khóa tài khoản của ${p.hoTen} (${p.soDienThoai})?"
                        }
                    )
                    .setPositiveButton(if (isLocked) "Mở khóa" else "Khóa tài khoản") { _, _ ->
                        AdminRepository.toggleUserLock(p.soDienThoai, !isLocked)
                        Toast.makeText(this, "Đã cập nhật trạng thái tài khoản!", Toast.LENGTH_SHORT).show()
                        loadPatients()
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }

            binding.layoutAdminPatients.addView(itemCard.root)
        }
    }

    private fun showPatientMedicalSummaryDialog(p: NguoiDung) {
        val appts = PatientRepository.getAppointmentsByPatient(p.soDienThoai)
        val rxs = PatientRepository.getPrescriptionsByPatient(p.soDienThoai)
        val extra = MedicalPrefsManager.getMedicalExtra(this, p.soDienThoai)

        val sheetBinding = BottomSheetPatientSummaryBinding.inflate(layoutInflater)
        val initials = p.hoTen.trim().split("\\s+".toRegex()).takeLast(2).joinToString("") { it.take(1).uppercase() }
        sheetBinding.tvPatSumInitials.text = initials.ifEmpty { "BN" }
        sheetBinding.tvPatSumName.text = p.hoTen
        sheetBinding.tvPatSumMeta.text = "${p.gioiTinh} • NS: ${p.ngaySinh ?: "N/A"} • SĐT: ${p.soDienThoai}"
        sheetBinding.tvPatSumBlood.text = p.nhomMau ?: "O+"
        sheetBinding.tvPatSumHeight.text = "${p.chieuCao ?: "170"} cm"
        sheetBinding.tvPatSumWeight.text = "${p.canNang ?: "65"} kg"
        sheetBinding.tvPatSumAlerts.text =
            "⚠️ Dị ứng: ${extra.allergies}\n" +
                    "🩺 Bệnh nền: ${extra.chronicConditions}\n" +
                    "📞 SOS: ${extra.emergencyContactName} (${extra.emergencyContactPhone})"

        sheetBinding.tvPatSumApptsHeader.text = "Lịch sử Lịch hẹn (${appts.size})"
        sheetBinding.layoutPatSumAppts.removeAllViews()
        if (appts.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Chưa có lịch hẹn khám nào."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 12f
            }
            sheetBinding.layoutPatSumAppts.addView(tvEmpty)
        } else {
            for (ap in appts.take(4)) {
                val card = ItemAdminCardBinding.inflate(layoutInflater, sheetBinding.layoutPatSumAppts, false)
                card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_blue)
                card.tvAvatarText.text = "#${ap.maLichHen}"
                card.tvItemTitle.text = "${ap.tenBacSi} (Khoa ${ap.tenKhoa})"
                card.tvItemSubtitle.text = "${ap.ngayKham} • ${ap.khungGio}"
                card.tvItemBadge.text = ap.trangThai
                when (ap.trangThai) {
                    "Đã khám" -> {
                        card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_green)
                        card.tvItemBadge.setTextColor(Color.parseColor("#059669"))
                    }
                    "Đã hủy", "Đã vắng" -> {
                        card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_red)
                        card.tvItemBadge.setTextColor(Color.parseColor("#DC2626"))
                    }
                    else -> {
                        card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_blue)
                        card.tvItemBadge.setTextColor(Color.parseColor("#1E40AF"))
                    }
                }
                card.tvItemDetails.text = "Triệu chứng: ${ap.trieuChung.ifBlank { "Theo dõi khám" }}"
                sheetBinding.layoutPatSumAppts.addView(card.root)
            }
        }

        sheetBinding.tvPatSumRxHeader.text = "Đơn thuốc đã kê (${rxs.size})"
        sheetBinding.layoutPatSumRx.removeAllViews()
        if (rxs.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Chưa có đơn thuốc điện tử."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 12f
            }
            sheetBinding.layoutPatSumRx.addView(tvEmpty)
        } else {
            for (dt in rxs.take(3)) {
                val card = ItemAdminCardBinding.inflate(layoutInflater, sheetBinding.layoutPatSumRx, false)
                card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_teal)
                card.tvAvatarText.text = "Rx"
                card.tvAvatarText.setTextColor(Color.parseColor("#0284C7"))
                card.tvItemTitle.text = dt.chanDoan
                card.tvItemSubtitle.text = "Đơn #${dt.maDonThuoc} (${dt.ngayKe}) • ${dt.tenBacSi}"
                card.tvItemBadge.text = "${dt.danhSachThuoc.size} thuốc"
                card.tvItemDetails.text = dt.danhSachThuoc.joinToString("\n") { "• ${it.tenThuoc} (${it.lieuLuong})" }
                sheetBinding.layoutPatSumRx.addView(card.root)
            }
        }

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
        sheetBinding.btnClosePatSummary.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }
}
