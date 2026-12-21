# HealthMate — Ứng dụng Quản lý Phòng khám & Đặt lịch Khám bệnh Thông minh (Android)

**Nhóm thực hiện:** Nhóm 15 — Lớp học phần `126LTTD02` (Môn Lập trình trên Thiết bị Di động — Trường Đại học Sư phạm Kỹ thuật, ĐH Đà Nẵng)  
**Giảng viên hướng dẫn:** ThS. Đỗ Phú Huy  

---

## 1. Thành viên Nhóm 15
| STT | Họ và tên | MSSV | Vai trò |
| :-: | :--- | :--- | :--- |
| 1 | **Nguyễn Nhuận Trị** | `2415141122122` | Nhóm trưởng — Kiến trúc, CSDL, Xác thực, Đặt lịch, Trợ lý AI, PDF & Báo thức |
| 2 | **Văn Thanh Hoàng** | `2415141122105` | Giao diện Material 3 / ViewBinding, Bộ gõ Telex, Phân hệ Bác sĩ & Hồ sơ Bệnh nhân |
| 3 | **Mai Tuấn Anh** | `2415141122125` | Phân hệ Quản trị viên (Admin), Dữ liệu mẫu, Kiểm thử hệ thống & Báo cáo |

---

## 2. Cấu trúc hệ thống & Mã nguồn
* `app/` — Ứng dụng Android (Kotlin, `minSdk = 24`, `targetSdk = 34`, `compileSdk = 37`), áp dụng **100% ViewBinding** (0 `findViewById`) gồm đủ 3 phân hệ:
  * **Xác thực (`ui/auth/`):** `MainActivity` (Splash + Auto-Login), `LoginActivity`, `RegisterActivity`.
  * **Phân hệ Bệnh nhân (`ui/patient/`):** Trang chủ, Trợ lý Y tế AI (`AiSymptomActivity`), Chọn khoa, Danh sách bác sĩ, Đặt lịch theo Ngày / Bác sĩ (slot 30 phút chống trùng), Quản lý Lịch hẹn, Đơn thuốc & Xuất PDF A4 + Báo thức `AlarmManager`, Thông báo, Hồ sơ sức khỏe (BMI, Thẻ Y tế Khẩn cấp Medical ID).
  * **Phân hệ Bác sĩ (`ui/doctor/`):** Trang chủ bác sĩ, Đăng ký lịch trực, Hàng chờ bệnh nhân, Khám bệnh (Sinh hiệu & cảnh báo Medical ID), Kê đơn điện tử, Hồ sơ bác sĩ.
  * **Phân hệ Quản trị viên (`ui/admin/`):** Dashboard KPI & Thống kê hiệu suất, Quản lý Bác sĩ, Bệnh nhân, Chuyên khoa, Phòng khám, Duyệt lịch trực & xếp phòng chống trùng, Giám sát lịch hẹn, Phát thông báo toàn viện & Huấn luyện luật AI.
  * **Tầng dữ liệu (`database/`, `repository/`, `model/`):** Kết nối trực tiếp Microsoft SQL Server qua JDBC (`jtds-1.3.1`) kèm chế độ dữ liệu mẫu dự phòng (Mock Data Fallback) chạy tức thì không cần server ngoài.
* `sqlserver_setup.sql` — Kịch bản khởi tạo CSDL `HealthMateDB` (12 bảng + dữ liệu mẫu gồm 21 tài khoản, 11 chuyên khoa, 11 phòng khám, 11 bác sĩ, 8 hồ sơ bệnh nhân, 13 lịch trực, 10 lịch hẹn, 5 đơn thuốc và 13 quy tắc AI).
* `app/src/test/.../ExampleUnitTest.kt` — Bộ Unit Test (JUnit 4) kiểm thử bộ lọc dữ liệu, Tiếng Việt Telex và Trợ lý Y tế AI.

---

## 3. Hướng dẫn Cài đặt & Chạy ứng dụng

### Cách 1: Chạy trực tiếp trên Android Studio (Khuyên dùng)
1. Mở **Android Studio** → **Open** → chọn thư mục dự án `LTTDTDDCK`.
2. Chờ Gradle Sync hoàn tất (project yêu cầu JDK 17+ / JBR mặc định của Android Studio).
3. Chọn máy ảo Android (API 24 trở lên, khuyên dùng API 34+) hoặc điện thoại thật đã bật USB Debugging → bấm **Run (`Shift + F10`)**.
4. Mặc định `DbConfig.USE_SQL_SERVER = false`, ứng dụng sử dụng bộ dữ liệu mẫu đồng bộ sẵn nên chạy mượt mà ngay lập tức.

### Cách 2: Kết nối Microsoft SQL Server (Tùy chọn)
1. Mở **SQL Server Management Studio (SSMS)** trên máy tính và thực thi toàn bộ file `sqlserver_setup.sql` để tạo database `HealthMateDB`.
2. Bật TCP/IP cổng `1433` trong *SQL Server Configuration Manager* và mở firewall cổng `1433`.
3. Cập nhật thông số trong `app/src/main/java/vn/udn/ute/appck/apphealthmate/database/DbConfig.kt`:
   * `USE_SQL_SERVER = true`
   * `HOST = "10.0.2.2"` (cho Android Emulator) hoặc IP LAN máy tính (cho điện thoại thật)
   * `USER` / `PASS` tài khoản SQL Server (`sa` / mật khẩu của bạn).
4. Build và chạy lại ứng dụng.

### Cấu hình Trợ lý AI trực tuyến (Tùy chọn)
* Mặc định app dùng bộ luật **HealthMate Triage AI v2** offline hoàn toàn.
* Nếu muốn dùng AI trực tuyến (**Groq Llama 3.3 70B** hoặc **Google Gemini**), vào màn hình **Trợ lý Y tế AI** → bấm biểu tượng ⚙️ góc trên phải → chọn nhà cung cấp, dán API Key và bật công tắc.

---

## 4. Tài khoản Đăng nhập Mẫu (Mật khẩu chung: `123456`)

| Vai trò | Số điện thoại | Email | Họ tên |
| :--- | :--- | :--- | :--- |
| **Admin** | `0900000000` | `admin@healthmate.com` | Quản Trị Viên |
| **Admin** | `0901112222` | `admin.duc@healthmate.com` | Nguyễn Minh Đức |
| **Bác sĩ (Nội)** | `0988888888` | `dr.nam@healthmate.com` | BS. Trần Văn Nam |
| **Bác sĩ (Nhi)** | `0977777777` | `dr.mai@healthmate.com` | BS. Lê Thị Mai |
| **Bác sĩ (Ngoại)** | `0966666665` | `dr.dung@healthmate.com` | BS.CKII Phạm Quốc Dũng |
| **Bác sĩ (8 khoa khác)** | `0966666661`..`0966666669` | `dr.long@`..`dr.bao@healthmate.com` | Đủ 11 chuyên khoa |
| **Bệnh nhân** | `0912345678` | `patient@gmail.com` | Nguyễn Văn Bệnh Nhân |
| **Bệnh nhân khác** | `0911223344`, `0935123456`, `0905234567`, `0987654321`, `0978112233`, `0932445566`, `0945778899` | `thuha95@gmail.com`, ... | 7 hồ sơ bệnh nhân bổ sung |

