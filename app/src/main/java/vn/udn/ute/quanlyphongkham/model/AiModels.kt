package vn.udn.ute.quanlyphongkham.model

/**
 * Data class ánh xạ bảng dbo.AiTrainingRules trong Microsoft SQL Server.
 */
data class AiTrainingRule(
    val ruleId: String,
    val ruleName: String,
    val symptomId: String,
    val symptomKeywords: String,
    val departmentName: String,
    val confidence: Int = 85,
    val priority: Int = 2, // 5: Cấp cứu, 4: Khẩn cấp, 3: Sớm, 2: Trung bình, 1: Nhẹ
    val advice: String = ""
)

/**
 * Data class ánh xạ bảng dbo.TuVanAI trong Microsoft SQL Server.
 */
data class TuVanAI(
    val maTuVan: Int = 0,
    val soDienThoaiBn: String,
    val trieuChungNhap: String,
    val chuyenKhoaGoiY: String,
    val doTinCay: Int = 85,
    val mucDoUuTien: Int = 2,
    val loiKhuyen: String = "",
    val ngayTuVan: String = ""
)

/**
 * Kết quả phân tích triệu chứng trả về từ AIRepository.
 */
data class AiAnalysisResult(
    val ruleName: String,
    val recommendedDepartment: String,
    val confidence: Int,
    val priority: Int,
    val advice: String,
    val matchedKeywords: List<String> = emptyList(),
    val suggestedDoctors: List<BacSi> = emptyList(),
    val engineSource: String = "HealthMate Triage AI v2",
    val isRecognized: Boolean = true
)

/**
 * Tin nhắn hiển thị trên màn hình hội thoại AiSymptomActivity.
 */
data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestamp: String,
    val analysisResult: AiAnalysisResult? = null
)

