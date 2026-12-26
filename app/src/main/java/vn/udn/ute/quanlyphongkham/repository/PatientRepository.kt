package vn.udn.ute.quanlyphongkham.repository

import vn.udn.ute.quanlyphongkham.database.SqlServerManager
import vn.udn.ute.quanlyphongkham.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Repository phục vụ toàn bộ chức năng của Phân hệ Bệnh nhân trên SQL Server:
 * - Chuyên khoa (dbo.ChuyenKhoa), Bác sĩ (dbo.BacSi), Phòng khám (dbo.Phong)
 * - Lịch trực (dbo.LichTruc) & Đặt lịch / Hủy lịch hẹn (dbo.LichHen)
 * - Đơn thuốc (dbo.DonThuoc, dbo.ChiTietDonThuoc) & Hẹn giờ nhắc thuốc (dbo.NhacThuoc)
 * - Hồ sơ bệnh nhân (dbo.NguoiDung) & Thông báo (dbo.ThongBao)
 */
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

    fun getAllDepartments(): List<ChuyenKhoa> {
        val sql = "SELECT * FROM dbo.ChuyenKhoa ORDER BY ma_khoa ASC"
        val list = SqlServerManager.executeQuery(sql) { rs ->
            ChuyenKhoa(
                maKhoa = rs.getInt("ma_khoa"),
                tenKhoa = rs.getString("ten_khoa") ?: "",
                anhIconUrl = rs.getString("anh_icon_url"),
                moTa = rs.getString("mo_ta") ?: ""
            )
        }
        return list.ifEmpty { fallbackDepartments }
    }

    fun getAllDoctors(): List<BacSi> {
        val sql = """
            SELECT b.*, ck.ten_khoa 
            FROM dbo.BacSi b 
            LEFT JOIN dbo.ChuyenKhoa ck ON b.ma_khoa = ck.ma_khoa
            ORDER BY b.danh_gia DESC
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql) { rs ->
            BacSi(
                maBacSi = rs.getInt("ma_bac_si"),
                hoTen = rs.getString("ho_ten") ?: "",
                maKhoa = rs.getInt("ma_khoa"),
                tenKhoa = rs.getString("ten_khoa") ?: "Nội khoa",
                hocVi = rs.getString("hoc_vi") ?: "BS",
                kinhNghiem = rs.getString("kinh_nghiem") ?: "5 năm kinh nghiệm",
                danhGia = rs.getDouble("danh_gia"),
                anhChanDungUrl = rs.getString("anh_chan_dung_url"),
                soDienThoai = rs.getString("so_dien_thoai") ?: "",
                chiTietChuyenMon = rs.getString("chi_tiet_chuyen_mon") ?: "",
                trangThaiHoatDong = try { rs.getBoolean("trang_thai_hoat_dong") } catch (_: Exception) { true }
            )
        }
        return list.ifEmpty { fallbackDoctors }
    }

    fun getDoctorsByDepartment(deptName: String): List<BacSi> {
        val all = getAllDoctors().filter { it.trangThaiHoatDong }
        val clean = deptName.replace("Khoa ", "", ignoreCase = true).trim()
        if (clean.isBlank() || clean.equals("Tất cả", ignoreCase = true)) return all
        val normDept = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(clean)
        return all.filter {
            val normDocDept = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(it.tenKhoa)
            normDocDept == normDept ||
                normDocDept.contains(normDept) ||
                normDept.contains(normDocDept)
        }
    }

    fun getDoctorById(doctorId: Int): BacSi? {
        return getAllDoctors().find { it.maBacSi == doctorId }
    }

    fun getApprovedSchedulesByDoctor(doctorId: Int): List<LichTruc> {
        val sql = """
            SELECT lt.*, b.ho_ten, p.ten_phong 
            FROM dbo.LichTruc lt
            LEFT JOIN dbo.BacSi b ON lt.ma_bac_si = b.ma_bac_si
            LEFT JOIN dbo.Phong p ON lt.ma_phong = p.ma_phong
            WHERE lt.ma_bac_si = ? AND lt.trang_thai = 1
            ORDER BY lt.ngay_truc ASC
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
                trangThaiDuyet = rs.getString("trang_thai_duyet") ?: "Đã duyệt",
                maPhong = rs.getInt("ma_phong").takeIf { !rs.wasNull() },
                tenPhong = rs.getString("ten_phong") ?: "Phòng khám 101"
            )
        }
        if (list.isNotEmpty()) return list
        val fb = fallbackSchedules.filter { it.maBacSi == doctorId && it.trangThai }
        return fb.ifEmpty {
            listOf(
                LichTruc(99, doctorId, "", "", todayStr(), "Sáng", "08:00", "12:00", 15, true, "Đã duyệt", 1, "Phòng Nội 101")
            )
        }
    }

    fun getDoctorsAvailableOnDate(dateStr: String, deptName: String = ""): List<BacSi> {
        val sql = """
            SELECT DISTINCT lt.ma_bac_si 
            FROM dbo.LichTruc lt 
            WHERE lt.ngay_truc = ? AND lt.trang_thai = 1
        """.trimIndent()
        val ids = SqlServerManager.executeQuery(sql, listOf(dateStr)) { rs ->
            rs.getInt("ma_bac_si")
        }
        val allDocs = if (deptName.isBlank() || deptName == "Tất cả") getAllDoctors() else getDoctorsByDepartment(deptName)
        if (ids.isNotEmpty()) {
            return allDocs.filter { it.maBacSi in ids }
        }
        return allDocs
    }

    /**
     * Lấy danh sách các khung giờ 30 phút đã có người đặt của bác sĩ trong ngày để khóa nút (isEnabled = false).
     */
    fun getBookedTimeSlots(doctorId: Int, dateStr: String): List<String> {
        val sql = """
            SELECT khung_gio FROM dbo.LichHen 
            WHERE ma_bac_si = ? AND ngay_kham = ? AND trang_thai <> N'Đã hủy'
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql, listOf(doctorId, dateStr)) { rs ->
            rs.getString("khung_gio") ?: ""
        }
        if (list.isNotEmpty()) return list
        return fallbackAppointments
            .filter { it.maBacSi == doctorId && it.ngayKham == dateStr && it.trangThai != "Đã hủy" }
            .map { it.khungGio }
    }

    /**
     * Đặt lịch khám mới vào bảng dbo.LichHen và tạo thông báo vào bảng dbo.ThongBao.
     */
    fun createAppointment(
        patientPhone: String,
        doctorId: Int,
        dateStr: String,
        timeSlot: String,
        roomId: Int?,
        symptoms: String,
        relativeName: String?,
        relativeAge: Int?
    ): Boolean {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val sql = """
            INSERT INTO dbo.LichHen 
            (so_dien_thoai_bn, ma_bac_si, ngay_kham, khung_gio, ngay_tao, ma_phong, trieu_chung, trang_thai, ten_nguoi_kham, tuoi_nguoi_kham)
            VALUES (?, ?, ?, ?, ?, ?, ?, N'Sắp tới', ?, ?)
        """.trimIndent()
        val affected = SqlServerManager.executeUpdate(
            sql,
            listOf(patientPhone, doctorId, dateStr, timeSlot, now, roomId ?: 1, symptoms, relativeName, relativeAge)
        )

        val doc = getDoctorById(doctorId)
        val notifTitle = "Đặt lịch khám thành công"
        val notifBody = "Lịch khám với ${doc?.hoTen ?: "Bác sĩ"} vào khung giờ $timeSlot ngày $dateStr đã được ghi nhận."
        createNotification(patientPhone, notifTitle, notifBody, "BOOKING")

        if (affected > 0) return true

        if (!SqlServerManager.isConnected()) {
            fallbackAppointments.add(
                0,
                LichHen(
                    maLichHen = fallbackAppointments.size + 1,
                    soDienThoaiBn = patientPhone,
                    tenBenhNhan = AuthRepository.getUserByPhone(patientPhone)?.hoTen ?: "Bệnh nhân",
                    maBacSi = doctorId,
                    tenBacSi = doc?.hoTen ?: "Bác sĩ",
                    hocViBacSi = doc?.hocVi ?: "BS",
                    tenKhoa = doc?.tenKhoa ?: "Nội khoa",
                    ngayKham = dateStr,
                    khungGio = timeSlot,
                    ngayTao = now,
                    maPhong = roomId ?: 1,
                    tenPhong = "Phòng khám ${roomId ?: 101}",
                    trieuChung = symptoms,
                    trangThai = "Sắp tới",
                    tenNguoiKham = relativeName,
                    tuoiNguoiKham = relativeAge
                )
            )
            return true
        }
        return false
    }

    /**
     * Lấy danh sách lịch hẹn của bệnh nhân.
     */
    fun getAppointmentsByPatient(patientPhone: String): List<LichHen> {
        val sql = """
            SELECT lh.*, b.ho_ten AS ten_bs, b.hoc_vi, ck.ten_khoa, p.ten_phong, nd.ho_ten AS ten_bn
            FROM dbo.LichHen lh
            LEFT JOIN dbo.BacSi b ON lh.ma_bac_si = b.ma_bac_si
            LEFT JOIN dbo.ChuyenKhoa ck ON b.ma_khoa = ck.ma_khoa
            LEFT JOIN dbo.Phong p ON lh.ma_phong = p.ma_phong
            LEFT JOIN dbo.NguoiDung nd ON lh.so_dien_thoai_bn = nd.so_dien_thoai
            WHERE lh.so_dien_thoai_bn = ?
            ORDER BY lh.ma_lich_hen DESC
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql, listOf(patientPhone)) { rs ->
            LichHen(
                maLichHen = rs.getInt("ma_lich_hen"),
                soDienThoaiBn = rs.getString("so_dien_thoai_bn") ?: "",
                tenBenhNhan = rs.getString("ten_bn") ?: "",
                maBacSi = rs.getInt("ma_bac_si"),
                tenBacSi = rs.getString("ten_bs") ?: "Bác sĩ",
                hocViBacSi = rs.getString("hoc_vi") ?: "",
                tenKhoa = rs.getString("ten_khoa") ?: "Nội khoa",
                ngayKham = rs.getString("ngay_kham") ?: "",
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
        return list.ifEmpty { fallbackAppointments.filter { it.soDienThoaiBn == patientPhone } }
    }

    /**
     * Đổi ngày và khung giờ khám (Reschedule) cho lịch hẹn sắp tới.
     */
    fun rescheduleAppointment(appointmentId: Int, newDate: String, newTimeSlot: String, newRoomName: String? = null): Boolean {
        val sql = "UPDATE dbo.LichHen SET ngay_kham = ?, khung_gio = ?, trang_thai = N'Sắp tới' WHERE ma_lich_hen = ?"
        val affected = SqlServerManager.executeUpdate(sql, listOf(newDate, newTimeSlot, appointmentId))
        val idx = fallbackAppointments.indexOfFirst { it.maLichHen == appointmentId }
        if (idx >= 0) {
            val old = fallbackAppointments[idx]
            fallbackAppointments[idx] = old.copy(
                ngayKham = newDate,
                khungGio = newTimeSlot,
                tenPhong = newRoomName ?: old.tenPhong,
                trangThai = "Sắp tới"
            )
            createNotification(
                old.soDienThoaiBn,
                "Đã đổi lịch hẹn khám #${old.maLichHen}",
                "Lịch khám với ${old.tenBacSi} đã được chuyển sang $newTimeSlot ngày $newDate.",
                "BOOKING"
            )
            return true
        }
        return affected > 0
    }

    /**
     * Hủy lịch hẹn của bệnh nhân.
     */
    fun cancelAppointment(appointmentId: Int, reason: String): Boolean {
        val sql = "UPDATE dbo.LichHen SET trang_thai = N'Đã hủy', ly_do_huy = ? WHERE ma_lich_hen = ?"
        val affected = SqlServerManager.executeUpdate(sql, listOf(reason, appointmentId))
        if (affected > 0) return true

        val idx = fallbackAppointments.indexOfFirst { it.maLichHen == appointmentId }
        if (idx >= 0) {
            fallbackAppointments[idx] = fallbackAppointments[idx].copy(trangThai = "Đã hủy", lyDoHuy = reason)
            return true
        }
        return false
    }

    /**
     * Tìm lịch hẹn theo tên bệnh nhân (hoặc người khám hộ) hay tên bác sĩ (hỗ trợ không dấu).
     */
    fun searchAppointmentsByPatientOrDoctor(
        appointments: List<LichHen>,
        keyword: String
    ): List<LichHen> {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return appointments

        val normQuery = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(trimmed)
        return appointments.filter { appt ->
            val patientName = appt.tenNguoiKham?.takeIf { it.isNotBlank() } ?: appt.tenBenhNhan
            val normPatient = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(patientName)
            val normDoctor = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(appt.tenBacSi)
            val fullDoctor = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(
                vn.udn.ute.quanlyphongkham.util.DoctorFormatter.formatName(appt.hocViBacSi, appt.tenBacSi)
            )
            normPatient.contains(normQuery) ||
                normDoctor.contains(normQuery) ||
                fullDoctor.contains(normQuery)
        }
    }

    /**
     * Lấy danh sách đơn thuốc và chi tiết thuốc của bệnh nhân từ dbo.DonThuoc & dbo.ChiTietDonThuoc.
     */
    fun getPrescriptionsByPatient(patientPhone: String): List<DonThuoc> {
        val sql = """
            SELECT dt.*, b.ho_ten AS ten_bs, ck.ten_khoa, nd.ho_ten AS ten_bn
            FROM dbo.DonThuoc dt
            LEFT JOIN dbo.BacSi b ON dt.ma_bac_si = b.ma_bac_si
            LEFT JOIN dbo.ChuyenKhoa ck ON b.ma_khoa = ck.ma_khoa
            LEFT JOIN dbo.NguoiDung nd ON dt.so_dien_thoai_bn = nd.so_dien_thoai
            WHERE dt.so_dien_thoai_bn = ?
            ORDER BY dt.ma_don_thuoc DESC
        """.trimIndent()
        val prescriptions = SqlServerManager.executeQuery(sql, listOf(patientPhone)) { rs ->
            val maDon = rs.getInt("ma_don_thuoc")
            DonThuoc(
                maDonThuoc = maDon,
                maBacSi = rs.getInt("ma_bac_si"),
                tenBacSi = rs.getString("ten_bs") ?: "BS. Trần Văn Nam",
                tenKhoa = rs.getString("ten_khoa") ?: "Nội khoa",
                soDienThoaiBn = rs.getString("so_dien_thoai_bn") ?: "",
                tenBenhNhan = rs.getString("ten_bn") ?: "",
                ngayKe = rs.getString("ngay_ke") ?: todayStr(),
                trieuChung = rs.getString("trieu_chung") ?: "",
                chanDoan = rs.getString("chan_doan") ?: "",
                ghiChu = rs.getString("ghi_chu") ?: ""
            )
        }
        if (prescriptions.isNotEmpty()) {
            return prescriptions.map { dt ->
                val details = getPrescriptionDetails(dt.maDonThuoc)
                dt.copy(danhSachThuoc = details)
            }
        }
        return fallbackPrescriptions.filter { it.soDienThoaiBn == patientPhone }
    }

    fun getPrescriptionById(prescriptionId: Int): DonThuoc? {
        val sql = """
            SELECT dt.*, b.ho_ten AS ten_bs, ck.ten_khoa, nd.ho_ten AS ten_bn
            FROM dbo.DonThuoc dt
            LEFT JOIN dbo.BacSi b ON dt.ma_bac_si = b.ma_bac_si
            LEFT JOIN dbo.ChuyenKhoa ck ON b.ma_khoa = ck.ma_khoa
            LEFT JOIN dbo.NguoiDung nd ON dt.so_dien_thoai_bn = nd.so_dien_thoai
            WHERE dt.ma_don_thuoc = ?
        """.trimIndent()
        val list = SqlServerManager.executeQuery(sql, listOf(prescriptionId)) { rs ->
            DonThuoc(
                maDonThuoc = rs.getInt("ma_don_thuoc"),
                maBacSi = rs.getInt("ma_bac_si"),
                tenBacSi = rs.getString("ten_bs") ?: "BS. Trần Văn Nam",
                tenKhoa = rs.getString("ten_khoa") ?: "Nội khoa",
                soDienThoaiBn = rs.getString("so_dien_thoai_bn") ?: "",
                tenBenhNhan = rs.getString("ten_bn") ?: "",
                ngayKe = rs.getString("ngay_ke") ?: todayStr(),
                trieuChung = rs.getString("trieu_chung") ?: "",
                chanDoan = rs.getString("chan_doan") ?: "",
                ghiChu = rs.getString("ghi_chu") ?: ""
            )
        }
        if (list.isNotEmpty()) {
            val dt = list.first()
            return dt.copy(danhSachThuoc = getPrescriptionDetails(dt.maDonThuoc))
        }
        return fallbackPrescriptions.find { it.maDonThuoc == prescriptionId }
    }

    fun getPrescriptionDetails(prescriptionId: Int): List<ChiTietDonThuoc> {
        val sql = "SELECT * FROM dbo.ChiTietDonThuoc WHERE ma_don_thuoc = ?"
        val list = SqlServerManager.executeQuery(sql, listOf(prescriptionId)) { rs ->
            ChiTietDonThuoc(
                maChiTiet = rs.getInt("ma_chi_tiet"),
                maDonThuoc = rs.getInt("ma_don_thuoc"),
                tenThuoc = rs.getString("ten_thuoc") ?: "",
                lieuLuong = rs.getString("lieu_luong") ?: "",
                cachDung = rs.getString("cach_dung") ?: "",
                loaiThuoc = rs.getString("loai_thuoc") ?: "Viên nén",
                soLuong = rs.getInt("so_luong")
            )
        }
        return list.ifEmpty {
            fallbackPrescriptions.find { it.maDonThuoc == prescriptionId }?.danhSachThuoc ?: emptyList()
        }
    }

    /**
     * Lấy danh sách giờ nhắc uống thuốc từ bảng dbo.NhacThuoc trên SQL Server.
     */
    fun getRemindersByPatient(patientPhone: String): List<NhacThuoc> {
        val sql = "SELECT * FROM dbo.NhacThuoc WHERE so_dien_thoai_bn = ?"
        val list = SqlServerManager.executeQuery(sql, listOf(patientPhone)) { rs ->
            NhacThuoc(
                maNhacThuoc = rs.getString("ma_nhac_thuoc") ?: "",
                soDienThoaiBn = rs.getString("so_dien_thoai_bn") ?: "",
                maThuoc = rs.getString("ma_thuoc") ?: "",
                gioNhac = rs.getString("gio_nhac") ?: "08:00",
                kieuLap = rs.getString("kieu_lap") ?: "DAILY",
                ngayChon = rs.getString("ngay_chon") ?: "1,2,3,4,5,6,7",
                dangBat = rs.getBoolean("dang_bat")
            )
        }
        return list.ifEmpty { fallbackReminders.filter { it.soDienThoaiBn == patientPhone } }
    }

    /**
     * Thêm lịch hẹn giờ nhắc uống thuốc vào bảng dbo.NhacThuoc trên SQL Server và trả về mã nhắc thuốc.
     */
    fun addMedicationReminder(patientPhone: String, medicineName: String, timeStr: String, repeatType: String = "DAILY"): String {
        val id = "REM_" + UUID.randomUUID().toString().take(8)
        val sql = """
            INSERT INTO dbo.NhacThuoc (ma_nhac_thuoc, so_dien_thoai_bn, ma_thuoc, gio_nhac, kieu_lap, ngay_chon, dang_bat)
            VALUES (?, ?, ?, ?, ?, '1,2,3,4,5,6,7', 1)
        """.trimIndent()
        val affected = SqlServerManager.executeUpdate(sql, listOf(id, patientPhone, medicineName, timeStr, repeatType))
        if (affected == 0) {
            fallbackReminders.add(0, NhacThuoc(id, patientPhone, medicineName, timeStr, repeatType, "1,2,3,4,5,6,7", true))
        }
        return id
    }

    fun toggleMedicationReminder(reminderId: String, enabled: Boolean): Boolean {
        val sql = "UPDATE dbo.NhacThuoc SET dang_bat = ? WHERE ma_nhac_thuoc = ?"
        SqlServerManager.executeUpdate(sql, listOf(if (enabled) 1 else 0, reminderId))
        val idx = fallbackReminders.indexOfFirst { it.maNhacThuoc == reminderId }
        if (idx >= 0) {
            fallbackReminders[idx] = fallbackReminders[idx].copy(dangBat = enabled)
        }
        return true
    }

    fun deleteMedicationReminder(reminderId: String): Boolean {
        val sql = "DELETE FROM dbo.NhacThuoc WHERE ma_nhac_thuoc = ?"
        val affected = SqlServerManager.executeUpdate(sql, listOf(reminderId))
        fallbackReminders.removeAll { it.maNhacThuoc == reminderId }
        return affected > 0 || true
    }

    /**
     * Cập nhật hồ sơ bệnh nhân và chỉ số sức khỏe trên bảng dbo.NguoiDung.
     */
    fun updatePatientProfile(
        phone: String,
        fullName: String,
        dob: String,
        gender: String,
        address: String,
        email: String,
        bloodType: String,
        height: String,
        weight: String,
        hideSensitive: Boolean
    ): Boolean {
        val sql = """
            UPDATE dbo.NguoiDung 
            SET ho_ten = ?, ngay_sinh = ?, gioi_tinh = ?, dia_chi = ?, email = ?, 
                nhom_mau = ?, chieu_cao = ?, can_nang = ?, an_thong_tin = ?
            WHERE so_dien_thoai = ?
        """.trimIndent()
        val affected = SqlServerManager.executeUpdate(
            sql,
            listOf(fullName, dob, gender, address, email, bloodType, height, weight, if (hideSensitive) 1 else 0, phone)
        )
        val idx = AuthRepository.fallbackUsers.indexOfFirst { it.soDienThoai == phone }
        if (idx >= 0) {
            AuthRepository.fallbackUsers[idx] = AuthRepository.fallbackUsers[idx].copy(
                hoTen = fullName,
                ngaySinh = dob,
                gioiTinh = gender,
                diaChi = address,
                email = email,
                nhomMau = bloodType,
                chieuCao = height,
                canNang = weight,
                anThongTin = hideSensitive
            )
        }
        return affected > 0 || idx >= 0
    }

    /**
     * Đánh giá sao cho bác sĩ sau khi khám.
     */
    fun rateDoctor(doctorId: Int, stars: Double): Boolean {
        val doc = getDoctorById(doctorId)
        val newRating = if (doc != null) {
            Math.round(((doc.danhGia + stars) / 2.0) * 10.0) / 10.0
        } else {
            stars
        }
        val sql = "UPDATE dbo.BacSi SET danh_gia = ? WHERE ma_bac_si = ?"
        val affected = SqlServerManager.executeUpdate(sql, listOf(newRating, doctorId))
        val idx = fallbackDoctors.indexOfFirst { it.maBacSi == doctorId }
        if (idx >= 0) {
            fallbackDoctors[idx] = fallbackDoctors[idx].copy(danhGia = newRating)
        }
        return affected > 0 || idx >= 0
    }

    /**
     * Quản lý Thông báo (dbo.ThongBao).
     */
    fun getNotifications(userId: String): List<ThongBao> {
        val sql = "SELECT * FROM dbo.ThongBao WHERE nguoi_nhan_id = ? ORDER BY ma_thong_bao DESC"
        val list = SqlServerManager.executeQuery(sql, listOf(userId)) { rs ->
            ThongBao(
                maThongBao = rs.getInt("ma_thong_bao"),
                nguoiNhanId = rs.getString("nguoi_nhan_id") ?: "",
                tieuDe = rs.getString("tieu_de") ?: "",
                noiDung = rs.getString("noi_dung") ?: "",
                loaiThongBao = rs.getString("loai_thong_bao") ?: "SYSTEM",
                ngayTao = rs.getString("ngay_tao") ?: "",
                daDoc = rs.getBoolean("da_doc")
            )
        }
        return list.ifEmpty { fallbackNotifications.filter { it.nguoiNhanId == userId || userId.isBlank() } }
    }

    fun createNotification(receiverId: String, title: String, content: String, type: String = "SYSTEM") {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val sql = """
            INSERT INTO dbo.ThongBao (nguoi_nhan_id, tieu_de, noi_dung, loai_thong_bao, ngay_tao, da_doc)
            VALUES (?, ?, ?, ?, ?, 0)
        """.trimIndent()
        val affected = SqlServerManager.executeUpdate(sql, listOf(receiverId, title, content, type, now))
        if (affected == 0) {
            fallbackNotifications.add(
                0,
                ThongBao(fallbackNotifications.size + 1, receiverId, title, content, type, now, false)
            )
        }
    }

    fun markAllNotificationsRead(userId: String) {
        SqlServerManager.executeUpdate("UPDATE dbo.ThongBao SET da_doc = 1 WHERE nguoi_nhan_id = ?", listOf(userId))
        fallbackNotifications.replaceAll { if (it.nguoiNhanId == userId || userId.isBlank()) it.copy(daDoc = true) else it }
    }

    fun markNotificationRead(notificationId: Int) {
        SqlServerManager.executeUpdate("UPDATE dbo.ThongBao SET da_doc = 1 WHERE ma_thong_bao = ?", listOf(notificationId))
        val idx = fallbackNotifications.indexOfFirst { it.maThongBao == notificationId }
        if (idx >= 0) {
            fallbackNotifications[idx] = fallbackNotifications[idx].copy(daDoc = true)
        }
    }

    fun getUnreadNotificationCount(userId: String): Int {
        return getNotifications(userId).count { !it.daDoc }
    }
}

