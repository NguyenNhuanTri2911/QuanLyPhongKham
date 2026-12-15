package vn.udn.ute.quanlyphongkham.repository

import vn.udn.ute.appck.apphealthmate.database.SqlServerManager
import vn.udn.ute.appck.apphealthmate.model.*

/**
 * Data class chứa 6 chỉ số KPI tổng quan trên màn hình AdminDashboardActivity.
 */
data class AdminKpiStats(
    val totalDoctors: Int,
    val totalPatients: Int,
    val totalDepartments: Int,
    val totalRooms: Int,
    val pendingSchedules: Int,
    val totalAppointments: Int
)

/**
 * Repository phục vụ Phân hệ Quản trị viên (Admin) trên SQL Server:
 * - Thống kê 6 chỉ số hệ thống
 * - Quản lý Bác sĩ (CRUD, Đổi trạng thái nghỉ làm + tự động hủy lịch hẹn, Cấp/Khóa tài khoản)
 * - Quản lý Bệnh nhân (Xem danh sách, Khóa/Mở khóa tài khoản)
 * - Quản lý Chuyên khoa (CRUD dbo.ChuyenKhoa)
 * - Quản lý Phòng khám (CRUD dbo.Phong)
 * - Duyệt Lịch trực Bác sĩ & Gán phòng khám trống (dbo.LichTruc)
 * - Giám sát toàn bộ Lịch hẹn hệ thống (dbo.LichHen)
 */
object AdminRepository {

    fun getDashboardStats(): AdminKpiStats {
        val doctors = PatientRepository.getAllDoctors().size
        val patients = getAllPatients().size
        val depts = PatientRepository.getAllDepartments().size
        val rooms = getAllRooms().size
        val pending = getAllSchedules().count { !it.trangThai || it.trangThaiDuyet == "Chờ duyệt" }
        val appointments = getAllAppointments().size
        return AdminKpiStats(doctors, patients, depts, rooms, pending, appointments)
    }

    // ─── 1. Quản lý Bác sĩ ──────────────────────────────────────────────────────
    fun addDoctor(hoTen: String, maKhoa: Int, hocVi: String, kinhNghiem: String, sdt: String, chuyenMon: String): Boolean {
        val sql = """
            INSERT INTO dbo.BacSi (ho_ten, ma_khoa, hoc_vi, kinh_nghiem, danh_gia, so_dien_thoai, chi_tiet_chuyen_mon, trang_thai_hoat_dong)
            VALUES (?, ?, ?, ?, 5.0, ?, ?, 1)
        """.trimIndent()
        val affected = SqlServerManager.executeUpdate(sql, listOf(hoTen, maKhoa, hocVi, kinhNghiem, sdt, chuyenMon))
        if (sdt.isNotBlank()) {
            SqlServerManager.executeUpdate(
                "IF NOT EXISTS (SELECT 1 FROM dbo.NguoiDung WHERE so_dien_thoai = ?) INSERT INTO dbo.NguoiDung (so_dien_thoai, ho_ten, mat_khau, vai_tro) VALUES (?, ?, '123456', 'DOCTOR')",
                listOf(sdt, sdt, hoTen)
            )
        }
        if (affected == 0) {
            val deptName = PatientRepository.fallbackDepartments.find { it.maKhoa == maKhoa }?.tenKhoa ?: "Nội khoa"
            PatientRepository.fallbackDoctors.add(
                BacSi(
                    maBacSi = PatientRepository.fallbackDoctors.size + 1,
                    hoTen = hoTen,
                    maKhoa = maKhoa,
                    tenKhoa = deptName,
                    hocVi = hocVi,
                    kinhNghiem = kinhNghiem,
                    danhGia = 5.0,
                    soDienThoai = sdt,
                    chiTietChuyenMon = chuyenMon,
                    trangThaiHoatDong = true
                )
            )
            if (sdt.isNotBlank() && AuthRepository.fallbackUsers.none { it.soDienThoai == sdt }) {
                AuthRepository.fallbackUsers.add(NguoiDung(sdt, hoTen, "123456", "DOCTOR"))
            }
        }
        return true
    }

