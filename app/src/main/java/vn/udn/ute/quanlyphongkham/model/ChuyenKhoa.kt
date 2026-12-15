package vn.udn.ute.quanlyphongkham.model

/**
 * Data class ánh xạ bảng dbo.ChuyenKhoa trong Microsoft SQL Server.
 */
data class ChuyenKhoa(
    val maKhoa: Int = 0,
    val tenKhoa: String,
    val anhIconUrl: String? = null,
    val moTa: String? = null
)

/**
 * Data class ánh xạ bảng dbo.Phong trong Microsoft SQL Server.
 */
data class Phong(
    val maPhong: Int = 0,
    val tenPhong: String,
    val viTri: String? = null,
    val maKhoa: Int,
    val tenKhoa: String = ""
)

