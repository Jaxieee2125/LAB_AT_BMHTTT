package week_04;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.security.KeyPair;
import java.security.PublicKey;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javax.crypto.AEADBadTagException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class DiffieHellmanSocketTest {

    @Test
    @DisplayName("4.1 Diffie-Hellman + DESCS - Alice & Bob trùng vân tay, trùng khóa DES, mã hóa/giải mã đúng")
    void testDiffieHellmanAndDescs() throws Exception {
        KeyPair alice = CryptoUtil.generateDhKeyPair();
        PublicKey alicePub = CryptoUtil.importPublicKey(alice.getPublic().getEncoded());
        KeyPair bob = CryptoUtil.generateDhKeyPair(alicePub);
        PublicKey bobPub = CryptoUtil.importPublicKey(bob.getPublic().getEncoded());

        byte[] aliceSecret = CryptoUtil.sharedSecret(alice.getPrivate(), bobPub);
        byte[] bobSecret = CryptoUtil.sharedSecret(bob.getPrivate(), alicePub);
        assertArrayEquals(aliceSecret, bobSecret);
        assertEquals(256, aliceSecret.length);

        String aliceFp = CryptoUtil.fingerprint(aliceSecret);
        String bobFp = CryptoUtil.fingerprint(bobSecret);
        assertEquals(16, aliceFp.length());
        assertEquals(aliceFp, bobFp);

        String aliceDesHex = CryptoUtil.toHex(CryptoUtil.deriveDesKey(aliceSecret));
        String bobDesHex = CryptoUtil.toHex(CryptoUtil.deriveDesKey(bobSecret));
        assertEquals(16, aliceDesHex.length());
        assertEquals(aliceDesHex, bobDesHex);

        // Alice mã hóa, Bob giải mã
        String plaintext = "Thông điệp bí mật của Alice gửi Bob";
        String c1 = CryptoUtil.encryptDes(plaintext, aliceDesHex);
        String c2 = CryptoUtil.encryptDes(plaintext, aliceDesHex);
        assertNotEquals(c1, c2); // IV ngẫu nhiên 8 byte
        assertEquals(plaintext, CryptoUtil.decryptDes(c1, bobDesHex));
        assertEquals(plaintext, CryptoUtil.decryptDes(c2, bobDesHex));

        // Sửa 1 ký tự khóa DES -> thất bại
        char first = aliceDesHex.charAt(0);
        String badKey = (first == '0' ? '1' : '0') + aliceDesHex.substring(1);
        assertThrows(Exception.class, () -> CryptoUtil.decryptDes(c1, badKey));
        assertThrows(IllegalArgumentException.class, () -> CryptoUtil.encryptDes(plaintext, "1234"));
    }

    @Test
    @DisplayName("4.1 LocalExchange - lưu và đọc khóa công khai + khóa DES trong data_lab4")
    void testLocalExchange() throws Exception {
        boolean dirExisted = Files.exists(LocalExchange.DIR);
        try {
            KeyPair alice = CryptoUtil.generateDhKeyPair();
            LocalExchange.savePublicKey("A_test.pub", alice.getPublic());
            PublicKey loaded = LocalExchange.loadPublicKey("A_test.pub");
            assertArrayEquals(alice.getPublic().getEncoded(), loaded.getEncoded());

            LocalExchange.saveText("A_test.txt", "0123456789ABCDEF");
            assertEquals("0123456789ABCDEF", LocalExchange.loadText("A_test.txt"));

            assertThrows(IllegalStateException.class, () -> LocalExchange.loadPublicKey("MISSING.pub"));
            assertThrows(IllegalStateException.class, () -> LocalExchange.loadText("MISSING.txt"));
        } finally {
            Files.deleteIfExists(LocalExchange.DIR.resolve("A_test.pub"));
            Files.deleteIfExists(LocalExchange.DIR.resolve("A_test.txt"));
            if (!dirExisted && Files.exists(LocalExchange.DIR)) {
                try (var stream = Files.list(LocalExchange.DIR)) {
                    if (stream.findAny().isEmpty()) {
                        Files.deleteIfExists(LocalExchange.DIR);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("4.2 SocketProtocol - bắt tay DH qua TCP localhost, vân tay AES trùng và AES-GCM Unicode")
    void testSocketProtocolHandshakeAndMessages() throws Exception {
        try (ServerSocket ss = new ServerSocket(0)) {
            int port = ss.getLocalPort();
            CompletableFuture<List<String>> serverReceived = CompletableFuture.supplyAsync(() -> {
                List<String> msgs = new ArrayList<>();
                try (Socket s = ss.accept(); SocketProtocol.Channel ch = SocketProtocol.server(s)) {
                    msgs.add(ch.keyFingerprint());
                    msgs.add(ch.receive());
                    msgs.add(ch.receive());
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                return msgs;
            });

            String clientFp;
            try (Socket cs = new Socket("127.0.0.1", port);
                 SocketProtocol.Channel ch = SocketProtocol.client(cs)) {
                clientFp = ch.keyFingerprint();
                ch.send("Hello Server");
                ch.send("Xin chào Bob! Đây là thông điệp Unicode gửi qua socket ✓");
                assertThrows(IllegalArgumentException.class, () -> ch.send("X".repeat(16001)));
            }

            List<String> out = serverReceived.get(15, TimeUnit.SECONDS);
            assertEquals(clientFp, out.get(0));
            assertEquals("Hello Server", out.get(1));
            assertEquals("Xin chào Bob! Đây là thông điệp Unicode gửi qua socket ✓", out.get(2));
        }
    }

    @Test
    @DisplayName("4.2 ServerWorker & AES-GCM - chạy nền nhận bản tin và từ chối bản mã bị sửa")
    void testServerWorkerAndAesGcmIntegrity() throws Exception {
        byte[] aesKey = CryptoUtil.deriveAesKey(CryptoUtil.toHex(new byte[32]).getBytes());
        String enc = CryptoUtil.encryptAesGcm("Kiểm tra toàn vẹn AES-GCM", aesKey);
        assertEquals("Kiểm tra toàn vẹn AES-GCM", CryptoUtil.decryptAesGcm(enc, aesKey));

        int mid = enc.length() / 2;
        String tampered = enc.substring(0, mid) + (enc.charAt(mid) == 'A' ? 'B' : 'A') + enc.substring(mid + 1);
        assertThrows(AEADBadTagException.class, () -> CryptoUtil.decryptAesGcm(tampered, aesKey));

        int freePort;
        try (ServerSocket probe = new ServerSocket(0)) {
            freePort = probe.getLocalPort();
        }

        List<String> logs = Collections.synchronizedList(new ArrayList<>());
        ServerWorker worker = new ServerWorker(freePort, logs::add);
        worker.start();
        assertTrue(worker.isRunning());
        try (Socket cs = new Socket("127.0.0.1", freePort);
             SocketProtocol.Channel ch = SocketProtocol.client(cs)) {
            ch.send("Kết nối từ ServerWorker test");
        }

        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            boolean hasPlain = logs.stream().anyMatch(l -> l.contains("Plaintext : Kết nối từ ServerWorker test"));
            boolean hasDisconnect = logs.stream().anyMatch(l -> l.contains("Client đã ngắt kết nối."));
            if (hasPlain && hasDisconnect) {
                break;
            }
            Thread.sleep(50);
        }
        worker.stop();
        assertFalse(worker.isRunning());
        assertTrue(logs.stream().anyMatch(l -> l.contains("Plaintext : Kết nối từ ServerWorker test")));
        assertTrue(logs.stream().anyMatch(l -> l.contains("Client đã ngắt kết nối.")));
    }

    @Test
    @DisplayName("DbConfig & HistoryDao - kiểm tra cấu hình và schema bảng EventHistory")
    void testDbConfigAndHistoryDao() {
        assertEquals(5, HistoryDao.emptyModel().getColumnCount());
        DbConfig.clear();
        assertFalse(DbConfig.isReady());
        assertThrows(IllegalArgumentException.class, () -> DbConfig.set("", 14333, "db", "u", new char[0]));
        assertThrows(IllegalArgumentException.class, () -> DbConfig.set("127.0.0.1", 0, "db", "u", new char[0]));
    }
}
