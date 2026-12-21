-- =============================================================================
-- KỊCH BẢN TẠO CƠ SỞ DỮ LIỆU HEALTHMATE TRÊN MICROSOFT SQL SERVER (100% SQL SERVER)
-- Bao gồm: 12 Bảng (Khám chữa bệnh, Quản trị, Nhắc thuốc & Trí tuệ nhân tạo AI)
-- =============================================================================

USE master;
GO

IF NOT EXISTS (SELECT * FROM sys.databases WHERE name = N'HealthMateDB')
BEGIN
    CREATE DATABASE HealthMateDB;
END
GO

USE HealthMateDB;
GO

-- 1. Bảng NguoiDung (Bệnh nhân, Bác sĩ, Admin)
IF OBJECT_ID('dbo.NguoiDung', 'U') IS NOT NULL DROP TABLE dbo.NguoiDung;
CREATE TABLE dbo.NguoiDung (
    so_dien_thoai VARCHAR(20) NOT NULL PRIMARY KEY,
    ho_ten NVARCHAR(250) NOT NULL,
    mat_khau NVARCHAR(250) NULL,
    vai_tro NVARCHAR(50) DEFAULT 'PATIENT', -- 'PATIENT', 'DOCTOR', 'ADMIN'
    ngay_dang_ky NVARCHAR(50) NULL,
    ngay_sinh NVARCHAR(50) NULL,
    gioi_tinh NVARCHAR(20) NULL,
    dia_chi NVARCHAR(500) NULL,
    ma_dinh_danh NVARCHAR(50) NULL,
    email NVARCHAR(250) NULL,
    anh_dai_dien_url NVARCHAR(MAX) NULL,
    nhom_mau NVARCHAR(10) NULL,
    chieu_cao NVARCHAR(20) NULL,
    can_nang NVARCHAR(20) NULL,
    an_thong_tin BIT DEFAULT 0
);
GO

-- 2. Bảng ChuyenKhoa
IF OBJECT_ID('dbo.ChuyenKhoa', 'U') IS NOT NULL DROP TABLE dbo.ChuyenKhoa;
CREATE TABLE dbo.ChuyenKhoa (
    ma_khoa INT IDENTITY(1,1) PRIMARY KEY,
    ten_khoa NVARCHAR(250) NOT NULL,
    anh_icon_url NVARCHAR(MAX) NULL,
    mo_ta NVARCHAR(MAX) NULL
);
GO

-- 3. Bảng BacSi
IF OBJECT_ID('dbo.BacSi', 'U') IS NOT NULL DROP TABLE dbo.BacSi;
CREATE TABLE dbo.BacSi (
    ma_bac_si INT IDENTITY(1,1) PRIMARY KEY,
    ho_ten NVARCHAR(250) NOT NULL,
    ma_khoa INT NOT NULL,
    hoc_vi NVARCHAR(100) NULL,
    kinh_nghiem NVARCHAR(100) NULL,
    danh_gia FLOAT DEFAULT 5.0,
    anh_chan_dung_url NVARCHAR(MAX) NULL,
    so_dien_thoai VARCHAR(20) NULL,
    chi_tiet_chuyen_mon NVARCHAR(MAX) NULL,
    trang_thai_hoat_dong BIT DEFAULT 1
);
GO

-- 4. Bảng Phong
IF OBJECT_ID('dbo.Phong', 'U') IS NOT NULL DROP TABLE dbo.Phong;
CREATE TABLE dbo.Phong (
    ma_phong INT IDENTITY(1,1) PRIMARY KEY,
    ten_phong NVARCHAR(250) NOT NULL,
    vi_tri NVARCHAR(250) NULL,
    ma_khoa INT NOT NULL
);
GO

-- 5. Bảng LichTruc (Ca làm việc của bác sĩ)
IF OBJECT_ID('dbo.LichTruc', 'U') IS NOT NULL DROP TABLE dbo.LichTruc;
CREATE TABLE dbo.LichTruc (
    ma_lich_truc INT IDENTITY(1,1) PRIMARY KEY,
    ma_bac_si INT NOT NULL,
    ngay_truc VARCHAR(20) NOT NULL,
    ca_truc NVARCHAR(50) NULL,
    gio_bat_dau VARCHAR(10) NOT NULL,
    gio_ket_thuc VARCHAR(10) NOT NULL,
    so_luong_toi_da INT DEFAULT 10,
    trang_thai BIT DEFAULT 1,
    trang_thai_duyet NVARCHAR(50) DEFAULT N'Đã duyệt',
    ma_phong INT NULL
);
GO

-- 6. Bảng LichHen (Đăng ký đặt khám)
IF OBJECT_ID('dbo.LichHen', 'U') IS NOT NULL DROP TABLE dbo.LichHen;
CREATE TABLE dbo.LichHen (
    ma_lich_hen INT IDENTITY(1,1) PRIMARY KEY,
    so_dien_thoai_bn VARCHAR(20) NOT NULL,
    ma_bac_si INT NULL,
    ngay_kham VARCHAR(20) NOT NULL,
    khung_gio VARCHAR(50) NOT NULL,
    ngay_tao VARCHAR(50) NULL,
    ma_phong INT NULL,
    trieu_chung NVARCHAR(MAX) NULL,
    trang_thai NVARCHAR(50) DEFAULT N'Sắp tới',
    ly_do_huy NVARCHAR(MAX) NULL,
    ten_nguoi_kham NVARCHAR(250) NULL,
    tuoi_nguoi_kham INT NULL
);
GO

-- 7. Bảng ThongBao
IF OBJECT_ID('dbo.ThongBao', 'U') IS NOT NULL DROP TABLE dbo.ThongBao;
CREATE TABLE dbo.ThongBao (
    ma_thong_bao INT IDENTITY(1,1) PRIMARY KEY,
    nguoi_nhan_id VARCHAR(20) NOT NULL,
    tieu_de NVARCHAR(250) NOT NULL,
    noi_dung NVARCHAR(MAX) NOT NULL,
    loai_thong_bao NVARCHAR(50) NULL,
    ngay_tao VARCHAR(50) NULL,
    da_doc BIT DEFAULT 0
);
GO

