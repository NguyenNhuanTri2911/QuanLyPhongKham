package vn.udn.ute.quanlyphongkham.model

/**
 * Data class ánh xạ bảng dbo.ThongBao trong Microsoft SQL Server.
 */
data class ThongBao(
    val maThongBao: Int = 0,
    val nguoiNhanId: String,
    val tieuDe: String,
    val noiDung: String,
    val loaiThongBao: String = "SYSTEM",
    val ngayTao: String = "",
    val daDoc: Boolean = false
)

