package vn.udn.ute.quanlyphongkham.ui.patient

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityNotificationBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAdminCardBinding
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.ui.doctor.DoctorScheduleActivity
import vn.udn.ute.quanlyphongkham.util.SessionManager

/**
 * Màn hình Trung tâm Thông báo (dbo.ThongBao) hỗ trợ đánh dấu đọc từng mục & điều hướng thông minh tới màn hình đích.
 */
class NotificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotificationBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnMarkAllRead.setOnClickListener {
            val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
            PatientRepository.markAllNotificationsRead(phone)
            Toast.makeText(this, "Đã đánh dấu đọc tất cả thông báo!", Toast.LENGTH_SHORT).show()
            loadNotifications()
        }

        loadNotifications()
    }

    private fun loadNotifications() {
        binding.layoutNotifications.removeAllViews()
        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
        val list = PatientRepository.getNotifications(phone)
        if (list.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Hiện chưa có thông báo mới."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutNotifications.addView(tvEmpty)
            return
        }

        for (item in list) {
            val notifCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutNotifications, false)
            notifCard.boxAvatar.setBackgroundResource(
                if (item.daDoc) R.drawable.bg_squircle_blue else R.drawable.bg_squircle_amber
            )
            notifCard.tvAvatarText.text = if (item.daDoc) "✓" else "!"
            notifCard.tvItemTitle.text = item.tieuDe
            notifCard.tvItemSubtitle.text = "Thời gian: ${item.ngayTao} • Phân loại: ${item.loaiThongBao}"
            notifCard.tvItemBadge.text = if (item.daDoc) "Đã đọc" else "Mới"
            notifCard.tvItemBadge.setBackgroundResource(
                if (item.daDoc) R.drawable.bg_badge_blue else R.drawable.bg_badge_amber
            )
            notifCard.tvItemDetails.text = item.noiDung
            notifCard.layoutActions.visibility = View.VISIBLE
            notifCard.btnPrimary.text = when (item.loaiThongBao.uppercase()) {
                "PRESCRIPTION" -> "💊 Mở Đơn thuốc liên quan →"
                "BOOKING", "CANCEL" -> "📅 Mở Quản lý Lịch hẹn →"
                "SCHEDULE" -> "🗓 Mở Lịch trực Bác sĩ →"
                else -> if (item.daDoc) "✓ Đã đọc thông báo" else "✓ Đánh dấu đã đọc"
            }
            notifCard.btnPrimary.setOnClickListener {
                PatientRepository.markNotificationRead(item.maThongBao)
                when (item.loaiThongBao.uppercase()) {
                    "PRESCRIPTION" -> startActivity(Intent(this, MedicationsActivity::class.java))
                    "BOOKING", "CANCEL" -> startActivity(Intent(this, AppointmentsActivity::class.java))
                    "SCHEDULE" -> startActivity(Intent(this, DoctorScheduleActivity::class.java))
                    else -> loadNotifications()
                }
            }
            binding.layoutNotifications.addView(notifCard.root)
        }
    }
}