-- 8. Bảng DonThuoc
IF OBJECT_ID('dbo.DonThuoc', 'U') IS NOT NULL DROP TABLE dbo.DonThuoc;
CREATE TABLE dbo.DonThuoc (
    ma_don_thuoc INT IDENTITY(1,1) PRIMARY KEY,
    ma_bac_si INT NOT NULL,
    so_dien_thoai_bn VARCHAR(20) NOT NULL,
    ngay_ke VARCHAR(50) NULL,
    trieu_chung NVARCHAR(MAX) NULL,
    chan_doan NVARCHAR(MAX) NULL,
    ghi_chu NVARCHAR(MAX) NULL
);
GO

-- 9. Bảng ChiTietDonThuoc
IF OBJECT_ID('dbo.ChiTietDonThuoc', 'U') IS NOT NULL DROP TABLE dbo.ChiTietDonThuoc;
CREATE TABLE dbo.ChiTietDonThuoc (
    ma_chi_tiet INT IDENTITY(1,1) PRIMARY KEY,
    ma_don_thuoc INT NOT NULL,
    ten_thuoc NVARCHAR(250) NOT NULL,
    lieu_luong NVARCHAR(100) NULL,
    cach_dung NVARCHAR(250) NULL,
    loai_thuoc NVARCHAR(50) NULL,
    so_luong INT DEFAULT 1
);
GO

-- 10. Bảng AiTrainingRules (Bộ quy tắc tri thức y khoa cho Trợ lý AI)
IF OBJECT_ID('dbo.AiTrainingRules', 'U') IS NOT NULL DROP TABLE dbo.AiTrainingRules;
CREATE TABLE dbo.AiTrainingRules (
    rule_id VARCHAR(50) NOT NULL PRIMARY KEY,
    rule_name NVARCHAR(255) NOT NULL,
    symptom_id VARCHAR(100) NOT NULL,
    symptom_keywords NVARCHAR(MAX) NOT NULL,
    department_name NVARCHAR(100) NOT NULL,
    confidence INT DEFAULT 85,
    priority INT DEFAULT 2, -- 5: Cấp cứu, 4: Khẩn cấp, 3: Sớm, 2: Trung bình, 1: Nhẹ
    advice NVARCHAR(MAX) NULL
);
GO

-- 11. Bảng TuVanAI (Lịch sử bệnh nhân tra cứu & tư vấn triệu chứng với AI)
IF OBJECT_ID('dbo.TuVanAI', 'U') IS NOT NULL DROP TABLE dbo.TuVanAI;
CREATE TABLE dbo.TuVanAI (
    ma_tu_van INT IDENTITY(1,1) PRIMARY KEY,
    so_dien_thoai_bn VARCHAR(20) NOT NULL,
    trieu_chung_nhap NVARCHAR(MAX) NOT NULL,
    chuyen_khoa_goi_y NVARCHAR(150) NOT NULL,
    do_tin_cay INT DEFAULT 85,
    muc_do_uu_tien INT DEFAULT 2,
    loi_khuyen NVARCHAR(MAX) NULL,
    ngay_tu_van VARCHAR(50) NULL
);
GO

-- 12. Bảng NhacThuoc (Lưu lịch hẹn nhắc uống thuốc trực tiếp trên SQL Server)
IF OBJECT_ID('dbo.NhacThuoc', 'U') IS NOT NULL DROP TABLE dbo.NhacThuoc;
CREATE TABLE dbo.NhacThuoc (
    ma_nhac_thuoc VARCHAR(50) NOT NULL PRIMARY KEY,
    so_dien_thoai_bn VARCHAR(20) NOT NULL,
    ma_thuoc VARCHAR(50) NOT NULL,
    gio_nhac VARCHAR(10) NOT NULL,
    kieu_lap VARCHAR(30) NOT NULL, -- ONCE, DAILY, CUSTOM
    ngay_chon VARCHAR(50) NULL,    -- Ví dụ: "1,3,5"
    dang_bat BIT DEFAULT 1
);
GO

-- =============================================================================
-- DỮ LIỆU MẪU BAN ĐẦU
-- =============================================================================

-- 1. Nạp Chuyên Khoa
INSERT INTO dbo.ChuyenKhoa (ten_khoa, anh_icon_url, mo_ta) VALUES 
(N'Nội khoa', 'https://cdn-icons-png.flaticon.com/512/2966/2966327.png', N'Khám và điều trị các bệnh lý nội khoa tổng quát, tim mạch, hô hấp, tiêu hóa'),
(N'Ngoại khoa', 'https://cdn-icons-png.flaticon.com/512/2966/2966334.png', N'Phẫu thuật và điều trị ngoại khoa, chấn thương'),
(N'Nhi khoa', 'https://cdn-icons-png.flaticon.com/512/2966/2966341.png', N'Chăm sóc sức khỏe và điều trị bệnh lý cho trẻ em'),
(N'Sản phụ khoa', 'https://cdn-icons-png.flaticon.com/512/2966/2966348.png', N'Khám thai, phụ khoa và chăm sóc sức khỏe phụ nữ'),
(N'Da liễu', 'https://cdn-icons-png.flaticon.com/512/2966/2966355.png', N'Khám và điều trị các bệnh về da, dị ứng, tóc, móng'),
(N'Mắt', 'https://cdn-icons-png.flaticon.com/512/2966/2966362.png', N'Khám mắt, đo khúc xạ và điều trị bệnh lý nhãn khoa'),
(N'Tai Mũi Họng', 'https://cdn-icons-png.flaticon.com/512/2966/2966369.png', N'Điều trị các bệnh viêm xoang, viêm họng, tai, mũi, họng'),
(N'Thần kinh', 'https://cdn-icons-png.flaticon.com/512/2966/2966327.png', N'Chuyên khám đau đầu, mất ngủ, rối loạn thần kinh trung ương và ngoại biên'),
(N'Tim mạch', 'https://cdn-icons-png.flaticon.com/512/2966/2966327.png', N'Khám và điều trị tăng huyết áp, mạch vành, suy tim'),
(N'Tiêu hóa', 'https://cdn-icons-png.flaticon.com/512/2966/2966327.png', N'Điều trị bệnh lý dạ dày, trào ngược, đại tràng, gan mật'),
(N'Cơ Xương Khớp', 'https://cdn-icons-png.flaticon.com/512/2966/2966334.png', N'Điều trị viêm khớp, thoái hóa cột sống, đau vai gáy, Gout');
GO

