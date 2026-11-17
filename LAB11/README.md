# LAB 2: MÃ HÓA ĐỐI XỨNG HIỆN ĐẠI
**Môn học:** An toàn và Bảo mật Thông tin  
**Công nghệ:** Java Swing (NetBeans GUI Builder compatible) – Apache Maven – Microsoft SQL Server – Python Tkinter  
**Package:** `week_02`  
**Lớp chính:** `week_02.frm_Menu`

---

## 1. Cấu trúc Project

```
LAB11/
├── 03_SQL_SERVER/
│   ├── 01_Tao_CSDL.sql             # Tạo database LAB2_MaHoaHienDai & các bảng
│   ├── 02_Tao_Tai_Khoan_SQL.sql    # Tạo login/user lab2_user (mật khẩu: LabUser@2026)
│   └── 03_Kiem_Tra_Du_Lieu.sql     # Script kiểm tra dữ liệu app_users và crypto_history
├── LAB2_Python/
│   └── aes_cbc_gui.py              # Bài nâng cao 02: AES-256-CBC bằng Python Tkinter
├── src/
│   ├── main/java/week_02/
│   │   ├── CipherUtil.java         # Tiện ích chuyển đổi UTF-8, Base64, Hex, IV, PBKDF2
│   │   ├── FileTextIO.java         # Tiện ích đọc / ghi file .txt (UTF-8)
│   │   ├── DbConfig.java           # Quản lý kết nối SQL Server (an toàn bộ nhớ)
│   │   ├── HistoryDao.java         # Ghi/đọc lịch sử dbo.crypto_history (PreparedStatement)
│   │   ├── UserDao.java            # Đăng ký / đăng nhập với salt 16B & PBKDF2 32B
│   │   ├── DESCipher.java          # Thuật toán DES (CBC + PKCS5Padding + IV ngẫu nhiên)
│   │   ├── frm_DES.java/.form      # Giao diện mã hóa DES
│   │   ├── TripleDESCipher.java    # Thuật toán TripleDES (DESede/CBC/PKCS5Padding, khóa 24B)
│   │   ├── frm_TripleDES.java/.form# Giao diện mã hóa TripleDES
│   │   ├── AESCipher.java          # Thuật toán AES-256 (GCM + NoPadding + Tag 16B chống sửa)
│   │   ├── frm_AES.java/.form      # Giao diện mã hóa AES + Đăng ký / Đăng nhập
│   │   ├── RC4Cipher.java          # Thuật toán mã dòng RC4 (KSA + PRGA, xuất HEX)
│   │   ├── frm_RC4.java/.form      # Giao diện mã dòng RC4
│   │   ├── TwofishCipher.java      # Thuật toán Twofish (BouncyCastle CBC + PKCS7)
│   │   ├── frm_Twofish.java/.form  # Giao diện Twofish (có nút Generate IV)
│   │   ├── AESCTRCipher.java       # Bài nâng cao 01: AES-256 chế độ CTR (không đệm)
│   │   ├── frm_AES_CTR.java/.form  # Giao diện AES-CTR (Generate Key, Generate Nonce)
│   │   ├── frm_KetNoiSQL.java/.form# Giao diện cấu hình & kiểm tra kết nối SQL
│   │   ├── frm_LichSu.java/.form   # Giao diện xem lịch sử thao tác JTable
│   │   └── frm_Menu.java/.form     # Menu chính điều hướng toàn bộ bài Lab
│   └── test/java/week_02/
│       └── ModernCipherTest.java   # Bộ kiểm thử tự động JUnit 5 đầy đủ 8 testcases
├── pom.xml                         # Cấu hình Maven, JDK 17, mssql-jdbc, BouncyCastle, JUnit 5
├── BaoCao_Lab2.md                  # Báo cáo thực hành chi tiết theo mẫu
└── README.md                       # Hướng dẫn cài đặt và sử dụng
```

---

## 2. Hướng dẫn Biên dịch và Chạy ứng dụng Java

### Yêu cầu môi trường
- **JDK:** OpenJDK 17 trở lên (`java -version`)
- **Maven:** Apache Maven 3.8+ (`mvn -version`)
- **IDE:** Có thể dùng **Apache NetBeans 20+**, **VS Code**, **IntelliJ IDEA** hoặc dòng lệnh.

### Các lệnh với Maven:
1. **Biên dịch dự án:**
   ```bash
   mvn clean compile
   ```
2. **Chạy bộ kiểm thử tự động (JUnit 5):**
   ```bash
   mvn test
   ```
3. **Chạy ứng dụng từ Menu chính (`frm_Menu`):**
   ```bash
   mvn exec:java
   ```
