# BÁO CÁO THỰC HÀNH LAB 2
# HỌC PHẦN: AN TOÀN VÀ BẢO MẬT THÔNG TIN
## CHỦ ĐỀ: MÃ HÓA ĐỐI XỨNG HIỆN ĐẠI
**Công nghệ:** Java Swing (NetBeans GUI Builder compatible) – Apache Maven – Microsoft SQL Server – Python Tkinter  
**Package:** `week_02` | **Main Form:** `week_02.frm_Menu`

---

## I. THÔNG TIN CHUNG

- **Môn học:** An toàn và Bảo mật Thông tin
- **Bài thực hành:** Lab 02 – Mã hóa đối xứng hiện đại
- **Mục tiêu:**
  1. Nắm vững cấu trúc khối và dòng của các hệ mật mã đối xứng hiện đại: DES, TripleDES (3DES), AES (Advanced Encryption Standard chế độ GCM và CTR), Twofish (BouncyCastle), và RC4.
  2. Hiểu rõ và áp dụng các chế độ vận hành khối: CBC (với Vector khởi tạo ngẫu nhiên IV), GCM (Authenticated Encryption với Galois/Counter Mode kèm tag 16 byte chống sửa đổi), và CTR (biến mã khối thành mã dòng không cần đệm padding).
  3. Áp dụng kỹ thuật sinh khóa an toàn từ mật khẩu người dùng bằng giải thuật PBKDF2-HMAC-SHA256 (120.000 vòng lặp) và hàm băm mật mã SHA-256.
  4. Tích hợp cơ sở dữ liệu Microsoft SQL Server lưu trữ tài khoản người dùng an toàn (không lưu plaintext password, lưu salt 16 byte + hash PBKDF2 32 byte) và ghi vết lịch sử mã hóa/giải mã (chỉ lưu độ dài dữ liệu, không lưu bản rõ hay khóa).
  5. Xây dựng ứng dụng nâng cao bằng ngôn ngữ Python với thư viện `cryptography` và giao diện Tkinter hỗ trợ tự kiểm thử tự động `--self-test`.

---

## II. BỘ DỮ LIỆU KIỂM THỬ BẮT BUỘC (BẢNG 2.1)

Toàn bộ các thuật toán và bài tập trong tài liệu đã được kiểm thử chéo tự động thông qua JUnit 5 (`ModernCipherTest.java`) và bộ test Python (`aes_cbc_gui.py --self-test`). Kết quả kiểm thử đạt 100%:

| Bài | Thuật toán | Dữ liệu thử nghiệm | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
|:---:|:---|:---|:---|:---|:---:|
| **2.1** | **DES** | Plaintext: `"Xin chào Lab 2 - Mã hóa hiện đại!"`, Key: `12345678` (8 byte) | Decrypt(Encrypt(x)) = x; Mỗi lần Encrypt ra bản mã khác nhau (IV 8 byte ngẫu nhiên) | Giải mã chính xác câu ban đầu; Mỗi lần bấm Encrypt sinh Base64 khác nhau | **ĐẠT** |
| **2.2** | **TripleDES** | Key: `123456789012345678901234` (đúng 24 ký tự ASCII) | Decrypt(Encrypt(x)) = x; Key 23 ký tự $\rightarrow$ báo lỗi ngoại lệ | Giải mã chính xác; Key 23 ký tự báo lỗi "Khóa DESede phải đúng 24 byte" | **ĐẠT** |
| **2.3** | **AES** | Đăng ký & Đăng nhập tài khoản mới; Plaintext tiếng Việt, Key: `MatKhauAES@2026` | Login thành công cấp Ticket 128 bit; Dữ liệu lưu vào `dbo.app_users` và `dbo.crypto_history`; Tag mismatch khi bị sửa | Đăng nhập cấp Ticket 32 ký tự HEX; Bắt lỗi AEADBadTagException khi sửa 1 bit ciphertext | **ĐẠT** |
| **2.4** | **RC4** | Plaintext: `Plaintext`, Key: `Key` | Bản mã HEX chuẩn: `BBF316E8D940AF0AD3`; Giải mã ra `Plaintext` | Bản mã HEX ra chính xác `BBF316E8D940AF0AD3`; Giải mã khôi phục nguyên vẹn | **ĐẠT** |
| **2.5** | **Twofish** | Key: `Twofish@Lab2`, IV sinh ngẫu nhiên qua `Generate IV` (32 ký tự HEX) | Giải mã đúng khi đúng Key và IV; Save/Open file khôi phục cấu trúc `IV=...` | Lưu file `IV=...` và dòng 2 là Base64; Mở lại tệp và giải mã chuẩn xác | **ĐẠT** |
| **2.6.1**| **AES-CTR** | Key 32 byte Base64, Nonce 12 byte Base64 | Giải mã đúng; Độ dài byte bản mã = độ dài byte bản rõ (không đệm) | Độ dài dữ liệu mã hóa trùng khớp 100% độ dài bản rõ UTF-8 | **ĐẠT** |
| **2.6.2**| **AES-CBC (Python)**| Văn bản tiếng Việt dài (> 1000 ký tự); Kiểm thử tự động `--self-test` | Giải mã đúng toàn văn; `SELF-TEST OK` trên 4 kịch bản kiểm thử | In ra `SELF-TEST OK: 4 thông điệp mã hóa/giải mã đúng, sai khóa bị phát hiện.` | **ĐẠT** |