-- 2. Nạp Người Dùng Mẫu (2 Admin, 11 Bác sĩ đủ 11 khoa, 8 Bệnh nhân)
INSERT INTO dbo.NguoiDung (so_dien_thoai, ho_ten, mat_khau, vai_tro, ngay_dang_ky, ngay_sinh, gioi_tinh, dia_chi, ma_dinh_danh, email, nhom_mau, chieu_cao, can_nang, an_thong_tin) VALUES
('0900000000', N'Quản Trị Viên', '123456', 'ADMIN', '2026-01-01', '1990-01-01', N'Nam', N'Hà Nội', NULL, 'admin@healthmate.com', 'O+', '172', '68', 0),
('0901112222', N'Nguyễn Minh Đức', '123456', 'ADMIN', '2026-02-10', '1989-07-12', N'Nam', N'Hải Châu, Đà Nẵng', NULL, 'admin.duc@healthmate.com', 'A+', '174', '70', 0),
('0988888888', N'BS. Trần Văn Nam', '123456', 'DOCTOR', '2026-01-01', '1985-03-20', N'Nam', N'Hồ Chí Minh', NULL, 'dr.nam@healthmate.com', 'B+', '175', '70', 0),
('0977777777', N'BS. Lê Thị Mai', '123456', 'DOCTOR', '2026-01-01', '1988-11-10', N'Nữ', N'Hà Nội', NULL, 'dr.mai@healthmate.com', 'O+', '162', '52', 0),
('0966666661', N'PGS.TS Nguyễn Hoàng Long', '123456', 'DOCTOR', '2026-01-05', '1976-04-18', N'Nam', N'Hải Châu, Đà Nẵng', NULL, 'dr.long@healthmate.com', 'A+', '171', '69', 0),
('0966666662', N'GS.TS Lê Minh Tâm', '123456', 'DOCTOR', '2026-01-05', '1972-09-05', N'Nam', N'Thanh Khê, Đà Nẵng', NULL, 'dr.tam@healthmate.com', 'O+', '169', '66', 0),
('0966666663', N'TS.BS Ngô Quang Hải', '123456', 'DOCTOR', '2026-01-08', '1980-12-01', N'Nam', N'Sơn Trà, Đà Nẵng', NULL, 'dr.hai@healthmate.com', 'B+', '173', '71', 0),
('0966666664', N'BS.CKII Trương Đình Khôi', '123456', 'DOCTOR', '2026-01-10', '1983-06-14', N'Nam', N'Liên Chiểu, Đà Nẵng', NULL, 'dr.khoi@healthmate.com', 'AB+', '176', '75', 0),
('0966666665', N'BS.CKII Phạm Quốc Dũng', '123456', 'DOCTOR', '2026-01-12', '1981-02-27', N'Nam', N'Cẩm Lệ, Đà Nẵng', NULL, 'dr.dung@healthmate.com', 'O+', '174', '72', 0),
('0966666666', N'TS.BS Nguyễn Ngọc Lan', '123456', 'DOCTOR', '2026-01-15', '1984-08-19', N'Nữ', N'Hải Châu, Đà Nẵng', NULL, 'dr.lan@healthmate.com', 'A+', '160', '53', 0),
('0966666667', N'ThS.BS Võ Thảo Vy', '123456', 'DOCTOR', '2026-01-18', '1990-05-23', N'Nữ', N'Ngũ Hành Sơn, Đà Nẵng', NULL, 'dr.vy@healthmate.com', 'O+', '163', '51', 0),
('0966666668', N'BS.CKI Đặng Minh Quân', '123456', 'DOCTOR', '2026-01-20', '1987-10-09', N'Nam', N'Thanh Khê, Đà Nẵng', NULL, 'dr.quan@healthmate.com', 'B+', '172', '68', 0),
('0966666669', N'ThS.BS Hoàng Gia Bảo', '123456', 'DOCTOR', '2026-01-22', '1986-01-30', N'Nam', N'Hải Châu, Đà Nẵng', NULL, 'dr.bao@healthmate.com', 'A+', '170', '67', 0),
('0912345678', N'Nguyễn Văn Bệnh Nhân', '123456', 'PATIENT', '2026-01-01', '1998-05-15', N'Nam', N'Hải Châu, Đà Nẵng', '048098001234', 'patient@gmail.com', 'A+', '170', '65', 0),
('0911223344', N'Trần Thị Thu Hà', '123456', 'PATIENT', '2026-02-02', '1995-08-22', N'Nữ', N'48 Cao Thắng, Hải Châu, Đà Nẵng', '048195002345', 'thuha95@gmail.com', 'O+', '160', '52', 0),
('0935123456', N'Lê Minh Khang', '123456', 'PATIENT', '2026-02-14', '1982-11-03', N'Nam', N'120 Điện Biên Phủ, Thanh Khê, Đà Nẵng', '048082003456', 'minhkhang@gmail.com', 'B+', '173', '74', 0),
('0905234567', N'Phạm Hoàng Anh Thư', '123456', 'PATIENT', '2026-03-05', '2001-02-14', N'Nữ', N'19 Ngô Quyền, Sơn Trà, Đà Nẵng', '048301004567', 'anhthu2001@gmail.com', 'AB+', '163', '50', 0),
('0987654321', N'Võ Quốc Hưng', '123456', 'PATIENT', '2026-03-19', '1974-09-19', N'Nam', N'85 Lê Văn Hiến, Ngũ Hành Sơn, Đà Nẵng', '048074005678', 'quochung74@gmail.com', 'O-', '168', '78', 0),
('0978112233', N'Đỗ Ngọc Bích', '123456', 'PATIENT', '2026-04-08', '1991-06-30', N'Nữ', N'54 Nguyễn Lương Bằng, Liên Chiểu, Đà Nẵng', '048191006789', 'ngocbich91@gmail.com', 'A-', '158', '49', 0),
('0932445566', N'Huỳnh Tấn Phát', '123456', 'PATIENT', '2026-04-20', '2004-12-08', N'Nam', N'210 Cách Mạng Tháng 8, Cẩm Lệ, Đà Nẵng', '048204007890', 'tanphat04@gmail.com', 'B+', '176', '67', 0),
('0945778899', N'Bùi Thị Mỹ Linh', '123456', 'PATIENT', '2026-05-01', '1968-04-25', N'Nữ', N'12 Trần Hưng Đạo, Hội An, Quảng Nam', '049168008901', 'mylinh68@gmail.com', 'O+', '155', '58', 0);
GO

