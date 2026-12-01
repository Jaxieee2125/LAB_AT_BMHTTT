# BÁO CÁO THỰC HÀNH LAB 4
# HỌC PHẦN: AN TOÀN VÀ BẢO MẬT THÔNG TIN
## CHỦ ĐỀ: TRAO ĐỔI KHÓA DIFFIE–HELLMAN VÀ TCP SOCKET
**Công nghệ:** Java Swing (NetBeans GUI Builder compatible) – Apache Maven – TCP Socket – Microsoft SQL Server  
**Package:** `week_04` | **Main Form:** `week_04.frm_Menu`

---

## I. THÔNG TIN CHUNG

- **Môn học:** An toàn và Bảo mật Thông tin
- **Bài thực hành:** Lab 04 – Giao thức trao đổi khóa Diffie–Hellman (Alice – Bob – DESCS) và kênh truyền bảo mật qua TCP Socket (DH + AES-256/128-GCM)
- **Mục tiêu:**
  1. Hiểu và cài đặt giao thức trao đổi khóa Diffie–Hellman 2048 bit giữa hai bên Alice và Bob (`frm_Alice`, `frm_Bob`), sử dụng chung tham số $(p, g)$, đối chiếu dấu vân tay SHA-256 (16 ký tự HEX) và dẫn xuất khóa DES 8 byte.
  2. Chứng minh khóa chung của Alice (`A.txt`) và Bob (`B.txt`) trùng khớp tuyệt đối thông qua biểu mẫu `frm_DESCS` (Alice mã hóa $\rightarrow$ Bob giải mã).
  3. Thiết kế giao thức bắt tay Diffie–Hellman qua TCP Socket (`SocketProtocol`) để tự động thiết lập khóa phiên AES-128-GCM cho mọi bản tin gửi giữa Client và Server ở cả chế độ dòng lệnh (`socket_Server`, `socket_Client`) và giao diện Swing bất đồng bộ (`ServerWorker`, `frm_socket_Server`, `frm_socket_Client`).
  4. Tích hợp Microsoft SQL Server (`dbo.EventHistory`) ghi lại vết sự kiện thao tác của các tác nhân (`Alice`, `Bob`, `DESCS`, `Server`, `Client`) mà không lưu bản rõ, khóa riêng hay bí mật chung.

---

## II. KẾT QUẢ KIỂM THỬ THỰC TẾ

### 1. Bộ kiểm thử tự động JUnit 5 (`DiffieHellmanSocketTest.java`)
Kết quả chạy `mvn test`: **5/5 testcase PASS (0 Failures, 0 Errors)**:

| STT | Kịch bản kiểm thử | Kết quả thực tế | Trạng thái |
|:---:|:---|:---|:---:|
| 1 | **4.1 Diffie–Hellman & DESCS** | Shared secret 256 byte của Alice và Bob trùng nhau; vân tay SHA-256 (16 ký tự HEX) giống nhau; khóa DES dẫn xuất 8 byte giống nhau; Alice mã hóa DES-CBC $\rightarrow$ Bob giải mã đúng; sửa 1 ký tự khóa giải mã thất bại | **ĐẠT** |
| 2 | **4.1 LocalExchange (`data_lab4`)** | Lưu và nạp lại chính xác khóa công khai `PublicKey` và khóa DES HEX; báo lỗi rõ ràng khi chưa có tệp `A.pub` hoặc `A.txt` | **ĐẠT** |
| 3 | **4.2 SocketProtocol (TCP localhost)** | Client và Server hoàn tất bắt tay DH, vân tay khóa AES hai bên trùng khớp; truyền thành công chuỗi ASCII và tiếng Việt Unicode có dấu qua AES-GCM; từ chối bản tin $> 16.000$ byte | **ĐẠT** |
| 4 | **4.2 ServerWorker & AES-GCM** | `ServerWorker` chạy ở luồng nền nhận kết nối, giải mã thông điệp và phát hiện ngắt kết nối; sửa 1 ký tự bản mã AES-GCM ném `AEADBadTagException` | **ĐẠT** |
| 5 | **SQL Server (`DbConfig` & `HistoryDao`)** | Schema bảng `dbo.EventHistory` (5 cột) và kiểm tra tham số kết nối (`Server`, `Port`, `Database`, `User`) hoạt động đúng | **ĐẠT** |

### 2. Kết quả chạy thực tế chế độ dòng lệnh (Bài 4.2 C)
Chạy `week_04.socket_Server` và `week_04.socket_Client` trên cổng TCP `12345`:

- **Output phía Client:**
  ```text
  CLIENT: da ket noi 127.0.0.1:12345 | khoa AES (van tay) = FF8FDD530169F507
  Nhap thong diep (exit de thoat):   Da gui ciphertext: v3yCGUE2DRKkbMpumGGZ+VAWLwp0i6MGHR8gmKavv5+liWB5fSvkIg==
  Nhap thong diep (exit de thoat):   Da gui ciphertext: j/bDUwQ+duSxkMBVgMMr9XhhRXu5DsSVK0czaL1L6/V7MnRcwfHIs0n/
  Nhap thong diep (exit de thoat): CLIENT: da ngat ket noi.
  ```
- **Output phía Server:**
  ```text
  SERVER: dang nghe cong TCP 12345 ...
  Client ket noi tu /127.0.0.1:64923 | khoa AES (van tay) = FF8FDD530169F507
    Ciphertext nhan duoc: v3yCGUE2DRKkbMpumGGZ+VAWLwp0i6MGHR8gmKavv5+liWB5fSvkIg==
    Plaintext giai ma   : Hello Server
    Ciphertext nhan duoc: j/bDUwQ+duSxkMBVgMMr9XhhRXu5DsSVK0czaL1L6/V7MnRcwfHIs0n/
    Plaintext giai ma   : Xin chao Lab 4
  Client da ngat ket noi. Cho client moi...
  ```
