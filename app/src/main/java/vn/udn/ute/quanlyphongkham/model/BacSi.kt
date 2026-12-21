package vn.udn.ute.quanlyphongkham.model

/**
 * Data class ánh xạ bảng dbo.BacSi trong Microsoft SQL Server.
 */
data class BacSi(
    val maBacSi: Int = 0,
    val hoTen: String,
    val maKhoa: Int,
    val tenKhoa: String = "",
    val hocVi: String = "BS",
    val kinhNghiem: String = "5 năm kinh nghiệm",
    val danhGia: Double = 5.0,
    val anhChanDungUrl: String? = null,
    val soDienThoai: String = "",
    val chiTietChuyenMon: String = "",
    val trangThaiHoatDong: Boolean = true
)

/**
 * Data class ánh xạ bảng dbo.LichTruc trong Microsoft SQL Server.
 */
data class LichTruc(
    val maLichTruc: Int = 0,
    val maBacSi: Int,
    val tenBacSi: String = "",
    val tenKhoa: String = "",
    val ngayTruc: String,
    val caTruc: String = "Sáng",
    val gioBatDau: String = "08:00",
    val gioKetThuc: String = "12:00",
    val soLuongToiDa: Int = 10,
    val trangThai: Boolean = true,
    val trangThaiDuyet: String = "Đã duyệt",
    val maPhong: Int? = null,
    val tenPhong: String = "Chưa xếp phòng"
)

