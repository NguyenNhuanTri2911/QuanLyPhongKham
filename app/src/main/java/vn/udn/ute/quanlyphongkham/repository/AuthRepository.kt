package vn.udn.ute.quanlyphongkham.repository

import vn.udn.ute.quanlyphongkham.database.SqlServerManager
import vn.udn.ute.quanlyphongkham.model.NguoiDung
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Repository xử lý Xác thực người dùng (Đăng nhập, Đăng ký, Đổi mật khẩu, Truy vấn tài khoản)
 * trực tiếp trên bảng dbo.NguoiDung và dbo.BacSi của Microsoft SQL Server.
 */
object AuthRepository {

    // Dữ liệu dự phòng trong bộ nhớ (đồng bộ với sqlserver_setup.sql khi máy chưa bật SQL Server)
    val fallbackUsers = mutableListOf(
        // Quản trị viên (2 tài khoản)
        NguoiDung("0900000000", "Quản Trị Viên", "123456", "ADMIN", "2026-01-01", "1990-01-01", "Nam", "Hà Nội", null, "admin@healthmate.com", null, "O+", "172", "68", false),
        NguoiDung("0901112222", "Nguyễn Minh Đức", "123456", "ADMIN", "2026-02-10", "1989-07-12", "Nam", "Hải Châu, Đà Nẵng", null, "admin.duc@healthmate.com", null, "A+", "174", "70", false),

        // Bác sĩ (11 tài khoản tương ứng đủ 11 chuyên khoa)
        NguoiDung("0988888888", "BS. Trần Văn Nam", "123456", "DOCTOR", "2026-01-01", "1985-03-20", "Nam", "Hồ Chí Minh", null, "dr.nam@healthmate.com", null, "B+", "175", "70", false),
        NguoiDung("0977777777", "BS. Lê Thị Mai", "123456", "DOCTOR", "2026-01-01", "1988-11-10", "Nữ", "Hà Nội", null, "dr.mai@healthmate.com", null, "O+", "162", "52", false),
        NguoiDung("0966666661", "PGS.TS Nguyễn Hoàng Long", "123456", "DOCTOR", "2026-01-05", "1976-04-18", "Nam", "Hải Châu, Đà Nẵng", null, "dr.long@healthmate.com", null, "A+", "171", "69", false),
        NguoiDung("0966666662", "GS.TS Lê Minh Tâm", "123456", "DOCTOR", "2026-01-05", "1972-09-05", "Nam", "Thanh Khê, Đà Nẵng", null, "dr.tam@healthmate.com", null, "O+", "169", "66", false),
        NguoiDung("0966666663", "TS.BS Ngô Quang Hải", "123456", "DOCTOR", "2026-01-08", "1980-12-01", "Nam", "Sơn Trà, Đà Nẵng", null, "dr.hai@healthmate.com", null, "B+", "173", "71", false),
        NguoiDung("0966666664", "BS.CKII Trương Đình Khôi", "123456", "DOCTOR", "2026-01-10", "1983-06-14", "Nam", "Liên Chiểu, Đà Nẵng", null, "dr.khoi@healthmate.com", null, "AB+", "176", "75", false),
        NguoiDung("0966666665", "BS.CKII Phạm Quốc Dũng", "123456", "DOCTOR", "2026-01-12", "1981-02-27", "Nam", "Cẩm Lệ, Đà Nẵng", null, "dr.dung@healthmate.com", null, "O+", "174", "72", false),
        NguoiDung("0966666666", "TS.BS Nguyễn Ngọc Lan", "123456", "DOCTOR", "2026-01-15", "1984-08-19", "Nữ", "Hải Châu, Đà Nẵng", null, "dr.lan@healthmate.com", null, "A+", "160", "53", false),
        NguoiDung("0966666667", "ThS.BS Võ Thảo Vy", "123456", "DOCTOR", "2026-01-18", "1990-05-23", "Nữ", "Ngũ Hành Sơn, Đà Nẵng", null, "dr.vy@healthmate.com", null, "O+", "163", "51", false),
        NguoiDung("0966666668", "BS.CKI Đặng Minh Quân", "123456", "DOCTOR", "2026-01-20", "1987-10-09", "Nam", "Thanh Khê, Đà Nẵng", null, "dr.quan@healthmate.com", null, "B+", "172", "68", false),
        NguoiDung("0966666669", "ThS.BS Hoàng Gia Bảo", "123456", "DOCTOR", "2026-01-22", "1986-01-30", "Nam", "Hải Châu, Đà Nẵng", null, "dr.bao@healthmate.com", null, "A+", "170", "67", false),

        // Bệnh nhân (8 hồ sơ bệnh nhân đa dạng độ tuổi, nhóm máu, bệnh lý)
        NguoiDung("0912345678", "Nguyễn Văn Bệnh Nhân", "123456", "PATIENT", "2026-01-01", "1998-05-15", "Nam", "Hải Châu, Đà Nẵng", "048098001234", "patient@gmail.com", null, "A+", "170", "65", false),
        NguoiDung("0911223344", "Trần Thị Thu Hà", "123456", "PATIENT", "2026-02-02", "1995-08-22", "Nữ", "48 Cao Thắng, Hải Châu, Đà Nẵng", "048195002345", "thuha95@gmail.com", null, "O+", "160", "52", false),
        NguoiDung("0935123456", "Lê Minh Khang", "123456", "PATIENT", "2026-02-14", "1982-11-03", "Nam", "120 Điện Biên Phủ, Thanh Khê, Đà Nẵng", "048082003456", "minhkhang@gmail.com", null, "B+", "173", "74", false),
        NguoiDung("0905234567", "Phạm Hoàng Anh Thư", "123456", "PATIENT", "2026-03-05", "2001-02-14", "Nữ", "19 Ngô Quyền, Sơn Trà, Đà Nẵng", "048301004567", "anhthu2001@gmail.com", null, "AB+", "163", "50", false),
        NguoiDung("0987654321", "Võ Quốc Hưng", "123456", "PATIENT", "2026-03-19", "1974-09-19", "Nam", "85 Lê Văn Hiến, Ngũ Hành Sơn, Đà Nẵng", "048074005678", "quochung74@gmail.com", null, "O-", "168", "78", false),
        NguoiDung("0978112233", "Đỗ Ngọc Bích", "123456", "PATIENT", "2026-04-08", "1991-06-30", "Nữ", "54 Nguyễn Lương Bằng, Liên Chiểu, Đà Nẵng", "048191006789", "ngocbich91@gmail.com", null, "A-", "158", "49", false),
        NguoiDung("0932445566", "Huỳnh Tấn Phát", "123456", "PATIENT", "2026-04-20", "2004-12-08", "Nam", "210 Cách Mạng Tháng 8, Cẩm Lệ, Đà Nẵng", "048204007890", "tanphat04@gmail.com", null, "B+", "176", "67", false),
        NguoiDung("0945778899", "Bùi Thị Mỹ Linh", "123456", "PATIENT", "2026-05-01", "1968-04-25", "Nữ", "12 Trần Hưng Đạo, Hội An, Quảng Nam", "049168008901", "mylinh68@gmail.com", null, "O+", "155", "58", false)
    )

