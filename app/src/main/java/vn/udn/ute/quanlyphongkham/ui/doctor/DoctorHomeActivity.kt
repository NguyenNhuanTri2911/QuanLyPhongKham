package vn.udn.ute.quanlyphongkham.ui.doctor

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityDoctorHomeBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetDoctorIssuedRxBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetDoctorQuickPrescribeBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAdminCardBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAppointmentCardBinding
import vn.udn.ute.quanlyphongkham.repository.DoctorRepository
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.util.DoctorFormatter
import vn.udn.ute.quanlyphongkham.util.SessionManager
import vn.udn.ute.quanlyphongkham.util.VietnameseTelex

/**
 * Trang chủ Bác sĩ (Clinical Mobile Portal):
 * - Header chuyên khoa + Trạng thái ca trực phòng khám hôm nay
 * - 3 KPI ca trực / chờ khám / đã khám + 4 công cụ lâm sàng nhanh
 * - Tìm kiếm bệnh nhân & lọc tức thì + Bottom Navigation Bar
 */
class DoctorHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorHomeBinding
    private var currentQueueFilter = "ALL"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
        VietnameseTelex.attach(binding.etSearchPatient)
        binding.etSearchPatient.doAfterTextChanged { renderPatientQueue() }
    }

    override fun onResume() {
        super.onResume()
        loadDoctorDashboard()
    }

    private fun setupNavigation() {
        binding.btnManageSchedule.setOnClickListener {
            startActivity(Intent(this, DoctorScheduleActivity::class.java))
        }
        binding.btnPatientList.setOnClickListener {
            startActivity(Intent(this, DoctorPatientListActivity::class.java))
        }
        binding.btnDoctorProfile.setOnClickListener {
            startActivity(Intent(this, DoctorProfileActivity::class.java))
        }
        binding.btnQuickPrescribe.setOnClickListener { showQuickPrescribeDialog() }
        binding.btnIssuedPrescriptions.setOnClickListener { showIssuedPrescriptionsDialog() }

        binding.cardKpiShifts.setOnClickListener {
            startActivity(Intent(this, DoctorScheduleActivity::class.java))
        }
        binding.cardKpiWaiting.setOnClickListener { applyQueueFilter("WAITING") }
        binding.cardKpiCompleted.setOnClickListener { applyQueueFilter("COMPLETED") }

        binding.btnDocTabAll.setOnClickListener { applyQueueFilter("ALL") }
        binding.btnDocTabWaiting.setOnClickListener { applyQueueFilter("WAITING") }
        binding.btnDocTabCompleted.setOnClickListener { applyQueueFilter("COMPLETED") }

        // Bottom Navigation Bar
        binding.navDocSchedule.setOnClickListener {
            startActivity(Intent(this, DoctorScheduleActivity::class.java))
        }
        binding.navDocPatients.setOnClickListener {
            startActivity(Intent(this, DoctorPatientListActivity::class.java))
        }
        binding.navDocProfile.setOnClickListener {
            startActivity(Intent(this, DoctorProfileActivity::class.java))
        }
    }

    private fun applyQueueFilter(filter: String) {
        currentQueueFilter = filter
        updateFilterTabUi()
        renderPatientQueue()
    }

    private fun updateFilterTabUi() {
        val tabs = mapOf(
            "ALL" to binding.btnDocTabAll,
            "WAITING" to binding.btnDocTabWaiting,
            "COMPLETED" to binding.btnDocTabCompleted
        )
        for ((key, btn) in tabs) {
            if (key == currentQueueFilter) {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#0284C7"))
                btn.setTextColor(Color.WHITE)
            } else {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E0F2FE"))
                btn.setTextColor(Color.parseColor("#0369A1"))
            }
        }
    }

    private fun loadDoctorDashboard() {
        val docId = SessionManager.currentDoctorId ?: 1
        val doc = PatientRepository.getDoctorById(docId)
        binding.tvDoctorInitials.text = DoctorFormatter.initials(doc?.hoTen ?: SessionManager.currentName)
        binding.tvDoctorGreeting.text = doc?.let { DoctorFormatter.formatName(it.hocVi, it.hoTen) } ?: SessionManager.currentName
        binding.tvDoctorSpecialtyBadge.text = if (doc != null) {
            "Khoa ${doc.tenKhoa} • ⭐ ${String.format("%.1f", doc.danhGia)}"
        } else {
            "DOCTOR PORTAL"
        }

        val schedules = DoctorRepository.getDoctorSchedules(docId)
        val approved = schedules.firstOrNull { it.trangThai }
        binding.tvTodayShiftBanner.text = if (approved != null) {
            "Ca trực: ${approved.caTruc} (${approved.gioBatDau}-${approved.gioKetThuc}) • ${approved.tenPhong}"
        } else {
            "Chưa có ca trực được duyệt — Bấm 'Đăng ký Lịch trực' để thêm ca"
        }

        val (shifts, waiting, completed) = DoctorRepository.getDailyStats(docId)
        binding.tvStatShifts.text = shifts.toString()
        binding.tvStatWaiting.text = waiting.toString()
        binding.tvStatCompleted.text = completed.toString()

        updateFilterTabUi()
        renderPatientQueue()
    }

    private fun renderPatientQueue() {
        val docId = SessionManager.currentDoctorId ?: 1
        val query = binding.etSearchPatient.text?.toString().orEmpty().trim()
        val normQuery = VietnameseTelex.removeAccents(query)

        val all = DoctorRepository.getDoctorAppointments(docId)
        val byStatus = when (currentQueueFilter) {
            "WAITING" -> all.filter { it.trangThai == "Sắp tới" || it.trangThai == "Đang chờ" }
            "COMPLETED" -> all.filter { it.trangThai == "Đã khám" }
            else -> all
        }
        val list = if (normQuery.isEmpty()) {
            byStatus
        } else {
            byStatus.filter { ap ->
                val name = VietnameseTelex.removeAccents(ap.tenNguoiKham ?: ap.tenBenhNhan)
                val sym = VietnameseTelex.removeAccents(ap.trieuChung)
                name.contains(normQuery) || ap.soDienThoaiBn.contains(query) || sym.contains(normQuery)
            }
        }

        binding.layoutTodayPatients.removeAllViews()
        if (list.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không có bệnh nhân phù hợp trong danh sách hiện tại."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
                setPadding(8, 12, 8, 12)
            }
            binding.layoutTodayPatients.addView(tvEmpty)
            return
        }

        for (ap in list) {
            val apptCard = ItemAppointmentCardBinding.inflate(layoutInflater, binding.layoutTodayPatients, false)
            apptCard.tvApptDateTime.text = "${ap.ngayKham} • ${ap.khungGio}"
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

            apptCard.tvApptTitle.text = "BN: ${ap.tenNguoiKham ?: ap.tenBenhNhan}"
            apptCard.tvApptSubtitle.text = "SĐT: ${ap.soDienThoaiBn} • ${ap.tenPhong}"
            apptCard.tvApptNotes.text = "Triệu chứng: ${ap.trieuChung}"
            apptCard.btnApptAction.visibility = View.VISIBLE
            apptCard.btnApptAction.text = "Mở hồ sơ khám & Kê đơn →"
            apptCard.btnApptAction.setOnClickListener {
                val intent = Intent(this, DoctorExamineActivity::class.java)
                intent.putExtra("EXTRA_APPOINTMENT_ID", ap.maLichHen)
                startActivity(intent)
            }
            binding.layoutTodayPatients.addView(apptCard.root)
        }
    }

    private fun showQuickPrescribeDialog() {
        val docId = SessionManager.currentDoctorId ?: 1
        val appts = DoctorRepository.getDoctorAppointments(docId)
        if (appts.isEmpty()) {
            MaterialAlertDialogBuilder(this)
                .setTitle("Chưa có bệnh nhân đặt khám")
                .setMessage("Hiện chưa có lịch hẹn nào để kê đơn thuốc nhanh.")
                .setPositiveButton("Đóng", null)
                .show()
            return
        }

        val sheetBinding = BottomSheetDoctorQuickPrescribeBinding.inflate(layoutInflater)
        sheetBinding.tvQuickPickCount.text = "${appts.size} bệnh nhân"

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true

        sheetBinding.layoutQuickPickPatients.removeAllViews()
        for (ap in appts) {
            val patientName = ap.tenNguoiKham ?: ap.tenBenhNhan
            val card = ItemAdminCardBinding.inflate(layoutInflater, sheetBinding.layoutQuickPickPatients, false)
            val initials = patientName.trim().split("\\s+".toRegex()).takeLast(2).joinToString("") { it.take(1).uppercase() }
            card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_blue)
            card.tvAvatarText.text = initials.ifEmpty { "BN" }
            card.tvItemTitle.text = patientName
            card.tvItemSubtitle.text = "${ap.khungGio} • ${ap.tenPhong} • ${ap.soDienThoaiBn}"
            card.tvItemBadge.text = ap.trangThai
            when (ap.trangThai) {
                "Đã khám" -> {
                    card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_green)
                    card.tvItemBadge.setTextColor(Color.parseColor("#059669"))
                }
                "Đang chờ" -> {
                    card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_amber)
                    card.tvItemBadge.setTextColor(Color.parseColor("#D97706"))
                }
                else -> {
                    card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_blue)
                    card.tvItemBadge.setTextColor(Color.parseColor("#1E40AF"))
                }
            }
            card.tvItemDetails.text = "Triệu chứng: ${ap.trieuChung.ifBlank { "Theo dõi lâm sàng" }}"
            card.layoutActions.visibility = View.VISIBLE
            card.btnPrimary.text = "Kê đơn thuốc →"
            card.btnPrimary.setOnClickListener {
                dialog.dismiss()
                val intent = Intent(this, DoctorPrescriptionActivity::class.java)
                intent.putExtra("EXTRA_APPOINTMENT_ID", ap.maLichHen)
                intent.putExtra("EXTRA_PATIENT_PHONE", ap.soDienThoaiBn)
                intent.putExtra("EXTRA_PATIENT_NAME", patientName)
                intent.putExtra("EXTRA_SYMPTOMS", ap.trieuChung)
                startActivity(intent)
            }
            sheetBinding.layoutQuickPickPatients.addView(card.root)
        }

        sheetBinding.btnCloseQuickPick.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showIssuedPrescriptionsDialog() {
        val docId = SessionManager.currentDoctorId ?: 1
        val rxs = DoctorRepository.getPrescriptionsByDoctor(docId)

        val sheetBinding = BottomSheetDoctorIssuedRxBinding.inflate(layoutInflater)
        sheetBinding.tvIssuedTotalRx.text = rxs.size.toString()
        sheetBinding.tvIssuedTotalMeds.text = rxs.sumOf { it.danhSachThuoc.size }.toString()

        sheetBinding.layoutIssuedRxList.removeAllViews()
        if (rxs.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Bạn chưa kê đơn thuốc nào trong phiên làm việc này."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
                setPadding(4, 12, 4, 12)
            }
            sheetBinding.layoutIssuedRxList.addView(tvEmpty)
        } else {
            for (dt in rxs) {
                val card = ItemAdminCardBinding.inflate(layoutInflater, sheetBinding.layoutIssuedRxList, false)
                card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_teal)
                card.tvAvatarText.text = "#${dt.maDonThuoc}"
                card.tvAvatarText.setTextColor(Color.parseColor("#0284C7"))
                card.tvItemTitle.text = dt.chanDoan.ifBlank { "Đơn thuốc #${dt.maDonThuoc}" }
                card.tvItemSubtitle.text = "BN: ${dt.tenBenhNhan} • Ngày ${dt.ngayKe}"
                card.tvItemBadge.text = "${dt.danhSachThuoc.size} thuốc"
                card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_green)
                card.tvItemBadge.setTextColor(Color.parseColor("#059669"))
                val medsSummary = dt.danhSachThuoc.joinToString("\n") {
                    "• ${it.tenThuoc} (${it.soLuong} ${it.loaiThuoc}) — ${it.lieuLuong}"
                }
                card.tvItemDetails.text = medsSummary.ifBlank { "Chưa có chi tiết thuốc" }
                sheetBinding.layoutIssuedRxList.addView(card.root)
            }
        }

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
        sheetBinding.btnCloseIssuedRx.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }
}
