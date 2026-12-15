package vn.udn.ute.quanlyphongkham.repository

import vn.udn.ute.quanlyphongkham.database.SqlServerManager
import vn.udn.ute.quanlyphongkham.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Repository phục vụ Phân hệ Bác sĩ trên SQL Server:
 * - Thống kê ca khám trong ngày
 * - Quản lý lịch trực & Đăng ký ca trực mới (dbo.LichTruc)
 * - Danh sách bệnh nhân đặt khám & Cập nhật trạng thái khám (dbo.LichHen)
 * - Kê đơn thuốc động nhiều dòng (dbo.DonThuoc & dbo.ChiTietDonThuoc)
 * - Cập nhật hồ sơ chuyên môn bác sĩ (dbo.BacSi)
 */
object DoctorRepository {

    private fun todayStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    /**
     * Lấy 3 chỉ số thống kê trong ngày của bác sĩ: (Số ca trực, Số BN chờ khám, Số ca đã khám).
     */
    fun getDailyStats(doctorId: Int): Triple<Int, Int, Int> {
        val schedules = getDoctorSchedules(doctorId).count { it.trangThai }
        val appointments = getDoctorAppointments(doctorId)
        val waiting = appointments.count { it.trangThai == "Sắp tới" || it.trangThai == "Đang chờ" }
        val completed = appointments.count { it.trangThai == "Đã khám" }
        return Triple(schedules, waiting, completed)
    }

