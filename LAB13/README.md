# LAB 4: TRAO ĐỔI KHÓA DIFFIE–HELLMAN VÀ TCP SOCKET
**Môn học:** An toàn và Bảo mật Thông tin  
**Công nghệ:** Java Swing (NetBeans GUI Builder compatible) – Apache Maven – TCP Socket – Microsoft SQL Server  
**Package:** `week_04`  
**Lớp chính:** `week_04.frm_Menu`

---

## 1. Cấu trúc Project

```
LAB13/
├── 03_SQL_SERVER/
│   ├── 01_Tao_CSDL.sql             # Tạo database LAB4_DHSocket & bảng dbo.EventHistory
│   ├── 02_Tao_User_SQL.sql         # Tạo login & user lab4_user (mật khẩu: LabUser@2026)
│   └── 03_Kiem_Tra.sql             # Script kiểm tra nhật ký sự kiện và tổng số dòng
├── src/
│   ├── main/java/week_04/
│   │   ├── CryptoUtil.java         # Diffie-Hellman 2048 bit, SHA-256 fingerprint, DES-CBC, AES-GCM
│   │   ├── LocalExchange.java      # Kênh trao đổi tệp cục bộ data_lab4 (A.pub, B.pub, A.txt, B.txt)
│   │   ├── FileTextIO.java         # Tiện ích đọc / ghi tệp .txt (UTF-8)
│   │   ├── DbConfig.java           # Quản lý kết nối SQL Server (lưu mật khẩu bằng char[] trong RAM)
│   │   ├── HistoryDao.java         # Ghi/đọc lịch sử dbo.EventHistory (PreparedStatement)
│   │   ├── frm_Alice.java/.form    # Bài 4.1: Giao diện Diffie-Hellman phía Alice
│   │   ├── frm_Bob.java/.form      # Bài 4.1: Giao diện Diffie-Hellman phía Bob
│   │   ├── frm_DESCS.java/.form    # Bài 4.1: Mã hóa DES bằng khóa chung của Alice / Bob
│   │   ├── SocketProtocol.java     # Bài 4.2: Bắt tay DH qua TCP Socket & kênh AES-GCM
│   │   ├── socket_Server.java      # Bài 4.2: TCP Socket Server chạy dòng lệnh (CLI)
│   │   ├── socket_Client.java      # Bài 4.2: TCP Socket Client chạy dòng lệnh (CLI)
│   │   ├── ServerWorker.java       # Bài 4.2: Luồng nền cho frm_socket_Server
│   │   ├── frm_socket_Server.java/.form # Bài 4.2: Giao diện Socket Server
│   │   ├── frm_socket_Client.java/.form # Bài 4.2: Giao diện Socket Client
│   │   ├── frm_KetNoiSQL.java/.form# Giao diện cấu hình & kiểm tra kết nối SQL Server
│   │   ├── frm_LichSu.java/.form   # Giao diện xem lịch sử sự kiện JTable
│   │   └── frm_Menu.java/.form     # Menu chính điều hướng toàn bộ bài Lab 4
│   └── test/java/week_04/
│       └── DiffieHellmanSocketTest.java # Bộ kiểm thử tự động JUnit 5 (5 testcases)
├── pom.xml                         # Cấu hình Maven, JDK 17, mssql-jdbc, JUnit 5
├── BaoCao_Lab4.md                  # Báo cáo thực hành chi tiết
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
3. **Chạy giao diện Menu chính (`frm_Menu`):**
   ```bash
   mvn exec:java
   ```
4. **Chạy bài 4.2 chế độ dòng lệnh (2 cửa sổ terminal riêng):**
   - Terminal 1 (chạy Server trước):
     ```bash
     mvn exec:java "-Dexec.mainClass=week_04.socket_Server"
     ```
   - Terminal 2 (chạy Client sau):
     ```bash
     mvn exec:java "-Dexec.mainClass=week_04.socket_Client"
     ```
5. **Đóng gói và chạy JAR:**
   ```bash
   mvn package
   java -jar target/LAB4_DHSocket-1.0-SNAPSHOT.jar
   ```

---

## 3. Cấu hình Microsoft SQL Server

1. Trong **SQL Server Configuration Manager**:
   - Bật **TCP/IP = Enabled** cho instance SQL Server.
   - Ở tab **IPAll**, đặt **TCP Port = `14333`**, xóa trống **TCP Dynamic Ports**, rồi khởi động lại dịch vụ SQL Server.
2. Trong **SSMS**, bật **SQL Server and Windows Authentication mode (Mixed Mode)** và khởi động lại dịch vụ.
3. Chạy lần lượt các script trong `03_SQL_SERVER/`:
   - `01_Tao_CSDL.sql`
   - `02_Tao_User_SQL.sql`
4. Trong ứng dụng Java (`frm_Menu` $\rightarrow$ **Kết nối SQL Server**):
   - **Server:** `127.0.0.1`
   - **Port:** `14333`
   - **Database:** `LAB4_DHSocket`
   - **User:** `lab4_user`
   - **Password:** `LabUser@2026`
   - Bấm **Test Connection** $\rightarrow$ mọi thao tác của `Alice`, `Bob`, `DESCS`, `Server`, `Client` sẽ tự động ghi vào `dbo.EventHistory`.

*Lưu ý: Khi chưa kết nối SQL Server, tất cả các form và socket vẫn hoạt động bình thường và hiển thị trạng thái `(Chưa kết nối SQL Server - chưa lưu lịch sử)`.*