    fun updateDoctor(maBacSi: Int, hoTen: String, maKhoa: Int, hocVi: String, kinhNghiem: String, sdt: String, chuyenMon: String): Boolean {
        val sql = """
            UPDATE dbo.BacSi
            SET ho_ten = ?, ma_khoa = ?, hoc_vi = ?, kinh_nghiem = ?, so_dien_thoai = ?, chi_tiet_chuyen_mon = ?
            WHERE ma_bac_si = ?
        """.trimIndent()
        SqlServerManager.executeUpdate(sql, listOf(hoTen, maKhoa, hocVi, kinhNghiem, sdt, chuyenMon, maBacSi))
        val deptName = PatientRepository.fallbackDepartments.find { it.maKhoa == maKhoa }?.tenKhoa ?: "Nội khoa"
        val idx = PatientRepository.fallbackDoctors.indexOfFirst { it.maBacSi == maBacSi }
        if (idx >= 0) {
            PatientRepository.fallbackDoctors[idx] = PatientRepository.fallbackDoctors[idx].copy(
                hoTen = hoTen,
                maKhoa = maKhoa,
                tenKhoa = deptName,
                hocVi = hocVi,
                kinhNghiem = kinhNghiem,
                soDienThoai = sdt,
                chiTietChuyenMon = chuyenMon
            )
        }
        return true
    }

    fun toggleDoctorActive(doctor: BacSi, newActive: Boolean): Boolean {
        val sql = "UPDATE dbo.BacSi SET trang_thai_hoat_dong = ? WHERE ma_bac_si = ?"
        SqlServerManager.executeUpdate(sql, listOf(if (newActive) 1 else 0, doctor.maBacSi))

        val idx = PatientRepository.fallbackDoctors.indexOfFirst { it.maBacSi == doctor.maBacSi }
        if (idx >= 0) {
            PatientRepository.fallbackDoctors[idx] = PatientRepository.fallbackDoctors[idx].copy(trangThaiHoatDong = newActive)
        }

        // Nếu bác sĩ tạm nghỉ -> Tự động hủy các lịch hẹn "Sắp tới" và thông báo cho bệnh nhân
        if (!newActive) {
            val reason = "Bác sĩ ${doctor.hoTen} có lịch công tác/tạm nghỉ đột xuất. Mong quý bệnh nhân thông cảm đặt lại lịch khác."
            val appts = DoctorRepository.getDoctorAppointments(doctor.maBacSi).filter { it.trangThai == "Sắp tới" }
            SqlServerManager.executeUpdate(
                "UPDATE dbo.LichHen SET trang_thai = N'Đã hủy', ly_do_huy = ? WHERE ma_bac_si = ? AND trang_thai = N'Sắp tới'",
                listOf(reason, doctor.maBacSi)
            )
            for (ap in appts) {
                PatientRepository.cancelAppointment(ap.maLichHen, reason)
                PatientRepository.createNotification(
                    ap.soDienThoaiBn,
                    "Thông báo hủy lịch hẹn đột xuất",
                    reason,
                    "CANCEL"
                )
            }
        }
        return true
    }

    // ─── 2. Quản lý Bệnh nhân ───────────────────────────────────────────────────
    fun getAllPatients(): List<NguoiDung> {
        val sql = "SELECT * FROM dbo.NguoiDung WHERE vai_tro = 'PATIENT' ORDER BY ho_ten ASC"
        val list = SqlServerManager.executeQuery(sql) { rs ->
            NguoiDung(
                soDienThoai = rs.getString("so_dien_thoai") ?: "",
                hoTen = rs.getString("ho_ten") ?: "",
                matKhau = rs.getString("mat_khau") ?: "",
                vaiTro = rs.getString("vai_tro") ?: "PATIENT",
                ngaySinh = rs.getString("ngay_sinh"),
                gioiTinh = rs.getString("gioi_tinh") ?: "Nam",
                diaChi = rs.getString("dia_chi"),
                email = rs.getString("email"),
                nhomMau = rs.getString("nhom_mau") ?: "O+",
                chieuCao = rs.getString("chieu_cao") ?: "170",
                canNang = rs.getString("can_nang") ?: "65",
                anThongTin = try { rs.getBoolean("an_thong_tin") } catch (_: Exception) { false }
            )
        }
        return list.ifEmpty { AuthRepository.fallbackUsers.filter { it.vaiTro == "PATIENT" } }
    }

