package vn.udn.ute.quanlyphongkham.ui.admin


import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.appck.apphealthmate.R
import vn.udn.ute.appck.apphealthmate.databinding.ActivityAdminDashboardBinding
import vn.udn.ute.appck.apphealthmate.databinding.BottomSheetAdminAiRulesBinding
import vn.udn.ute.appck.apphealthmate.databinding.BottomSheetAdminAnalyticsBinding
import vn.udn.ute.appck.apphealthmate.databinding.BottomSheetAdminBroadcastBinding
import vn.udn.ute.appck.apphealthmate.databinding.ItemAdminCardBinding
import vn.udn.ute.appck.apphealthmate.repository.AdminRepository
import vn.udn.ute.appck.apphealthmate.repository.AiRepository
import vn.udn.ute.appck.apphealthmate.repository.PatientRepository
import vn.udn.ute.appck.apphealthmate.ui.auth.LoginActivity
import vn.udn.ute.appck.apphealthmate.util.SessionManager
import vn.udn.ute.appck.apphealthmate.util.VietnameseTelex

/**
 * Màn hình Điều hành Bệnh viện Admin Control Center:
 * - 6 thẻ KPI trực quan tương tác + Cảnh báo duyệt ca trực
 * - Lưới 6 module quản trị hiện đại (Bác sĩ, Bệnh nhân, Chuyên khoa, Phòng, Lịch trực, Lịch hẹn)
 * - Báo cáo thống kê, Phát thông báo toàn viện & Huấn luyện luật AI
 */
