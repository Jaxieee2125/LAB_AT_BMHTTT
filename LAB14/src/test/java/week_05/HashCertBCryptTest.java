package week_05;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Cursor;
import java.awt.GraphicsEnvironment;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPublicKey;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class HashCertBCryptTest {

    @Test
    @DisplayName("5.1 & 5.2 MD5 và họ SHA khớp bảng kiểm thử chuẩn và thể hiện hiệu ứng tuyết lở")
    void testMd5AndShaStandardVectors() throws Exception {
        assertEquals("900150983cd24fb0d6963f7d28e17f72", MD5Util.md5("abc"));
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", MD5Util.md5(""));
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", SHAUtil.sha1("abc"));
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", SHAUtil.sha256("abc"));
        String sha512Abc = SHAUtil.sha512("abc");
        assertTrue(sha512Abc.startsWith("ddaf35a193617aba"));
        assertEquals(128, sha512Abc.length());

        // Hiệu ứng tuyết lở: đổi 1 ký tự từ abc sang abd làm thay đổi hoàn toàn giá trị băm.
        assertNotEquals(MD5Util.md5("abc"), MD5Util.md5("abd"));
        assertNotEquals(SHAUtil.sha1("abc"), SHAUtil.sha1("abd"));
        assertNotEquals(SHAUtil.sha256("abc"), SHAUtil.sha256("abd"));
        assertNotEquals(sha512Abc, SHAUtil.sha512("abd"));

        // Văn bản dài vẫn cho độ dài đầu ra cố định và hỗ trợ UTF-8 tiếng Việt.
        String longText = "An toàn và Bảo mật Thông tin - Đại học. ".repeat(80);
        assertEquals(32, MD5Util.md5(longText).length());
        assertEquals(40, SHAUtil.sha1(longText).length());
        assertEquals(64, SHAUtil.sha256(longText).length());
        assertEquals(128, SHAUtil.sha512(longText).length());
    }

    @Test
    @DisplayName("5.3 FileHashUtil phát hiện thay đổi nội dung tệp (MATCH / MISMATCH) và đọc khối lớn")
    void testFileIntegritySha256(@TempDir Path tempDir) throws Exception {
        Path contract = tempDir.resolve("hopdong.txt");
        String original = "Hợp đồng số 01/2026. Bên A trả cho bên B 10.000.000 đồng.";
        Files.writeString(contract, original, StandardCharsets.UTF_8);

        assertThrows(IllegalStateException.class, () -> FileHashUtil.verify(contract));

        String digest = FileHashUtil.sha256(contract);
        assertEquals(64, digest.length());
        assertEquals(SHAUtil.sha256(original), digest);

        Path sidecar = FileHashUtil.saveHash(contract);
        assertTrue(Files.exists(sidecar));
        assertTrue(Files.readString(sidecar, StandardCharsets.UTF_8).startsWith(digest));
        assertTrue(FileHashUtil.verify(contract));

        Files.writeString(contract, "Hợp đồng số 01/2026. Bên A trả cho bên B 90.000.000 đồng.", StandardCharsets.UTF_8);
        assertFalse(FileHashUtil.verify(contract));

        Files.writeString(contract, original, StandardCharsets.UTF_8);
        assertTrue(FileHashUtil.verify(contract));

        // Tệp lớn hơn buffer 8 KB để kiểm tra vòng lặp update().
        Path bigFile = tempDir.resolve("large.bin");
        byte[] payload = new byte[25_000];
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) (i * 31);
        }
        Files.write(bigFile, payload);
        Path bigSide = FileHashUtil.saveHash(bigFile);
        assertTrue(Files.exists(bigSide));
        assertTrue(FileHashUtil.verify(bigFile));
    }

    @Test
    @DisplayName("5.4 SSLUtil tạo chứng chỉ X.509 tự ký RSA 2048 bit SHA256withRSA hợp lệ và xuất PEM")
    void testSelfSignedX509Certificate() throws Exception {
        X509Certificate cert = SSLUtil.generate(
                "lab5.local", "Truong Dai hoc", "Khoa CNTT", "Ho Chi Minh", "Ho Chi Minh", "VN");

        assertEquals(cert.getSubjectX500Principal(), cert.getIssuerX500Principal());
        assertTrue(cert.getSubjectX500Principal().getName().contains("CN=lab5.local"));
        assertEquals("SHA256withRSA", cert.getSigAlgName());
        assertEquals("RSA", cert.getPublicKey().getAlgorithm());
        assertEquals(2048, ((RSAPublicKey) cert.getPublicKey()).getModulus().bitLength());
        cert.verify(cert.getPublicKey());

        String pem = SSLUtil.toPem(cert);
        assertTrue(pem.startsWith("-----BEGIN CERTIFICATE-----\n"));
        assertTrue(pem.endsWith("\n-----END CERTIFICATE-----\n"));

        String fp = SSLUtil.fingerprint(cert);
        assertEquals(64, fp.length());
        String desc = SSLUtil.describe(cert);
        assertTrue(desc.contains("SHA256withRSA"));
        assertTrue(desc.contains(fp));

        assertThrows(IllegalArgumentException.class,
                () -> SSLUtil.generate("   ", "O", "OU", "L", "ST", "VN"));
        assertThrows(IllegalArgumentException.class,
                () -> SSLUtil.generate("lab5.local", "O", "OU", "L", "ST", "VNM"));
    }

    @Test
    @DisplayName("5.5 BCryptUtil sinh salt ngẫu nhiên mỗi lần băm và xác minh đúng/sai mật khẩu")
    void testBCryptHashingAndVerify() {
        assertEquals(12, BCryptUtil.COST);
        String h1 = BCryptUtil.hash("MatKhau@123");
        String h2 = BCryptUtil.hash("MatKhau@123");

        assertNotEquals(h1, h2);
        assertEquals(60, h1.length());
        assertTrue(h1.startsWith("$2a$12$"));
        assertTrue(BCryptUtil.verify("MatKhau@123", h1));
        assertTrue(BCryptUtil.verify("MatKhau@123", h2));
        assertFalse(BCryptUtil.verify("MatKhau@124", h1));

        assertThrows(IllegalArgumentException.class, () -> BCryptUtil.hash("123"));
        assertThrows(IllegalArgumentException.class, () -> BCryptUtil.verify("MatKhau@123", "invalid"));
    }

    @Test
    @DisplayName("SQL DAO & DbConfig kiểm tra đầu vào, trạng thái chưa kết nối và cấu trúc JTable")
    void testDbConfigAndDaos() {
        DbConfig.clear();
        assertFalse(DbConfig.isReady());
        assertThrows(IllegalArgumentException.class, () -> DbConfig.set("", 14333, "LAB5_HamBam", "u", new char[0]));
        assertThrows(IllegalArgumentException.class, () -> DbConfig.set("127.0.0.1", 70000, "LAB5_HamBam", "u", new char[0]));

        assertEquals("(Chưa kết nối SQL Server - chưa lưu lịch sử)",
                HistoryDao.tryInsertDigest("MD5", "TEXT", null, "900150983cd24fb0d6963f7d28e17f72"));
        assertEquals(6, HistoryDao.emptyModel().getColumnCount());
        assertFalse(HistoryDao.emptyModel().isCellEditable(0, 0));

        assertThrows(IllegalArgumentException.class, () -> UserDao.register("   ", "MatKhau@123"));
        assertThrows(IllegalArgumentException.class, () -> UserDao.register("sinhvien01", "123"));
        assertThrows(IllegalArgumentException.class, () -> UserDao.login("", "MatKhau@123"));
    }

    @Test
    @DisplayName("Kiểm tra tương tác thực tế của toàn bộ 8 Swing Form (nếu có môi trường đồ họa)")
    void testAllSwingFormsInteractive(@TempDir Path tempDir) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        DbConfig.clear();
        Path contract = tempDir.resolve("hopdong_gui.txt");
        Files.writeString(contract, "Hợp đồng số 01/2026. Bên A trả cho bên B 10.000.000 đồng.", StandardCharsets.UTF_8);

        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                // 1. frm_Menu: kiểm tra nút mở từng form con và đóng các form con bằng phím Escape
                frm_Menu menu = new frm_Menu();
                assertEquals(JFrame.EXIT_ON_CLOSE, menu.getDefaultCloseOperation());
                assertEquals(Cursor.HAND_CURSOR, ((JButton) getField(menu, "btn_md5")).getCursor().getType());
                java.util.Set<java.awt.Window> before = java.util.Set.of(java.awt.Window.getWindows());
                for (String btnName : new String[] {
                    "btn_md5", "btn_sha", "btn_file", "btn_ssl", "btn_bcrypt", "btn_sql", "btn_history"
                }) {
                    ((JButton) getField(menu, btnName)).doClick();
                }
                int closedChildren = 0;
                for (java.awt.Window w : java.awt.Window.getWindows()) {
                    if (!before.contains(w) && w instanceof JFrame child && w != menu && w.isDisplayable()) {
                        triggerEscape(child);
                        assertFalse(child.isDisplayable());
                        closedChildren++;
                    }
                }
                assertEquals(7, closedChildren);
                menu.dispose();

                // 2. frm_MD5: nhập abc, abd và chuỗi rỗng -> bấm btn_md5
                frm_MD5 fMd5 = new frm_MD5();
                assertNotNullEscape(fMd5);
                JTextArea md5In = (JTextArea) getField(fMd5, "txt_plaintext");
                JTextField md5Out = (JTextField) getField(fMd5, "txt_hash");
                JButton md5Btn = (JButton) getField(fMd5, "btn_md5");
                md5In.setText("abc");
                md5Btn.doClick();
                assertEquals("900150983cd24fb0d6963f7d28e17f72", md5Out.getText());
                md5In.setText("abd");
                md5Btn.doClick();
                assertNotEquals("900150983cd24fb0d6963f7d28e17f72", md5Out.getText());
                md5In.setText("");
                md5Btn.doClick();
                assertEquals("d41d8cd98f00b204e9800998ecf8427e", md5Out.getText());
                triggerEscape(fMd5);
                assertFalse(fMd5.isDisplayable());

                // 3. frm_SHA: nhập abc -> bấm btn_sha
                frm_SHA fSha = new frm_SHA();
                assertNotNullEscape(fSha);
                ((JTextArea) getField(fSha, "txt_plaintext")).setText("abc");
                ((JButton) getField(fSha, "btn_sha")).doClick();
                assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d",
                        ((JTextArea) getField(fSha, "txt_sha1")).getText());
                assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                        ((JTextArea) getField(fSha, "txt_sha256")).getText());
                assertTrue(((JTextArea) getField(fSha, "txt_sha512")).getText().startsWith("ddaf35a193617aba"));
                fSha.dispose();

                // 4. frm_FileHash: băm, lưu sidecar, verify MATCH và sửa nội dung -> MISMATCH
                frm_FileHash fFile = new frm_FileHash();
                assertNotNullEscape(fFile);
                ((JTextField) getField(fFile, "txt_path")).setText(contract.toString());
                ((JButton) getField(fFile, "btn_hash")).doClick();
                assertEquals(64, ((JTextField) getField(fFile, "txt_hash")).getText().length());
                ((JButton) getField(fFile, "btn_save")).doClick();
                ((JButton) getField(fFile, "btn_verify")).doClick();
                JLabel fileResult = (JLabel) getField(fFile, "lbl_result");
                assertEquals("MATCH", fileResult.getText());
                assertEquals(UiSupport.STATUS_SUCCESS, fileResult.getForeground());

                Files.writeString(contract, "Hợp đồng đã bị sửa", StandardCharsets.UTF_8);
                ((JButton) getField(fFile, "btn_verify")).doClick();
                assertEquals("MISMATCH", fileResult.getText());
                assertEquals(UiSupport.STATUS_ERROR, fileResult.getForeground());
                fFile.dispose();

                // 5. frm_SSL: tạo chứng chỉ từ giá trị mặc định
                frm_SSL fSsl = new frm_SSL();
                assertNotNullEscape(fSsl);
                ((JButton) getField(fSsl, "btn_generate")).doClick();
                assertTrue(((JTextArea) getField(fSsl, "txt_info")).getText().contains("SHA256withRSA"));
                assertTrue(((JTextArea) getField(fSsl, "txt_certificate")).getText()
                        .contains("-----BEGIN CERTIFICATE-----"));
                fSsl.dispose();

                // 6. frm_BCrypt: hash và verify đúng / sai
                frm_BCrypt fBcrypt = new frm_BCrypt();
                assertNotNullEscape(fBcrypt);
                ((JPasswordField) getField(fBcrypt, "txt_password")).setText("MatKhau@123");
                ((JButton) getField(fBcrypt, "btn_hash")).doClick();
                String hashVal = ((JTextArea) getField(fBcrypt, "txt_hash")).getText();
                assertTrue(hashVal.startsWith("$2a$12$"));
                ((JButton) getField(fBcrypt, "btn_verify")).doClick();
                JLabel bcryptResult = (JLabel) getField(fBcrypt, "lbl_result");
                assertEquals("ĐÚNG mật khẩu", bcryptResult.getText());
                assertEquals(UiSupport.STATUS_SUCCESS, bcryptResult.getForeground());

                ((JPasswordField) getField(fBcrypt, "txt_password")).setText("MatKhau@124");
                ((JButton) getField(fBcrypt, "btn_verify")).doClick();
                assertEquals("SAI mật khẩu", bcryptResult.getText());
                assertEquals(UiSupport.STATUS_ERROR, bcryptResult.getForeground());
                fBcrypt.dispose();

                // 7. frm_KetNoiSQL & frm_LichSu: khởi tạo và kiểm tra trạng thái khi chưa cấu hình SQL
                frm_KetNoiSQL fSql = new frm_KetNoiSQL();
                assertNotNullEscape(fSql);
                assertEquals("14333", ((JTextField) getField(fSql, "txt_port")).getText());
                fSql.dispose();

                frm_LichSu fHistory = new frm_LichSu();
                assertNotNullEscape(fHistory);
                assertEquals(6, ((JTable) getField(fHistory, "tbl_history")).getColumnCount());
                assertTrue(((JLabel) getField(fHistory, "lbl_status")).getText().contains("Chưa kết nối SQL Server"));
                fHistory.dispose();
            } catch (Throwable t) {
                failure.set(t);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }

    private static Object getField(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    private static void assertNotNullEscape(JFrame frame) {
        assertEquals(JFrame.DISPOSE_ON_CLOSE, frame.getDefaultCloseOperation());
        Object key = frame.getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
                .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
        assertEquals("closeForm", key);
    }

    private static void triggerEscape(JFrame frame) {
        javax.swing.Action act = frame.getRootPane().getActionMap().get("closeForm");
        act.actionPerformed(new java.awt.event.ActionEvent(frame, java.awt.event.ActionEvent.ACTION_PERFORMED, "escape"));
    }
}