    fun toggleUserLock(phone: String, lock: Boolean): Boolean {
        val currentUser = AuthRepository.getUserByPhone(phone)
        if (lock && currentUser != null && currentUser.matKhau != "LOCKED") {
            AuthRepository.savedPasswordsBeforeLock[phone] = currentUser.matKhau
        }
        val newPass = if (lock) "LOCKED" else (AuthRepository.savedPasswordsBeforeLock[phone] ?: "123456")
        val affected = SqlServerManager.executeUpdate(
            "UPDATE dbo.NguoiDung SET mat_khau = ? WHERE so_dien_thoai = ?",
            listOf(newPass, phone)
        )
        val idx = AuthRepository.fallbackUsers.indexOfFirst { it.soDienThoai == phone }
        if (idx >= 0) {
            AuthRepository.fallbackUsers[idx] = AuthRepository.fallbackUsers[idx].copy(matKhau = newPass)
        }
        return affected > 0 || idx >= 0
    }

    // ─── 3. Quản lý Chuyên khoa ─────────────────────────────────────────────────
    fun addDepartment(tenKhoa: String, moTa: String): Boolean {
        val sql = "INSERT INTO dbo.ChuyenKhoa (ten_khoa, anh_icon_url, mo_ta) VALUES (?, '', ?)"
        val affected = SqlServerManager.executeUpdate(sql, listOf(tenKhoa, moTa))
        if (affected == 0) {
            PatientRepository.fallbackDepartments.add(
                ChuyenKhoa(PatientRepository.fallbackDepartments.size + 1, tenKhoa, "", moTa)
            )
        }
        return true
    }

    fun updateDepartment(maKhoa: Int, tenKhoa: String, moTa: String): Boolean {
        val sql = "UPDATE dbo.ChuyenKhoa SET ten_khoa = ?, mo_ta = ? WHERE ma_khoa = ?"
        SqlServerManager.executeUpdate(sql, listOf(tenKhoa, moTa, maKhoa))
        val idx = PatientRepository.fallbackDepartments.indexOfFirst { it.maKhoa == maKhoa }
        if (idx >= 0) {
            PatientRepository.fallbackDepartments[idx] = PatientRepository.fallbackDepartments[idx].copy(tenKhoa = tenKhoa, moTa = moTa)
        }
        return true
    }

    fun deleteDepartment(maKhoa: Int): Boolean {
        SqlServerManager.executeUpdate("DELETE FROM dbo.ChuyenKhoa WHERE ma_khoa = ?", listOf(maKhoa))
        PatientRepository.fallbackDepartments.removeAll { it.maKhoa == maKhoa }
        return true
    }