-- 3. Nạp Bác sĩ (Đủ 11 bác sĩ cho 11 chuyên khoa)
INSERT INTO dbo.BacSi (ho_ten, ma_khoa, hoc_vi, kinh_nghiem, danh_gia, so_dien_thoai, chi_tiet_chuyen_mon, anh_chan_dung_url, trang_thai_hoat_dong) VALUES
(N'BS. Trần Văn Nam', 1, N'ThS.BS', N'10 năm kinh nghiệm', 4.9, '0988888888', N'Chuyên gia Nội tổng quát, tim mạch, huyết áp, cảm sốt', '', 1),
(N'BS. Lê Thị Mai', 3, N'TS.BS', N'12 năm kinh nghiệm', 5.0, '0977777777', N'Chuyên gia Nhi khoa, hô hấp, tiêu hóa và dinh dưỡng trẻ em', '', 1),
(N'PGS.TS Nguyễn Hoàng Long', 8, N'PGS.TS', N'20 năm kinh nghiệm', 4.9, '0966666661', N'Chuyên gia Thần kinh học, đau nửa đầu, mất ngủ, đột quỵ', '', 1),
(N'GS.TS Lê Minh Tâm', 9, N'GS.TS', N'25 năm kinh nghiệm', 5.0, '0966666662', N'Can thiệp tim mạch chuyên sâu, tăng huyết áp, rối loạn nhịp tim', '', 1),
(N'TS.BS Ngô Quang Hải', 10, N'TS.BS', N'17 năm kinh nghiệm', 4.8, '0966666663', N'Nội soi tiêu hóa, đau dạ dày, trào ngược, đại tràng, gan mật', '', 1),
(N'BS.CKII Trương Đình Khôi', 11, N'BS.CKII', N'15 năm kinh nghiệm', 4.8, '0966666664', N'Viêm khớp dạng thấp, thoái hóa đốt sống, đau vai gáy', '', 1),
(N'BS.CKII Phạm Quốc Dũng', 2, N'BS.CKII', N'14 năm kinh nghiệm', 4.9, '0966666665', N'Phẫu thuật tổng quát, chấn thương chỉnh hình, sỏi tiết niệu, ruột thừa', '', 1),
(N'TS.BS Nguyễn Ngọc Lan', 4, N'TS.BS', N'16 năm kinh nghiệm', 5.0, '0966666666', N'Chuyên gia Sản phụ khoa, siêu âm thai kỳ, điều trị rối loạn kinh nguyệt', '', 1),
(N'ThS.BS Võ Thảo Vy', 5, N'ThS.BS', N'9 năm kinh nghiệm', 4.9, '0966666667', N'Điều trị viêm da dị ứng, mề đay, mụn trứng cá, nấm da, rụng tóc', '', 1),
(N'BS.CKI Đặng Minh Quân', 6, N'BS.CKI', N'11 năm kinh nghiệm', 4.8, '0966666668', N'Khám tật khúc xạ, đau mắt đỏ, viêm kết mạc, đục thủy tinh thể', '', 1),
(N'ThS.BS Hoàng Gia Bảo', 7, N'ThS.BS', N'13 năm kinh nghiệm', 4.9, '0966666669', N'Nội soi Tai Mũi Họng, viêm xoang, viêm amidan, ù tai, chảy máu cam', '', 1);
GO

-- 4. Nạp Phòng Khám (Đủ 11 phòng cho 11 chuyên khoa)
INSERT INTO dbo.Phong (ten_phong, vi_tri, ma_khoa) VALUES
(N'Phòng Nội 101', N'Tầng 1 - Dãy A', 1),
(N'Phòng Nhi 201', N'Tầng 2 - Dãy B', 3),
(N'Phòng Ngoại 301', N'Tầng 3 - Dãy C', 2),
(N'Phòng Thần Kinh 102', N'Tầng 1 - Dãy B', 8),
(N'Phòng Tim Mạch 103', N'Tầng 1 - Dãy C', 9),
(N'Phòng Tiêu Hóa 202', N'Tầng 2 - Dãy A', 10),
(N'Phòng Sản Phụ 203', N'Tầng 2 - Dãy B', 4),
(N'Phòng Da Liễu 204', N'Tầng 2 - Dãy C', 5),
(N'Phòng Mắt 302', N'Tầng 3 - Dãy A', 6),
(N'Phòng TMH 303', N'Tầng 3 - Dãy B', 7),
(N'Phòng Cơ Xương Khớp 104', N'Tầng 1 - Dãy A', 11);
GO

-- 5. Nạp Lịch Trực Mẫu (11 ca đã duyệt hôm nay + 2 ca chờ duyệt ngày mai)
INSERT INTO dbo.LichTruc (ma_bac_si, ngay_truc, ca_truc, gio_bat_dau, gio_ket_thuc, so_luong_toi_da, trang_thai, trang_thai_duyet, ma_phong) VALUES
(1, CONVERT(VARCHAR(10), GETDATE(), 120), N'Sáng', '08:00', '12:00', 15, 1, N'Đã duyệt', 1),
(2, CONVERT(VARCHAR(10), GETDATE(), 120), N'Chiều', '13:30', '17:00', 15, 1, N'Đã duyệt', 2),
(3, CONVERT(VARCHAR(10), GETDATE(), 120), N'Sáng', '08:00', '12:00', 15, 1, N'Đã duyệt', 4),
(4, CONVERT(VARCHAR(10), GETDATE(), 120), N'Chiều', '13:30', '17:00', 15, 1, N'Đã duyệt', 5),
(5, CONVERT(VARCHAR(10), GETDATE(), 120), N'Sáng', '08:00', '12:00', 15, 1, N'Đã duyệt', 6),
(6, CONVERT(VARCHAR(10), GETDATE(), 120), N'Chiều', '13:30', '17:00', 15, 1, N'Đã duyệt', 11),
(7, CONVERT(VARCHAR(10), GETDATE(), 120), N'Sáng', '08:00', '12:00', 15, 1, N'Đã duyệt', 3),
(8, CONVERT(VARCHAR(10), GETDATE(), 120), N'Chiều', '13:30', '17:00', 15, 1, N'Đã duyệt', 7),
(9, CONVERT(VARCHAR(10), GETDATE(), 120), N'Sáng', '08:00', '12:00', 15, 1, N'Đã duyệt', 8),
(10, CONVERT(VARCHAR(10), GETDATE(), 120), N'Chiều', '13:30', '17:00', 15, 1, N'Đã duyệt', 9),
(11, CONVERT(VARCHAR(10), GETDATE(), 120), N'Sáng', '08:00', '12:00', 15, 1, N'Đã duyệt', 10),
(1, CONVERT(VARCHAR(10), DATEADD(DAY, 1, GETDATE()), 120), N'Chiều', '13:30', '17:00', 15, 0, N'Chờ duyệt', NULL),
(2, CONVERT(VARCHAR(10), DATEADD(DAY, 1, GETDATE()), 120), N'Sáng', '08:00', '12:00', 15, 0, N'Chờ duyệt', NULL);
GO

