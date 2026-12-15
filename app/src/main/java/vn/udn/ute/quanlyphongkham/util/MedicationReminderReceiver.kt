package vn.udn.ute.quanlyphongkham.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.ui.patient.MedicationsActivity

/**
 * BroadcastReceiver nhận sự kiện từ AlarmManager khi đến giờ nhắc uống thuốc
 * và hiển thị thông báo hệ thống có chuông báo (System Push Notification) trên điện thoại.
 */
class MedicationReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val medicineName = intent.getStringExtra("EXTRA_MED_NAME") ?: "Thuốc theo đơn"
        val timeStr = intent.getStringExtra("EXTRA_MED_TIME") ?: "08:00"
        val reminderId = intent.getStringExtra("EXTRA_REMINDER_ID") ?: "REM_DEFAULT"

        showMedicationNotification(context, reminderId, medicineName, timeStr, playImmediateChime = true)
    }

    companion object {
        const val CHANNEL_ID = "healthmate_med_reminders_v2"

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun showMedicationNotification(
            context: Context,
            reminderId: String,
            medicineName: String,
            timeStr: String,
            playImmediateChime: Boolean = true
        ): Boolean {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (playImmediateChime) {
                try {
                    RingtoneManager.getRingtone(context, soundUri)?.play()
                } catch (_: Exception) {
                }
            }

            if (!hasNotificationPermission(context)) {
                return false
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Nhắc lịch uống thuốc HealthMate",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Thông báo nhắc bệnh nhân uống thuốc đúng giờ theo đơn bác sĩ"
                    enableVibration(true)
                    setSound(soundUri, audioAttrs)
                }
                manager.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MedicationsActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingOpen = PendingIntent.getActivity(
                context,
                reminderId.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_pill)
                .setContentTitle("⏰ Đến giờ uống thuốc ($timeStr)")
                .setContentText("Hãy uống: $medicineName đúng liều lượng theo chỉ định bác sĩ.")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText("Đã đến giờ hẹn ($timeStr) uống thuốc: $medicineName.\nVui lòng uống thuốc sau ăn và đánh dấu đã uống trong ứng dụng HealthMate.")
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setSound(soundUri)
                .setAutoCancel(true)
                .setContentIntent(pendingOpen)
                .build()

            return try {
                manager.notify(reminderId.hashCode(), notification)
                true
            } catch (_: SecurityException) {
                false
            }
        }
    }
}