- **Nhận xét:** Vân tay khóa AES ở hai tiến trình Client và Server trùng khớp (`FF8FDD530169F507`). Mỗi thông điệp được mã hóa bằng AES-GCM với IV ngẫu nhiên 12 byte và tag xác thực 16 byte nên không thể đọc lén hoặc sửa đổi trên đường truyền.

---

## III. CHI TIẾT CÀI ĐẶT CÁC BÀI THỰC HÀNH

### 1. Các lớp xử lý và kết nối (`CryptoUtil`, `LocalExchange`, `FileTextIO`, `DbConfig`, `HistoryDao`)
- **`CryptoUtil`:**
  - `generateDhKeyPair()` tạo cặp khóa Diffie–Hellman 2048 bit (phía Alice/Server); `generateDhKeyPair(PublicKey peer)` trích xuất tham số `DHParameterSpec` $(p, g)$ từ khóa công khai của đối tác để sinh khóa tương ứng (phía Bob/Client).
  - `fingerprint(secret)` lấy 16 ký tự HEX đầu của `SHA-256(secret)` để đối chiếu chống tấn công người đứng giữa (MITM).
  - `deriveDesKey(secret)` băm `SHA-256("LAB4-DES" || secret)` lấy 8 byte đầu; `deriveAesKey(secret)` băm `SHA-256("LAB4-AES" || secret)` lấy 16 byte đầu.
  - Hỗ trợ `DES/CBC/PKCS5Padding` (kèm IV 8 byte) cho form `frm_DESCS` và `AES/GCM/NoPadding` (kèm IV 12 byte và tag 128 bit) cho kênh socket.
- **`LocalExchange`:** Trao đổi khóa công khai (`A.pub`, `B.pub`) và khóa DES dẫn xuất (`A.txt`, `B.txt`) trong thư mục `data_lab4`. Khóa riêng tuyệt đối chỉ nằm trong RAM.
- **`DbConfig` & `HistoryDao`:** Lưu thông tin kết nối bằng `char[]` trong bộ nhớ, thao tác bảng `dbo.EventHistory` qua `PreparedStatement` chống SQL Injection.

### 2. Bài 4.1 – Giao thức Diffie–Hellman (`frm_Alice`, `frm_Bob`, `frm_DESCS`)
- **Alice (`frm_Alice`):** Tạo cặp khóa DH 2048 bit và xuất `A.pub` $\rightarrow$ đọc `B.pub` $\rightarrow$ tính `Shared secret` và `Vân tay SHA-256` $\rightarrow$ xuất khóa DES ra `A.txt`.
- **Bob (`frm_Bob`):** Đọc `A.pub` để dùng chung $(p, g)$, tạo cặp khóa DH và xuất `B.pub` $\rightarrow$ đọc `A.pub` $\rightarrow$ tính `Shared secret` và `Vân tay SHA-256` $\rightarrow$ xuất khóa DES ra `B.txt`. Nếu Bob bấm Generate trước Alice, chương trình báo lỗi `"Chưa có tệp ...A.pub"`.
- **DESCS (`frm_DESCS`):** Nạp khóa DES từ `A.txt` hoặc `B.txt`, mã hóa bằng khóa Alice và giải mã bằng khóa Bob (hỗ trợ lưu/mở bản mã qua `FileTextIO`).

### 3. Bài 4.2 – Diffie–Hellman với TCP Socket (`SocketProtocol`, `ServerWorker`, CLI & Swing)
- **`SocketProtocol`:** Thực hiện bắt tay 2 chiều qua `DataInputStream`/`DataOutputStream` với timeout bắt tay 15 giây: Server gửi khóa công khai DH $\rightarrow$ Client sinh cặp khóa cùng $(p, g)$ và gửi khóa công khai lại $\rightarrow$ hai bên tính khóa phiên AES-GCM. Mỗi bản tin đi qua `Channel.send()`/`receive()` đều được mã hóa AES-GCM (giới hạn $\le 16.000$ byte UTF-8).
- **`ServerWorker` & `frm_socket_Server`:** Chạy vòng lặp `serverSocket.accept()` trên thread daemon nền (`server-<port>`) và cập nhật nhật ký vào `JTextArea` an toàn thông qua `SwingUtilities.invokeLater`, giúp giao diện không bị treo.
- **`frm_socket_Client`:** Kết nối tới Server IP & Port, gửi thông điệp tiếng Việt UTF-8 đã mã hóa qua kênh AES-GCM, cho phép ngắt kết nối và kết nối lại (mỗi phiên sinh khóa AES và dấu vân tay mới).

---

## IV. KẾT LUẬN

1. Toàn bộ dự án `LAB4_DHSocket` đã được xây dựng hoàn chỉnh theo đúng hướng dẫn trong `LAB4_HuongDan.pdf`, tương thích với Maven, JDK 17 và NetBeans GUI Builder (kèm đầy đủ 8 cặp tệp `.java` và `.form`).
2. Các kịch bản cốt lõi gồm trao đổi khóa Diffie–Hellman, kiểm chứng khóa DES chung, truyền tin bảo mật AES-GCM qua TCP Socket (cả CLI và Swing) và kiểm tra script SQL Server đều đã được thực thi và kiểm chứng thành công.