-- 6. Nạp Bộ Quy Tắc Tri Thức Y Khoa Cho AI (AiTrainingRules - Đồng bộ 13 nhóm bệnh với AiRepository)
INSERT INTO dbo.AiTrainingRules (rule_id, rule_name, symptom_id, symptom_keywords, department_name, confidence, priority, advice) VALUES
('R_DB_001', N'Đau đầu dữ dội + cứng gáy + sốt cao / đột quỵ → Thần kinh', 'dau_dau_cung_gay', N'đau đầu dữ dội, cứng gáy, cổ cứng, sợ ánh sáng, yếu nửa người, liệt nửa người, méo miệng, nói đớ, ngất xỉu, co giật, động kinh, đột quỵ, tai biến', N'Thần kinh', 96, 5, N'• CẢNH BÁO CẤP CỨU: Nếu kèm yếu liệt, méo miệng hoặc cứng gáy sốt cao, hãy đến ngay cấp cứu hoặc gọi 115\n• Nằm nghỉ ngơi tuyệt đối nơi yên tĩnh, tránh ánh sáng mạnh\n• Không tự ý uống thuốc giảm đau mạnh trước khi bác sĩ kiểm tra'),
('R_DB_002', N'Tức ngực + khó thở + tim đập nhanh + huyết áp → Tim mạch', 'tuc_nguc_vai_trai', N'đau thắt ngực, tức ngực, đau ngực, ép ngực, lan vai trái, vã mồ hôi lạnh, tim đập nhanh, đánh trống ngực, hồi hộp, loạn nhịp tim, cao huyết áp, tăng huyết áp, tụt huyết áp, huyết áp cao, suy tim, hở van tim, mạch vành, nhồi máu cơ tim, thiếu máu cơ tim', N'Tim mạch', 98, 5, N'• CẢNH BÁO KHẨN CẤP: Ngồi hoặc nằm nghỉ ngơi ngay, nới lỏng cổ áo, tránh gắng sức\n• Đo ngay huyết áp và nhịp tim; gọi 115 nếu đau thắt ngực kéo dài trên 10 phút\n• Khám chuyên khoa Tim mạch để đo điện tâm đồ (ECG) và siêu âm tim'),
('R_DB_003', N'Đau đầu nhẹ + mất ngủ + chóng mặt + tiền đình → Thần kinh', 'dau_dau_mat_ngu', N'đau đầu, nhức đầu, đau nửa đầu, tiền đình, rối loạn tiền đình, chóng mặt, hoa mắt chóng mặt, quay cuồng, mất ngủ, khó ngủ, ngủ không sâu giấc, stress, căng thẳng thần kinh, lo âu, trầm cảm, tê bì chân tay, run tay, hay quên, suy nhược thần kinh, đau dây thần kinh', N'Thần kinh', 91, 3, N'• Nghỉ ngơi nơi thoáng mát, hạn chế dùng cà phê, thiết bị điện tử trước khi ngủ 1 giờ\n• Đứng lên ngồi xuống từ từ để tránh tụt huyết áp tư thế gây chóng mặt\n• Đặt lịch khám khoa Thần kinh để đánh giá giấc ngủ và tuần hoàn não'),
('R_DB_004', N'Ho + đau họng + viêm xoang + ù tai + sổ mũi → Tai Mũi Họng', 'ho_dau_hong_tmh', N'ho, ho có đờm, ho khan, ho kéo dài, đau họng, rát họng, viêm họng, nuốt vướng, nuốt đau, viêm amidan, sổ mũi, nghẹt mũi, chảy nước mũi, hắt hơi, viêm mũi dị ứng, viêm xoang, đau nhức mũi trán, ù tai, đau tai, viêm tai giữa, chảy mủ tai, nghe kém, chảy máu cam, khàn tiếng, mất tiếng', N'Tai Mũi Họng', 92, 3, N'• Súc miệng và rửa mũi bằng nước muối sinh lý ấm 2–3 lần/ngày\n• Đeo khẩu trang, giữ ấm vùng cổ, uống nhiều nước ấm và tránh đồ uống lạnh\n• Khám chuyên khoa Tai Mũi Họng để nội soi họng – xoang – tai chính xác'),
('R_DB_005', N'Đau bụng + dạ dày + ợ chua + tiêu hóa → Tiêu hóa', 'dau_thuong_vi_o_chua', N'đau bụng, đau thượng vị, đau dạ dày, viêm dạ dày, viêm loét dạ dày, đau bao tử, ợ hơi, ợ chua, trào ngược, trào ngược dạ dày, buồn nôn, nôn ói, ói mửa, tiêu chảy, ngộ độc thực phẩm, đi ngoài phân lỏng, táo bón, đầy hơi, chướng bụng, khó tiêu, ăn không tiêu, đi cầu ra máu, bệnh trĩ, đau gan, viêm gan, men gan cao, vàng da, đại tràng, viêm đại tràng', N'Tiêu hóa', 92, 3, N'• Ăn uống chia nhỏ bữa, ưu tiên thức ăn mềm ấm, tránh đồ cay nóng, chua, rượu bia và cà phê\n• Không nằm ngay sau khi ăn trong vòng 2 giờ\n• Khám chuyên khoa Tiêu hóa để siêu âm ổ bụng hoặc nội soi kiểm tra'),
('R_DB_006', N'Đau xương khớp + vai gáy + cột sống + gout → Cơ Xương Khớp', 'viem_khop_vai_gay', N'đau nhức xương khớp, đau xương khớp, viêm khớp, sưng khớp, cứng khớp, cứng khớp buổi sáng, đau đầu gối, đau khớp gối, đau mỏi vai gáy, cổ vai gáy, đau lưng, đau thắt lưng, thoát vị đĩa đệm, đau thần kinh tọa, thoái hóa khớp, thoái hóa cột sống, gout, gút, loãng xương, đau gót chân, chuột rút, căng cơ, đau cơ', N'Cơ Xương Khớp', 91, 3, N'• Hạn chế mang vác nặng, giữ tư thế ngồi làm việc thẳng lưng và nghỉ giải lao mỗi 45 phút\n• Chườm ấm vùng cơ khớp đau mỏi (tránh xoa bóp mạnh nếu khớp đang sưng nóng)\n• Khám chuyên khoa Cơ Xương Khớp để chụp X-quang hoặc đo mật độ xương'),
('R_DB_007', N'Chấn thương + hậu môn trực tràng + ruột thừa + sỏi → Ngoại khoa', 'chan_thuong_ngoai_khoa', N'gãy xương, gãy tay, gãy chân, trật khớp, bong gân nặng, té ngã, tai nạn, vết thương hở, chảy máu không cầm, khâu vết thương, bỏng nặng, áp xe, u bướu, khối u, hạch to, đau bụng dưới phải, đau hố chậu phải, viêm ruột thừa, đau ruột thừa, sỏi thận, sỏi mật, thoát vị bẹn, tiểu ra máu, sa búi trĩ, búi trĩ, trĩ nội, trĩ ngoại, đau hậu môn, đau vùng hậu môn, rát hậu môn, ngứa hậu môn, chảy máu hậu môn, nứt kẽ hậu môn, áp xe hậu môn, rò hậu môn, lòi dom, đau đít, đau tinh hoàn', N'Ngoại khoa', 94, 4, N'• Sơ cứu hoặc vệ sinh nhẹ vùng tổn thương bằng nước ấm/dung dịch sát khuẩn dịu nhẹ, tránh rặn mạnh hoặc tự ý đắp lá\n• Tuyệt đối không tự nắn chỉnh khớp hay tự ý cắt/bôi thuốc không rõ nguồn gốc\n• Khám ngay chuyên khoa Ngoại khoa để bác sĩ thăm khám trực tiếp và xử lý kịp thời'),
('R_DB_008', N'Khám thai + kinh nguyệt + đau bụng dưới nữ → Sản phụ khoa', 'san_phu_khoa', N'mang thai, có bầu, thai kỳ, siêu âm thai, khám thai, trễ kinh, chậm kinh, rối loạn kinh nguyệt, kinh nguyệt không đều, đau bụng kinh, rong kinh, băng huyết, đau bụng dưới, khí hư, huyết trắng, ngứa vùng kín, viêm phụ khoa, khám phụ khoa, sau sinh, tắc tia sữa, u nang buồng trứng, u xơ tử cung', N'Sản phụ khoa', 93, 4, N'• Theo dõi kỹ chu kỳ kinh nguyệt hoặc cử động thai, tránh vận động nặng\n• Giữ vệ sinh vùng kín sạch sẽ bằng dung dịch dịu nhẹ, không tự ý thụt rửa sâu\n• Đặt lịch khám với bác sĩ chuyên khoa Sản phụ khoa để siêu âm và kiểm tra'),
('R_DB_009', N'Ngứa da + nổi mẩn + dị ứng + mụn + nấm → Da liễu', 'man_do_ngua_da', N'nổi mẩn đỏ, nổi mẩn, mẩn ngứa, ngứa da, phát ban, mề đay, dị ứng da, viêm da, viêm da cơ địa, chàm, eczema, tổ đỉa, vảy nến, zona, giời leo, thủy đậu, mụn trứng cá, mụn viêm, rụng tóc, hói đầu, nấm da, nấm móng, lang ben, hắc lào, bong tróc da, khô nứt da', N'Da liễu', 91, 2, N'• Tránh cào gãi làm trầy xước và bội nhiễm vùng da tổn thương\n• Ngưng mỹ phẩm/chất tẩy rửa nghi gây kích ứng; giữ da sạch thoáng\n• Không tự ý bôi thuốc chứa Corticoid kéo dài, hãy khám bác sĩ Da liễu'),
('R_DB_010', N'Mờ mắt + đau mắt đỏ + cộm mắt + khúc xạ → Mắt', 'mo_mat_nhuc_mat', N'mờ mắt, mắt mờ, nhìn mờ, nhức mắt, đau mắt, đau nhức hốc mắt, đỏ mắt, đau mắt đỏ, viêm kết mạc, chảy nước mắt, ghèn mắt, ngứa mắt, cộm mắt, dị vật mắt, nhìn đôi, giảm thị lực, cận thị, viễn thị, loạn thị, lẹo mắt, chắp mắt, khô mắt, glocom, đục thủy tinh thể', N'Mắt', 93, 4, N'• Không dụi mắt bằng tay, tháo kính áp tròng nếu đang đeo\n• Rửa mắt nhẹ nhàng bằng nước muối sinh lý chuyên dụng nhỏ mắt (NaCl 0.9%)\n• Đến khám chuyên khoa Mắt để đo thị lực và soi đáy mắt'),
('R_DB_011', N'Trẻ em / bé sốt cao + ho + quấy khóc + biếng ăn → Nhi khoa', 'benh_ly_nhi_khoa', N'trẻ sốt, bé sốt, con sốt, trẻ bị sốt, bé bị sốt, trẻ ho, bé ho, bé nôn trớ, trẻ tiêu chảy, bé tiêu chảy, bé biếng ăn, trẻ biếng ăn, quấy khóc, tay chân miệng, phát ban ở trẻ, trẻ sơ sinh, trẻ nhỏ sốt', N'Nhi khoa', 95, 5, N'• Theo dõi thân nhiệt bé mỗi 2 giờ, nới rộng quần áo, lau ấm và bù điện giải Oresol\n• Đưa trẻ đến khám bác sĩ Nhi khoa ngay nếu sốt trên 39°C, co giật, thở nhanh hoặc li bì\n• Không tự ý cho trẻ uống kháng sinh khi chưa có chỉ định của bác sĩ'),
('R_DB_012', N'Sốt + cảm cúm + hô hấp dưới + tiểu đường + tổng quát → Nội khoa', 'noi_tong_quat', N'sốt, sốt cao, sốt nhẹ, cảm cúm, cảm lạnh, sốt xuất huyết, viêm phổi, viêm phế quản, hen suyễn, khó thở, ớn lạnh, đau mỏi người, mệt mỏi, suy nhược, uể oải, tiểu đường, đái tháo đường, đường huyết cao, mỡ máu cao, khát nước nhiều, tiểu nhiều, tiểu đêm, tiểu buốt, tiểu rắt, sụt cân nhanh, khám tổng quát, xét nghiệm máu', N'Nội khoa', 90, 3, N'• Nghỉ ngơi đầy đủ, bù nước điện giải ấm và đo thân nhiệt định kỳ\n• Nếu sốt cao trên 38.5°C kéo dài quá 48 giờ hoặc khó thở tăng dần, cần đi khám ngay\n• Đặt lịch khám tại khoa Nội khoa để bác sĩ thăm khám lâm sàng và chỉ định xét nghiệm'),
('R_DB_013', N'Đau răng + sưng lợi + sâu răng + nhiệt miệng → Tai Mũi Họng', 'rang_mieng', N'đau răng, nhức răng, sâu răng, răng khôn, sưng nướu, sưng lợi, viêm nướu, chảy máu chân răng, nhiệt miệng, lở miệng, hôi miệng', N'Tai Mũi Họng', 87, 2, N'• Súc miệng nhẹ bằng nước muối ấm, chườm mát bên ngoài má nếu bị sưng\n• Tránh nhai đồ quá cứng, quá nóng hoặc quá lạnh bên hàm bị đau\n• Đến cơ sở y tế để bác sĩ kiểm tra vùng răng hàm – khoang miệng');
GO

