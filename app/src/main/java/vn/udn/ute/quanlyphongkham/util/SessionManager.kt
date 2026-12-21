package vn.udn.ute.quanlyphongkham.util

import android.content.Context

/**
 * Lưu trữ thông tin phiên đăng nhập hiện tại của người dùng trong bộ nhớ và SharedPreferences (hỗ trợ Auto-Login).
 */
object SessionManager {
    private const val PREF_NAME = "healthmate_session_prefs"

    var currentPhone: String = ""
    var currentName: String = ""
    var currentRole: String = "PATIENT" // PATIENT, DOCTOR, ADMIN
    var currentEmail: String = ""
    var currentDoctorId: Int? = null

    fun login(
        phone: String,
        name: String,
        role: String,
        email: String = "",
        doctorId: Int? = null,
        context: Context? = null
    ) {
        currentPhone = phone
        currentName = name
        currentRole = role
        currentEmail = email
        currentDoctorId = doctorId

        context?.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)?.edit()?.apply {
            putString("phone", phone)
            putString("name", name)
            putString("role", role)
            putString("email", email)
            putInt("doctorId", doctorId ?: -1)
            putBoolean("isLoggedIn", true)
            apply()
        }
    }

    fun restoreSession(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val loggedIn = prefs.getBoolean("isLoggedIn", false)
        val phone = prefs.getString("phone", "").orEmpty()
        if (!loggedIn || phone.isBlank()) return false

        currentPhone = phone
        currentName = prefs.getString("name", "").orEmpty()
        currentRole = prefs.getString("role", "PATIENT").orEmpty()
        currentEmail = prefs.getString("email", "").orEmpty()
        val docId = prefs.getInt("doctorId", -1)
        currentDoctorId = if (docId > 0) docId else null
        return true
    }

    fun isLoggedIn(): Boolean = currentPhone.isNotBlank()

    fun logout(context: Context? = null) {
        currentPhone = ""
        currentName = ""
        currentRole = "PATIENT"
        currentEmail = ""
        currentDoctorId = null
        context?.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)?.edit()?.clear()?.apply()
    }
}
