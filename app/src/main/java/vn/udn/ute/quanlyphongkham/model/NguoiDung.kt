package vn.udn.ute.quanlyphongkham.model

/**
 * Data class ánh xạ bảng dbo.NguoiDung trong Microsoft SQL Server.
 */
data class NguoiDung(
    val soDienThoai: String,
    val hoTen: String,
    val matKhau: String = "",
    val vaiTro: String = "PATIENT", // PATIENT, DOCTOR, ADMIN
    val ngayDangKy: String? = null,
    val ngaySinh: String? = null,
    val gioiTinh: String? = "Nam",
    val diaChi: String? = null,
    val maDinhDanh: String? = null,
    val email: String? = null,
    val anhDaiDienUrl: String? = null,
    val nhomMau: String? = "O+",
    val chieuCao: String? = "170",
    val canNang: String? = "65",
    val anThongTin: Boolean = false
)

