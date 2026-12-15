package vn.udn.ute.quanlyphongkham.util

/**
 * Chuẩn hóa hiển thị tên Bác sĩ kèm học vị, loại bỏ lặp chức danh (VD: "ThS.BS BS. Nam" -> "ThS.BS Nam").
 */
object DoctorFormatter {

    fun formatName(hocVi: String?, hoTen: String?): String {
        val degree = hocVi.orEmpty().trim()
        var name = hoTen.orEmpty().trim()
        if (name.isEmpty()) return degree.ifEmpty { "Bác sĩ" }
        if (degree.isEmpty()) return name

        if (name.startsWith(degree, ignoreCase = true)) {
            return name
        }

        // Nếu học vị đã có "BS" (ThS.BS, TS.BS, BS.CKII...) mà tên lại bắt đầu bằng "BS. " -> bỏ tiền tố lặp
        if (degree.contains("BS", ignoreCase = true) && name.startsWith("BS.", ignoreCase = true)) {
            name = name.removePrefix("BS.").removePrefix("bs.").trim()
        }
        return "$degree $name".trim()
    }

    fun initials(hoTen: String?): String {
        val clean = hoTen.orEmpty()
            .replace("PGS.TS", "", ignoreCase = true)
            .replace("GS.TS", "", ignoreCase = true)
            .replace("ThS.BS", "", ignoreCase = true)
            .replace("TS.BS", "", ignoreCase = true)
            .replace("BS.CKII", "", ignoreCase = true)
            .replace("BS.CKI", "", ignoreCase = true)
            .replace("BS.", "", ignoreCase = true)
            .trim()
        val parts = clean.split("\\s+".toRegex()).filter { it.isNotEmpty() }
        val result = parts.takeLast(2).joinToString("") { it.take(1).uppercase() }
        return result.ifEmpty { "BS" }
    }
}