    // ─── 4. Quản lý Phòng khám ──────────────────────────────────────────────────
    fun getAllRooms(): List<Phong> {
        val sql = """
            SELECT p.*, ck.ten_khoa 
            FROM dbo.Phong p
            LEFT JOIN dbo.ChuyenKhoa ck ON p.ma_khoa = ck.ma_khoa
            ORDER BY p.ma_phong ASC
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql) { rs ->
            Phong(
                maPhong = rs.getInt("ma_phong"),
                tenPhong = rs.getString("ten_phong") ?: "",
                viTri = rs.getString("vi_tri") ?: "",
                maKhoa = rs.getInt("ma_khoa"),
                tenKhoa = rs.getString("ten_khoa") ?: "Nội khoa"
            )
        }
        return list.ifEmpty { PatientRepository.fallbackRooms }
    }

    fun addRoom(tenPhong: String, viTri: String, maKhoa: Int): Boolean {
        val sql = "INSERT INTO dbo.Phong (ten_phong, vi_tri, ma_khoa) VALUES (?, ?, ?)"
        val affected = SqlServerManager.executeUpdate(sql, listOf(tenPhong, viTri, maKhoa))
        if (affected == 0) {
            val deptName = PatientRepository.fallbackDepartments.find { it.maKhoa == maKhoa }?.tenKhoa ?: "Nội khoa"
            PatientRepository.fallbackRooms.add(
                Phong(PatientRepository.fallbackRooms.size + 1, tenPhong, viTri, maKhoa, deptName)
            )
        }
        return true
    }

    fun updateRoom(maPhong: Int, tenPhong: String, viTri: String, maKhoa: Int): Boolean {
        val sql = "UPDATE dbo.Phong SET ten_phong = ?, vi_tri = ?, ma_khoa = ? WHERE ma_phong = ?"
        SqlServerManager.executeUpdate(sql, listOf(tenPhong, viTri, maKhoa, maPhong))
        val deptName = PatientRepository.fallbackDepartments.find { it.maKhoa == maKhoa }?.tenKhoa ?: "Nội khoa"
        val idx = PatientRepository.fallbackRooms.indexOfFirst { it.maPhong == maPhong }
        if (idx >= 0) {
            PatientRepository.fallbackRooms[idx] = PatientRepository.fallbackRooms[idx].copy(
                tenPhong = tenPhong,
                viTri = viTri,
                maKhoa = maKhoa,
                tenKhoa = deptName
            )
        }
        return true
    }

    fun isRoomInUse(maPhong: Int): Boolean {
        return getAllSchedules().any { it.maPhong == maPhong && it.trangThai }
    }

    fun findConflictingSchedule(maPhong: Int, ngayTruc: String, caTruc: String, excludeScheduleId: Int): LichTruc? {
        return getAllSchedules().firstOrNull {
            it.maLichTruc != excludeScheduleId &&
                    it.trangThai &&
                    it.maPhong == maPhong &&
                    it.ngayTruc == ngayTruc &&
                    it.caTruc.equals(caTruc, ignoreCase = true)
        }
    }

    fun deleteRoom(maPhong: Int): Boolean {
        SqlServerManager.executeUpdate("DELETE FROM dbo.Phong WHERE ma_phong = ?", listOf(maPhong))
        PatientRepository.fallbackRooms.removeAll { it.maPhong == maPhong }
        return true
    }

    // ─── 5. Duyệt Lịch trực Bác sĩ & Xếp phòng ──────────────────────────────────
    fun getAllSchedules(): List<LichTruc> {
        val sql = """
            SELECT lt.*, b.ho_ten, ck.ten_khoa, p.ten_phong
            FROM dbo.LichTruc lt
            LEFT JOIN dbo.BacSi b ON lt.ma_bac_si = b.ma_bac_si
            LEFT JOIN dbo.ChuyenKhoa ck ON b.ma_khoa = ck.ma_khoa
            LEFT JOIN dbo.Phong p ON lt.ma_phong = p.ma_phong
            ORDER BY lt.trang_thai ASC, lt.ma_lich_truc DESC
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql) { rs ->
            LichTruc(
                maLichTruc = rs.getInt("ma_lich_truc"),
                maBacSi = rs.getInt("ma_bac_si"),
                tenBacSi = rs.getString("ho_ten") ?: "Bác sĩ",
                tenKhoa = rs.getString("ten_khoa") ?: "Nội khoa",
                ngayTruc = rs.getString("ngay_truc") ?: "",
                caTruc = rs.getString("ca_truc") ?: "Sáng",
                gioBatDau = rs.getString("gio_bat_dau") ?: "08:00",
                gioKetThuc = rs.getString("gio_ket_thuc") ?: "12:00",
                soLuongToiDa = rs.getInt("so_luong_toi_da"),
                trangThai = rs.getBoolean("trang_thai"),
                trangThaiDuyet = rs.getString("trang_thai_duyet") ?: "Chờ duyệt",
                maPhong = rs.getInt("ma_phong").takeIf { !rs.wasNull() },
                tenPhong = rs.getString("ten_phong") ?: "Chưa xếp phòng"
            )
        }
        return list.ifEmpty { PatientRepository.fallbackSchedules }
    }

    fun approveScheduleWithRoom(scheduleId: Int, roomId: Int): Boolean {
        val sql = """
            UPDATE dbo.LichTruc 
            SET trang_thai = 1, trang_thai_duyet = N'Đã duyệt', ma_phong = ?
            WHERE ma_lich_truc = ?
        """.trimIndent()
        SqlServerManager.executeUpdate(sql, listOf(roomId, scheduleId))
        val idx = PatientRepository.fallbackSchedules.indexOfFirst { it.maLichTruc == scheduleId }
        if (idx >= 0) {
            val roomName = getAllRooms().find { it.maPhong == roomId }?.tenPhong ?: "Phòng $roomId"
            PatientRepository.fallbackSchedules[idx] = PatientRepository.fallbackSchedules[idx].copy(
                trangThai = true,
                trangThaiDuyet = "Đã duyệt",
                maPhong = roomId,
                tenPhong = roomName
            )
        }
        return true
    }

    fun rejectSchedule(scheduleId: Int): Boolean {
        val sql = "UPDATE dbo.LichTruc SET trang_thai = 0, trang_thai_duyet = N'Từ chối' WHERE ma_lich_truc = ?"
        SqlServerManager.executeUpdate(sql, listOf(scheduleId))
        val idx = PatientRepository.fallbackSchedules.indexOfFirst { it.maLichTruc == scheduleId }
        if (idx >= 0) {
            PatientRepository.fallbackSchedules[idx] = PatientRepository.fallbackSchedules[idx].copy(
                trangThai = false,
                trangThaiDuyet = "Từ chối"
            )
        }
        return true
    }

    // ─── 6. Giám sát Toàn bộ Lịch hẹn Hệ thống ──────────────────────────────────
    fun getAllAppointments(): List<LichHen> {
        val sql = """
            SELECT lh.*, b.ho_ten AS ten_bs, b.hoc_vi, ck.ten_khoa, p.ten_phong, nd.ho_ten AS ten_bn
            FROM dbo.LichHen lh
            LEFT JOIN dbo.BacSi b ON lh.ma_bac_si = b.ma_bac_si
            LEFT JOIN dbo.ChuyenKhoa ck ON b.ma_khoa = ck.ma_khoa
            LEFT JOIN dbo.Phong p ON lh.ma_phong = p.ma_phong
            LEFT JOIN dbo.NguoiDung nd ON lh.so_dien_thoai_bn = nd.so_dien_thoai
            ORDER BY lh.ma_lich_hen DESC
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql) { rs ->
            LichHen(
                maLichHen = rs.getInt("ma_lich_hen"),
                soDienThoaiBn = rs.getString("so_dien_thoai_bn") ?: "",
                tenBenhNhan = rs.getString("ten_bn") ?: "Bệnh nhân",
                maBacSi = rs.getInt("ma_bac_si"),
                tenBacSi = rs.getString("ten_bs") ?: "Bác sĩ",
                hocViBacSi = rs.getString("hoc_vi") ?: "",
                tenKhoa = rs.getString("ten_khoa") ?: "Nội khoa",
                ngayKham = rs.getString("ngay_kham") ?: "",
                khungGio = rs.getString("khung_gio") ?: "",
                ngayTao = rs.getString("ngay_tao"),
                maPhong = rs.getInt("ma_phong"),
                tenPhong = rs.getString("ten_phong") ?: "Phòng 101",
                trieuChung = rs.getString("trieu_chung") ?: "",
                trangThai = rs.getString("trang_thai") ?: "Sắp tới",
                lyDoHuy = rs.getString("ly_do_huy"),
                tenNguoiKham = rs.getString("ten_nguoi_kham"),
                tuoiNguoiKham = rs.getInt("tuoi_nguoi_kham").takeIf { !rs.wasNull() }
            )
        }
        return list.ifEmpty { PatientRepository.fallbackAppointments }
    }
}
