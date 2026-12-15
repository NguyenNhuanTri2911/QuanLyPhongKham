package vn.udn.ute.quanlyphongkham.repository

import vn.udn.ute.quanlyphongkham.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


object PatientRepository {

    val fallbackDepartments = mutableListOf(
        ChuyenKhoa(1, "Nội khoa", "", "Khám và điều trị các bệnh lý nội khoa tổng quát, tim mạch, hô hấp, tiêu hóa"),
        ChuyenKhoa(2, "Ngoại khoa", "", "Phẫu thuật và điều trị ngoại khoa, chấn thương"),
        ChuyenKhoa(3, "Nhi khoa", "", "Chăm sóc sức khỏe và điều trị bệnh lý cho trẻ em"),
        ChuyenKhoa(4, "Sản phụ khoa", "", "Khám thai, phụ khoa và chăm sóc sức khỏe phụ nữ"),
        ChuyenKhoa(5, "Da liễu", "", "Khám và điều trị các bệnh về da, dị ứng, tóc, móng"),
        ChuyenKhoa(6, "Mắt", "", "Khám mắt, đo khúc xạ và điều trị bệnh lý nhãn khoa"),
        ChuyenKhoa(7, "Tai Mũi Họng", "", "Điều trị các bệnh viêm xoang, viêm họng, tai, mũi, họng"),
        ChuyenKhoa(8, "Thần kinh", "", "Chuyên khám đau đầu, mất ngủ, rối loạn thần kinh"),
        ChuyenKhoa(9, "Tim mạch", "", "Khám và điều trị tăng huyết áp, mạch vành, suy tim"),
        ChuyenKhoa(10, "Tiêu hóa", "", "Điều trị bệnh lý dạ dày, trào ngược, đại tràng, gan mật"),
        ChuyenKhoa(11, "Cơ Xương Khớp", "", "Điều trị viêm khớp, thoái hóa cột sống, đau vai gáy")
    )

    val fallbackRooms = mutableListOf(
        Phong(1, "Phòng Nội 101", "Tầng 1 - Dãy A", 1, "Nội khoa"),
        Phong(2, "Phòng Nhi 201", "Tầng 2 - Dãy B", 3, "Nhi khoa"),
        Phong(3, "Phòng Ngoại 301", "Tầng 3 - Dãy C", 2, "Ngoại khoa"),
        Phong(4, "Phòng Thần Kinh 102", "Tầng 1 - Dãy B", 8, "Thần kinh"),
        Phong(5, "Phòng Tim Mạch 103", "Tầng 1 - Dãy C", 9, "Tim mạch"),
        Phong(6, "Phòng Tiêu Hóa 202", "Tầng 2 - Dãy A", 10, "Tiêu hóa"),
        Phong(7, "Phòng Sản Phụ 203", "Tầng 2 - Dãy B", 4, "Sản phụ khoa"),
        Phong(8, "Phòng Da Liễu 204", "Tầng 2 - Dãy C", 5, "Da liễu"),
        Phong(9, "Phòng Mắt 302", "Tầng 3 - Dãy A", 6, "Mắt"),
        Phong(10, "Phòng TMH 303", "Tầng 3 - Dãy B", 7, "Tai Mũi Họng"),
        Phong(11, "Phòng Cơ Xương Khớp 104", "Tầng 1 - Dãy A", 11, "Cơ Xương Khớp")
    )