4. **Đóng gói file JAR thực thi:**
   ```bash
   mvn package
   ```
   Sau khi đóng gói, chạy file JAR:
   ```bash
   java -jar target/LAB2_MaHoaHienDai-1.0-SNAPSHOT.jar
   ```

---

## 3. Hướng dẫn Chạy ứng dụng Python (Bài nâng cao 02)

### Yêu cầu môi trường
- **Python:** 3.10 trở lên (`python --version` hoặc `py --version`)
- **Cài thư viện mật mã:**
  ```bash
  python -m pip install cryptography
  ```

### Các lệnh thực thi:
1. **Chạy bộ tự kiểm thử tự động (Self-test):**
   ```bash
   python LAB2_Python/aes_cbc_gui.py --self-test
   ```
   *Kết quả mong đợi:* `SELF-TEST OK: 4 thông điệp mã hóa/giải mã đúng, sai khóa bị phát hiện.`

2. **Chạy giao diện đồ họa Tkinter:**
   ```bash
   python LAB2_Python/aes_cbc_gui.py
   ```

---

## 4. Cấu hình Microsoft SQL Server (Bài 2.3 & Lịch sử)

1. Mở **SQL Server Configuration Manager**:
   - Chuyển `Protocols for SQLEXPRESS` (hoặc instance tương ứng) $\rightarrow$ `TCP/IP` = **Enabled**.
   - Mục `IPAll`: đặt `TCP Port` = `14333` (hoặc cổng cấu hình của bạn), xóa trắng ô `TCP Dynamic Ports`.
   - Khởi động lại dịch vụ SQL Server.
2. Mở **SSMS** (SQL Server Management Studio), kết nối quyền Windows Authentication và chạy lần lượt 2 script trong thư mục `03_SQL_SERVER/`:
   - `01_Tao_CSDL.sql`
   - `02_Tao_Tai_Khoan_SQL.sql`
3. Trên ứng dụng Java, mở form **Kết nối SQL Server** (hoặc nút Kết nối SQL Server trên form Menu / AES):
   - **Server:** `127.0.0.1`
   - **Port:** `14333` (hoặc cổng SQL đang chạy trên máy)
   - **Database:** `LAB2_MaHoaHienDai`
   - **User:** `lab2_user`
   - **Password:** `LabUser@2026`
   - Bấm **Test Connection** để kiểm tra kết nối.
4. Khi đã kết nối thành công:
   - Form **2.3 AES + Login** cho phép Đăng ký tài khoản và Đăng nhập (cấp mã Ticket phiên làm việc).
   - Mọi thao tác Encrypt/Decrypt trên các form đều được ghi nhận an toàn vào bảng `dbo.crypto_history`.
   - Mở form **Xem lịch sử** để xem bảng theo dõi theo thời gian thực.

---

## 5. Bảng Dữ liệu Kiểm thử Chuẩn (Theo Bảng 2.1 PDF)

| Bài | Thuật toán | Dữ liệu thử nghiệm | Kết quả mong đợi |
|:---|:---|:---|:---|
| **2.1** | **DES** | Plaintext: `"Xin chào Lab 2 - Mã hóa hiện đại!"`, Key: `12345678` | Decrypt(Encrypt(x)) = x; Mỗi lần Encrypt ra chuỗi Base64 khác nhau do IV ngẫu nhiên. |
| **2.2** | **TripleDES** | Key: `123456789012345678901234` (24 ký tự) | Decrypt(Encrypt(x)) = x; Thử Key 23 ký tự $\rightarrow$ báo lỗi ngoại lệ. |
| **2.3** | **AES** | Đăng ký tài khoản mới $\rightarrow$ Đăng nhập | Login thành công, cấp Ticket 128 bit; Dữ liệu lưu vào `dbo.app_users` và `dbo.crypto_history`. Sửa 1 ký tự ciphertext $\rightarrow$ AEADBadTagException. |
| **2.4** | **RC4** | Plaintext: `Plaintext`, Key: `Key` | Bản mã HEX đúng chuẩn: `BBF316E8D940AF0AD3`. |
| **2.5** | **Twofish** | Key: `Twofish@Lab2`, IV sinh bằng Generate IV | Giải mã đúng; Save File rồi Open File khôi phục nguyên vẹn IV và bản mã. |
| **2.6.1**| **AES-CTR** | Key + Nonce ngẫu nhiên qua nút Generate | Giải mã đúng; Độ dài byte bản mã = độ dài byte bản rõ (không đệm). |
| **2.6.2**| **AES-CBC (Python)**| Văn bản dài tiếng Việt | Giải mã đúng toàn văn; chạy `--self-test` in `SELF-TEST OK`. |
