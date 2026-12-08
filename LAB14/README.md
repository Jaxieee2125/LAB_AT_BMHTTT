# LAB 5: HÀM BĂM, CHỨNG CHỈ SỐ VÀ BCRYPT

- Môn học: An toàn và Bảo mật Thông tin
- Công nghệ: Java Swing (tương thích NetBeans GUI Builder), Apache Maven, BouncyCastle, jBCrypt, Microsoft SQL Server
- Package: `week_05`
- Lớp chính: `week_05.frm_Menu`

## 1. Cấu trúc Project

```text
LAB14/
├── 03_SQL_SERVER/
│   ├── 01_TAO_CSDL.sql              # Tạo database LAB5_HamBam và 3 bảng lịch sử/tài khoản
│   ├── 02_TAO_TAI_KHOAN.sql         # Tạo login và user lab5_user (mật khẩu: LabUser@2026)
│   └── 03_KIEM_TRA.sql              # Kiểm tra 20 dòng mới nhất ở 3 bảng
├── src/
│   ├── main/java/week_05/
│   │   ├── HashUtil.java            # Hàm băm UTF-8 và đọc tệp theo khối 8 KB
│   │   ├── FileTextIO.java          # Hộp thoại mở/lưu tệp .txt UTF-8
│   │   ├── DbConfig.java            # Lưu cấu hình kết nối SQL Server trong RAM (char[])
│   │   ├── HistoryDao.java          # Ghi/đọc bảng dbo.HashHistory và dbo.CertificateHistory
│   │   ├── UiSupport.java           # Cấu hình Nimbus, Escape đóng form phụ, màu đạt chuẩn WCAG AA
│   │   ├── MD5Util.java             # Bài 5.1: Hàm băm MD5 (128 bit)
│   │   ├── SHAUtil.java             # Bài 5.2: Họ hàm băm SHA-1, SHA-256, SHA-512
│   │   ├── FileHashUtil.java        # Bài 5.3: Tạo tệp sidecar .sha256 và đối chiếu toàn vẹn
│   │   ├── SSLUtil.java             # Bài 5.4: Tạo chứng chỉ X.509 tự ký RSA 2048 + SHA256withRSA
│   │   ├── BCryptUtil.java          # Bài 5.5: Băm và xác minh mật khẩu bằng BCrypt (cost 12)
│   │   ├── UserDao.java             # Bài 5.5: Đăng ký và đăng nhập trên dbo.PasswordUsers
│   │   ├── frm_MD5.java/.form       # Bài 5.1: Giao diện MD5
│   │   ├── frm_SHA.java/.form       # Bài 5.2: Giao diện SHA-1 / SHA-256 / SHA-512
│   │   ├── frm_FileHash.java/.form  # Bài 5.3: Giao diện kiểm tra toàn vẹn tệp
│   │   ├── frm_SSL.java/.form       # Bài 5.4: Giao diện tạo và xuất chứng chỉ X.509 PEM
│   │   ├── frm_BCrypt.java/.form    # Bài 5.5: Giao diện băm và xác minh mật khẩu BCrypt
│   │   ├── frm_KetNoiSQL.java/.form # Form cấu hình và kiểm tra kết nối SQL Server
│   │   ├── frm_LichSu.java/.form    # Form xem lịch sử băm trên JTable
│   │   └── frm_Menu.java/.form      # Cửa sổ menu chính
│   └── test/java/week_05/
│       └── HashCertBCryptTest.java  # Kiểm thử tự động JUnit 5 cho thuật toán và 8 form Swing
├── pom.xml                          # Cấu hình Maven, JDK 17, mssql-jdbc, BouncyCastle, jBCrypt, JUnit 5
├── BaoCao_Lab5.md                   # Báo cáo kết quả thực hành
└── README.md                        # Hướng dẫn biên dịch, cấu hình SQL và chạy ứng dụng
```

## 2. Yêu cầu môi trường và lệnh chạy Maven

Yêu cầu hệ thống gồm OpenJDK 17 trở lên và Apache Maven 3.8 trở lên (có thể mở trực tiếp trong Apache NetBeans hoặc chạy từ dòng lệnh).

1. Biên dịch dự án:
   ```bash
   mvn clean compile
   ```
2. Chạy bộ kiểm thử tự động JUnit 5:
   ```bash
   mvn test
   ```
3. Chạy cửa sổ chính (`frm_Menu`):
   ```bash
   mvn exec:java
   ```
4. Đóng gói JAR và kiểm tra hàm main:
   ```bash
   mvn package
   ```
   (Lưu ý: khi chạy trực tiếp bằng `java -jar`, cần cung cấp các thư viện phụ thuộc của Maven trong classpath hoặc chạy qua `mvn exec:java` / NetBeans).

## 3. Cấu hình Microsoft SQL Server

1. Mở SQL Server Configuration Manager, bật **TCP/IP = Enabled** cho instance đang chạy, vào mục **IPAll**, đặt **TCP Port = `14333`** và xóa trống **TCP Dynamic Ports**, sau đó khởi động lại dịch vụ SQL Server.
2. Trong SSMS, mở Server Properties, chọn trang Security và bật **SQL Server and Windows Authentication mode**, sau đó khởi động lại dịch vụ.
3. Mở và chạy lần lượt 2 tệp trong `03_SQL_SERVER/`:
   - `01_TAO_CSDL.sql`
   - `02_TAO_TAI_KHOAN.sql`
4. Trong giao diện ứng dụng, mở **Kết nối SQL Server** từ `frm_Menu` và nhập:
   - Server: `127.0.0.1`
   - Port: `14333`
   - Database: `LAB5_HamBam`
   - User: `lab5_user`
   - Password: `LabUser@2026`
   - Bấm **Test Connection**. Sau khi kết nối thành công, các thao tác băm văn bản/tệp, tạo chứng chỉ và đăng ký/đăng nhập BCrypt sẽ tự động lưu vào SQL Server.

Khi chưa kết nối SQL Server, mọi form chức năng vẫn chạy bình thường và hiển thị trạng thái `(Chưa kết nối SQL Server - chưa lưu lịch sử)`.
