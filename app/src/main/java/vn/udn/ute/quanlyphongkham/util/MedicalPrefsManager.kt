package vn.udn.ute.quanlyphongkham.util

import android.content.Context

data class PatientMedicalExtra(
    val allergies: String,
    val chronicConditions: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String
)

data class ClinicalVitals(
    val bloodPressure: String,
    val heartRate: String,
    val temperature: String,
    val clinicalNote: String
)

/**
 * Lưu thông tin y tế bổ sung của bệnh nhân (Dị ứng, Bệnh nền, Liên hệ khẩn cấp SOS),
 * chỉ số sinh hiệu buổi khám, trạng thái đánh giá lịch hẹn và trạng thái uống thuốc trong ngày.
 */
object MedicalPrefsManager {

    private const val PREF_NAME = "healthmate_patient_extra"
    private val defaultExtrasByPhone = mapOf(
        "0912345678" to PatientMedicalExtra(
            allergies = "Dị ứng nhẹ với Penicillin (Kháng sinh nhóm Beta-lactam)",
            chronicConditions = "Theo dõi huyết áp định kỳ",
            emergencyContactName = "Nguyễn Văn Bình (Anh trai)",
            emergencyContactPhone = "0905112233"
        ),
        "0911223344" to PatientMedicalExtra(
            allergies = "Dị ứng phấn hoa, thời tiết lạnh",
            chronicConditions = "Viêm mũi dị ứng nhẹ",
            emergencyContactName = "Trần Quốc Tuấn (Chồng)",
            emergencyContactPhone = "0911998877"
        ),
        "0935123456" to PatientMedicalExtra(
            allergies = "Không ghi nhận dị ứng thuốc",
            chronicConditions = "Trào ngược dạ dày thực quản (GERD)",
            emergencyContactName = "Lê Thị Lan (Vợ)",
            emergencyContactPhone = "0935991122"
        ),
        "0905234567" to PatientMedicalExtra(
            allergies = "Dị ứng hải sản có vỏ (tôm, cua)",
            chronicConditions = "Không có bệnh nền mạn tính",
            emergencyContactName = "Phạm Văn Hòa (Ba)",
            emergencyContactPhone = "0905887766"
        ),
        "0987654321" to PatientMedicalExtra(
            allergies = "Dị ứng Aspirin / NSAIDs",
            chronicConditions = "Tăng huyết áp độ 1, rối loạn mỡ máu",
            emergencyContactName = "Võ Thị Minh (Vợ)",
            emergencyContactPhone = "0987112299"
        ),
        "0978112233" to PatientMedicalExtra(
            allergies = "Không ghi nhận dị ứng",
            chronicConditions = "Thiếu máu nhẹ",
            emergencyContactName = "Đỗ Văn Hùng (Chồng)",
            emergencyContactPhone = "0978334455"
        ),
        "0932445566" to PatientMedicalExtra(
            allergies = "Dị ứng khói bụi, phấn hoa",
            chronicConditions = "Viêm mũi xoang mạn",
            emergencyContactName = "Huỳnh Văn Tài (Ba)",
            emergencyContactPhone = "0932778899"
        ),
        "0945778899" to PatientMedicalExtra(
            allergies = "Dị ứng Sulfamide",
            chronicConditions = "Thoái hóa khớp gối giai đoạn sớm",
            emergencyContactName = "Nguyễn Thị Thảo (Con gái)",
            emergencyContactPhone = "0945112200"
        )
    )
    private val inMemoryExtras = mutableMapOf<String, PatientMedicalExtra>()
    private val inMemoryVitals = mutableMapOf<Int, ClinicalVitals>(
        1 to ClinicalVitals("125/80 mmHg", "78 nhịp/phút", "37.8 °C", "Họng hơi đỏ, phổi thông khí rõ"),
        5 to ClinicalVitals("150/95 mmHg", "84 nhịp/phút", "36.8 °C", "Nhịp tim đều, cần kiểm soát huyết áp"),
        7 to ClinicalVitals("118/75 mmHg", "74 nhịp/phút", "37.4 °C", "Niêm mạc họng sung huyết, nghẹt mũi 2 bên"),
        8 to ClinicalVitals("130/85 mmHg", "76 nhịp/phút", "36.7 °C", "Khớp gối phải đau nhẹ khi gập duỗi")
    )
    private val ratedAppointments = mutableMapOf<Int, Pair<Double, String>>()
    private val takenRemindersToday = mutableSetOf<String>()

    fun getMedicalExtra(context: Context?, phone: String): PatientMedicalExtra {
        val p = phone.ifBlank { "0912345678" }
        inMemoryExtras[p]?.let { return it }
        val fallback = defaultExtrasByPhone[p] ?: PatientMedicalExtra(
            allergies = "Không ghi nhận dị ứng thuốc",
            chronicConditions = "Không có bệnh nền mạn tính",
            emergencyContactName = "Người thân gia đình",
            emergencyContactPhone = "0905112233"
        )
        if (context == null) {
            return fallback
        }
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val extra = PatientMedicalExtra(
            allergies = prefs.getString("${p}_allergies", fallback.allergies).orEmpty(),
            chronicConditions = prefs.getString("${p}_chronic", fallback.chronicConditions).orEmpty(),
            emergencyContactName = prefs.getString("${p}_sos_name", fallback.emergencyContactName).orEmpty(),
            emergencyContactPhone = prefs.getString("${p}_sos_phone", fallback.emergencyContactPhone).orEmpty()
        )
        inMemoryExtras[p] = extra
        return extra
    }

    fun saveMedicalExtra(context: Context, phone: String, extra: PatientMedicalExtra) {
        val p = phone.ifBlank { "0912345678" }
        inMemoryExtras[p] = extra
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("${p}_allergies", extra.allergies.trim())
            .putString("${p}_chronic", extra.chronicConditions.trim())
            .putString("${p}_sos_name", extra.emergencyContactName.trim())
            .putString("${p}_sos_phone", extra.emergencyContactPhone.trim())
            .apply()
    }

    fun saveClinicalVitals(appointmentId: Int, vitals: ClinicalVitals) {
        inMemoryVitals[appointmentId] = vitals
    }

    fun getClinicalVitals(appointmentId: Int): ClinicalVitals {
        return inMemoryVitals[appointmentId] ?: ClinicalVitals(
            bloodPressure = "120/80 mmHg",
            heartRate = "76 nhịp/phút",
            temperature = "37.0 °C",
            clinicalNote = "Bệnh nhân tỉnh táo, tim đều, phổi thông khí rõ"
        )
    }

    fun markAppointmentRated(appointmentId: Int, stars: Double, comment: String) {
        ratedAppointments[appointmentId] = stars to comment
    }

    fun getAppointmentRating(appointmentId: Int): Pair<Double, String>? {
        return ratedAppointments[appointmentId]
    }

    fun isReminderTakenToday(reminderId: String): Boolean = reminderId in takenRemindersToday

    fun toggleReminderTakenToday(reminderId: String): Boolean {
        return if (reminderId in takenRemindersToday) {
            takenRemindersToday.remove(reminderId)
            false
        } else {
            takenRemindersToday.add(reminderId)
            true
        }
    }
}
