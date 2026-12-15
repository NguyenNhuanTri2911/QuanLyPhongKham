package vn.udn.ute.quanlyphongkham.ui.patient

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityPatientProfileBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetAiHistoryBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetChangePasswordBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetMedicalIdBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAdminCardBinding
import vn.udn.ute.quanlyphongkham.repository.AiRepository
import vn.udn.ute.quanlyphongkham.repository.AuthRepository
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.ui.auth.LoginActivity
import vn.udn.ute.quanlyphongkham.util.FormValidator
import vn.udn.ute.quanlyphongkham.util.MedicalPrefsManager
import vn.udn.ute.quanlyphongkham.util.PatientMedicalExtra
import vn.udn.ute.quanlyphongkham.util.SessionManager
import vn.udn.ute.quanlyphongkham.util.VietnameseTelex

/**
 * Màn hình Tài khoản & Hồ sơ Sức khỏe Cá nhân Bệnh nhân:
 * - Tổng quan số lịch hẹn, đơn thuốc, lịch nhắc thuốc
 * - Tính chỉ số BMI thời gian thực + Thẻ Y tế Khẩn cấp (Medical ID & SOS)
 * - Tiện ích truy cập nhanh Lịch sử khám, Tủ thuốc, Lịch sử tư vấn AI
 * - Cập nhật thông tin y tế, Đổi mật khẩu & Đăng xuất
 */
class PatientProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPatientProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPatientProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        VietnameseTelex.attach(binding.etFullName)
        VietnameseTelex.attach(binding.etGender)
        VietnameseTelex.attach(binding.etAddress)
        VietnameseTelex.attach(binding.etAllergies)
        VietnameseTelex.attach(binding.etChronic)
        VietnameseTelex.attach(binding.etEmergencyName)

        binding.etHeight.doAfterTextChanged { updateBmiPreview() }
        binding.etWeight.doAfterTextChanged { updateBmiPreview() }
        binding.etBloodType.doAfterTextChanged { updateBmiPreview() }
        binding.etFullName.doAfterTextChanged {
            binding.tilFullName.error = null
            val n = it?.toString().orEmpty().trim()
            if (n.isNotEmpty()) {
                binding.tvProfileHeaderName.text = n
                val init = n.split("\\s+".toRegex()).takeLast(2).joinToString("") { w -> w.take(1).uppercase() }
                binding.tvPatientInitials.text = init.ifEmpty { "BN" }
            }
        }

        setupHubActions()
        loadProfile()

        binding.btnSaveProfile.setOnClickListener { saveProfile() }
        binding.btnChangePassword.setOnClickListener { showChangePasswordDialog() }
        binding.btnLogout.setOnClickListener {
            SessionManager.logout(this)
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshAccountCounts()
    }

    private fun setupHubActions() {
        val openAppts = { startActivity(Intent(this, AppointmentsActivity::class.java)) }
        val openMeds = { startActivity(Intent(this, MedicationsActivity::class.java)) }

        binding.statApptsBox.setOnClickListener { openAppts() }
        binding.btnHubAppointments.setOnClickListener { openAppts() }
        binding.statRxBox.setOnClickListener { openMeds() }
        binding.statRemindersBox.setOnClickListener { openMeds() }
        binding.btnHubMedications.setOnClickListener { openMeds() }

        binding.btnHubMedicalId.setOnClickListener { showMedicalIdDialog() }
        binding.btnHubAiHistory.setOnClickListener { showAiHistoryDialog() }
    }

    private fun refreshAccountCounts() {
        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
        binding.tvCountAppts.text = PatientRepository.getAppointmentsByPatient(phone).size.toString()
        binding.tvCountPrescriptions.text = PatientRepository.getPrescriptionsByPatient(phone).size.toString()
        binding.tvCountReminders.text = PatientRepository.getRemindersByPatient(phone).size.toString()
    }

    private fun loadProfile() {
        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
        val user = AuthRepository.getUserByPhone(phone) ?: return
        binding.tvProfileHeaderName.text = user.hoTen
        val init = user.hoTen.trim().split("\\s+".toRegex()).takeLast(2).joinToString("") { it.take(1).uppercase() }
        binding.tvPatientInitials.text = init.ifEmpty { "BN" }
        binding.tvPhoneReadOnly.text = "SĐT: ${user.soDienThoai}"
        binding.etFullName.setText(user.hoTen)
        binding.etEmail.setText(user.email.orEmpty())
        binding.etDob.setText(user.ngaySinh.orEmpty())
        binding.etGender.setText(user.gioiTinh ?: "Nam")
        binding.etAddress.setText(user.diaChi.orEmpty())
        binding.etBloodType.setText(user.nhomMau ?: "O+")
        binding.etHeight.setText(user.chieuCao ?: "170")
        binding.etWeight.setText(user.canNang ?: "65")
        binding.swHideInfo.isChecked = user.anThongTin

        val extra = MedicalPrefsManager.getMedicalExtra(this, phone)
        binding.etAllergies.setText(extra.allergies)
        binding.etChronic.setText(extra.chronicConditions)
        binding.etEmergencyName.setText(extra.emergencyContactName)
        binding.etEmergencyPhone.setText(extra.emergencyContactPhone)

        updateBmiPreview()
        refreshAccountCounts()
    }

    private fun updateBmiPreview() {
        val hCm = binding.etHeight.text?.toString()?.trim()?.toDoubleOrNull() ?: 170.0
        val wKg = binding.etWeight.text?.toString()?.trim()?.toDoubleOrNull() ?: 65.0
        val blood = binding.etBloodType.text?.toString()?.trim().orEmpty().ifBlank { "O+" }
        val hM = (hCm / 100.0).coerceAtLeast(0.5)
        val bmi = wKg / (hM * hM)
        binding.tvBmiSummary.text = String.format("BMI: %.1f • Nhóm máu %s", bmi, blood)

        when {
            bmi < 18.5 -> {
                binding.tvBmiBadge.text = "Thiếu cân"
                binding.tvBmiBadge.setBackgroundResource(R.drawable.bg_badge_amber)
                binding.tvBmiBadge.setTextColor(Color.parseColor("#D97706"))
            }
            bmi < 25.0 -> {
                binding.tvBmiBadge.text = "Bình thường"
                binding.tvBmiBadge.setBackgroundResource(R.drawable.bg_badge_green)
                binding.tvBmiBadge.setTextColor(Color.parseColor("#059669"))
            }
            bmi < 30.0 -> {
                binding.tvBmiBadge.text = "Thừa cân"
                binding.tvBmiBadge.setBackgroundResource(R.drawable.bg_badge_amber)
                binding.tvBmiBadge.setTextColor(Color.parseColor("#D97706"))
            }
            else -> {
                binding.tvBmiBadge.text = "Béo phì"
                binding.tvBmiBadge.setBackgroundResource(R.drawable.bg_badge_red)
                binding.tvBmiBadge.setTextColor(Color.parseColor("#DC2626"))
            }
        }
    }

    private fun showMedicalIdDialog() {
        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
        val name = binding.etFullName.text?.toString().orEmpty().ifBlank { "Bệnh nhân HealthMate" }
        val blood = binding.etBloodType.text?.toString().orEmpty().ifBlank { "O+" }
        val height = binding.etHeight.text?.toString().orEmpty().ifBlank { "170" }
        val weight = binding.etWeight.text?.toString().orEmpty().ifBlank { "65" }
        val allergies = binding.etAllergies.text?.toString().orEmpty().ifBlank { "Không ghi nhận" }
        val chronic = binding.etChronic.text?.toString().orEmpty().ifBlank { "Không có" }
        val sosName = binding.etEmergencyName.text?.toString().orEmpty().ifBlank { "Chưa cập nhật" }
        val sosPhone = binding.etEmergencyPhone.text?.toString().orEmpty().ifBlank { "" }

        val sheetBinding = BottomSheetMedicalIdBinding.inflate(layoutInflater)
        sheetBinding.tvMedIdName.text = name
        sheetBinding.tvMedIdPhone.text = "SĐT định danh: $phone"
        sheetBinding.tvMedIdBloodBadge.text = blood
        sheetBinding.tvMedIdHeight.text = "$height cm"
        sheetBinding.tvMedIdWeight.text = "$weight kg"
        sheetBinding.tvMedIdBloodVal.text = blood
        sheetBinding.tvMedIdAllergies.text = allergies
        sheetBinding.tvMedIdChronic.text = chronic
        sheetBinding.tvMedIdSosName.text = sosName
        sheetBinding.tvMedIdSosPhone.text = if (sosPhone.isNotBlank()) "SĐT: $sosPhone" else "Chưa cập nhật SĐT"

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true

        sheetBinding.btnCallSos.isEnabled = sosPhone.isNotBlank()
        sheetBinding.btnCallSos.setOnClickListener {
            if (sosPhone.isNotBlank()) {
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sosPhone")))
            }
        }
        sheetBinding.btnCloseMedId.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showAiHistoryDialog() {
        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
        val history = AiRepository.getHistoryByPhone(phone)
        val sheetBinding = BottomSheetAiHistoryBinding.inflate(layoutInflater)
        sheetBinding.tvAiHistCount.text = "${history.size} lượt"

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true

        sheetBinding.layoutAiHistList.removeAllViews()
        if (history.isEmpty()) {
            val tvEmpty = android.widget.TextView(this).apply {
                text = "Bạn chưa có phiên tư vấn Trợ lý Y tế AI nào.\nHãy bấm nút bên dưới để mô tả triệu chứng và nhận gợi ý bác sĩ chuyên khoa ngay!"
                setTextColor(Color.parseColor("#64748B"))
                textSize = 13f
                setPadding(4, 12, 4, 12)
            }
            sheetBinding.layoutAiHistList.addView(tvEmpty)
        } else {
            for (item in history.take(10)) {
                val card = ItemAdminCardBinding.inflate(layoutInflater, sheetBinding.layoutAiHistList, false)
                card.tvAvatarText.text = "M${item.mucDoUuTien}"
                when {
                    item.mucDoUuTien >= 5 -> {
                        card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_red)
                        card.tvAvatarText.setTextColor(Color.parseColor("#DC2626"))
                    }
                    item.mucDoUuTien >= 3 -> {
                        card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_amber)
                        card.tvAvatarText.setTextColor(Color.parseColor("#D97706"))
                    }
                    else -> {
                        card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_blue)
                        card.tvAvatarText.setTextColor(Color.parseColor("#1E40AF"))
                    }
                }
                card.tvItemTitle.text = "Khoa ${item.chuyenKhoaGoiY}"
                card.tvItemSubtitle.text = "Thời gian: ${item.ngayTuVan}"
                card.tvItemBadge.text = "Tin cậy ${item.doTinCay}%"
                card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_green)
                card.tvItemBadge.setTextColor(Color.parseColor("#059669"))
                card.tvItemDetails.text = "Triệu chứng: \"${item.trieuChungNhap}\""
                sheetBinding.layoutAiHistList.addView(card.root)
            }
        }

        sheetBinding.btnCloseAiHist.setOnClickListener { dialog.dismiss() }
        sheetBinding.btnGoAiFromHist.setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(this, AiSymptomActivity::class.java))
        }
        dialog.show()
    }

    private fun saveProfile() {
        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
        val fullName = binding.etFullName.text?.toString().orEmpty().trim()
        val email = binding.etEmail.text?.toString().orEmpty().trim()
        val dob = binding.etDob.text?.toString().orEmpty().trim()
        val gender = binding.etGender.text?.toString().orEmpty().trim()
        val address = binding.etAddress.text?.toString().orEmpty().trim()
        val bloodType = binding.etBloodType.text?.toString().orEmpty().trim()
        val height = binding.etHeight.text?.toString().orEmpty().trim()
        val weight = binding.etWeight.text?.toString().orEmpty().trim()
        val hide = binding.swHideInfo.isChecked

        if (!FormValidator.isValidFullName(fullName)) {
            binding.tilFullName.error = "Họ tên phải có ít nhất 3 ký tự"
            return
        }
        if (email.isNotEmpty() && !FormValidator.isValidEmail(email)) {
            binding.tilEmail.error = "Email không hợp lệ"
            return
        }

        val ok = PatientRepository.updatePatientProfile(
            phone = phone,
            fullName = fullName,
            dob = dob,
            gender = gender,
            address = address,
            email = email,
            bloodType = bloodType,
            height = height,
            weight = weight,
            hideSensitive = hide
        )
        MedicalPrefsManager.saveMedicalExtra(
            this,
            phone,
            PatientMedicalExtra(
                allergies = binding.etAllergies.text?.toString().orEmpty(),
                chronicConditions = binding.etChronic.text?.toString().orEmpty(),
                emergencyContactName = binding.etEmergencyName.text?.toString().orEmpty(),
                emergencyContactPhone = binding.etEmergencyPhone.text?.toString().orEmpty()
            )
        )
        if (ok) {
            SessionManager.currentName = fullName
            Toast.makeText(this, "Đã lưu toàn bộ hồ sơ sức khỏe!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showChangePasswordDialog() {
        val sheetBinding = BottomSheetChangePasswordBinding.inflate(layoutInflater)
        sheetBinding.tvChangePassTitle.text = "Đổi mật khẩu Bệnh nhân"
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
            val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
            val ok = AuthRepository.changePassword(phone, oldPass, newPass)
            if (ok) {
                dialog.dismiss()
                Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show()
            } else {
                sheetBinding.tilOldPass.error = "Mật khẩu hiện tại không đúng"
            }
        }
        dialog.show()
    }
}
