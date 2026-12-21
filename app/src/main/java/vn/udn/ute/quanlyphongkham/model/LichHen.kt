package vn.udn.ute.quanlyphongkham.model

/**
 * Data class ánh xạ bảng dbo.LichHen trong Microsoft SQL Server.
 */
data class LichHen(
    val maLichHen: Int = 0,
    val soDienThoaiBn: String,
    val tenBenhNhan: String = "",
    val maBacSi: Int = 0,
    val tenBacSi: String = "",
    val hocViBacSi: String = "",
    val tenKhoa: String = "",
    val ngayKham: String,
    val khungGio: String,
    val ngayTao: String? = null,
    val maPhong: Int? = null,
    val tenPhong: String = "Phòng khám 101",
    val trieuChung: String = "",
    val trangThai: String = "Sắp tới", // Sắp tới, Đã khám, Đã hủy, Đã vắng
    val lyDoHuy: String? = null,
    val tenNguoiKham: String? = null,
    val tuoiNguoiKham: Int? = null
)

