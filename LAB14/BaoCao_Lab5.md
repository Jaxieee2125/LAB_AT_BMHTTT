# BÁO CÁO THỰC HÀNH LAB 5

- Học phần: An toàn và Bảo mật Thông tin
- Chủ đề: Hàm băm (MD5, SHA), kiểm tra toàn vẹn tệp, chứng chỉ số X.509 tự ký và băm mật khẩu BCrypt
- Công nghệ: Java 17, Swing (NetBeans GUI Builder), Apache Maven, BouncyCastle 1.78.1, jBCrypt 0.4, Microsoft SQL Server JDBC 12.8.1
- Package: `week_05` | Form chính: `week_05.frm_Menu`

## I. Mục tiêu thực hành

1. Cài đặt hàm băm một chiều MD5 (128 bit) và họ SHA (SHA-1 160 bit, SHA-256 256 bit, SHA-512 512 bit) trên chuỗi UTF-8, quan sát tính cố định độ dài và hiệu ứng tuyết lở.
2. Cài đặt kiểm tra toàn vẹn tệp bằng SHA-256 đọc theo khối 8 KB (`FileHashUtil`), xuất tệp `.sha256` và đối chiếu `MATCH`/`MISMATCH` với công cụ `certutil` trên Windows.
3. Tạo chứng chỉ X.509 tự ký (RSA 2048 bit, chữ ký `SHA256withRSA`, hiệu lực 365 ngày) bằng thư viện BouncyCastle (`SSLUtil`), xuất định dạng PEM và kiểm tra bằng `certutil -dump`.
4. Cài đặt băm và xác minh mật khẩu bằng BCrypt với `cost = 12` (`BCryptUtil`), kèm đăng ký và đăng nhập lưu chuỗi băm `$2a$12$...` vào SQL Server qua `PreparedStatement`.

## II. Kết quả kiểm thử bắt buộc (Bảng 5.1 và Bảng 5.8)

Các giá trị bên dưới thu được từ chạy thực tế chương trình trên dữ liệu kiểm thử trong hướng dẫn thực hành (`UTF-8`):

| Đầu vào | MD5 (32 ký tự HEX) | SHA-1 (40 ký tự HEX) | SHA-256 (64 ký tự HEX) | SHA-512 (16 ký tự đầu / tổng 128 ký tự) |
|:---|:---|:---|:---|:---|
| `abc` | `900150983cd24fb0d6963f7d28e17f72` | `a9993e364706816aba3e25717850c26c9cd0d89d` | `ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad` | `ddaf35a193617aba...` (128 ký tự) |
| `abd` | `4911e516e5aa21d327512e0c8b197616` | `cb4cc28df0fdbe0ecf9d9662e294b118092a5735` | `a52d159f262b2c6ddb724a61840befc36eb30c88877a4030b65cbe86298449c9` | `1a9840c27a5cf22d...` (128 ký tự) |
| `An toàn và bảo mật thông tin` | `26a24850329935a9d4146f3ea9ed5949` | `9cf0b1670722c4e36d874dae3690b2133bb25fe8` | `666bc6674f083a1cbb42ea8b13e787ba73246a8b4e06c4fbdfe042673799f76d` | `611168c70d4a94ac...` (128 ký tự) |
| `""` (chuỗi rỗng) | `d41d8cd98f00b204e9800998ecf8427e` | (không thuộc Bảng 5.1) | (không thuộc Bảng 5.1) | (không thuộc Bảng 5.1) |

Nhận xét:
- Khi đổi 1 ký tự từ `abc` sang `abd`, toàn bộ 4 giá trị băm thay đổi hoàn toàn ở mọi vị trí bit (hiệu ứng tuyết lở).
- Chuỗi tiếng Việt có dấu `An toàn và bảo mật thông tin` được mã hóa sang byte UTF-8 trước khi băm nên đầu ra vẫn giữ nguyên độ dài cố định (32, 40, 64, 128 ký tự HEX).

## III. Kết quả thực nghiệm từng bài

### 1. Bài 5.3: Kiểm tra toàn vẹn tệp tin (`FileHashUtil` và `frm_FileHash`)
- Tạo tệp mẫu `hopdong.txt` (UTF-8) chứa nội dung `Hợp đồng số 01/2026. Bên A trả cho bên B 10.000.000 đồng.`.
- Giá trị SHA-256 tính bởi `FileHashUtil.sha256` là `b4ec0e76b621ad4ac438ead1a74b56a6e9031f11ba59e92eb972d8792e68f21e`, khớp hoàn toàn với kết quả từ lệnh `certutil -hashfile hopdong.txt SHA256` trên Windows.
- Sau khi lưu tệp sidecar `hopdong.txt.sha256`, kết quả kiểm tra trả về `MATCH`. Khi sửa `10.000.000` thành `90.000.000`, kết quả chuyển thành `MISMATCH`; khi khôi phục lại nội dung ban đầu, kết quả trở lại `MATCH`.

