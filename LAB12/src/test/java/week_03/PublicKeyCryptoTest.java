package week_03;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import javax.crypto.AEADBadTagException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class PublicKeyCryptoTest {

    @Test
    @DisplayName("3.1 & 3.2 RSA-OAEP (2048 & 3072 bit) - mã hóa, giải mã, độ dài và giới hạn bản rõ")
    void testRSA() throws Exception {
        RSACipher rsa2048 = new RSACipher();
        rsa2048.generateKeys(2048);
        assertTrue(rsa2048.hasKeys());
        assertEquals(190, rsa2048.maxPlaintextBytes());

        String cipher1 = rsa2048.encrypt("HELLO RSA");
        String cipher2 = rsa2048.encrypt("HELLO RSA");
        assertEquals(344, cipher1.length());
        assertNotEquals(cipher1, cipher2); // OAEP dùng đệm ngẫu nhiên
        assertEquals("HELLO RSA", rsa2048.decrypt(cipher1));
        assertEquals("HELLO RSA", rsa2048.decrypt(cipher2));

        // Quá 190 byte với RSA-2048 phải báo lỗi
        String tooLong = "A".repeat(191);
        assertThrows(IllegalArgumentException.class, () -> rsa2048.encrypt(tooLong));

        // RSA-3072
        RSACipher rsa3072 = new RSACipher();
        rsa3072.generateKeys(3072);
        assertEquals(318, rsa3072.maxPlaintextBytes());
        String cipher3072 = rsa3072.encrypt("HELLO RSA");
        assertEquals(512, cipher3072.length());
        assertEquals("HELLO RSA", rsa3072.decrypt(cipher3072));

        // Giải mã bằng khóa khác thất bại
        assertThrows(Exception.class, () -> rsa3072.decrypt(cipher1));
        assertThrows(IllegalArgumentException.class, () -> rsa2048.generateKeys(1024));
    }

    @Test
    @DisplayName("3.3 ECC (ECIES secp256r1 + HKDF + AES-GCM) - mã hóa, lưu/nạp khóa và sai khóa")
    void testECC() throws Exception {
        ECCCipher ecc = new ECCCipher();
        ecc.generateKeys();
        assertEquals(124, ecc.getPublicKeyBase64().length());

        String ciphertext = ecc.encrypt("HELLO ECC");
        assertEquals("HELLO ECC", ecc.decrypt(ciphertext));

        // Lưu & nạp lại từ tệp khóa
        String keyFile = CryptoSupport.toKeyFile(ecc.getPublicKeyBase64(), ecc.getPrivateKeyBase64());
        String[] parsed = CryptoSupport.fromKeyFile(keyFile);
        ECCCipher reloaded = new ECCCipher();
        reloaded.loadKeys(parsed[0], parsed[1]);
        assertEquals("HELLO ECC", reloaded.decrypt(ciphertext));

        // Đổi khóa khác -> AEADBadTagException
        ecc.generateKeys();
        assertThrows(AEADBadTagException.class, () -> ecc.decrypt(ciphertext));
    }

    @Test
    @DisplayName("3.4 Hệ mã lai RSA + AES-GCM - văn bản dài > 1000 ký tự và phát hiện sửa 1 ký tự")
    void testHybridRSAAES() throws Exception {
        RSA_AES_Cipher hybrid = new RSA_AES_Cipher();
        hybrid.generateKeys();

        String longText = "Hệ mã lai RSA + AES-GCM mã hóa văn bản dài tiếng Việt có dấu. ".repeat(25);
        assertTrue(longText.length() > 1000);

        String ciphertext = hybrid.encrypt(longText);
        assertEquals(longText, hybrid.decrypt(ciphertext));

        // Sửa 1 ký tự ở giữa bản mã (giống btn_tamper) -> AEADBadTagException
        int mid = ciphertext.length() / 2;
        char replacement = ciphertext.charAt(mid) == 'A' ? 'B' : 'A';
        String tampered = ciphertext.substring(0, mid) + replacement + ciphertext.substring(mid + 1);
        assertThrows(AEADBadTagException.class, () -> hybrid.decrypt(tampered));
    }

    @Test
    @DisplayName("3.5 Chữ ký số ECDSA - VALID, INVALID khi sửa thông điệp/đổi khóa, chế độ chỉ khóa công khai")
    void testECDSA() throws Exception {
        ECCSignature ecdsa = new ECCSignature();
        ecdsa.generateKeys();

        String msg = "THONG DIEP A";
        String sig = ecdsa.sign(msg);
        assertTrue(ecdsa.verify(msg, sig));

        // Sửa thông điệp -> INVALID
        assertFalse(ecdsa.verify("THONG DIEP B", sig));

        // Đổi cặp khóa mới -> INVALID
        ECCSignature other = new ECCSignature();
        other.generateKeys();
        assertFalse(other.verify(msg, sig));

        // Chế độ người nhận chỉ có public key (PRIVATE rỗng)
        String pubOnlyContent = CryptoSupport.toKeyFile(ecdsa.getPublicKeyBase64(), "");
        String[] keys = CryptoSupport.fromKeyFile(pubOnlyContent);
        ECCSignature receiver = new ECCSignature();
        receiver.loadKeys(keys[0], keys[1]);
        assertTrue(receiver.verify(msg, sig));
        assertThrows(IllegalStateException.class, () -> receiver.sign(msg));
    }

    @Test
    @DisplayName("CryptoSupport & DbConfig & HistoryDao - tiện ích và kiểm tra ràng buộc")
    void testUtilities() throws Exception {
        byte[] a = "Hello ".getBytes(StandardCharsets.UTF_8);
        byte[] b = "Lab 3".getBytes(StandardCharsets.UTF_8);
        byte[] joined = CryptoSupport.concat(a, b);
        assertEquals("Hello Lab 3", CryptoSupport.text(joined));
        assertArrayEquals(b, CryptoSupport.slice(joined, a.length, joined.length));
        assertThrows(IllegalArgumentException.class, () -> CryptoSupport.slice(joined, 0, 100));

        byte[] aesKey = CryptoSupport.hkdf(
                CryptoSupport.randomBytes(32),
                CryptoSupport.randomBytes(16),
                CryptoSupport.utf8("LAB3-TEST"));
        assertEquals(32, aesKey.length);

        assertEquals(6, HistoryDao.emptyModel().getColumnCount());
        DbConfig.clear();
        assertFalse(DbConfig.isReady());
        assertThrows(IllegalArgumentException.class, () -> DbConfig.set("", 14333, "db", "u", new char[0]));
        assertThrows(IllegalArgumentException.class, () -> DbConfig.set("127.0.0.1", 70000, "db", "u", new char[0]));
    }
}
