package vn.udn.ute.quanlyphongkham.ui.doctor

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityDoctorProfileBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetChangePasswordBinding
import vn.udn.ute.quanlyphongkham.repository.AdminRepository
import vn.udn.ute.quanlyphongkham.repository.AuthRepository
import vn.udn.ute.quanlyphongkham.repository.DoctorRepository
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.ui.auth.LoginActivity
import vn.udn.ute.quanlyphongkham.util.DoctorFormatter
import vn.udn.ute.quanlyphongkham.util.FormValidator
import vn.udn.ute.quanlyphongkham.util.SessionManager
import vn.udn.ute.quanlyphongkham.util.VietnameseTelex

/**
 * Màn hình Tài khoản & Hồ sơ Chuyên môn Bác sĩ:
 * - Xem thẻ hiển thị công khai phía bệnh nhân + chỉ số lâm sàng
 * - Bật/tắt trạng thái tiếp nhận lịch khám, xem lịch trực, đổi mật khẩu
 * - Cập nhật hồ sơ chuyên môn (dbo.BacSi) & Đăng xuất
 */
class DoctorProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        VietnameseTelex.attach(binding.etDoctorName)
        VietnameseTelex.attach(binding.etDegree)
        VietnameseTelex.attach(binding.etExperience)
        VietnameseTelex.attach(binding.etBio)

        binding.etDoctorName.doAfterTextChanged { updatePreviewCard() }
        binding.etDegree.doAfterTextChanged { updatePreviewCard() }

        binding.btnDocViewSchedule.setOnClickListener {
            startActivity(Intent(this, DoctorScheduleActivity::class.java))
        }
        binding.btnDocChangePass.setOnClickListener { showChangePasswordDialog() }

        loadDoctorProfile()

        binding.btnSaveDoctorProfile.setOnClickListener {
            val docId = SessionManager.currentDoctorId ?: 1
            val name = binding.etDoctorName.text?.toString().orEmpty().trim()
            val degree = binding.etDegree.text?.toString().orEmpty().trim()
            val exp = binding.etExperience.text?.toString().orEmpty().trim()
            val phone = binding.etPhone.text?.toString().orEmpty().trim()
            val bio = binding.etBio.text?.toString().orEmpty().trim()

            DoctorRepository.updateDoctorProfile(docId, name, degree, exp, phone, bio)
            PatientRepository.getDoctorById(docId)?.let { doc ->
                val wantActive = binding.swDoctorAcceptBooking.isChecked
                if (doc.trangThaiHoatDong != wantActive) {
                    AdminRepository.toggleDoctorActive(doc, wantActive)
                }
            }
            SessionManager.currentName = name
            updatePreviewCard()
            Toast.makeText(this, "Đã lưu hồ sơ chuyên môn Bác sĩ!", Toast.LENGTH_SHORT).show()
        }

        binding.btnLogoutDoctor.setOnClickListener {
            SessionManager.logout(this)
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun loadDoctorProfile() {
        val docId = SessionManager.currentDoctorId ?: 1
        val doc = PatientRepository.getDoctorById(docId)
        doc?.let {
            binding.etDoctorName.setText(it.hoTen)
            binding.etDegree.setText(it.hocVi)
            binding.etExperience.setText(it.kinhNghiem)
            binding.etPhone.setText(it.soDienThoai)
            binding.etBio.setText(it.chiTietChuyenMon)
            binding.swDoctorAcceptBooking.isChecked = it.trangThaiHoatDong
            binding.tvDocProfileDept.text = "Khoa ${it.tenKhoa} • ⭐ ${String.format("%.1f", it.danhGia)}"
        }

        val (_, waiting, completed) = DoctorRepository.getDailyStats(docId)
        val rxCount = DoctorRepository.getPrescriptionsByDoctor(docId).size
        binding.tvDocStatDone.text = completed.toString()
        binding.tvDocStatWaiting.text = waiting.toString()
        binding.tvDocStatRx.text = rxCount.toString()

        binding.swDoctorAcceptBooking.setOnCheckedChangeListener { _, isChecked ->
            updateStatusBadge(isChecked)
        }
        updatePreviewCard()
    }

    private fun updatePreviewCard() {
        val name = binding.etDoctorName.text?.toString().orEmpty().trim()
        val degree = binding.etDegree.text?.toString().orEmpty().trim()
        binding.tvDocProfileDisplayName.text = DoctorFormatter.formatName(degree, name)
        binding.tvDocProfileInitials.text = DoctorFormatter.initials(name)
        updateStatusBadge(binding.swDoctorAcceptBooking.isChecked)
    }

    private fun updateStatusBadge(active: Boolean) {
        if (active) {
            binding.tvDocWorkBadge.text = "Đang nhận khám"
            binding.tvDocWorkBadge.setBackgroundResource(R.drawable.bg_badge_green)
            binding.tvDocWorkBadge.setTextColor(Color.parseColor("#059669"))
        } else {
            binding.tvDocWorkBadge.text = "Tạm nghỉ"
            binding.tvDocWorkBadge.setBackgroundResource(R.drawable.bg_badge_red)
            binding.tvDocWorkBadge.setTextColor(Color.parseColor("#DC2626"))
        }
    }

    private fun showChangePasswordDialog() {
        val sheetBinding = BottomSheetChangePasswordBinding.inflate(layoutInflater)
        sheetBinding.tvChangePassTitle.text = "Đổi mật khẩu tài khoản Bác sĩ"
        sheetBinding.etOldPass.doAfterTextChanged { sheetBinding.tilOldPass.error = null }
        sheetBinding.etNewPass.doAfterTextChanged { sheetBinding.tilNewPass.error = null }

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true

        sheetBinding.btnCancelChangePass.setOnClickListener { dialog.dismiss() }
        sheetBinding.btnConfirmChangePass.setOnClickListener {
            val oldPass = sheetBinding.etOldPass.text?.toString().orEmpty()
            val newPass = sheetBinding.etNewPass.text?.toString().orEmpty()
            if (oldPass.isEmpty()) {
                sheetBinding.tilOldPass.error = "Vui lòng nhập mật khẩu hiện tại"
                return@setOnClickListener
            }
            if (!FormValidator.isValidPassword(newPass)) {
                sheetBinding.tilNewPass.error = "Mật khẩu mới phải từ 6 ký tự trở lên"
                return@setOnClickListener
            }
            val phone = SessionManager.currentPhone.ifBlank { binding.etPhone.text?.toString().orEmpty() }
            val ok = AuthRepository.changePassword(phone, oldPass, newPass)
            if (ok) {
                dialog.dismiss()
                Toast.makeText(this, "Đổi mật khẩu Bác sĩ thành công!", Toast.LENGTH_SHORT).show()
            } else {
                sheetBinding.tilOldPass.error = "Mật khẩu hiện tại không đúng"
            }
        }
        dialog.show()
    }
}
