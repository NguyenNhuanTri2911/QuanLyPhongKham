package vn.udn.ute.quanlyphongkham.util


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

object MedicalPrefsManager {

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

    // ... Các hàm getMedicalExtra / saveMedicalExtra / Vitals / Rating (dòng 83–152) nằm ở file MedicalPrefsManager.kt đầy đủ
}