---

## III. CHI TIẾT CÀI ĐẶT CÁC THUẬT TOÁN

### 2.1. Mật mã DES (`DESCipher.java`, `frm_DES.java`)
- **Nguyên lý:** Mã khối 64-bit (8 byte), kích thước khóa thực 56-bit (+ 8 bit parity = 8 byte).
- **Chế độ mã hóa:** `DES/CBC/PKCS5Padding`.
- **Cơ chế hoạt động:**
  - Mỗi lần mã hóa, phương thức `CipherUtil.randomBytes(8)` sinh ra một Vector khởi tạo (IV) ngẫu nhiên 8 byte.
  - Bản mã đầu ra được ghép nối theo cấu trúc: `IV (8 byte) || Dữ liệu đã mã hóa`, sau đó mã hóa Base64 để hiển thị lên giao diện hoặc lưu trữ.
  - Khi giải mã, chương trình tự động tách 8 byte đầu làm IV để nạp vào `IvParameterSpec`, phần còn lại đưa vào `cipher.doFinal()`.
- **Kiểm soát tính hợp lệ:** Bắt buộc khóa phải có độ dài chính xác 8 byte (`k.length == 8`). Nếu nhập thừa/thiếu ký tự, hệ thống ném ngoại lệ `IllegalArgumentException`.

---

### 2.2. Mật mã TripleDES (`TripleDESCipher.java`, `frm_TripleDES.java`)
- **Nguyên lý:** Khắc phục không gian khóa ngắn của DES bằng kỹ thuật EDE (Encrypt $K_1$ $\rightarrow$ Decrypt $K_2$ $\rightarrow$ Encrypt $K_3$). Tổng độ dài khóa là $3 \times 8 = 24$ byte (192-bit).
- **Chế độ mã hóa:** `DESede/CBC/PKCS5Padding`.
- **Cơ chế hoạt động:**
  - Hoạt động với IV ngẫu nhiên 8 byte tương tự DES, gửi kèm IV ở đầu bản mã Base64.
  - Kiểm tra độ dài khóa đầu vào phải đúng 24 ký tự ASCII (= 24 byte). Nếu chuỗi có dấu chiếm 2–3 byte/ký tự sẽ bị từ chối ngay lập tức để tránh lỗi padding ngầm.

---

### 2.3. Mật mã AES-256 GCM & Quản lý người dùng (`AESCipher.java`, `frm_AES.java`, `UserDao.java`)
- **Nguyên lý:** AES là chuẩn mã hóa khối hiện đại với kích thước khối 16 byte (128-bit). Bài toán sử dụng phiên bản an toàn nhất: AES-256 kết hợp chế độ GCM (Galois/Counter Mode).
- **Tính năng xác thực toàn vẹn (AEAD):**
  - Chế độ GCM tự động tính toán một Authentication Tag dài 16 byte (128-bit).
  - Nếu bản mã bị kẻ tấn công thay đổi dù chỉ 1 bit, hoặc sử dụng sai mật khẩu, hàm `doFinal()` sẽ ném ra ngoại lệ `AEADBadTagException`, ngăn chặn hoàn toàn việc rò rỉ dữ liệu hoặc tấn công Padding Oracle.
- **Dẫn xuất khóa qua PBKDF2:**
  - Khóa nhập trên giao diện là mật khẩu tùy ý của người dùng.
  - Lớp `AESCipher` sinh Salt ngẫu nhiên 16 byte và Nonce ngẫu nhiên 12 byte.
  - Sử dụng `PBKDF2WithHmacSHA256` với **120.000 vòng lặp** để dẫn xuất khóa 256-bit (32 byte).
  - Cấu trúc bản mã: `Base64( Salt 16 byte || Nonce 12 byte || Ciphertext + Tag 16 byte )`.
