package vn.udn.ute.quanlyphongkham.util

/**
 * Object kiểm tra tính hợp lệ của dữ liệu nhập vào Form (Chuẩn Lecture 5 - Lab Practice).
 */
object FormValidator {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[a-zA-Z]{2,6}$")
    private val VN_PHONE_REGEX = Regex("^(0|\\+84)[35789][0-9]{8}$")
    private val DOB_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun isValidFullName(name: String): Boolean {
        return name.trim().length >= 3
    }

    fun isValidEmail(email: String): Boolean {
        return EMAIL_REGEX.matches(email.trim())
    }

    fun isValidPhone(phone: String): Boolean {
        return VN_PHONE_REGEX.matches(phone.trim())
    }

    fun isValidPassword(password: String): Boolean {
        return password.length >= 6
    }

    fun isValidDateOfBirth(dob: String): Boolean {
        if (dob.isBlank()) return true
        return DOB_REGEX.matches(dob.trim())
    }

    /**
     * Nhận diện tên nhà mạng di động Việt Nam dựa vào đầu số (Chuẩn mở rộng Lecture 5).
     */
    fun detectCarrier(phone: String): String? {
        val normalized = phone.trim().replace("+84", "0")
        if (normalized.length < 3) return null
        return when (normalized.take(3)) {
            "032", "033", "034", "035", "036", "037", "038", "039",
            "086", "096", "097", "098" -> "Viettel"
            "070", "076", "077", "078", "079", "089", "090", "093" -> "Mobifone"
            "081", "082", "083", "084", "085", "088", "091", "094" -> "Vinaphone"
            "052", "056", "058", "092" -> "Vietnamobile"
            "059", "099" -> "Gmobile"
            else -> null
        }
    }
}