### 2. Bài 5.4: Chứng chỉ X.509 tự ký (`SSLUtil` và `frm_SSL`)
- Đầu vào: `CN=lab5.local`, `O=Truong Dai hoc`, `OU=Khoa CNTT`, `L=Ho Chi Minh`, `ST=Ho Chi Minh`, `C=VN`.
- Kết quả chạy thực tế và kiểm tra bằng `certutil -dump lab5_certificate.crt`:
  - Version: `3`
  - Subject và Issuer: `C=VN, ST=Ho Chi Minh, L=Ho Chi Minh, OU=Khoa CNTT, O=Truong Dai hoc, CN=lab5.local` (trùng khớp vì là chứng chỉ tự ký)
  - Serial (lần chạy kiểm thử): `95ADEF794801EE99`
  - Thời hạn hiệu lực: `Tue Dec 08 13:37:49 ICT 2026` đến `Wed Dec 08 13:38:49 ICT 2027` (365 ngày)
  - Thuật toán chữ ký và khóa: `SHA256withRSA`, khóa RSA `2048 bit`
  - Vân tay SHA-256 (khớp giữa `SSLUtil.fingerprint` và `Cert Hash(sha256)` của `certutil`): `55deabb73ee833a02f5debdfcd4f771a7024f3f579fb24a47551e71151d6ac79`
  - Kết quả kiểm tra từ `certutil`: `Signature matches Public Key` và `Root Certificate: Subject matches Issuer`.

### 3. Bài 5.5: Băm mật khẩu bằng BCrypt (`BCryptUtil` và `frm_BCrypt`)
- Thực nghiệm băm mật khẩu `MatKhau@123` với `cost = 12` hai lần liên tiếp:
  - Lần 1 (302 ms): `$2a$12$MPRGV/MCXIZ6tueMiNjXX.xYrmR6L/2TvPE7qTsQlLHQgKA8a15KG`
  - Lần 2 (289 ms): `$2a$12$NV.DzK16uBqq40vLVEPWvujYNIHquDgyQOSOkx3cqLfZQMtHvcEdK`
- Cả hai chuỗi đều có độ dài 60 ký tự, mang salt khác nhau và cùng xác minh thành công (`true`) với `MatKhau@123`, trả về `false` với `MatKhau@124`. Mật khẩu ngắn hơn 8 ký tự (`123`) bị từ chối với thông báo `Mật khẩu phải có ít nhất 8 ký tự.`.

### 4. Kiểm thử tự động JUnit 5 và giao diện Swing
Kết quả chạy `mvn clean test package`: **6/6 testcase PASS** (0 Failures, 0 Errors, 0 Skipped) trong `HashCertBCryptTest`:
1. Kiểm tra vector chuẩn MD5, SHA-1, SHA-256, SHA-512, hiệu ứng tuyết lở và văn bản UTF-8 dài.
2. Kiểm tra `FileHashUtil` phát hiện thay đổi nội dung tệp, báo lỗi khi thiếu tệp `.sha256` và đọc tệp lớn hơn bộ đệm 8 KB.
3. Kiểm tra `SSLUtil` tạo chứng chỉ X.509 RSA 2048 bit, định dạng PEM và kiểm tra ràng buộc `CN`, `C`.
4. Kiểm tra `BCryptUtil` sinh salt ngẫu nhiên, xác minh đúng/sai mật khẩu và từ chối mật khẩu dưới 8 ký tự.
5. Kiểm tra ràng buộc đầu vào `DbConfig`, bảng `HistoryDao.emptyModel()` (6 cột chỉ đọc) và kiểm tra hợp lệ của `UserDao`.
6. Kiểm tra tương tác trực tiếp trên Swing EDT cho tất cả 8 form (`frm_Menu` mở 7 form con, đóng form con bằng phím `Escape`, bấm nút tính toán trên `frm_MD5`, `frm_SHA`, `frm_FileHash`, `frm_SSL`, `frm_BCrypt`, `frm_KetNoiSQL`, `frm_LichSu`).

### 5. Trạng thái kiểm tra SQL Server trên máy cục bộ
- Đã hoàn thiện 3 tệp SQL (`01_TAO_CSDL.sql`, `02_TAO_TAI_KHOAN.sql`, `03_KIEM_TRA.sql`) cùng lớp `DbConfig`, `HistoryDao`, `UserDao` dùng `PreparedStatement`.
- Chưa chạy kết nối JDBC trực tiếp vào SQL Server trên máy hiện tại vì dịch vụ `MSSQLSERVER01` đang dùng cổng động `50769` và chỉ bật Windows Authentication (`LoginMode = 1`), chưa mở cổng `14333` và Mixed Mode. Các kịch bản xác thực cấu hình và trạng thái chưa kết nối đã được kiểm tra qua JUnit 5; sinh viên cần cấu hình TCP `14333` + Mixed Mode trong Configuration Manager/SSMS rồi chạy script trước khi bấm **Test Connection**.

## IV. Kết luận

1. Toàn bộ project Maven `LAB5_HamBam` (package `week_05`) đã được xây dựng đầy đủ gồm 10 lớp xử lý/DAO theo hướng dẫn, lớp tiện ích giao diện `UiSupport` và 8 cặp form `.java`/`.form` tương thích NetBeans GUI Builder.
2. Bộ kiểm thử `mvn clean test package` vượt qua 6/6 bài test, đồng thời kết quả băm tệp và chứng chỉ X.509 đã được đối chiếu trùng khớp với công cụ `certutil` của Windows.
