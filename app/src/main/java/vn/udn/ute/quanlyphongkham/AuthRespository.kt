package vn.udn.ute.quanlyphongkham.repository

import vn.udn.ute.quanlyphongkham.model.NguoiDung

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

    // ... Các hàm xử lý nghiệp vụ Auth (dòng 45–227) nằm ở file AuthRepository.kt đầy đủ
}