-- 7. Nạp Lịch Hẹn Mẫu (10 lịch hẹn đa dạng trạng thái trên 8 bệnh nhân)
INSERT INTO dbo.LichHen (so_dien_thoai_bn, ma_bac_si, ngay_kham, khung_gio, ngay_tao, ma_phong, trieu_chung, trang_thai, ly_do_huy, ten_nguoi_kham, tuoi_nguoi_kham) VALUES
('0912345678', 1, CONVERT(VARCHAR(10), GETDATE(), 120), '08:30 - 09:00', CONVERT(VARCHAR(10), GETDATE(), 120), 1, N'Đau đầu nhẹ, mệt mỏi, cần kiểm tra huyết áp', N'Sắp tới', NULL, NULL, NULL),
('0911223344', 1, CONVERT(VARCHAR(10), GETDATE(), 120), '09:00 - 09:30', CONVERT(VARCHAR(10), GETDATE(), 120), 1, N'Sốt nhẹ 38 độ, ho khan và mệt mỏi 2 ngày nay', N'Đang chờ', NULL, NULL, NULL),
('0935123456', 5, CONVERT(VARCHAR(10), GETDATE(), 120), '09:30 - 10:00', CONVERT(VARCHAR(10), DATEADD(DAY, -1, GETDATE()), 120), 6, N'Đau rát vùng thượng vị, ợ chua sau ăn tối', N'Sắp tới', NULL, NULL, NULL),
('0905234567', 9, CONVERT(VARCHAR(10), GETDATE(), 120), '10:00 - 10:30', CONVERT(VARCHAR(10), DATEADD(DAY, -1, GETDATE()), 120), 8, N'Nổi mẩn đỏ và ngứa vùng cánh tay sau khi ăn hải sản', N'Sắp tới', NULL, NULL, NULL),
('0987654321', 4, CONVERT(VARCHAR(10), DATEADD(DAY, -2, GETDATE()), 120), '14:00 - 14:30', CONVERT(VARCHAR(10), DATEADD(DAY, -3, GETDATE()), 120), 5, N'Tức ngực nhẹ, huyết áp đo tại nhà 150/95 mmHg', N'Đã khám', NULL, NULL, NULL),
('0978112233', 2, CONVERT(VARCHAR(10), GETDATE(), 120), '14:30 - 15:00', CONVERT(VARCHAR(10), GETDATE(), 120), 2, N'Bé sốt 38.5 độ, quấy khóc, biếng ăn', N'Sắp tới', NULL, N'Bé Đỗ Gia Hân', 5),
('0932445566', 11, CONVERT(VARCHAR(10), DATEADD(DAY, -1, GETDATE()), 120), '10:30 - 11:00', CONVERT(VARCHAR(10), DATEADD(DAY, -2, GETDATE()), 120), 10, N'Đau họng, nghẹt mũi kéo dài 5 ngày', N'Đã khám', NULL, NULL, NULL),
('0945778899', 6, CONVERT(VARCHAR(10), DATEADD(DAY, -3, GETDATE()), 120), '15:00 - 15:30', CONVERT(VARCHAR(10), DATEADD(DAY, -4, GETDATE()), 120), 11, N'Đau mỏi khớp gối và cổ vai gáy vào buổi sáng', N'Đã khám', NULL, NULL, NULL),
('0912345678', 3, CONVERT(VARCHAR(10), DATEADD(DAY, -5, GETDATE()), 120), '08:00 - 08:30', CONVERT(VARCHAR(10), DATEADD(DAY, -6, GETDATE()), 120), 4, N'Khó ngủ, đau nửa đầu do căng thẳng công việc', N'Đã khám', NULL, NULL, NULL),
('0911223344', 10, CONVERT(VARCHAR(10), DATEADD(DAY, -4, GETDATE()), 120), '15:30 - 16:00', CONVERT(VARCHAR(10), DATEADD(DAY, -5, GETDATE()), 120), 9, N'Mỏi mắt khi nhìn màn hình máy tính lâu', N'Đã hủy', N'Bận công tác đột xuất', NULL, NULL);
GO

