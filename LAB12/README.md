# LAB 3: MÃ HÓA KHÓA CÔNG KHAI
**Môn học:** An toàn và Bảo mật Thông tin  
**Công nghệ:** Java Swing (NetBeans GUI Builder compatible) – Apache Maven – Microsoft SQL Server  
**Package:** `week_03`  
**Lớp chính:** `week_03.frm_Menu`

---

## 1. Cấu trúc Project

```
LAB12/
├── 03_SQL_SERVER/
│   ├── 01_Tao_CSDL.sql             # Tạo database LAB3_MaHoaKhoaCongKhai & bảng dbo.History
│   ├── 02_Tao_TaiKhoan_LAB.sql     # Tạo login & user lab3_user (mật khẩu: LabUser@2026)
│   └── 03_KiemTra_LichSu.sql       # Script kiểm tra lịch sử và thống kê theo thuật toán
├── src/
│   ├── main/java/week_03/
│   │   ├── CryptoSupport.java      # Base64, UTF-8, AES-256-GCM, HKDF-SHA256, định dạng tệp khóa
│   │   ├── FileTextIO.java         # Tiện ích đọc / ghi tệp .txt (UTF-8)
│   │   ├── DbConfig.java           # Quản lý kết nối SQL Server (lưu mật khẩu bằng char[] trong RAM)
│   │   ├── HistoryDao.java         # Ghi/đọc lịch sử dbo.History (PreparedStatement)
│   │   ├── RSACipher.java          # Thuật toán RSA-OAEP (SHA-256) hỗ trợ 2048 & 3072 bit
│   │   ├── RSADemo.java            # Bài 3.1: Chương trình console RSA (Run File)
│   │   ├── frm_RSA.java/.form      # Bài 3.2: Giao diện Swing RSA
│   │   ├── ECCCipher.java          # Bài 3.3: Mã hóa ECC kiểu ECIES (secp256r1 + ECDH + HKDF + AES-GCM)
│   │   ├── frm_ECC.java/.form      # Bài 3.3: Giao diện ECC
│   │   ├── RSA_AES_Cipher.java     # Bài 3.4: Hệ mã lai RSA-2048 + AES-256-GCM
│   │   ├── frm_RSA_AES.java/.form  # Bài 3.4: Giao diện hệ mã lai + nút sửa 1 ký tự bản mã
│   │   ├── ECCSignature.java       # Bài 3.5: Chữ ký số ECDSA (SHA256withECDSA, secp256r1)
│   │   ├── frm_ECC_Signature.java/.form # Bài 3.5: Giao diện ký và xác minh chữ ký
│   │   ├── frm_KetNoiSQL.java/.form# Giao diện cấu hình & kiểm tra kết nối SQL Server
│   │   ├── frm_LichSu.java/.form   # Giao diện xem lịch sử thao tác JTable
│   │   └── frm_Menu.java/.form     # Menu chính điều hướng toàn bộ bài Lab 3
│   └── test/java/week_03/
│       └── PublicKeyCryptoTest.java# Bộ kiểm thử tự động JUnit 5 (5 testcases)
├── pom.xml                         # Cấu hình Maven, JDK 17, mssql-jdbc, JUnit 5
├── BaoCao_Lab3.md                  # Báo cáo thực hành chi tiết
└── README.md                       # Hướng dẫn cài đặt và sử dụng
```

---

## 2. Hướng dẫn Biên dịch và Chạy

### Yêu cầu môi trường
- **JDK:** OpenJDK 17 trở lên (`java -version`)
- **Maven:** Apache Maven 3.8+ (`mvn -version`)
- **IDE:** Apache NetBeans, VS Code, IntelliJ IDEA hoặc dòng lệnh.

### Lệnh chạy với Maven:
1. **Biên dịch dự án:**
   ```bash
   mvn clean compile
   ```
2. **Chạy bộ kiểm thử tự động (JUnit 5):**
   ```bash
   mvn test
   ```
3. **Chạy bài 3.1 (Console RSA):**
   ```bash
   mvn exec:java "-Dexec.mainClass=week_03.RSADemo"
   ```
4. **Chạy giao diện Menu chính (`frm_Menu`):**
   ```bash
   mvn exec:java
   ```
5. **Đóng gói và chạy JAR:**
   ```bash
   mvn package
   java -jar target/LAB3_MaHoaKhoaCongKhai-1.0-SNAPSHOT.jar
   ```

---

## 3. Cấu hình Microsoft SQL Server

1. Trong **SQL Server Configuration Manager**:
   - Bật **TCP/IP = Enabled** cho instance SQL Server.
   - Ở tab **IPAll**, đặt **TCP Port = `14333`**, xóa trống **TCP Dynamic Ports**, rồi khởi động lại dịch vụ SQL Server.
2. Trong **SSMS**, bật **SQL Server and Windows Authentication mode (Mixed Mode)** và khởi động lại dịch vụ.
3. Chạy lần lượt các script trong `03_SQL_SERVER/`:
   - `01_Tao_CSDL.sql`
   - `02_Tao_TaiKhoan_LAB.sql`
4. Trong ứng dụng Java (`frm_Menu` $\rightarrow$ **Kết nối SQL Server**):
   - **Server:** `127.0.0.1`
   - **Port:** `14333`
   - **Database:** `LAB3_MaHoaKhoaCongKhai`
   - **User:** `lab3_user`
   - **Password:** `LabUser@2026`
   - Bấm **Test Connection** $\rightarrow$ mọi thao tác `ENCRYPT`, `DECRYPT`, `SIGN`, `VERIFY` sẽ tự động ghi vào `dbo.History`.

*Lưu ý: Khi chưa kết nối SQL Server, tất cả các form mã hóa/ký số vẫn hoạt động bình thường và hiển thị trạng thái `(Chưa kết nối SQL Server - chưa lưu lịch sử)`.*
