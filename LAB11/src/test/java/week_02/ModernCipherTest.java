package week_02;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class ModernCipherTest {

    @Test
    @DisplayName("2.1 DES - Mã hóa / giải mã đúng và kiểm tra IV ngẫu nhiên")
    void testDES() throws Exception {
        String plaintext = "Xin chào Lab 2 - Mã hóa hiện đại!";
        String key = "12345678";

        String cipher1 = DESCipher.encrypt(plaintext, key);
        String cipher2 = DESCipher.encrypt(plaintext, key);

        // Mỗi lần mã hóa ra bản mã khác nhau do sinh IV ngẫu nhiên
        assertNotEquals(cipher1, cipher2);

        // Giải mã cả 2 bản mã đều ra đúng bản rõ
        assertEquals(plaintext, DESCipher.decrypt(cipher1, key));
        assertEquals(plaintext, DESCipher.decrypt(cipher2, key));

        // Khóa không đúng 8 byte phải ném ngoại lệ
        assertThrows(IllegalArgumentException.class, () -> DESCipher.encrypt(plaintext, "1234567")); // 7 byte
        assertThrows(IllegalArgumentException.class, () -> DESCipher.encrypt(plaintext, "123456789")); // 9 byte
        assertThrows(IllegalArgumentException.class, () -> DESCipher.encrypt(plaintext, "")); // rỗng
    }

    @Test
    @DisplayName("2.2 TripleDES - Mã hóa / giải mã đúng và kiểm tra độ dài khóa 24 byte")
    void testTripleDES() throws Exception {
        String plaintext = "Xin chào Lab 2 - Mã hóa hiện đại!";
        String key24 = "123456789012345678901234";

        String ciphertext = TripleDESCipher.encrypt(plaintext, key24);
        assertNotNull(ciphertext);
        assertEquals(plaintext, TripleDESCipher.decrypt(ciphertext, key24));

        // Khóa 23 ký tự phải báo lỗi
        assertThrows(IllegalArgumentException.class, () -> TripleDESCipher.encrypt(plaintext, "12345678901234567890123"));
        assertThrows(IllegalArgumentException.class, () -> TripleDESCipher.decrypt(ciphertext, "12345678901234567890123"));
    }

    @Test
    @DisplayName("2.3 AES-GCM - Mã hóa / giải mã, xác thực toàn vẹn tag và bắt lỗi khi bị sửa")
    void testAES() throws Exception {
        String plaintext = "Xin chào Lab 2 - Mã hóa hiện đại!";
        String password = "MatKhauAES@2026";

        String ciphertext = AESCipher.encrypt(plaintext, password);
        assertNotNull(ciphertext);
        assertEquals(plaintext, AESCipher.decrypt(ciphertext, password));

        // Sai mật khẩu giải mã phải ném ngoại lệ
        assertThrows(Exception.class, () -> AESCipher.decrypt(ciphertext, "SaiMatKhau@2026"));

        // Bản mã bị sửa dù 1 bit cũng phải ném ngoại lệ (tính năng GCM tag)
        byte[] raw = Base64.getDecoder().decode(ciphertext);
        raw[raw.length - 1] ^= 0x01; // flip 1 bit ở tag
        String tampered = Base64.getEncoder().encodeToString(raw);
        assertThrows(Exception.class, () -> AESCipher.decrypt(tampered, password));
    }

    @Test
    @DisplayName("2.4 RC4 - Vector kiểm thử chuẩn: Plaintext + Key -> BBF316E8D940AF0AD3")
    void testRC4() {
        String plaintext = "Plaintext";
        String key = "Key";
        String expectedHex = "BBF316E8D940AF0AD3";

        String cipherHex = RC4Cipher.encrypt(plaintext, key);
        assertEquals(expectedHex, cipherHex);

        String decrypted = RC4Cipher.decrypt(cipherHex, key);
        assertEquals(plaintext, decrypted);

        // Khóa rỗng phải ném ngoại lệ
        assertThrows(IllegalArgumentException.class, () -> RC4Cipher.encrypt(plaintext, ""));
    }

    @Test
    @DisplayName("2.5 Twofish - CBC mode, tạo IV ngẫu nhiên và khôi phục từ cấu trúc file")
    void testTwofish() throws Exception {
        String plaintext = "Xin chào Lab 2 - Mã hóa hiện đại!";
        String key = "Twofish@Lab2";
        String iv = TwofishCipher.newIv();
        assertEquals(32, iv.length()); // 16 byte = 32 hex chars

        String ciphertext = TwofishCipher.encrypt(plaintext, key, iv);
        assertEquals(plaintext, TwofishCipher.decrypt(ciphertext, key, iv));

        // Kiểm tra định dạng lưu và đọc file: dòng 1 là IV=..., dòng 2 là bản mã
        String fileContent = TwofishCipher.toFile(iv, ciphertext);
        String[] parsed = TwofishCipher.fromFile(fileContent);
        assertEquals(iv, parsed[0]);
        assertEquals(ciphertext, parsed[1]);

        // Giải mã từ nội dung phục hồi
        assertEquals(plaintext, TwofishCipher.decrypt(parsed[1], key, parsed[0]));

        // IV sai độ dài ném ngoại lệ
        assertThrows(IllegalArgumentException.class, () -> TwofishCipher.encrypt(plaintext, key, "1234"));
    }

    @Test
    @DisplayName("2.6 AES-CTR - Chế độ CTR không dùng đệm (độ dài bản mã = độ dài bản rõ)")
    void testAESCTR() throws Exception {
        String plaintext = "Xin chào Lab 2 - Mã hóa hiện đại! Văn bản kiểm tra AES chế độ CTR.";
        String keyB64 = AESCTRCipher.newKey();
        String nonceB64 = AESCTRCipher.newNonce();

        String ciphertextB64 = AESCTRCipher.encrypt(plaintext, keyB64, nonceB64);
        byte[] plainBytes = CipherUtil.utf8(plaintext);
        byte[] cipherBytes = CipherUtil.fromB64(ciphertextB64);

        // Không dùng đệm nên độ dài byte bản mã bằng đúng độ dài byte bản rõ
        assertEquals(plainBytes.length, cipherBytes.length);

        // Giải mã chính xác
        String decrypted = AESCTRCipher.decrypt(ciphertextB64, keyB64, nonceB64);
        assertEquals(plaintext, decrypted);

        // Lưu và phục hồi từ file
        String fileContent = AESCTRCipher.toFile(nonceB64, ciphertextB64);
        String[] parsed = AESCTRCipher.fromFile(fileContent);
        assertEquals(nonceB64, parsed[0]);
        assertEquals(ciphertextB64, parsed[1]);
        assertEquals(plaintext, AESCTRCipher.decrypt(parsed[1], keyB64, parsed[0]));
    }

    @Test
    @DisplayName("CipherUtil - Kiểm tra tiện ích UTF-8, Hex, Base64, Concat và PBKDF2")
    void testCipherUtil() {
        String original = "Bảo mật & An toàn Thông tin 2026!";
        byte[] b = CipherUtil.utf8(original);
        assertEquals(original, CipherUtil.text(b));

        String b64 = CipherUtil.b64(b);
        assertArrayEquals(b, CipherUtil.fromB64(b64));

        String hex = CipherUtil.hex(new byte[]{0x0A, (byte) 0xBB, (byte) 0xFF});
        assertEquals("0ABBFF", hex);
        assertArrayEquals(new byte[]{0x0A, (byte) 0xBB, (byte) 0xFF}, CipherUtil.fromHex("0ABBFF"));

        byte[] concat = CipherUtil.concat(new byte[]{1, 2}, new byte[]{3, 4, 5});
        assertArrayEquals(new byte[]{1, 2, 3, 4, 5}, concat);

        byte[] salt = CipherUtil.randomBytes(16);
        assertEquals(16, salt.length);

        byte[] hash1 = CipherUtil.pbkdf2("password".toCharArray(), salt, 1000, 256);
        byte[] hash2 = CipherUtil.pbkdf2("password".toCharArray(), salt, 1000, 256);
        assertArrayEquals(hash1, hash2);
        assertEquals(32, hash1.length); // 256 bits = 32 bytes
    }

    @Test
    @DisplayName("UserDao & HistoryDao - Kiểm tra validation và sinh Ticket")
    void testUserDaoValidations() {
        // Kiểm tra sinh Ticket 128 bit = 16 byte = 32 hex chars
        String ticket = UserDao.newTicket();
        assertNotNull(ticket);
        assertEquals(32, ticket.length());

        // Kiểm tra validate username
        assertThrows(IllegalArgumentException.class, () -> UserDao.register("ab", "12345678".toCharArray())); // < 3 chars
        assertThrows(IllegalArgumentException.class, () -> UserDao.register("user@name", "12345678".toCharArray())); // ký tự lạ

        // Kiểm tra validate password
        assertThrows(IllegalArgumentException.class, () -> UserDao.register("user123", "1234567".toCharArray())); // < 8 chars
    }
}
