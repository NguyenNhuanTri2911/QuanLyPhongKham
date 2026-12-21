package vn.udn.ute.quanlyphongkham

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import vn.udn.ute.quanlyphongkham.databinding.ActivityMainBinding
import vn.udn.ute.quanlyphongkham.ui.admin.AdminDashboardActivity
import vn.udn.ute.quanlyphongkham.ui.auth.LoginActivity
import vn.udn.ute.quanlyphongkham.ui.doctor.DoctorHomeActivity
import vn.udn.ute.quanlyphongkham.ui.patient.PatientHomeActivity
import vn.udn.ute.quanlyphongkham.util.SessionManager

/**
 * Màn hình Splash Screen khởi động hệ thống & Tự động khôi phục phiên đăng nhập (Auto-Login).
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val hasSession = SessionManager.restoreSession(this)
        if (hasSession) {
            binding.tvSplashSessionStatus.text =
                "Phiên đăng nhập: ${SessionManager.currentName} (${SessionManager.currentRole})"
            binding.btnEnterApp.text = "Tiếp tục với tài khoản ${SessionManager.currentName} →"
        } else {
            binding.tvSplashSessionStatus.text = "Chào mừng bạn đến với Phòng khám Số HealthMate"
            binding.btnEnterApp.text = "Đi tới màn hình Đăng nhập →"
        }

        binding.btnEnterApp.setOnClickListener {
            navigateNext(hasSession)
        }
    }

    private fun navigateNext(hasSession: Boolean) {
        if (isFinishing) return
        val targetIntent = if (hasSession) {
            when (SessionManager.currentRole.uppercase()) {
                "DOCTOR" -> Intent(this, DoctorHomeActivity::class.java)
                "ADMIN" -> Intent(this, AdminDashboardActivity::class.java)
                else -> Intent(this, PatientHomeActivity::class.java)
            }
        } else {
            Intent(this, LoginActivity::class.java)
        }
        startActivity(targetIntent)
        finish()
    }
}
