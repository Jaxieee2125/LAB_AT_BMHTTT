# BÁO CÁO THỰC HÀNH LAB 3
# HỌC PHẦN: AN TOÀN VÀ BẢO MẬT THÔNG TIN
## CHỦ ĐỀ: MÃ HÓA KHÓA CÔNG KHAI
**Công nghệ:** Java Swing (NetBeans GUI Builder compatible) – Apache Maven – Microsoft SQL Server  
**Package:** `week_03` | **Main Form:** `week_03.frm_Menu`

---

## I. THÔNG TIN CHUNG

- **Môn học:** An toàn và Bảo mật Thông tin
- **Bài thực hành:** Lab 03 – Mã hóa khóa công khai (RSA, ECC, Hệ mã lai RSA + AES, Chữ ký số ECDSA, SQL Server)
- **Mục tiêu:**
  1. Hiểu và cài đặt thuật toán mã hóa bất đối xứng RSA với đệm `RSA/ECB/OAEPWithSHA-256AndMGF1Padding` (2048 bit và 3072 bit), nắm rõ giới hạn độ dài bản rõ.
  2. Hiểu và cài đặt sơ đồ mã hóa đường cong Elliptic (ECC) theo chuẩn ECIES trên đường cong `secp256r1` (ECDH + HKDF-SHA256 + AES-256-GCM).
  3. Cài đặt hệ mã lai kết hợp RSA-2048 (bọc khóa phiên AES ngẫu nhiên 32 byte) và AES-256-GCM (mã hóa văn bản dài và xác thực toàn vẹn dữ liệu).
  4. Cài đặt chữ ký số ECDSA (`SHA256withECDSA`, đường cong `secp256r1`) hỗ trợ ký bằng khóa riêng, xác minh bằng khóa công khai và xuất/nhập cặp khóa qua tệp văn bản.
  5. Tích hợp Microsoft SQL Server lưu vết thao tác (`ENCRYPT`, `DECRYPT`, `SIGN`, `VERIFY`) vào bảng `dbo.History` qua `PreparedStatement`.

---

## II. BỘ DỮ LIỆU KIỂM THỬ BẮT BUỘC (BẢNG 3.1)

Toàn bộ các thuật toán và kịch bản kiểm thử bắt buộc đã được kiểm chứng qua bộ test tự động JUnit 5 (`PublicKeyCryptoTest.java`) và chạy thực tế trên `RSADemo`:

| Bài | Thuật toán | Dữ liệu kiểm thử | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
|:---:|:---|:---|:---|:---|:---:|
| **3.1 & 3.2** | **RSA (OAEP-SHA256)** | `HELLO RSA` (2048 và 3072 bit) | Giải mã đúng bản rõ; độ dài Base64 lần lượt 344 và 512 ký tự | 2048 bit: `344` ký tự, khôi phục `true`; 3072 bit: `512` ký tự, khôi phục `true`; vượt 190 byte báo lỗi | **ĐẠT** |
| **3.3** | **ECC (ECIES)** | `HELLO ECC` | Giải mã đúng; đổi khóa (khóa sai) $\rightarrow$ thất bại | Giải mã ra `HELLO ECC`; đổi khóa mới ném `AEADBadTagException`; khóa công khai Base64 dài 124 ký tự | **ĐẠT** |
| **3.4** | **RSA + AES** | Văn bản tiếng Việt dài > 1.000 ký tự | Giải mã đúng toàn văn; sửa 1 ký tự bản mã $\rightarrow$ thất bại | Giải mã đúng 100% văn bản > 1.500 ký tự; sửa 1 ký tự bản mã ném `AEADBadTagException` | **ĐẠT** |
| **3.5** | **ECDSA** | `THONG DIEP A` | `VALID` khi chưa sửa; `INVALID` sau khi sửa thông điệp hoặc đổi khóa | `THONG DIEP A` $\rightarrow$ `true` (`VALID`); đổi thành `THONG DIEP B` hoặc đổi khóa $\rightarrow$ `false` (`INVALID`) | **ĐẠT** |
| **SQL** | **SQL Server** | Bảng `dbo.History` trong `LAB3_MaHoaKhoaCongKhai` | Lưu vết lịch sử với `PreparedStatement` | Kiểm tra script SQL, schema và validation của `DbConfig`/`HistoryDao` thành công | **ĐẠT** |

---

## III. BẢNG GHI KẾT QUẢ BÀI 3.1 (BẢNG 3.7)

Kết quả chạy thực tế chương trình console `week_03.RSADemo` với đầu vào `HELLO RSA`:

| Kích thước khóa | Thời gian tạo khóa (ms) | Độ dài khóa công khai Base64 | Độ dài bản mã Base64 | Giới hạn bản rõ |
|:---|:---|:---|:---|:---|
| **2048 bit** | 482 ms | 392 ký tự | 344 ký tự | 190 byte |
| **3072 bit** | 599 ms | 564 ký tự | 512 ký tự | 318 byte |