-- 8. Nạp Đơn Thuốc Mẫu & Chi Tiết Đơn Thuốc
INSERT INTO dbo.DonThuoc (ma_bac_si, so_dien_thoai_bn, ngay_ke, trieu_chung, chan_doan, ghi_chu) VALUES
(1, '0912345678', CONVERT(VARCHAR(10), GETDATE(), 120), N'Đau đầu nhẹ, mệt mỏi, sốt 38 độ', N'Cảm cúm mùa / Viêm hô hấp trên', N'Uống thuốc sau ăn no, nghỉ ngơi và uống đủ 2 lít nước/ngày'),
(4, '0987654321', CONVERT(VARCHAR(10), DATEADD(DAY, -2, GETDATE()), 120), N'Tức ngực nhẹ, huyết áp 150/95 mmHg', N'Tăng huyết áp độ 1', N'Ăn nhạt, hạn chế rượu bia, tái khám sau 14 ngày để kiểm tra lại huyết áp'),
(11, '0932445566', CONVERT(VARCHAR(10), DATEADD(DAY, -1, GETDATE()), 120), N'Đau họng, nghẹt mũi kéo dài 5 ngày', N'Viêm họng cấp & Viêm mũi xoang', N'Súc họng nước muối sinh lý sáng tối, tránh nước đá'),
(6, '0945778899', CONVERT(VARCHAR(10), DATEADD(DAY, -3, GETDATE()), 120), N'Đau mỏi khớp gối và cổ vai gáy', N'Thoái hóa khớp gối giai đoạn sớm', N'Chườm ấm vùng khớp gối, tránh leo cầu thang nhiều'),
(3, '0912345678', CONVERT(VARCHAR(10), DATEADD(DAY, -5, GETDATE()), 120), N'Khó ngủ, đau nửa đầu do căng thẳng', N'Rối loạn giấc ngủ / Đau đầu căng cơ', N'Ngủ trước 23h, hạn chế cà phê buổi tối');
GO