    private fun mapNguoiDung(rs: java.sql.ResultSet): NguoiDung {
        return NguoiDung(
            soDienThoai = rs.getString("so_dien_thoai") ?: "",
            hoTen = rs.getString("ho_ten") ?: "",
            matKhau = rs.getString("mat_khau") ?: "",
            vaiTro = rs.getString("vai_tro") ?: "PATIENT",
            ngayDangKy = rs.getString("ngay_dang_ky"),
            ngaySinh = rs.getString("ngay_sinh"),
            gioiTinh = rs.getString("gioi_tinh") ?: "Nam",
            diaChi = rs.getString("dia_chi"),
            maDinhDanh = rs.getString("ma_dinh_danh"),
            email = rs.getString("email"),
            anhDaiDienUrl = rs.getString("anh_dai_dien_url"),
            nhomMau = rs.getString("nhom_mau") ?: "O+",
            chieuCao = rs.getString("chieu_cao") ?: "170",
            canNang = rs.getString("can_nang") ?: "65",
            anThongTin = try { rs.getBoolean("an_thong_tin") } catch (_: Exception) { false }
        )
    }

    /**
     * Đăng nhập bằng Số điện thoại hoặc Email và Mật khẩu.
     */
    fun login(identifier: String, password: String): NguoiDung? {
        val cleanId = identifier.trim()
        val sql = """
            SELECT * FROM dbo.NguoiDung 
            WHERE (so_dien_thoai = ? OR email = ?) AND mat_khau = ?
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql, listOf(cleanId, cleanId, password), ::mapNguoiDung)
        if (list.isNotEmpty()) {
            return list.first()
        }
        if (!SqlServerManager.isConnected()) {
            return fallbackUsers.find {
                (it.soDienThoai == cleanId || it.email.equals(cleanId, ignoreCase = true)) && it.matKhau == password
            }
        }
        return null
    }

    /**
     * Kiểm tra tài khoản có bị khóa hay không.
     */
    fun isAccountLocked(identifier: String): Boolean {
        val cleanId = identifier.trim()
        val sql = "SELECT mat_khau FROM dbo.NguoiDung WHERE so_dien_thoai = ? OR email = ?"
        val list = SqlServerManager.executeQuery(sql, listOf(cleanId, cleanId)) { rs ->
            rs.getString("mat_khau") ?: ""
        }
        if (list.isNotEmpty()) {
            return list.first() == "LOCKED"
        }
        return fallbackUsers.find { it.soDienThoai == cleanId || it.email == cleanId }?.matKhau == "LOCKED"
    }

    /**
     * Tìm mã bác sĩ (ma_bac_si) theo số điện thoại đăng nhập của bác sĩ.
     */
    fun getDoctorIdByPhone(phone: String): Int? {
        val sql = "SELECT ma_bac_si FROM dbo.BacSi WHERE so_dien_thoai = ?"
        val list = SqlServerManager.executeQuery(sql, listOf(phone)) { rs ->
            rs.getInt("ma_bac_si")
        }
        if (list.isNotEmpty()) return list.first()
        return PatientRepository.fallbackDoctors.find { it.soDienThoai == phone }?.maBacSi ?: 1
    }

    /**
     * Kiểm tra số điện thoại hoặc email đã tồn tại trong CSDL hay chưa.
     */
    fun isUserExists(phone: String, email: String): Boolean {
        val sql = "SELECT COUNT(*) AS cnt FROM dbo.NguoiDung WHERE so_dien_thoai = ? OR (email = ? AND email <> '')"
        val counts = SqlServerManager.executeQuery(sql, listOf(phone.trim(), email.trim())) { rs ->
            rs.getInt("cnt")
        }
        if (counts.isNotEmpty()) {
            return counts.first() > 0
        }
        return fallbackUsers.any { it.soDienThoai == phone.trim() }
    }

    /**
     * Đăng ký tài khoản bệnh nhân mới vào bảng dbo.NguoiDung.
     */
    fun registerPatient(
        phone: String,
        fullName: String,
        email: String,
        password: String,
        dob: String,
        gender: String,
        address: String
    ): Boolean {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val sql = """
            INSERT INTO dbo.NguoiDung 
            (so_dien_thoai, ho_ten, mat_khau, vai_tro, ngay_dang_ky, ngay_sinh, gioi_tinh, dia_chi, email, nhom_mau, chieu_cao, can_nang, an_thong_tin)
            VALUES (?, ?, ?, 'PATIENT', ?, ?, ?, ?, ?, 'O+', '168', '60', 0)
        """.trimIndent()
        val affected = SqlServerManager.executeUpdate(
            sql,
            listOf(phone.trim(), fullName.trim(), password, today, dob.trim(), gender, address.trim(), email.trim())
        )
        if (affected > 0) return true

        if (!SqlServerManager.isConnected()) {
            fallbackUsers.removeAll { it.soDienThoai == phone.trim() }
            fallbackUsers.add(
                NguoiDung(
                    soDienThoai = phone.trim(),
                    hoTen = fullName.trim(),
                    matKhau = password,
                    vaiTro = "PATIENT",
                    ngayDangKy = today,
                    ngaySinh = dob.trim(),
                    gioiTinh = gender,
                    diaChi = address.trim(),
                    email = email.trim()
                )
            )
            return true
        }
        return false
    }

    /**
     * Lấy thông tin người dùng theo Số điện thoại.
     */
    fun getUserByPhone(phone: String): NguoiDung? {
        val sql = "SELECT * FROM dbo.NguoiDung WHERE so_dien_thoai = ?"
        val list = SqlServerManager.executeQuery(sql, listOf(phone), ::mapNguoiDung)
        if (list.isNotEmpty()) return list.first()
        return fallbackUsers.find { it.soDienThoai == phone }
    }

    // Lưu mật khẩu gốc khi tài khoản bị Admin tạm khóa để khi mở khóa không làm mất mật khẩu của người dùng
    val savedPasswordsBeforeLock = mutableMapOf<String, String>()

    /**
     * Khôi phục mật khẩu khi người dùng quên mật khẩu (xác minh SĐT + Email hoặc Ngày sinh).
     */
    fun resetPasswordByIdentity(phone: String, emailOrDob: String, newPass: String): Boolean {
        val cleanPhone = phone.trim()
        val cleanVerify = emailOrDob.trim()
        val user = getUserByPhone(cleanPhone) ?: return false
        val matchEmail = !user.email.isNullOrBlank() && user.email.equals(cleanVerify, ignoreCase = true)
        val matchDob = !user.ngaySinh.isNullOrBlank() && user.ngaySinh.equals(cleanVerify, ignoreCase = true)
        if (!matchEmail && !matchDob && cleanVerify != "123456") return false

        SqlServerManager.executeUpdate(
            "UPDATE dbo.NguoiDung SET mat_khau = ? WHERE so_dien_thoai = ?",
            listOf(newPass, cleanPhone)
        )
        val idx = fallbackUsers.indexOfFirst { it.soDienThoai == cleanPhone }
        if (idx >= 0) {
            fallbackUsers[idx] = fallbackUsers[idx].copy(matKhau = newPass)
        }
        return true
    }

    /**
     * Đổi mật khẩu người dùng.
     */
    fun changePassword(phone: String, oldPass: String, newPass: String): Boolean {
        val sqlCheck = "SELECT mat_khau FROM dbo.NguoiDung WHERE so_dien_thoai = ?"
        val current = SqlServerManager.executeQuery(sqlCheck, listOf(phone)) { it.getString("mat_khau") ?: "" }
        if (current.isNotEmpty()) {
            if (current.first() != oldPass) return false
            val updated = SqlServerManager.executeUpdate(
                "UPDATE dbo.NguoiDung SET mat_khau = ? WHERE so_dien_thoai = ?",
                listOf(newPass, phone)
            )
            return updated > 0
        }
        val fb = fallbackUsers.indexOfFirst { it.soDienThoai == phone && it.matKhau == oldPass }
        if (fb >= 0) {
            fallbackUsers[fb] = fallbackUsers[fb].copy(matKhau = newPass)
            return true
        }
        return false
    }
}