    val fallbackDoctors = mutableListOf(
        BacSi(1, "Trần Văn Nam", 1, "Nội khoa", "ThS.BS", "10 năm kinh nghiệm", 4.9, "", "0988888888", "Chuyên gia Nội tổng quát, tim mạch, huyết áp, cảm sốt", true),
        BacSi(2, "Lê Thị Mai", 3, "Nhi khoa", "TS.BS", "12 năm kinh nghiệm", 5.0, "", "0977777777", "Chuyên gia Nhi khoa, hô hấp, tiêu hóa và dinh dưỡng trẻ em", true),
        BacSi(3, "Nguyễn Hoàng Long", 8, "Thần kinh", "PGS.TS", "20 năm kinh nghiệm", 4.9, "", "0966666661", "Chuyên gia Thần kinh học, đau nửa đầu, mất ngủ, đột quỵ", true),
        BacSi(4, "Lê Minh Tâm", 9, "Tim mạch", "GS.TS", "25 năm kinh nghiệm", 5.0, "", "0966666662", "Can thiệp tim mạch chuyên sâu, tăng huyết áp, rối loạn nhịp tim", true),
        BacSi(5, "Ngô Quang Hải", 10, "Tiêu hóa", "TS.BS", "17 năm kinh nghiệm", 4.8, "", "0966666663", "Nội soi tiêu hóa, đau dạ dày, trào ngược, đại tràng, gan mật", true),
        BacSi(6, "Trương Đình Khôi", 11, "Cơ Xương Khớp", "BS.CKII", "15 năm kinh nghiệm", 4.8, "", "0966666664", "Viêm khớp dạng thấp, thoái hóa đốt sống, đau vai gáy", true),
        BacSi(7, "Phạm Quốc Dũng", 2, "Ngoại khoa", "BS.CKII", "14 năm kinh nghiệm", 4.9, "", "0966666665", "Phẫu thuật tổng quát, chấn thương chỉnh hình, sỏi tiết niệu, ruột thừa", true),
        BacSi(8, "Nguyễn Ngọc Lan", 4, "Sản phụ khoa", "TS.BS", "16 năm kinh nghiệm", 5.0, "", "0966666666", "Chuyên gia Sản phụ khoa, siêu âm thai kỳ, điều trị rối loạn kinh nguyệt", true),
        BacSi(9, "Võ Thảo Vy", 5, "Da liễu", "ThS.BS", "9 năm kinh nghiệm", 4.9, "", "0966666667", "Điều trị viêm da dị ứng, mề đay, mụn trứng cá, nấm da, rụng tóc", true),
        BacSi(10, "Đặng Minh Quân", 6, "Mắt", "BS.CKI", "11 năm kinh nghiệm", 4.8, "", "0966666668", "Khám tật khúc xạ, đau mắt đỏ, viêm kết mạc, đục thủy tinh thể", true),
        BacSi(11, "Hoàng Gia Bảo", 7, "Tai Mũi Họng", "ThS.BS", "13 năm kinh nghiệm", 4.9, "", "0966666669", "Nội soi Tai Mũi Họng, viêm xoang, viêm amidan, ù tai, chảy máu cam", true)
    )

