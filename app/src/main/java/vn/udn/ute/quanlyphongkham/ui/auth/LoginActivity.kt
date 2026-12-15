package vn.udn.ute.quanlyphongkham.ui.auth

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.quanlyphongkham.databinding.ActivityLoginBinding
import vn.udn.ute.quanlyphongkham.repository.AuthRepository
import vn.udn.ute.quanlyphongkham.ui.admin.AdminDashboardActivity
import vn.udn.ute.quanlyphongkham.ui.doctor.DoctorHomeActivity
import vn.udn.ute.quanlyphongkham.ui.patient.PatientHomeActivity
import vn.udn.ute.quanlyphongkham.util.FormValidator
import vn.udn.ute.quanlyphongkham.util.SessionManager

/**
 * Màn hình Đăng nhập (Main Launcher).
 * Áp dụng đầy đủ kỹ thuật:
 * - ViewBinding (Lecture 4)
 * - Explicit Intent & registerForActivityResult (Lecture 3)
 * - FormValidator, doAfterTextChanged, Debounce SystemClock (Lecture 5)
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private var lastClickTime: Long = 0L

    // Nhận số điện thoại trả về sau khi đăng ký thành công ở RegisterActivity (Lecture 3)
    private val registerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val registeredPhone = result.data?.getStringExtra("EXTRA_REGISTERED_PHONE").orEmpty()
            if (registeredPhone.isNotEmpty()) {
                binding.etIdentifier.setText(registeredPhone)
                binding.etPassword.requestFocus()
                Toast.makeText(
                    this,
                    "Đăng ký thành công! Vui lòng nhập mật khẩu để đăng nhập.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRealtimeListeners()
        setupClickListeners()
    }

    /**
     * Tự động xóa thông báo lỗi ngay khi người dùng gõ phím và nhận diện nhà mạng (Lecture 5).
     */
    private fun setupRealtimeListeners() {
        binding.etIdentifier.doAfterTextChanged { text ->
            binding.tilIdentifier.error = null
            binding.etIdentifier.invalidate()
            val input = text?.toString().orEmpty().trim()
            val carrier = FormValidator.detectCarrier(input)
            binding.tilIdentifier.helperText = if (carrier != null) "Nhà mạng: $carrier" else null
        }

        binding.etPassword.doAfterTextChanged {
            binding.tilPassword.error = null
            binding.etPassword.invalidate()
        }
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            // Chống bấm đúp (Debounce 600ms - Chuẩn Lecture 5)
            if (SystemClock.elapsedRealtime() - lastClickTime < 600L) return@setOnClickListener
            lastClickTime = SystemClock.elapsedRealtime()

            if (!validateForm()) return@setOnClickListener

            val identifier = binding.etIdentifier.text?.toString().orEmpty().trim()
            val password = binding.etPassword.text?.toString().orEmpty()

            if (AuthRepository.isAccountLocked(identifier)) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Tài khoản bị khóa")
                    .setMessage("Tài khoản của bạn đã bị Quản trị viên tạm khóa. Vui lòng liên hệ bộ phận hỗ trợ.")
                    .setPositiveButton("Đóng", null)
                    .show()
                return@setOnClickListener
            }

            val user = AuthRepository.login(identifier, password)
            if (user == null) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Đăng nhập thất bại")
                    .setMessage("Số điện thoại/Email hoặc mật khẩu không chính xác!")
                    .setPositiveButton("Thử lại", null)
                    .show()
                return@setOnClickListener
            }

            val doctorId = if (user.vaiTro == "DOCTOR") {
                AuthRepository.getDoctorIdByPhone(user.soDienThoai)
            } else {
                null
            }

            SessionManager.login(
                phone = user.soDienThoai,
                name = user.hoTen,
                role = user.vaiTro,
                email = user.email.orEmpty(),
                doctorId = doctorId,
                context = this
            )

            Toast.makeText(this, "Xin chào ${user.hoTen}!", Toast.LENGTH_SHORT).show()

            // Điều hướng Explicit Intent theo vai trò (Lecture 3)
            val targetIntent = when (user.vaiTro.uppercase()) {
                "DOCTOR" -> Intent(this, DoctorHomeActivity::class.java)
                "ADMIN" -> Intent(this, AdminDashboardActivity::class.java)
                else -> Intent(this, PatientHomeActivity::class.java)
            }
            targetIntent.putExtra("EXTRA_USER_PHONE", user.soDienThoai)
            targetIntent.putExtra("EXTRA_USER_NAME", user.hoTen)
            startActivity(targetIntent)
        }

        binding.btnGoRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            registerLauncher.launch(intent)
        }

        binding.btnForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }
    }

    private fun validateForm(): Boolean {
        val identifier = binding.etIdentifier.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()

        var isValid = true

        if (identifier.isEmpty()) {
            binding.tilIdentifier.error = "Vui lòng nhập Số điện thoại hoặc Email"
            binding.etIdentifier.requestFocus()
            isValid = false
        } else {
            val isEmail = identifier.contains("@")
            if (isEmail && !FormValidator.isValidEmail(identifier)) {
                binding.tilIdentifier.error = "Định dạng Email không hợp lệ"
                binding.etIdentifier.requestFocus()
                isValid = false
            } else if (!isEmail && !FormValidator.isValidPhone(identifier)) {
                binding.tilIdentifier.error = "Số điện thoại Việt Nam phải gồm 10 số (đầu 03, 05, 07, 08, 09)"
                binding.etIdentifier.requestFocus()
                isValid = false
            }
        }

        if (!FormValidator.isValidPassword(password)) {
            binding.tilPassword.error = "Mật khẩu phải có từ 6 ký tự trở lên"
            if (isValid) binding.etPassword.requestFocus()
            isValid = false
        }

        return isValid
    }

    private fun showForgotPasswordDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etPhone = EditText(this).apply {
            hint = "Số điện thoại đã đăng ký (VD: 0912345678)"
            setText(binding.etIdentifier.text?.toString().orEmpty())
        }
        val etVerify = EditText(this).apply {
            hint = "Email hoặc Ngày sinh (YYYY-MM-DD) để xác minh"
        }
        val etNewPass = EditText(this).apply {
            hint = "Mật khẩu mới (tối thiểu 6 ký tự)"
        }
        container.addView(etPhone)
        container.addView(etVerify)
        container.addView(etNewPass)

        MaterialAlertDialogBuilder(this)
            .setTitle("🔑 Khôi phục mật khẩu tài khoản")
            .setMessage("Nhập Số điện thoại kèm Email (hoặc Ngày sinh) đã đăng ký để đặt lại mật khẩu mới:")
            .setView(container)
            .setPositiveButton("Đặt lại mật khẩu") { _, _ ->
                val phone = etPhone.text.toString().trim()
                val verify = etVerify.text.toString().trim()
                val newPass = etNewPass.text.toString()
                if (!FormValidator.isValidPhone(phone)) {
                    Toast.makeText(this, "Số điện thoại không hợp lệ!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (!FormValidator.isValidPassword(newPass)) {
                    Toast.makeText(this, "Mật khẩu mới phải từ 6 ký tự trở lên!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val ok = AuthRepository.resetPasswordByIdentity(phone, verify, newPass)
                if (ok) {
                    binding.etIdentifier.setText(phone)
                    binding.etPassword.setText(newPass)
                    Toast.makeText(this, "Đã khôi phục mật khẩu thành công! Bạn có thể đăng nhập ngay.", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Thông tin xác minh (SĐT / Email / Ngày sinh) không khớp!", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }
}

