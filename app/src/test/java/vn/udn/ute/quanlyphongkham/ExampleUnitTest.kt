package vn.udn.ute.quanlyphongkham

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.udn.ute.quanlyphongkham.repository.AiRepository
import vn.udn.ute.quanlyphongkham.util.DoctorFormatter
import vn.udn.ute.quanlyphongkham.util.FormValidator
import vn.udn.ute.quanlyphongkham.util.VietnameseTelex

/**
 * Bộ Unit Test kiểm thử các thành phần tiện ích cốt lõi & Trợ lý AI của HealthMate:
 * - FormValidator (SĐT Việt Nam, Email, Mật khẩu, Nhà mạng)
 * - VietnameseTelex (Bỏ dấu tiếng Việt & giữ dấu mũ/móc phân biệt từ)
 * - DoctorFormatter (Chuẩn hóa tên + học vị bác sĩ & chữ viết tắt Avatar)
 * - AiRepository (Từ chối ký tự rác / ngoài y khoa, gợi ý đúng khoa & đúng bác sĩ)
 */
class ExampleUnitTest {

    @Test
    fun testPhoneAndCarrierValidation() {
        assertTrue(FormValidator.isValidPhone("0912345678"))
        assertTrue(FormValidator.isValidPhone("0988888888"))
        assertFalse(FormValidator.isValidPhone("012345"))
        assertFalse(FormValidator.isValidPhone("1912345678"))
        assertEquals("Viettel", FormValidator.detectCarrier("0988888888"))
        assertEquals("Vinaphone", FormValidator.detectCarrier("0912345678"))
    }

    @Test
    fun testEmailAndPasswordValidation() {
        assertTrue(FormValidator.isValidEmail("patient@gmail.com"))
        assertFalse(FormValidator.isValidEmail("invalid-email"))
        assertTrue(FormValidator.isValidPassword("123456"))
        assertFalse(FormValidator.isValidPassword("123"))
    }

    @Test
    fun testVietnameseAccentRemoval() {
        assertEquals("khoa noi khoa", VietnameseTelex.removeAccents("Khoa Nội khoa"))
        assertEquals("dau dau chong mat", VietnameseTelex.removeAccents("Đau đầu chóng mặt"))
    }

    @Test
    fun testDoctorNameFormatting() {
        assertEquals("ThS.BS Trần Văn Nam", DoctorFormatter.formatName("ThS.BS", "BS. Trần Văn Nam"))
        assertEquals("TS.BS Lê Thị Mai", DoctorFormatter.formatName("TS.BS", "Lê Thị Mai"))
        assertEquals("VN", DoctorFormatter.initials("Trần Văn Nam"))
    }

    @Test
    fun testAiRejectsGibberishAndNonMedicalInput() {
        assertFalse(AiRepository.isValidSymptomInput("123456"))
        assertFalse(AiRepository.isValidSymptomInput("qwrty"))
        assertFalse(AiRepository.isValidSymptomInput("aaaaaa"))
        assertFalse(AiRepository.isValidSymptomInput("alo"))
        assertFalse(AiRepository.isValidSymptomInput("đau"))

        val gibberishResult = AiRepository.analyzeSymptoms("asdfghjkl", "")
        assertFalse(gibberishResult.isRecognized)
        assertTrue(gibberishResult.recommendedDepartment.isEmpty())
        assertTrue(gibberishResult.suggestedDoctors.isEmpty())

        val slangTypoResult = AiRepository.analyzeSymptoms("đau đuýt", "")
        assertFalse(slangTypoResult.isRecognized)
        assertTrue(slangTypoResult.recommendedDepartment.isEmpty())

        val offTopicResult = AiRepository.analyzeSymptoms("hôm nay trời đẹp quá", "")
        assertFalse(offTopicResult.isRecognized)
        assertTrue(offTopicResult.recommendedDepartment.isEmpty())
    }

    @Test
    fun testAiMatchesAccurateDepartmentAndSpecialist() {
        val eyeResult = AiRepository.analyzeSymptoms("Mờ mắt, đau mắt đỏ, cộm mắt", "")
        assertTrue(eyeResult.isRecognized)
        assertEquals("Mắt", eyeResult.recommendedDepartment)
        assertTrue(eyeResult.suggestedDoctors.all { it.tenKhoa == "Mắt" })

        val proctologyResult = AiRepository.analyzeSymptoms("đau hậu môn", "")
        assertTrue(proctologyResult.isRecognized)
        assertEquals("Ngoại khoa", proctologyResult.recommendedDepartment)
        assertTrue(proctologyResult.suggestedDoctors.all { it.tenKhoa == "Ngoại khoa" })

        val stomachResult = AiRepository.analyzeSymptoms("Đau dạ dày, ợ chua, trào ngược", "")
        assertTrue(stomachResult.isRecognized)
        assertEquals("Tiêu hóa", stomachResult.recommendedDepartment)
        assertTrue(stomachResult.suggestedDoctors.all { it.tenKhoa == "Tiêu hóa" })

        val skinResult = AiRepository.analyzeSymptoms("Nổi mẩn đỏ, ngứa da dị ứng", "")
        assertTrue(skinResult.isRecognized)
        assertEquals("Da liễu", skinResult.recommendedDepartment)
        assertTrue(skinResult.suggestedDoctors.all { it.tenKhoa == "Da liễu" })
    }
}
