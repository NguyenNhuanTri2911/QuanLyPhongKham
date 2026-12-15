package vn.udn.ute.quanlyphongkham.model

/**
 * Data class ánh xạ bảng dbo.DonThuoc trong Microsoft SQL Server.
 */
data class DonThuoc(
    val maDonThuoc: Int = 0,
    val maBacSi: Int,
    val tenBacSi: String = "",
    val tenKhoa: String = "",
    val soDienThoaiBn: String,
    val tenBenhNhan: String = "",
    val ngayKe: String,
    val trieuChung: String = "",
    val chanDoan: String = "",
    val ghiChu: String = "",
    val danhSachThuoc: List<ChiTietDonThuoc> = emptyList()
)

/**
 * Data class ánh xạ bảng dbo.ChiTietDonThuoc trong Microsoft SQL Server.
 */
data class ChiTietDonThuoc(
    val maChiTiet: Int = 0,
    val maDonThuoc: Int = 0,
    val tenThuoc: String,
    val lieuLuong: String,
    val cachDung: String,
    val loaiThuoc: String = "Viên nén",
    val soLuong: Int = 1
)

/**
 * Data class ánh xạ bảng dbo.NhacThuoc trong Microsoft SQL Server.
 */
data class NhacThuoc(
    val maNhacThuoc: String,
    val soDienThoaiBn: String,
    val maThuoc: String,
    val gioNhac: String,
    val kieuLap: String = "DAILY", // ONCE, DAILY, CUSTOM
    val ngayChon: String = "",
    val dangBat: Boolean = true
)