    private fun todayStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun offsetDateStr(days: Int): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }

    val fallbackSchedules = mutableListOf(
        LichTruc(1, 1, "ThS.BS Trần Văn Nam", "Nội khoa", todayStr(), "Sáng", "08:00", "12:00", 15, true, "Đã duyệt", 1, "Phòng Nội 101"),
        LichTruc(2, 2, "TS.BS Lê Thị Mai", "Nhi khoa", todayStr(), "Chiều", "13:30", "17:00", 15, true, "Đã duyệt", 2, "Phòng Nhi 201"),
        LichTruc(3, 3, "PGS.TS Nguyễn Hoàng Long", "Thần kinh", todayStr(), "Sáng", "08:00", "12:00", 15, true, "Đã duyệt", 4, "Phòng Thần Kinh 102"),
        LichTruc(4, 4, "GS.TS Lê Minh Tâm", "Tim mạch", todayStr(), "Chiều", "13:30", "17:00", 15, true, "Đã duyệt", 5, "Phòng Tim Mạch 103"),
        LichTruc(5, 5, "TS.BS Ngô Quang Hải", "Tiêu hóa", todayStr(), "Sáng", "08:00", "12:00", 15, true, "Đã duyệt", 6, "Phòng Tiêu Hóa 202"),
        LichTruc(6, 6, "BS.CKII Trương Đình Khôi", "Cơ Xương Khớp", todayStr(), "Chiều", "13:30", "17:00", 15, true, "Đã duyệt", 11, "Phòng Cơ Xương Khớp 104"),
        LichTruc(7, 7, "BS.CKII Phạm Quốc Dũng", "Ngoại khoa", todayStr(), "Sáng", "08:00", "12:00", 15, true, "Đã duyệt", 3, "Phòng Ngoại 301"),
        LichTruc(8, 8, "TS.BS Nguyễn Ngọc Lan", "Sản phụ khoa", todayStr(), "Chiều", "13:30", "17:00", 15, true, "Đã duyệt", 7, "Phòng Sản Phụ 203"),
        LichTruc(9, 9, "ThS.BS Võ Thảo Vy", "Da liễu", todayStr(), "Sáng", "08:00", "12:00", 15, true, "Đã duyệt", 8, "Phòng Da Liễu 204"),
        LichTruc(10, 10, "BS.CKI Đặng Minh Quân", "Mắt", todayStr(), "Chiều", "13:30", "17:00", 15, true, "Đã duyệt", 9, "Phòng Mắt 302"),
        LichTruc(11, 11, "ThS.BS Hoàng Gia Bảo", "Tai Mũi Họng", todayStr(), "Sáng", "08:00", "12:00", 15, true, "Đã duyệt", 10, "Phòng TMH 303"),
        LichTruc(12, 1, "ThS.BS Trần Văn Nam", "Nội khoa", offsetDateStr(1), "Chiều", "13:30", "17:00", 15, false, "Chờ duyệt", null, "Chưa xếp phòng"),
        LichTruc(13, 2, "TS.BS Lê Thị Mai", "Nhi khoa", offsetDateStr(1), "Sáng", "08:00", "12:00", 15, false, "Chờ duyệt", null, "Chưa xếp phòng")
    )

    val fallbackAppointments = mutableListOf(
        LichHen(
            maLichHen = 1,
            soDienThoaiBn = "0912345678",
            tenBenhNhan = "Nguyễn Văn Bệnh Nhân",
            maBacSi = 1,
            tenBacSi = "BS. Trần Văn Nam",
            hocViBacSi = "ThS.BS",
            tenKhoa = "Nội khoa",
            ngayKham = todayStr(),
            khungGio = "08:30 - 09:00",
            ngayTao = todayStr(),
            maPhong = 1,
            tenPhong = "Phòng Nội 101",
            trieuChung = "Đau đầu nhẹ, mệt mỏi, cần kiểm tra huyết áp",
            trangThai = "Sắp tới"
        ),
        LichHen(
            maLichHen = 2,
            soDienThoaiBn = "0911223344",
            tenBenhNhan = "Trần Thị Thu Hà",
            maBacSi = 1,
            tenBacSi = "BS. Trần Văn Nam",
            hocViBacSi = "ThS.BS",
            tenKhoa = "Nội khoa",
            ngayKham = todayStr(),
            khungGio = "09:00 - 09:30",
            ngayTao = todayStr(),
            maPhong = 1,
            tenPhong = "Phòng Nội 101",
            trieuChung = "Sốt nhẹ 38 độ, ho khan và mệt mỏi 2 ngày nay",
            trangThai = "Đang chờ"
        ),
        LichHen(
            maLichHen = 3,
            soDienThoaiBn = "0935123456",
            tenBenhNhan = "Lê Minh Khang",
            maBacSi = 5,
            tenBacSi = "Ngô Quang Hải",
            hocViBacSi = "TS.BS",
            tenKhoa = "Tiêu hóa",
            ngayKham = todayStr(),
            khungGio = "09:30 - 10:00",
            ngayTao = offsetDateStr(-1),
            maPhong = 6,
            tenPhong = "Phòng Tiêu Hóa 202",
            trieuChung = "Đau rát vùng thượng vị, ợ chua sau ăn tối",
            trangThai = "Sắp tới"
        ),
        LichHen(
            maLichHen = 4,
            soDienThoaiBn = "0905234567",
            tenBenhNhan = "Phạm Hoàng Anh Thư",
            maBacSi = 9,
            tenBacSi = "Võ Thảo Vy",
            hocViBacSi = "ThS.BS",
            tenKhoa = "Da liễu",
            ngayKham = todayStr(),
            khungGio = "10:00 - 10:30",
            ngayTao = offsetDateStr(-1),
            maPhong = 8,
            tenPhong = "Phòng Da Liễu 204",
            trieuChung = "Nổi mẩn đỏ và ngứa vùng cánh tay sau khi ăn hải sản",
            trangThai = "Sắp tới"
        ),
        LichHen(
            maLichHen = 5,
            soDienThoaiBn = "0987654321",
            tenBenhNhan = "Võ Quốc Hưng",
            maBacSi = 4,
            tenBacSi = "Lê Minh Tâm",
            hocViBacSi = "GS.TS",
            tenKhoa = "Tim mạch",
            ngayKham = offsetDateStr(-2),
            khungGio = "14:00 - 14:30",
            ngayTao = offsetDateStr(-3),
            maPhong = 5,
            tenPhong = "Phòng Tim Mạch 103",
            trieuChung = "Tức ngực nhẹ, huyết áp đo tại nhà 150/95 mmHg",
            trangThai = "Đã khám"
        ),
        LichHen(
            maLichHen = 6,
            soDienThoaiBn = "0978112233",
            tenBenhNhan = "Đỗ Ngọc Bích",
            maBacSi = 2,
            tenBacSi = "BS. Lê Thị Mai",
            hocViBacSi = "TS.BS",
            tenKhoa = "Nhi khoa",
            ngayKham = todayStr(),
            khungGio = "14:30 - 15:00",
            ngayTao = todayStr(),
            maPhong = 2,
            tenPhong = "Phòng Nhi 201",
            trieuChung = "Bé sốt 38.5 độ, quấy khóc, biếng ăn",
            trangThai = "Sắp tới",
            tenNguoiKham = "Bé Đỗ Gia Hân",
            tuoiNguoiKham = 5
        ),
        LichHen(
            maLichHen = 7,
            soDienThoaiBn = "0932445566",
            tenBenhNhan = "Huỳnh Tấn Phát",
            maBacSi = 11,
            tenBacSi = "Hoàng Gia Bảo",
            hocViBacSi = "ThS.BS",
            tenKhoa = "Tai Mũi Họng",
            ngayKham = offsetDateStr(-1),
            khungGio = "10:30 - 11:00",
            ngayTao = offsetDateStr(-2),
            maPhong = 10,
            tenPhong = "Phòng TMH 303",
            trieuChung = "Đau họng, nghẹt mũi kéo dài 5 ngày",
            trangThai = "Đã khám"
        ),
        LichHen(
            maLichHen = 8,
            soDienThoaiBn = "0945778899",
            tenBenhNhan = "Bùi Thị Mỹ Linh",
            maBacSi = 6,
            tenBacSi = "Trương Đình Khôi",
            hocViBacSi = "BS.CKII",
            tenKhoa = "Cơ Xương Khớp",
            ngayKham = offsetDateStr(-3),
            khungGio = "15:00 - 15:30",
            ngayTao = offsetDateStr(-4),
            maPhong = 11,
            tenPhong = "Phòng Cơ Xương Khớp 104",
            trieuChung = "Đau mỏi khớp gối và cổ vai gáy vào buổi sáng",
            trangThai = "Đã khám"
        ),
        LichHen(
            maLichHen = 9,
            soDienThoaiBn = "0912345678",
            tenBenhNhan = "Nguyễn Văn Bệnh Nhân",
            maBacSi = 3,
            tenBacSi = "Nguyễn Hoàng Long",
            hocViBacSi = "PGS.TS",
            tenKhoa = "Thần kinh",
            ngayKham = offsetDateStr(-5),
            khungGio = "08:00 - 08:30",
            ngayTao = offsetDateStr(-6),
            maPhong = 4,
            tenPhong = "Phòng Thần Kinh 102",
            trieuChung = "Khó ngủ, đau nửa đầu do căng thẳng công việc",
            trangThai = "Đã khám"
        ),
        LichHen(
            maLichHen = 10,
            soDienThoaiBn = "0911223344",
            tenBenhNhan = "Trần Thị Thu Hà",
            maBacSi = 10,
            tenBacSi = "Đặng Minh Quân",
            hocViBacSi = "BS.CKI",
            tenKhoa = "Mắt",
            ngayKham = offsetDateStr(-4),
            khungGio = "15:30 - 16:00",
            ngayTao = offsetDateStr(-5),
            maPhong = 9,
            tenPhong = "Phòng Mắt 302",
            trieuChung = "Mỏi mắt khi nhìn màn hình máy tính lâu",
            trangThai = "Đã hủy",
            lyDoHuy = "Bận công tác đột xuất"
        )
    )

    val fallbackPrescriptions = mutableListOf(
        DonThuoc(
            maDonThuoc = 1,
            maBacSi = 1,
            tenBacSi = "BS. Trần Văn Nam",
            tenKhoa = "Nội khoa",
            soDienThoaiBn = "0912345678",
            tenBenhNhan = "Nguyễn Văn Bệnh Nhân",
            ngayKe = todayStr(),
            trieuChung = "Đau đầu nhẹ, mệt mỏi, sốt 38 độ",
            chanDoan = "Cảm cúm mùa / Viêm hô hấp trên",
            ghiChu = "Uống thuốc sau ăn no, nghỉ ngơi và uống đủ 2 lít nước/ngày",
            danhSachThuoc = listOf(
                ChiTietDonThuoc(1, 1, "Paracetamol 500mg", "1 viên/lần", "Uống sáng - tối sau ăn khi sốt > 38.5 độ", "Viên nén", 10),
                ChiTietDonThuoc(2, 1, "Vitamin C 500mg", "1 viên/lần", "Uống buổi sáng sau ăn", "Viên sủi", 10)
            )
        ),
        DonThuoc(
            maDonThuoc = 2,
            maBacSi = 4,
            tenBacSi = "GS.TS Lê Minh Tâm",
            tenKhoa = "Tim mạch",
            soDienThoaiBn = "0987654321",
            tenBenhNhan = "Võ Quốc Hưng",
            ngayKe = offsetDateStr(-2),
            trieuChung = "Tức ngực nhẹ, huyết áp 150/95 mmHg",
            chanDoan = "Tăng huyết áp độ 1",
            ghiChu = "Ăn nhạt, hạn chế rượu bia, tái khám sau 14 ngày để kiểm tra lại huyết áp",
            danhSachThuoc = listOf(
                ChiTietDonThuoc(3, 2, "Amlodipine 5mg", "1 viên/lần", "Uống buổi sáng sau ăn", "Viên nén", 14),
                ChiTietDonThuoc(4, 2, "Atorvastatin 10mg", "1 viên/lần", "Uống buổi tối trước khi ngủ", "Viên nén", 14)
            )
        ),
        DonThuoc(
            maDonThuoc = 3,
            maBacSi = 11,
            tenBacSi = "ThS.BS Hoàng Gia Bảo",
            tenKhoa = "Tai Mũi Họng",
            soDienThoaiBn = "0932445566",
            tenBenhNhan = "Huỳnh Tấn Phát",
            ngayKe = offsetDateStr(-1),
            trieuChung = "Đau họng, nghẹt mũi kéo dài 5 ngày",
            chanDoan = "Viêm họng cấp & Viêm mũi xoang",
            ghiChu = "Súc họng nước muối sinh lý sáng tối, tránh nước đá",
            danhSachThuoc = listOf(
                ChiTietDonThuoc(5, 3, "Amoxicillin 500mg", "1 viên/lần", "Uống sáng - chiều sau ăn 30 phút", "Viên nang", 14),
                ChiTietDonThuoc(6, 3, "Loratadin 10mg", "1 viên/lần", "Uống buổi tối trước khi ngủ", "Viên nén", 7)
            )
        ),
        DonThuoc(
            maDonThuoc = 4,
            maBacSi = 6,
            tenBacSi = "BS.CKII Trương Đình Khôi",
            tenKhoa = "Cơ Xương Khớp",
            soDienThoaiBn = "0945778899",
            tenBenhNhan = "Bùi Thị Mỹ Linh",
            ngayKe = offsetDateStr(-3),
            trieuChung = "Đau mỏi khớp gối và cổ vai gáy",
            chanDoan = "Thoái hóa khớp gối giai đoạn sớm",
            ghiChu = "Chườm ấm vùng khớp gối, tránh leo cầu thang nhiều",
            danhSachThuoc = listOf(
                ChiTietDonThuoc(7, 4, "Glucosamine 1500mg", "1 viên/lần", "Uống buổi sáng trong hoặc sau bữa ăn", "Viên nén", 30),
                ChiTietDonThuoc(8, 4, "Vitamin B1-B6-B12", "1 viên/lần", "Uống sáng - trưa sau ăn", "Viên nén", 20)
            )
        ),
        DonThuoc(
            maDonThuoc = 5,
            maBacSi = 3,
            tenBacSi = "PGS.TS Nguyễn Hoàng Long",
            tenKhoa = "Thần kinh",
            soDienThoaiBn = "0912345678",
            tenBenhNhan = "Nguyễn Văn Bệnh Nhân",
            ngayKe = offsetDateStr(-5),
            trieuChung = "Khó ngủ, đau nửa đầu do căng thẳng",
            chanDoan = "Rối loạn giấc ngủ / Đau đầu căng cơ",
            ghiChu = "Ngủ trước 23h, hạn chế cà phê buổi tối",
            danhSachThuoc = listOf(
                ChiTietDonThuoc(9, 5, "Magne B6", "1 viên/lần", "Uống sáng - tối sau ăn", "Viên nén", 20)
            )
        )
    )

    val fallbackReminders = mutableListOf(
        NhacThuoc("REM_001", "0912345678", "Paracetamol 500mg", "08:00", "DAILY", "1,2,3,4,5,6,7", true),
        NhacThuoc("REM_002", "0912345678", "Paracetamol 500mg", "20:00", "DAILY", "1,2,3,4,5,6,7", true),
        NhacThuoc("REM_003", "0987654321", "Amlodipine 5mg", "07:00", "DAILY", "1,2,3,4,5,6,7", true),
        NhacThuoc("REM_004", "0987654321", "Atorvastatin 10mg", "21:00", "DAILY", "1,2,3,4,5,6,7", true),
        NhacThuoc("REM_005", "0932445566", "Amoxicillin 500mg", "08:00", "DAILY", "1,2,3,4,5,6,7", true),
        NhacThuoc("REM_006", "0945778899", "Glucosamine 1500mg", "07:30", "DAILY", "1,2,3,4,5,6,7", true)
    )

    val fallbackNotifications = mutableListOf(
        ThongBao(1, "0912345678", "Đặt lịch khám thành công", "Bạn đã đặt lịch khám với BS. Trần Văn Nam lúc 08:30 - 09:00 hôm nay tại Phòng Nội 101.", "BOOKING", todayStr(), false),
        ThongBao(2, "0912345678", "Bác sĩ đã kê đơn thuốc mới", "Đơn thuốc #1 (Cảm cúm mùa / Viêm hô hấp trên) đã sẵn sàng. Hãy đặt giờ nhắc uống thuốc.", "PRESCRIPTION", todayStr(), false),
        ThongBao(3, "0911223344", "Nhắc lịch khám hôm nay", "Bạn có lịch hẹn lúc 09:00 - 09:30 với ThS.BS Trần Văn Nam tại Phòng Nội 101.", "BOOKING", todayStr(), false),
        ThongBao(4, "0987654321", "Đơn thuốc Tim mạch #2", "GS.TS Lê Minh Tâm đã kê đơn Amlodipine 5mg & Atorvastatin 10mg. Hãy theo dõi huyết áp hằng ngày.", "PRESCRIPTION", offsetDateStr(-2), false),
        ThongBao(5, "0935123456", "Đặt lịch khám thành công", "Bạn có lịch khám Tiêu hóa lúc 09:30 - 10:00 hôm nay tại Phòng Tiêu Hóa 202.", "BOOKING", todayStr(), false)
    )

    // ... Các hàm truy vấn & đặt lịch (dòng 350–858) nằm ở file PatientRepository.kt đầy đủ
}