class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val goDoctors = { startActivity(Intent(this, AdminDoctorsActivity::class.java)) }
        val goPatients = { startActivity(Intent(this, AdminPatientsActivity::class.java)) }
        val goDepts = { startActivity(Intent(this, AdminDepartmentsActivity::class.java)) }
        val goRooms = { startActivity(Intent(this, AdminRoomsActivity::class.java)) }
        val goSchedules = { startActivity(Intent(this, AdminSchedulesActivity::class.java)) }
        val goAppts = { startActivity(Intent(this, AdminAppointmentsActivity::class.java)) }

        binding.cardStatDoctors.setOnClickListener { goDoctors() }
        binding.btnGoDoctors.setOnClickListener { goDoctors() }

        binding.cardStatPatients.setOnClickListener { goPatients() }
        binding.btnGoPatients.setOnClickListener { goPatients() }

        binding.cardStatDepts.setOnClickListener { goDepts() }
        binding.btnGoDepartments.setOnClickListener { goDepts() }

        binding.cardStatRooms.setOnClickListener { goRooms() }
        binding.btnGoRooms.setOnClickListener { goRooms() }

        binding.cardStatPending.setOnClickListener { goSchedules() }
        binding.btnGoSchedules.setOnClickListener { goSchedules() }
        binding.btnQuickReview.setOnClickListener { goSchedules() }

        binding.cardStatAppointments.setOnClickListener { goAppts() }
        binding.btnGoAppointments.setOnClickListener { goAppts() }

        binding.btnAdminAnalytics.setOnClickListener { showHospitalAnalyticsDialog() }
        binding.btnAdminBroadcast.setOnClickListener { showBroadcastNotificationDialog() }
        binding.btnAdminAiRules.setOnClickListener { showManageAiRulesDialog() }

        binding.btnAdminLogout.setOnClickListener {
            SessionManager.logout(this)
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDashboard()
    }

    private fun refreshDashboard() {
        val stats = AdminRepository.getDashboardStats()
        binding.tvAdminModeBadge.text = "QUẢN TRỊ HỆ THỐNG HEALTHMATE"

        binding.tvStatDoctors.text = stats.totalDoctors.toString()
        binding.tvStatPatients.text = stats.totalPatients.toString()
        binding.tvStatDepts.text = stats.totalDepartments.toString()
        binding.tvStatRooms.text = stats.totalRooms.toString()
        binding.tvStatPending.text = stats.pendingSchedules.toString()
        binding.tvStatAppointments.text = stats.totalAppointments.toString()

        binding.tvTileDocSub.text = "${stats.totalDoctors} bác sĩ trong hệ thống"
        binding.tvTilePatSub.text = "${stats.totalPatients} hồ sơ bệnh nhân"
        binding.tvTileDeptSub.text = "${stats.totalDepartments} chuyên khoa khám"
        binding.tvTileRoomSub.text = "${stats.totalRooms} phòng khám hoạt động"
        binding.tvTileSchedSub.text = "${stats.pendingSchedules} ca trực cần duyệt"
        binding.tvTileApptSub.text = "${stats.totalAppointments} lịch hẹn toàn viện"

        if (stats.pendingSchedules > 0) {
            binding.cardPendingAlert.setCardBackgroundColor(Color.parseColor("#FFFBEB"))
            binding.cardPendingAlert.strokeColor = Color.parseColor("#F59E0B")
            binding.tvPendingAlertMsg.text = "Có ${stats.pendingSchedules} ca trực đang chờ phê duyệt & xếp phòng!"
            binding.btnQuickReview.text = "Duyệt ngay"
            binding.btnQuickReview.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#D97706"))
        } else {
            binding.cardPendingAlert.setCardBackgroundColor(Color.parseColor("#ECFDF5"))
            binding.cardPendingAlert.strokeColor = Color.parseColor("#10B981")
            binding.tvPendingAlertMsg.text = "Mọi ca trực đã được phê duyệt & phân phòng đầy đủ."
            binding.btnQuickReview.text = "Xem lịch"
            binding.btnQuickReview.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#059669"))
        }
    }

    private fun showHospitalAnalyticsDialog() {
        val appts = AdminRepository.getAllAppointments()
        val doneCount = appts.count { it.trangThai == "Đã khám" }
        val upcomingCount = appts.count { it.trangThai == "Sắp tới" || it.trangThai == "Đang chờ" }
        val cancelCount = appts.count { it.trangThai == "Đã hủy" || it.trangThai == "Đã vắng" }
        val allDoctors = PatientRepository.getAllDoctors()
        val activeDocs = allDoctors.count { it.trangThaiHoatDong }
        val aiRulesCount = AiRepository.getAllRules().size
        val aiHistoryCount = AiRepository.getAllHistory().size
        val rate = if (appts.isNotEmpty()) (doneCount * 100 / appts.size) else 0

        val sheetBinding = BottomSheetAdminAnalyticsBinding.inflate(layoutInflater)
        sheetBinding.tvAnalyticDoctors.text = "$activeDocs / ${allDoctors.size}"
        sheetBinding.tvAnalyticRate.text = "$rate%"
        sheetBinding.tvAnalyticTotalAppts.text = "Tổng: ${appts.size} ca"
        sheetBinding.tvAnalyticDoneCount.text = "$doneCount lượt"
        sheetBinding.tvAnalyticUpcomingCount.text = "$upcomingCount lượt"
        sheetBinding.tvAnalyticCancelCount.text = "$cancelCount lượt"
        sheetBinding.tvAnalyticAiRules.text = "$aiRulesCount luật"
        sheetBinding.tvAnalyticAiQueries.text = "$aiHistoryCount lượt"

        fun applyBarWeight(view: View, count: Int) {
            if (count <= 0) {
                view.visibility = View.GONE
            } else {
                view.visibility = View.VISIBLE
                val lp = view.layoutParams as LinearLayout.LayoutParams
                lp.weight = count.toFloat()
                view.layoutParams = lp
            }
        }
        applyBarWeight(sheetBinding.barSegmentDone, doneCount)
        applyBarWeight(sheetBinding.barSegmentUpcoming, upcomingCount)
        applyBarWeight(sheetBinding.barSegmentCancelled, cancelCount)

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
        sheetBinding.btnCloseAnalytics.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showBroadcastNotificationDialog() {
        val patients = AdminRepository.getAllPatients()
        val sheetBinding = BottomSheetAdminBroadcastBinding.inflate(layoutInflater)
        sheetBinding.tvBroadcastRecipientCount.text =
            "🔔 Gửi trực tiếp tới toàn bộ ${patients.size} hồ sơ bệnh nhân đang hoạt động"

        VietnameseTelex.attach(sheetBinding.etBroadcastTitle)
        VietnameseTelex.attach(sheetBinding.etBroadcastBody)
        sheetBinding.etBroadcastTitle.doAfterTextChanged { sheetBinding.tilBroadcastTitle.error = null }
        sheetBinding.etBroadcastBody.doAfterTextChanged { sheetBinding.tilBroadcastBody.error = null }

        sheetBinding.btnTplWeekend.setOnClickListener {
            sheetBinding.etBroadcastTitle.setText("Thông báo Lịch khám Cuối tuần")
            sheetBinding.etBroadcastBody.setText("Phòng khám HealthMate làm việc bình thường Thứ 7 & Chủ nhật (08:00 - 17:00). Quý bệnh nhân có thể đặt lịch trước trên app.")
        }
        sheetBinding.btnTplHoliday.setOnClickListener {
            sheetBinding.etBroadcastTitle.setText("Thông báo Lịch nghỉ Lễ")
            sheetBinding.etBroadcastBody.setText("Phòng khám tạm ngưng tiếp nhận khám định kỳ vào ngày lễ và vẫn duy trì trực cấp cứu 24/7.")
        }
        sheetBinding.btnTplHealthCheck.setOnClickListener {
            sheetBinding.etBroadcastTitle.setText("Nhắc lịch Khám Sức khỏe Định kỳ")
            sheetBinding.etBroadcastBody.setText("Kính mời quý bệnh nhân đặt lịch kiểm tra sức khỏe tổng quát định kỳ để theo dõi các chỉ số sinh hiệu và đường huyết.")
        }

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true

        sheetBinding.btnCancelBroadcast.setOnClickListener { dialog.dismiss() }
        sheetBinding.btnSendBroadcast.setOnClickListener {
            val title = sheetBinding.etBroadcastTitle.text?.toString().orEmpty().trim()
            val body = sheetBinding.etBroadcastBody.text?.toString().orEmpty().trim()
            if (title.length < 3) {
                sheetBinding.tilBroadcastTitle.error = "Vui lòng nhập tiêu đề thông báo"
                return@setOnClickListener
            }
            if (body.length < 4) {
                sheetBinding.tilBroadcastBody.error = "Vui lòng nhập nội dung thông báo chi tiết"
                return@setOnClickListener
            }
            for (pat in patients) {
                PatientRepository.createNotification(pat.soDienThoai, title, body, "ADMIN")
            }
            dialog.dismiss()
            Toast.makeText(this, "Đã gửi thông báo tới ${patients.size} bệnh nhân!", Toast.LENGTH_LONG).show()
        }
        dialog.show()
    }

    private fun showManageAiRulesDialog() {
        val rules = AiRepository.getAllRules()
        val sheetBinding = BottomSheetAdminAiRulesBinding.inflate(layoutInflater)
        sheetBinding.tvAiRulesSub.text = "Đang vận hành toàn bộ ${rules.size} quy tắc phân loại triệu chứng"

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true

        sheetBinding.layoutAiRulesContainer.removeAllViews()
        for (rule in rules) {
            val card = ItemAdminCardBinding.inflate(layoutInflater, sheetBinding.layoutAiRulesContainer, false)
            card.tvAvatarText.text = "M${rule.priority}"
            card.tvItemTitle.text = rule.ruleName
            card.tvItemSubtitle.text = "Chuyên khoa đích: Khoa ${rule.departmentName} • Tin cậy ${rule.confidence}%"
            card.tvItemBadge.text = when (rule.priority) {
                5 -> "Mức 5 - Cấp cứu"
                4 -> "Mức 4 - Khẩn"
                3 -> "Mức 3 - Sớm"
                else -> "Mức ${rule.priority} - Định kỳ"
            }
            when {
                rule.priority >= 5 -> {
                    card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_red)
                    card.tvAvatarText.setTextColor(Color.parseColor("#DC2626"))
                    card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_red)
                    card.tvItemBadge.setTextColor(Color.parseColor("#DC2626"))
                }
                rule.priority >= 3 -> {
                    card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_amber)
                    card.tvAvatarText.setTextColor(Color.parseColor("#D97706"))
                    card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_amber)
                    card.tvItemBadge.setTextColor(Color.parseColor("#D97706"))
                }
                else -> {
                    card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_green)
                    card.tvAvatarText.setTextColor(Color.parseColor("#059669"))
                    card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_green)
                    card.tvItemBadge.setTextColor(Color.parseColor("#059669"))
                }
            }
            val previewKw = rule.symptomKeywords.split(",").take(6).joinToString(",") { it.trim() }
            card.tvItemDetails.text = "Từ khóa: $previewKw..."
            sheetBinding.layoutAiRulesContainer.addView(card.root)
        }

        sheetBinding.btnSheetAddAiRule.setOnClickListener {
            dialog.dismiss()
            showAddAiRuleDialog()
        }
        sheetBinding.btnCloseAiRules.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showAddAiRuleDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 20, 48, 8)
        }
        val depts = PatientRepository.getAllDepartments().map { it.tenKhoa }
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@AdminDashboardActivity, android.R.layout.simple_spinner_dropdown_item, depts)
        }
        val etRuleName = EditText(this).apply { hint = "Tên quy tắc (VD: Đau vai cấp → Cơ Xương Khớp)" }
        val etKeywords = EditText(this).apply { hint = "Từ khóa triệu chứng (ngăn cách dấu phẩy)" }
        val etAdvice = EditText(this).apply { hint = "Lời khuyên sơ bộ của bác sĩ" }
        VietnameseTelex.attach(etRuleName)
        VietnameseTelex.attach(etKeywords)
        VietnameseTelex.attach(etAdvice)

        container.addView(spinner)
        container.addView(etRuleName)
        container.addView(etKeywords)
        container.addView(etAdvice)

        MaterialAlertDialogBuilder(this)
            .setTitle("Huấn luyện Luật Triệu chứng Mới")
            .setView(container)
            .setPositiveButton("Lưu luật AI") { _, _ ->
                val dept = depts.getOrNull(spinner.selectedItemPosition) ?: "Nội khoa"
                val name = etRuleName.text.toString().trim().ifEmpty { "Triệu chứng mới → $dept" }
                val kw = etKeywords.text.toString().trim()
                val advice = etAdvice.text.toString().trim().ifEmpty { "• Đặt lịch khám chuyên khoa $dept để bác sĩ tư vấn trực tiếp." }
                if (kw.isEmpty()) {
                    Toast.makeText(this, "Vui lòng nhập ít nhất 1 từ khóa triệu chứng!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                AiRepository.addRule(name, kw, dept, 3, advice)
                Toast.makeText(this, "Đã bổ sung luật AI cho khoa $dept!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }
}
