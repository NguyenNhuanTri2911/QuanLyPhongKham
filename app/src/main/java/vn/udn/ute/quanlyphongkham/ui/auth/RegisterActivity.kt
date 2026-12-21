package vn.udn.ute.quanlyphongkham.ui.auth

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.quanlyphongkham.databinding.ActivityRegisterBinding
import vn.udn.ute.quanlyphongkham.repository.AuthRepository
import vn.udn.ute.quanlyphongkham.util.FormValidator

/**
 * Màn hình Đăng ký tài khoản mới.
 * Áp dụng kỹ thuật Validate Form tương tác (Lecture 5) và trả kết quả về LoginActivity (Lecture 3).
 */
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private var lastClickTime: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRealtimeListeners()
        setupClickListeners()
    }

    private fun setupRealtimeListeners() {
        vn.udn.ute.quanlyphongkham.util.VietnameseTelex.attach(binding.etFullName)
        vn.udn.ute.quanlyphongkham.util.VietnameseTelex.attach(binding.etAddress)
        binding.etFullName.doAfterTextChanged { binding.tilFullName.error = null }
        binding.etPhone.doAfterTextChanged { text ->
            binding.tilPhone.error = null
            val carrier = FormValidator.detectCarrier(text?.toString().orEmpty())
            binding.tilPhone.helperText = if (carrier != null) "Nhà mạng: $carrier" else null
        }
        binding.etEmail.doAfterTextChanged { binding.tilEmail.error = null }
        binding.etDob.doAfterTextChanged { binding.tilDob.error = null }
        binding.etPassword.doAfterTextChanged { binding.tilPassword.error = null }
        binding.etConfirmPassword.doAfterTextChanged { binding.tilConfirmPassword.error = null }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnRegister.setOnClickListener {
            if (SystemClock.elapsedRealtime() - lastClickTime < 600L) return@setOnClickListener
            lastClickTime = SystemClock.elapsedRealtime()

            if (!validateForm()) return@setOnClickListener

            val fullName = binding.etFullName.text?.toString().orEmpty().trim()
            val phone = binding.etPhone.text?.toString().orEmpty().trim()
            val email = binding.etEmail.text?.toString().orEmpty().trim()
            val dob = binding.etDob.text?.toString().orEmpty().trim()
            val gender = if (binding.rbFemale.isChecked) "Nữ" else "Nam"
            val address = binding.etAddress.text?.toString().orEmpty().trim()
            val password = binding.etPassword.text?.toString().orEmpty()

            if (AuthRepository.isUserExists(phone, email)) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Tài khoản đã tồn tại")
                    .setMessage("Số điện thoại hoặc Email này đã được đăng ký trên hệ thống!")
                    .setPositiveButton("Đóng", null)
                    .show()
                return@setOnClickListener
            }

            val success = AuthRepository.registerPatient(
                phone = phone,
                fullName = fullName,
                email = email,
                password = password,
                dob = dob,
                gender = gender,
                address = address
            )

            if (success) {
                val resultIntent = Intent().apply {
                    putExtra("EXTRA_REGISTERED_PHONE", phone)
                }
                setResult(Activity.RESULT_OK, resultIntent)
                finish()
            } else {
                Toast.makeText(this, "Không thể tạo tài khoản, vui lòng thử lại!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun validateForm(): Boolean {
        val fullName = binding.etFullName.text?.toString().orEmpty().trim()
        val phone = binding.etPhone.text?.toString().orEmpty().trim()
        val email = binding.etEmail.text?.toString().orEmpty().trim()
        val dob = binding.etDob.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirm = binding.etConfirmPassword.text?.toString().orEmpty()

        var valid = true

        if (!FormValidator.isValidFullName(fullName)) {
            binding.tilFullName.error = "Họ và tên phải có ít nhất 3 ký tự"
            binding.etFullName.requestFocus()
            valid = false
        }

        if (!FormValidator.isValidPhone(phone)) {
            binding.tilPhone.error = "Số điện thoại Việt Nam không hợp lệ (10 số)"
            if (valid) binding.etPhone.requestFocus()
            valid = false
        }

        if (!FormValidator.isValidEmail(email)) {
            binding.tilEmail.error = "Email không đúng định dạng (VD: user@gmail.com)"
            if (valid) binding.etEmail.requestFocus()
            valid = false
        }

        if (!FormValidator.isValidDateOfBirth(dob)) {
            binding.tilDob.error = "Ngày sinh phải theo định dạng YYYY-MM-DD"
            if (valid) binding.etDob.requestFocus()
            valid = false
        }

        if (!FormValidator.isValidPassword(password)) {
            binding.tilPassword.error = "Mật khẩu phải từ 6 ký tự trở lên"
            if (valid) binding.etPassword.requestFocus()
            valid = false
        }

        if (confirm != password) {
            binding.tilConfirmPassword.error = "Mật khẩu xác nhận không khớp"
            if (valid) binding.etConfirmPassword.requestFocus()
            valid = false
        }

        return valid
    }
}

