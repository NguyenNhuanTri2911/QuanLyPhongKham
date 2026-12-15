package vn.udn.ute.quanlyphongkham.ui.patient

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityMedicationsBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAdminCardBinding
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.util.MedicalPrefsManager
import vn.udn.ute.quanlyphongkham.util.MedicationAlarmScheduler
import vn.udn.ute.quanlyphongkham.util.SessionManager

/**
 * Màn hình Danh sách đơn thuốc của bệnh nhân và Quản lý giờ nhắc uống thuốc (Bật/Tắt báo thức, Đánh dấu đã uống, Xóa).
 */
class MedicationsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMedicationsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMedicationsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }

        // 1. Giờ nhắc uống thuốc từ bảng dbo.NhacThuoc
        binding.layoutActiveReminders.removeAllViews()
        val reminders = PatientRepository.getRemindersByPatient(phone)
        if (reminders.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Chưa có lịch nhắc uống thuốc. Hãy bấm vào một đơn thuốc bên dưới để hẹn giờ."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 13f
            }
            binding.layoutActiveReminders.addView(tvEmpty)
        } else {
            for (rem in reminders) {
                val remCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutActiveReminders, false)
                val takenToday = MedicalPrefsManager.isReminderTakenToday(rem.maNhacThuoc)
                remCard.boxAvatar.setBackgroundResource(
                    if (rem.dangBat) R.drawable.bg_squircle_teal else R.drawable.bg_squircle_amber
                )
                remCard.tvAvatarText.text = rem.gioNhac
                remCard.tvAvatarText.setTextColor(
                    Color.parseColor(if (rem.dangBat) "#0284C7" else "#D97706")
                )
                remCard.tvItemTitle.text = rem.maThuoc
                remCard.tvItemSubtitle.text =
                    "Chu kỳ: Hằng ngày (${rem.gioNhac}) • " + if (takenToday) "Đã uống hôm nay ✓" else "Chưa uống hôm nay"
                remCard.tvItemBadge.text = if (rem.dangBat) "Đang bật" else "Tạm tắt"
                remCard.tvItemBadge.setBackgroundResource(
                    if (rem.dangBat) R.drawable.bg_badge_green else R.drawable.bg_badge_amber
                )
                remCard.tvItemBadge.setTextColor(
                    Color.parseColor(if (rem.dangBat) "#059669" else "#D97706")
                )
                remCard.tvItemDetails.visibility = View.VISIBLE
                remCard.tvItemDetails.text = if (takenToday) {
                    "✅ Bạn đã xác nhận uống liều thuốc lúc ${rem.gioNhac} hôm nay."
                } else {
                    "⏰ Báo thức hệ thống (AlarmManager) sẽ nhắc vào lúc ${rem.gioNhac}."
                }
                remCard.layoutActions.visibility = View.VISIBLE

                remCard.btnPrimary.text = if (takenToday) "Hoàn tác Đã uống" else "✓ Đánh dấu Đã uống"
                remCard.btnPrimary.backgroundTintList = ColorStateList.valueOf(
                    Color.parseColor(if (takenToday) "#E0F2FE" else "#10B981")
                )
                remCard.btnPrimary.setTextColor(
                    Color.parseColor(if (takenToday) "#0369A1" else "#FFFFFF")
                )
                remCard.btnPrimary.setOnClickListener {
                    val nowTaken = MedicalPrefsManager.toggleReminderTakenToday(rem.maNhacThuoc)
                    Toast.makeText(
                        this,
                        if (nowTaken) "Đã ghi nhận uống ${rem.maThuoc} hôm nay!" else "Đã hoàn tác trạng thái uống thuốc.",
                        Toast.LENGTH_SHORT
                    ).show()
                    loadData()
                }

                remCard.btnSecondary.visibility = View.VISIBLE
                remCard.btnSecondary.text = if (rem.dangBat) "Tạm tắt / Xóa" else "Bật lại / Xóa"
                remCard.btnSecondary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF2F2"))
                remCard.btnSecondary.setTextColor(Color.parseColor("#DC2626"))
                remCard.btnSecondary.setOnClickListener {
                    val options = arrayOf(
                        if (rem.dangBat) "🔕 Tạm tắt báo thức giờ này" else "🔔 Bật lại báo thức giờ này",
                        "🗑 Xóa hẳn giờ nhắc này"
                    )
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                        .setTitle("${rem.maThuoc} (${rem.gioNhac})")
                        .setItems(options) { _, which ->
                            if (which == 0) {
                                val nextState = !rem.dangBat
                                PatientRepository.toggleMedicationReminder(rem.maNhacThuoc, nextState)
                                if (nextState) {
                                    MedicationAlarmScheduler.scheduleDailyReminder(this, rem.maNhacThuoc, rem.maThuoc, rem.gioNhac)
                                } else {
                                    MedicationAlarmScheduler.cancelReminder(this, rem.maNhacThuoc)
                                }
                                loadData()
                            } else {
                                MedicationAlarmScheduler.cancelReminder(this, rem.maNhacThuoc)
                                PatientRepository.deleteMedicationReminder(rem.maNhacThuoc)
                                Toast.makeText(this, "Đã xóa giờ nhắc!", Toast.LENGTH_SHORT).show()
                                loadData()
                            }
                        }
                        .show()
                }
                binding.layoutActiveReminders.addView(remCard.root)
            }
        }

        // 2. Danh sách đơn thuốc từ bảng dbo.DonThuoc
        binding.layoutPrescriptionList.removeAllViews()
        val prescriptions = PatientRepository.getPrescriptionsByPatient(phone)
        if (prescriptions.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Hiện chưa có đơn thuốc nào được kê."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutPrescriptionList.addView(tvEmpty)
            return
        }

        for (dt in prescriptions) {
            val rxCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutPrescriptionList, false)
            rxCard.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_blue)
            rxCard.tvAvatarText.text = "Rx"
            rxCard.tvItemTitle.text = dt.chanDoan
            rxCard.tvItemSubtitle.text = "Đơn #${dt.maDonThuoc} • Ngày kê: ${dt.ngayKe}"
            rxCard.tvItemBadge.text = "${dt.danhSachThuoc.size} thuốc"
            rxCard.tvItemDetails.text = "Bác sĩ kê: ${dt.tenBacSi} (Khoa ${dt.tenKhoa})\nLời dặn: ${dt.ghiChu}"
            rxCard.layoutActions.visibility = View.VISIBLE
            rxCard.btnPrimary.text = "Xem chi tiết, Xuất PDF & Hẹn giờ →"
            rxCard.btnPrimary.setOnClickListener {
                val intent = Intent(this, PrescriptionDetailActivity::class.java)
                intent.putExtra("EXTRA_PRESCRIPTION_ID", dt.maDonThuoc)
                startActivity(intent)
            }
            binding.layoutPrescriptionList.addView(rxCard.root)
        }
    }
}