    /**
     * Lấy toàn bộ lịch trực của bác sĩ.
     */
    fun getDoctorSchedules(doctorId: Int): List<LichTruc> {
        val sql = """
            SELECT lt.*, b.ho_ten, p.ten_phong 
            FROM dbo.LichTruc lt
            LEFT JOIN dbo.BacSi b ON lt.ma_bac_si = b.ma_bac_si
            LEFT JOIN dbo.Phong p ON lt.ma_phong = p.ma_phong
            WHERE lt.ma_bac_si = ?
            ORDER BY lt.ma_lich_truc DESC
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql, listOf(doctorId)) { rs ->
            LichTruc(
                maLichTruc = rs.getInt("ma_lich_truc"),
                maBacSi = rs.getInt("ma_bac_si"),
                tenBacSi = rs.getString("ho_ten") ?: "",
                ngayTruc = rs.getString("ngay_truc") ?: todayStr(),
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
        return list.ifEmpty { PatientRepository.fallbackSchedules.filter { it.maBacSi == doctorId } }
    }

    /**
     * Kiểm tra bác sĩ đã đăng ký ca trực này (cùng ngày & cùng ca) chưa.
     */
    fun isShiftAlreadyRegistered(doctorId: Int, dateStr: String, shiftName: String): Boolean {
        return getDoctorSchedules(doctorId).any {
            it.ngayTruc == dateStr && it.caTruc.equals(shiftName, ignoreCase = true) && it.trangThaiDuyet != "Từ chối"
        }
    }

    /**
     * Hủy ca trực đang ở trạng thái chờ duyệt.
     */
    fun cancelPendingShift(scheduleId: Int): Boolean {
        SqlServerManager.executeUpdate("DELETE FROM dbo.LichTruc WHERE ma_lich_truc = ? AND trang_thai = 0", listOf(scheduleId))
        PatientRepository.fallbackSchedules.removeAll { it.maLichTruc == scheduleId }
        return true
    }

    /**
     * Bác sĩ đăng ký ca trực mới (mặc định trang_thai = 0, trang_thai_duyet = N'Chờ duyệt' để Admin duyệt).
     */
    fun registerShift(doctorId: Int, dateStr: String, shiftName: String, maxPatients: Int = 15): Boolean {
        val start = if (shiftName.contains("Sáng", ignoreCase = true)) "08:00" else "13:30"
        val end = if (shiftName.contains("Sáng", ignoreCase = true)) "12:00" else "17:00"
        val sql = """
            INSERT INTO dbo.LichTruc 
            (ma_bac_si, ngay_truc, ca_truc, gio_bat_dau, gio_ket_thuc, so_luong_toi_da, trang_thai, trang_thai_duyet, ma_phong)
            VALUES (?, ?, ?, ?, ?, ?, 0, N'Chờ duyệt', NULL)
        """.trimIndent()
        val affected = SqlServerManager.executeUpdate(sql, listOf(doctorId, dateStr, shiftName, start, end, maxPatients))
        if (affected > 0) return true

        val doc = PatientRepository.getDoctorById(doctorId)
        PatientRepository.fallbackSchedules.add(
            0,
            LichTruc(
                maLichTruc = PatientRepository.fallbackSchedules.size + 1,
                maBacSi = doctorId,
                tenBacSi = doc?.hoTen ?: "Bác sĩ",
                tenKhoa = doc?.tenKhoa ?: "Nội khoa",
                ngayTruc = dateStr,
                caTruc = shiftName,
                gioBatDau = start,
                gioKetThuc = end,
                soLuongToiDa = maxPatients,
                trangThai = false,
                trangThaiDuyet = "Chờ duyệt",
                maPhong = null,
                tenPhong = "Chưa xếp phòng"
            )
        )
        return true
    }

    /**
     * Lấy danh sách lịch hẹn bệnh nhân đặt khám với bác sĩ.
     */
    fun getDoctorAppointments(doctorId: Int): List<LichHen> {
        val sql = """
            SELECT lh.*, b.ho_ten AS ten_bs, b.hoc_vi, ck.ten_khoa, p.ten_phong, nd.ho_ten AS ten_bn
            FROM dbo.LichHen lh
            LEFT JOIN dbo.BacSi b ON lh.ma_bac_si = b.ma_bac_si
            LEFT JOIN dbo.ChuyenKhoa ck ON b.ma_khoa = ck.ma_khoa
            LEFT JOIN dbo.Phong p ON lh.ma_phong = p.ma_phong
            LEFT JOIN dbo.NguoiDung nd ON lh.so_dien_thoai_bn = nd.so_dien_thoai
            WHERE lh.ma_bac_si = ?
            ORDER BY lh.ma_lich_hen DESC
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql, listOf(doctorId)) { rs ->
            LichHen(
                maLichHen = rs.getInt("ma_lich_hen"),
                soDienThoaiBn = rs.getString("so_dien_thoai_bn") ?: "",
                tenBenhNhan = rs.getString("ten_bn") ?: "Bệnh nhân",
                maBacSi = rs.getInt("ma_bac_si"),
                tenBacSi = rs.getString("ten_bs") ?: "Bác sĩ",
                hocViBacSi = rs.getString("hoc_vi") ?: "",
                tenKhoa = rs.getString("ten_khoa") ?: "Nội khoa",
                ngayKham = rs.getString("ngay_kham") ?: todayStr(),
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
        return list.ifEmpty { PatientRepository.fallbackAppointments.filter { it.maBacSi == doctorId } }
    }

    fun getAppointmentById(appointmentId: Int): LichHen? {
        val sql = """
            SELECT lh.*, b.ho_ten AS ten_bs, b.hoc_vi, ck.ten_khoa, p.ten_phong, nd.ho_ten AS ten_bn
            FROM dbo.LichHen lh
            LEFT JOIN dbo.BacSi b ON lh.ma_bac_si = b.ma_bac_si
            LEFT JOIN dbo.ChuyenKhoa ck ON b.ma_khoa = ck.ma_khoa
            LEFT JOIN dbo.Phong p ON lh.ma_phong = p.ma_phong
            LEFT JOIN dbo.NguoiDung nd ON lh.so_dien_thoai_bn = nd.so_dien_thoai
            WHERE lh.ma_lich_hen = ?
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql, listOf(appointmentId)) { rs ->
            LichHen(
                maLichHen = rs.getInt("ma_lich_hen"),
                soDienThoaiBn = rs.getString("so_dien_thoai_bn") ?: "",
                tenBenhNhan = rs.getString("ten_bn") ?: "Bệnh nhân",
                maBacSi = rs.getInt("ma_bac_si"),
                tenBacSi = rs.getString("ten_bs") ?: "Bác sĩ",
                hocViBacSi = rs.getString("hoc_vi") ?: "",
                tenKhoa = rs.getString("ten_khoa") ?: "Nội khoa",
                ngayKham = rs.getString("ngay_kham") ?: todayStr(),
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
        return list.firstOrNull() ?: PatientRepository.fallbackAppointments.find { it.maLichHen == appointmentId }
    }

    /**
     * Cập nhật trạng thái ca khám ("Đã khám", "Đã vắng").
     */
    fun updateAppointmentStatus(appointmentId: Int, newStatus: String): Boolean {
        val sql = "UPDATE dbo.LichHen SET trang_thai = ? WHERE ma_lich_hen = ?"
        val affected = SqlServerManager.executeUpdate(sql, listOf(newStatus, appointmentId))
        val idx = PatientRepository.fallbackAppointments.indexOfFirst { it.maLichHen == appointmentId }
        if (idx >= 0) {
            PatientRepository.fallbackAppointments[idx] = PatientRepository.fallbackAppointments[idx].copy(trangThai = newStatus)
        }
        return affected > 0 || idx >= 0
    }

    /**
     * Kê đơn thuốc mới (INSERT vào dbo.DonThuoc lấy ID tự tăng, sau đó INSERT từng dòng vào dbo.ChiTietDonThuoc).
     */
    fun createPrescription(
        doctorId: Int,
        patientPhone: String,
        appointmentId: Int?,
        symptoms: String,
        diagnosis: String,
        note: String,
        items: List<ChiTietDonThuoc>
    ): Boolean {
        val today = todayStr()
        val sqlDon = """
            INSERT INTO dbo.DonThuoc (ma_bac_si, so_dien_thoai_bn, ngay_ke, trieu_chung, chan_doan, ghi_chu)
            VALUES (?, ?, ?, ?, ?, ?)
        """.trimIndent()
        val generatedId = SqlServerManager.executeInsertGetId(
            sqlDon,
            listOf(doctorId, patientPhone, today, symptoms, diagnosis, note)
        )

        if (generatedId != null) {
            val sqlDetail = """
                INSERT INTO dbo.ChiTietDonThuoc (ma_don_thuoc, ten_thuoc, lieu_luong, cach_dung, loai_thuoc, so_luong)
                VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent()
            for (med in items) {
                SqlServerManager.executeUpdate(
                    sqlDetail,
                    listOf(generatedId, med.tenThuoc, med.lieuLuong, med.cachDung, med.loaiThuoc, med.soLuong)
                )
            }
        } else {
            val doc = PatientRepository.getDoctorById(doctorId)
            val newId = PatientRepository.fallbackPrescriptions.size + 1
            PatientRepository.fallbackPrescriptions.add(
                0,
                DonThuoc(
                    maDonThuoc = newId,
                    maBacSi = doctorId,
                    tenBacSi = doc?.hoTen ?: "Bác sĩ",
                    tenKhoa = doc?.tenKhoa ?: "Nội khoa",
                    soDienThoaiBn = patientPhone,
                    tenBenhNhan = AuthRepository.getUserByPhone(patientPhone)?.hoTen ?: "Bệnh nhân",
                    ngayKe = today,
                    trieuChung = symptoms,
                    chanDoan = diagnosis,
                    ghiChu = note,
                    danhSachThuoc = items.mapIndexed { idx, it -> it.copy(maChiTiet = idx + 1, maDonThuoc = newId) }
                )
            )
        }

        if (appointmentId != null && appointmentId > 0) {
            updateAppointmentStatus(appointmentId, "Đã khám")
        }

        PatientRepository.createNotification(
            patientPhone,
            "Bác sĩ đã kê đơn thuốc mới",
            "Chẩn đoán: $diagnosis. Vui lòng vào mục Đơn thuốc để xem chi tiết và đặt giờ nhắc uống thuốc.",
            "PRESCRIPTION"
        )
        return true
    }

