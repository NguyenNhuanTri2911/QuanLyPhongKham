package vn.udn.ute.quanlyphongkham.ui.patient

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityPatientHomeBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAppointmentCardBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemDepartmentChipBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemDoctorCardBinding
import vn.udn.ute.quanlyphongkham.repository.AiRepository
import vn.udn.ute.quanlyphongkham.repository.AuthRepository
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.util.SessionManager

/**
 * Trang chủ Bệnh nhân.
 * Hiển thị lịch hẹn sắp tới, lối tắt Trợ lý Y tế AI, danh sách Chuyên khoa, Bác sĩ nổi bật và Lịch sử AI.
 */
class PatientHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPatientHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPatientHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
    }

    override fun onResume() {
        super.onResume()
        loadHomeData()
    }

    private fun setupNavigation() {
        binding.cardAiBanner.setOnClickListener {
            startActivity(Intent(this, AiSymptomActivity::class.java))
        }
        binding.btnOpenAi.setOnClickListener {
            startActivity(Intent(this, AiSymptomActivity::class.java))
        }
        binding.btnBookByDept.setOnClickListener {
            val intent = Intent(this, SelectDepartmentActivity::class.java)
            intent.putExtra("EXTRA_BOOKING_MODE", "DOCTOR")
            startActivity(intent)
        }
        binding.btnBookByDate.setOnClickListener {
            val intent = Intent(this, BookingByDateActivity::class.java)
            startActivity(intent)
        }
        binding.btnViewAllAppointments.setOnClickListener {
            startActivity(Intent(this, AppointmentsActivity::class.java))
        }
        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(this, NotificationActivity::class.java))
        }

        // Bottom Navigation
        binding.navAi.setOnClickListener {
            startActivity(Intent(this, AiSymptomActivity::class.java))
        }
        binding.navAppointments.setOnClickListener {
            startActivity(Intent(this, AppointmentsActivity::class.java))
        }
        binding.navMedications.setOnClickListener {
            startActivity(Intent(this, MedicationsActivity::class.java))
        }
        binding.navProfile.setOnClickListener {
            startActivity(Intent(this, PatientProfileActivity::class.java))
        }
    }

    private fun loadHomeData() {
        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
        val user = AuthRepository.getUserByPhone(phone)
        binding.tvPatientName.text = user?.hoTen ?: SessionManager.currentName.ifBlank { "Nguyễn Văn Bệnh Nhân" }

        val unreadCount = PatientRepository.getUnreadNotificationCount(phone)
        binding.btnNotifications.text = if (unreadCount > 0) "Thông báo ($unreadCount)" else "Thông báo"

        // 1. Lịch hẹn sắp tới gần nhất bằng ItemAppointmentCardBinding
        binding.layoutUpcomingAppointment.removeAllViews()
        val upcoming = PatientRepository.getAppointmentsByPatient(phone)
            .firstOrNull { it.trangThai == "Sắp tới" || it.trangThai == "Đang chờ" }

        if (upcoming == null) {
            val tvEmpty = TextView(this).apply {
                text = "Hiện chưa có lịch khám sắp tới. Hãy chọn 'Đặt theo Khoa' hoặc 'Trợ lý AI' để đặt khám."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 13f
                setPadding(8, 8, 8, 8)
            }
            binding.layoutUpcomingAppointment.addView(tvEmpty)
        } else {
            val apptBinding = ItemAppointmentCardBinding.inflate(layoutInflater, binding.layoutUpcomingAppointment, false)
            apptBinding.tvApptDateTime.text = "${upcoming.ngayKham} • ${upcoming.khungGio}"
            apptBinding.tvApptStatusBadge.text = upcoming.trangThai
            apptBinding.tvApptStatusBadge.setBackgroundResource(R.drawable.bg_badge_blue)
            apptBinding.tvApptTitle.text = vn.udn.ute.quanlyphongkham.util.DoctorFormatter.formatName(upcoming.hocViBacSi, upcoming.tenBacSi)
            apptBinding.tvApptSubtitle.text = "Khoa ${upcoming.tenKhoa} • ${upcoming.tenPhong}"
            apptBinding.tvApptNotes.text = "Triệu chứng: ${upcoming.trieuChung}"
            apptBinding.btnApptAction.visibility = View.VISIBLE
            apptBinding.btnApptAction.text = "Quản lý lịch hẹn →"
            apptBinding.btnApptAction.setOnClickListener {
                startActivity(Intent(this, AppointmentsActivity::class.java))
            }
            binding.layoutUpcomingAppointment.addView(apptBinding.root)
        }

        // 2. Chuyên khoa tiêu biểu bằng ItemDepartmentChipBinding
        binding.layoutDepartmentsRow.removeAllViews()
        val depts = PatientRepository.getAllDepartments()
        val squircleBgs = listOf(
            R.drawable.bg_squircle_blue,
            R.drawable.bg_squircle_teal,
            R.drawable.bg_squircle_purple,
            R.drawable.bg_squircle_green,
            R.drawable.bg_squircle_amber
        )
        depts.forEachIndexed { index, dept ->
            val chipBinding = ItemDepartmentChipBinding.inflate(layoutInflater, binding.layoutDepartmentsRow, false)
            chipBinding.tvDeptName.text = dept.tenKhoa
            chipBinding.boxIcon.setBackgroundResource(squircleBgs[index % squircleBgs.size])
            chipBinding.cardDept.setOnClickListener {
                val intent = Intent(this, DoctorListActivity::class.java)
                intent.putExtra("EXTRA_DEPARTMENT_NAME", dept.tenKhoa)
                startActivity(intent)
            }
            binding.layoutDepartmentsRow.addView(chipBinding.root)
        }

        // 3. Bác sĩ đầu ngành bằng ItemDoctorCardBinding
        binding.layoutFeaturedDoctors.removeAllViews()
        val doctors = PatientRepository.getAllDoctors().filter { it.trangThaiHoatDong }.take(4)
        for (doc in doctors) {
            val docBinding = ItemDoctorCardBinding.inflate(layoutInflater, binding.layoutFeaturedDoctors, false)
            docBinding.tvDocInitials.text = vn.udn.ute.quanlyphongkham.util.DoctorFormatter.initials(doc.hoTen)
            docBinding.tvDocName.text = vn.udn.ute.quanlyphongkham.util.DoctorFormatter.formatName(doc.hocVi, doc.hoTen)
            docBinding.tvDocDeptBadge.text = "Khoa ${doc.tenKhoa}"
            docBinding.tvDocExp.text = "• ${doc.kinhNghiem}"
            docBinding.tvDocRating.text = String.format("%.1f", doc.danhGia)
            docBinding.tvDocBio.text = doc.chiTietChuyenMon
            docBinding.btnBookDoctor.setOnClickListener {
                val intent = Intent(this, BookingActivity::class.java)
                intent.putExtra("EXTRA_DOCTOR_ID", doc.maBacSi)
                startActivity(intent)
            }
            binding.layoutFeaturedDoctors.addView(docBinding.root)
        }

        // 4. Lịch sử tư vấn AI gần đây từ dbo.TuVanAI
        binding.layoutRecentAiHistory.removeAllViews()
        val aiHistory = AiRepository.getHistoryByPhone(phone).take(3)
        if (aiHistory.isEmpty()) {
            val tvNoAi = TextView(this).apply {
                text = "Chưa có lịch sử tra cứu triệu chứng AI."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 13f
            }
            binding.layoutRecentAiHistory.addView(tvNoAi)
        } else {
            for (item in aiHistory) {
                val tvItem = TextView(this).apply {
                    text = "• [${item.ngayTuVan}] \"${item.trieuChungNhap}\" → Khoa ${item.chuyenKhoaGoiY} (${item.doTinCay}%)"
                    setTextColor(Color.parseColor("#1E293B"))
                    textSize = 13f
                    setPadding(0, 6, 0, 6)
                }
                binding.layoutRecentAiHistory.addView(tvItem)
            }
        }
    }
}