INSERT INTO dbo.ChiTietDonThuoc (ma_don_thuoc, ten_thuoc, lieu_luong, cach_dung, loai_thuoc, so_luong) VALUES
(1, N'Paracetamol 500mg', N'1 viên/lần', N'Uống sáng - tối sau ăn khi sốt > 38.5 độ', N'Viên nén', 10),
(1, N'Vitamin C 500mg', N'1 viên/lần', N'Uống buổi sáng sau ăn', N'Viên sủi', 10),
(2, N'Amlodipine 5mg', N'1 viên/lần', N'Uống buổi sáng sau ăn', N'Viên nén', 14),
(2, N'Atorvastatin 10mg', N'1 viên/lần', N'Uống buổi tối trước khi ngủ', N'Viên nén', 14),
(3, N'Amoxicillin 500mg', N'1 viên/lần', N'Uống sáng - chiều sau ăn 30 phút', N'Viên nang', 14),
(3, N'Loratadin 10mg', N'1 viên/lần', N'Uống buổi tối trước khi ngủ', N'Viên nén', 7),
(4, N'Glucosamine 1500mg', N'1 viên/lần', N'Uống buổi sáng trong hoặc sau bữa ăn', N'Viên nén', 30),
(4, N'Vitamin B1-B6-B12', N'1 viên/lần', N'Uống sáng - trưa sau ăn', N'Viên nén', 20),
(5, N'Magne B6', N'1 viên/lần', N'Uống sáng - tối sau ăn', N'Viên nén', 20);
GO

-- 9. Nạp Lịch Nhắc Uống Thuốc Mẫu
INSERT INTO dbo.NhacThuoc (ma_nhac_thuoc, so_dien_thoai_bn, ma_thuoc, gio_nhac, kieu_lap, ngay_chon, dang_bat) VALUES
('REM_001', '0912345678', N'Paracetamol 500mg', '08:00', 'DAILY', '1,2,3,4,5,6,7', 1),
('REM_002', '0912345678', N'Paracetamol 500mg', '20:00', 'DAILY', '1,2,3,4,5,6,7', 1),
('REM_003', '0987654321', N'Amlodipine 5mg', '07:00', 'DAILY', '1,2,3,4,5,6,7', 1),
('REM_004', '0987654321', N'Atorvastatin 10mg', '21:00', 'DAILY', '1,2,3,4,5,6,7', 1),
('REM_005', '0932445566', N'Amoxicillin 500mg', '08:00', 'DAILY', '1,2,3,4,5,6,7', 1),
('REM_006', '0945778899', N'Glucosamine 1500mg', '07:30', 'DAILY', '1,2,3,4,5,6,7', 1);
GO

-- 10. Nạp Thông Báo Mẫu
INSERT INTO dbo.ThongBao (nguoi_nhan_id, tieu_de, noi_dung, loai_thong_bao, ngay_tao, da_doc) VALUES
('0912345678', N'Đặt lịch khám thành công', N'Bạn đã đặt lịch khám với BS. Trần Văn Nam lúc 08:30 - 09:00 hôm nay tại Phòng Nội 101.', 'BOOKING', CONVERT(VARCHAR(10), GETDATE(), 120), 0),
('0912345678', N'Bác sĩ đã kê đơn thuốc mới', N'Đơn thuốc #1 (Cảm cúm mùa / Viêm hô hấp trên) đã sẵn sàng. Hãy đặt giờ nhắc uống thuốc.', 'PRESCRIPTION', CONVERT(VARCHAR(10), GETDATE(), 120), 0),
('0911223344', N'Nhắc lịch khám hôm nay', N'Bạn có lịch hẹn lúc 09:00 - 09:30 với ThS.BS Trần Văn Nam tại Phòng Nội 101.', 'BOOKING', CONVERT(VARCHAR(10), GETDATE(), 120), 0),
('0987654321', N'Đơn thuốc Tim mạch #2', N'GS.TS Lê Minh Tâm đã kê đơn Amlodipine 5mg & Atorvastatin 10mg. Hãy theo dõi huyết áp hằng ngày.', 'PRESCRIPTION', CONVERT(VARCHAR(10), DATEADD(DAY, -2, GETDATE()), 120), 0),
('0935123456', N'Đặt lịch khám thành công', N'Bạn có lịch khám Tiêu hóa lúc 09:30 - 10:00 hôm nay tại Phòng Tiêu Hóa 202.', 'BOOKING', CONVERT(VARCHAR(10), GETDATE(), 120), 0);
GO

PRINT N'✅ Khởi tạo CSDL HealthMateDB (12 bảng, 21 tài khoản, 11 bác sĩ, 8 hồ sơ bệnh nhân) trên SQL Server hoàn tất!';
GO