    /**
     * Cập nhật hồ sơ chuyên môn của bác sĩ.
     */
    fun updateDoctorProfile(
        doctorId: Int,
        fullName: String,
        degree: String,
        experience: String,
        phone: String,
        bio: String
    ): Boolean {
        val sql = """
            UPDATE dbo.BacSi 
            SET ho_ten = ?, hoc_vi = ?, kinh_nghiem = ?, so_dien_thoai = ?, chi_tiet_chuyen_mon = ?
            WHERE ma_bac_si = ?
        """.trimIndent()
        val affected = SqlServerManager.executeUpdate(sql, listOf(fullName, degree, experience, phone, bio, doctorId))
        val idx = PatientRepository.fallbackDoctors.indexOfFirst { it.maBacSi == doctorId }
        if (idx >= 0) {
            PatientRepository.fallbackDoctors[idx] = PatientRepository.fallbackDoctors[idx].copy(
                hoTen = fullName,
                hocVi = degree,
                kinhNghiem = experience,
                soDienThoai = phone,
                chiTietChuyenMon = bio
            )
        }
        return affected > 0 || idx >= 0
    }

    /**
     * Lấy danh sách đơn thuốc do bác sĩ này đã kê.
     */
    fun getPrescriptionsByDoctor(doctorId: Int): List<DonThuoc> {
        val sql = """
            SELECT dt.*, b.ho_ten AS ten_bs, ck.ten_khoa, nd.ho_ten AS ten_bn
            FROM dbo.DonThuoc dt
            LEFT JOIN dbo.BacSi b ON dt.ma_bac_si = b.ma_bac_si
            LEFT JOIN dbo.ChuyenKhoa ck ON b.ma_khoa = ck.ma_khoa
            LEFT JOIN dbo.NguoiDung nd ON dt.so_dien_thoai_bn = nd.so_dien_thoai
            WHERE dt.ma_bac_si = ?
            ORDER BY dt.ma_don_thuoc DESC
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql, listOf(doctorId)) { rs ->
            val id = rs.getInt("ma_don_thuoc")
            DonThuoc(
                maDonThuoc = id,
                maBacSi = rs.getInt("ma_bac_si"),
                tenBacSi = rs.getString("ten_bs") ?: "Bác sĩ",
                tenKhoa = rs.getString("ten_khoa") ?: "Nội khoa",
                soDienThoaiBn = rs.getString("so_dien_thoai_bn") ?: "",
                tenBenhNhan = rs.getString("ten_bn") ?: "Bệnh nhân",
                ngayKe = rs.getString("ngay_ke") ?: todayStr(),
                trieuChung = rs.getString("trieu_chung") ?: "",
                chanDoan = rs.getString("chan_doan") ?: "",
                ghiChu = rs.getString("ghi_chu") ?: ""
            )
        }
        if (list.isNotEmpty()) {
            return list.map { it.copy(danhSachThuoc = PatientRepository.getPrescriptionDetails(it.maDonThuoc)) }
        }
        return PatientRepository.fallbackPrescriptions.filter { it.maBacSi == doctorId }
    }
}