- **Bảo mật tài khoản (`UserDao.java`):**
  - Người dùng bắt buộc phải đăng nhập thành công trước khi được phép dùng chức năng Encrypt/Decrypt.
  - Bảng `dbo.app_users` lưu `salt VARBINARY(16)` và `password_hash VARBINARY(32)` (kết quả băm PBKDF2 120.000 vòng), tuyệt đối không lưu mật khẩu gốc.
  - So sánh mật khẩu dùng `MessageDigest.isEqual()` để chống tấn công phân tích thời gian (Constant-time comparison).
  - Đăng nhập thành công cấp một **Ticket** ngẫu nhiên 128-bit (32 ký tự HEX).

---

### 2.4. Mật mã dòng RC4 (`RC4Cipher.java`, `frm_RC4.java`)
- **Nguyên lý:** RC4 là mã hóa dòng đối xứng dựa trên phép thế hoán vị mảng $S$ có kích thước 256 byte.
  - Thuật toán khởi tạo khóa **KSA (Key-Scheduling Algorithm)**: Xáo trộn mảng $S = [0..255]$ dựa trên các byte của khóa bí mật.
  - Bộ sinh giả ngẫu nhiên **PRGA (Pseudo-Random Generation Algorithm)**: Tạo ra từng byte dòng khóa (keystream) và XOR trực tiếp với dữ liệu:
    $$C_k = P_k \oplus \text{Keystream}_k$$
- **Tính chất đối xứng hoàn hảo:** Quá trình giải mã chính là thực hiện lại phép XOR với cùng dòng khóa ($P_k = C_k \oplus \text{Keystream}_k$). Do đó hàm mã hóa và giải mã sử dụng chung một khối xử lý `apply()`.
- **Hiển thị dữ liệu:** Bản mã chứa các byte nhị phân tùy ý nên được chuyển đổi sang chuỗi HEX viết hoa (`%02X`).
- **Vector kiểm chứng chuẩn:** Plaintext `"Plaintext"` với Key `"Key"` cho ra chính xác chuỗi HEX `BBF316E8D940AF0AD3`.

---

### 2.5. Mật mã Twofish (`TwofishCipher.java`, `frm_Twofish.java`)
- **Nguyên lý:** Thuật toán mã khối 128-bit vào vòng chung kết cuộc thi chuẩn mã hóa tiên tiến (AES). Vì JDK tiêu chuẩn không tích hợp sẵn Twofish, dự án sử dụng thư viện **Bouncy Castle** (`org.bouncycastle.crypto.engines.TwofishEngine`).
- **Cấu hình thuật toán:**
  - Chế độ CBC với đệm PKCS7 (`PaddedBufferedBlockCipher(CBCBlockCipher.newInstance(new TwofishEngine()))`).
  - Khóa 256-bit được tạo bằng cách băm mật khẩu qua SHA-256: `MessageDigest.getInstance("SHA-256").digest(utf8(key))`.
  - IV có độ dài 16 byte (hiển thị dưới dạng 32 ký tự HEX), người dùng có thể tạo nhanh bằng nút **Generate IV**.
- **Định dạng tệp lưu trữ đặc thù (`twofish_ciphertext.txt`):**
  - Dòng 1: `IV=<32_KÝ_TỰ_HEX>`
  - Dòng 2: `<BẢN_MÃ_BASE64>`
  - Khi người dùng bấm **Open File**, ứng dụng tự động phân tích và điền lại đúng IV và Bản mã lên giao diện, người dùng chỉ cần nhập đúng Key là giải mã thành công.

---

### 2.6. Bài tập nâng cao

#### Bài 01: AES-256 Chế độ CTR bằng Java (`AESCTRCipher.java`, `frm_AES_CTR.java`)
- **Nguyên lý:** Chế độ CTR (Counter) biến thuật toán mã khối AES thành mã dòng bằng cách mã hóa các khối đếm:
  $$\text{Keystream Block}_i = E_K(\text{Nonce} \parallel \text{Counter}_i)$$
- **Đặc điểm nổi bật:**
  - **Không dùng đệm (NoPadding):** Dữ liệu mã hóa dài chính xác bằng số byte của dữ liệu bản rõ (không cần thêm byte padding).
  - **Khả năng song song hóa:** Các khối độc lập nhau nên có thể tăng tốc độ xử lý khi giải mã song song.
  - **Cấu trúc Counter Block 16 byte:** 12 byte đầu là Nonce ngẫu nhiên, 4 byte cuối là bộ đếm (bắt đầu từ giá trị `1` tại vị trí index 15: `counterBlock[15] = 1`).
  - Hỗ trợ lưu trữ định dạng tệp: Dòng 1 `NONCE=<Base64>`, Dòng 2 `<Ciphertext_Base64>` (tuyệt đối không lưu khóa).