**Nhận xét:**
- Thời gian sinh khóa RSA-3072 lớn hơn RSA-2048 và kích thước bản mã tăng từ 344 lên 512 ký tự Base64.
- Vì RSA-OAEP (SHA-256) tiêu tốn $2 \times 32 + 2 = 66$ byte cho phần đệm, bản rõ tối đa chỉ đạt $k/8 - 66$ byte (190 byte với 2048 bit, 318 byte với 3072 bit). Ngoài ra, mỗi lần mã hóa cùng chuỗi `HELLO RSA` đều sinh bản mã khác nhau nhờ tính ngẫu nhiên của OAEP.

---

## IV. CHI TIẾT CÀI ĐẶT CÁC BÀI THỰC HÀNH

### 1. Lớp dùng chung (`CryptoSupport.java`, `FileTextIO.java`, `DbConfig.java`, `HistoryDao.java`)
- **`CryptoSupport`:** Cung cấp các hàm chuyển đổi Base64 (`b64`/`unb64`), UTF-8, `concat`/`slice` có kiểm tra biên, mã hóa/giải mã `AES/GCM/NoPadding` (khóa 32 byte, nonce 12 byte, tag 16 byte), hàm dẫn xuất khóa `HKDF-SHA256` (RFC 5869) và đọc/ghi tệp khóa chuẩn `PUBLIC=...\nPRIVATE=...`.
- **`FileTextIO`:** Hộp thoại mở/lưu tệp `.txt` UTF-8 dùng `JFileChooser`.
- **`DbConfig` & `HistoryDao`:** Mật khẩu kết nối SQL Server giữ bằng `char[]` trong RAM (không lưu xuống mã nguồn hay đĩa). Truy vấn `INSERT` và `SELECT` sử dụng `PreparedStatement` tham số hóa chống SQL Injection. Bảng `dbo.History` chỉ lưu `Algorithm`, `Operation`, `InputLength`, `Success`, tuyệt đối không lưu bản rõ hoặc khóa.

### 2. Bài 3.1 & 3.2 – RSA (`RSACipher.java`, `RSADemo.java`, `frm_RSA.java`)
- Dùng `RSA/ECB/OAEPWithSHA-256AndMGF1Padding` với `OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT)`.
- Hỗ trợ chọn kích thước khóa `2048` hoặc `3072` bit, đo thời gian tạo khóa và kiểm tra giới hạn byte trước khi mã hóa.

### 3. Bài 3.3 – ECC (`ECCCipher.java`, `frm_ECC.java`)
- Dùng đường cong `secp256r1` (P-256), khóa công khai X.509 dài 91 byte (124 ký tự Base64).
- Mỗi lần mã hóa sinh một cặp khóa tạm (*ephemeral*), tính bí mật chung `ECDH`, dẫn xuất khóa AES-256 qua `HKDF-SHA256` với `salt` 16 byte ngẫu nhiên, mã hóa bằng AES-GCM với `nonce` 12 byte.
- Hỗ trợ **Save Keys** / **Load Keys** ra tệp `ecc_keys.txt`. Khi giải mã bằng khóa riêng khác hoặc sửa bản mã, AES-GCM ném `AEADBadTagException: Tag mismatch`.

### 4. Bài 3.4 – Hệ mã lai RSA + AES (`RSA_AES_Cipher.java`, `frm_RSA_AES.java`)
- Khắc phục giới hạn kích thước bản rõ của RSA:
  - Sinh khóa phiên AES ngẫu nhiên 32 byte + nonce 12 byte.
  - Mã hóa toàn bộ văn bản dài bằng `AES-256-GCM`.
  - Dùng `RSA-2048` (`OAEP-SHA256`) mã hóa riêng khóa phiên AES 32 byte thành khối 256 byte.
  - Ghép bản mã theo cấu trúc: `Base64(wrapped 256 byte || nonce 12 byte || AES-GCM ciphertext + tag)`.
- Form `frm_RSA_AES` có nút **Sửa 1 ký tự bản mã** (`btn_tamper`) đảo 1 ký tự ở giữa chuỗi Base64 để minh họa cơ chế kiểm tra toàn vẹn của AES-GCM.

### 5. Bài 3.5 – Chữ ký số ECDSA (`ECCSignature.java`, `frm_ECC_Signature.java`)
- Dùng `SHA256withECDSA` trên đường cong `secp256r1`.
- Ký bằng khóa riêng (`sign`) và xác minh bằng khóa công khai (`verify`), hiển thị kết quả `VALID` (xanh lá) hoặc `INVALID` (đỏ).
- Hỗ trợ chế độ 2 bên: nếu tệp khóa chỉ có `PUBLIC=...` (dòng `PRIVATE=` rỗng), bên nhận vẫn `Verify` được nhưng nút `Sign` sẽ báo `"Chưa có khóa riêng."`.

---

## V. KẾT LUẬN

1. Hoàn thành đầy đủ các module và biểu mẫu Swing (`frm_Menu`, `frm_RSA`, `frm_ECC`, `frm_RSA_AES`, `frm_ECC_Signature`, `frm_KetNoiSQL`, `frm_LichSu`) cùng chương trình console `RSADemo` theo đúng hướng dẫn `LAB3_HuongDan.pdf`.
2. Đã đóng gói và kiểm thử thành công bằng Apache Maven (`mvn clean test package`) với 5/5 test case trong `PublicKeyCryptoTest` đạt kết quả PASS.