#### Bài 02: AES-256 Chế độ CBC bằng Python Tkinter (`LAB2_Python/aes_cbc_gui.py`)
- **Thư viện sử dụng:** `cryptography.hazmat.primitives.ciphers` và `cryptography.hazmat.primitives.padding`.
- **Cấu trúc module:**
  - Tách bạch 100% phần giải thuật xử lý (`new_key`, `new_iv`, `encrypt_text`, `decrypt_text`) khỏi giao diện đồ họa `App(tk.Tk)`.
  - Hỗ trợ cờ dòng lệnh `--self-test` chạy tự động 4 testcase: kiểm tra chuỗi tiếng Việt dài $> 1000$ ký tự, chuỗi rỗng, chuỗi khối chuẩn 16 byte, kiểm tra độ dài đệm PKCS7 (3 byte bản rõ đệm thành 16 byte), và kiểm tra bắt lỗi khi sai khóa.
  - Giao diện Tkinter hoàn chỉnh với các nút: **Generate Key**, **Generate IV**, **Encrypt**, **Decrypt**, **Save File**, **Open File**.

---

## IV. TÍCH HỢP SQL SERVER VÀ AN TOÀN DỮ LIỆU

### 1. Cấu hình cơ sở dữ liệu (`03_SQL_SERVER/`)
- `01_Tao_CSDL.sql`: Khởi tạo cơ sở dữ liệu `LAB2_MaHoaHienDai` và 2 bảng:
  - `dbo.app_users`: Lưu thông tin tài khoản đăng nhập (`user_id`, `username`, `salt`, `password_hash`, `created_at`).
  - `dbo.crypto_history`: Lưu vết thao tác (`history_id`, `algorithm`, `operation`, `app_username`, `input_length`, `output_length`, `created_at`).
- `02_Tao_Tai_Khoan_SQL.sql`: Tạo Login và User `lab2_user` với mật khẩu quy định `LabUser@2026`, gán quyền `db_datareader` và `db_datawriter`.
- `03_Kiem_Tra_Du_Lieu.sql`: Truy vấn kiểm tra dữ liệu thực tế trên SQL Server.

### 2. Các nguyên tắc an ninh phần mềm được áp dụng
- **Chống SQL Injection:** Sử dụng `PreparedStatement` với tham số hóa `?` cho 100% câu truy vấn SQL (`HistoryDao.java`, `UserDao.java`).
- **Bảo mật mật khẩu trong bộ nhớ:** Mật khẩu trong `DbConfig` và `UserDao` được truyền dưới dạng `char[]` thay vì chuỗi `String` bất biến, giúp có thể xóa hoặc giải phóng khỏi bộ nhớ khi kết thúc phiên.
- **Quyền riêng tư dữ liệu:** Bảng `dbo.crypto_history` chỉ ghi nhận độ dài ký tự vào/ra (`input_length`, `output_length`), tuyệt đối không lưu nội dung bản rõ, bản mã hay khóa mật mã của người dùng.
- **Chống dừng đột ngột:** Phương thức `HistoryDao.tryInsert()` bắt toàn bộ lỗi SQL và trả về chuỗi thông báo trên thanh trạng thái `lbl_status`, không làm gián đoạn luồng làm việc chính nếu SQL Server tạm thời mất kết nối.

---

## V. KẾT LUẬN VÀ ĐÁNH GIÁ

1. Toàn bộ các yêu cầu của bài Lab 2 đã được hoàn thành đầy đủ, chính xác theo đúng hướng dẫn từng bước của tài liệu `LAB2_HuongDan.pdf`.
2. Hệ thống mã nguồn được tổ chức chuẩn mực theo chuẩn dự án Apache Maven (`pom.xml`), các biểu mẫu giao diện JFrame được thiết kế kèm theo file `.form` tương thích hoàn toàn với tính năng kéo thả giao diện trực quan (GUI Builder) của NetBeans.
3. Bộ kiểm thử đơn vị tự động JUnit 5 bao phủ toàn bộ các trường hợp biên, xác thực tính toàn vẹn và bắt lỗi ngoại lệ khi người dùng thao tác sai.
4. Ứng dụng Python mở rộng chạy độc lập mượt mà, vượt qua toàn bộ các bài tự kiểm thử.
