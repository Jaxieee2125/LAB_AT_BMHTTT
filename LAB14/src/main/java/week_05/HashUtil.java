package week_05;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;

/** Hàm băm dùng chung cho chuỗi UTF-8 và tệp (đọc theo khối 8 KB). */
public final class HashUtil {

    private HashUtil() {
    }

    /** Tính giá trị băm HEX chữ thường cho chuỗi UTF-8 theo thuật toán MD5, SHA-1, SHA-256 hoặc SHA-512. */
    public static String hashText(String text, String algorithm) throws Exception {
        if (text == null) {
            throw new IllegalArgumentException("Văn bản đầu vào không được null.");
        }
        MessageDigest md = MessageDigest.getInstance(algorithm);
        return toHex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
    }

    /** Đọc tệp theo từng khối 8 KB để băm tệp lớn mà không nạp toàn bộ vào RAM. */
    public static String hashFile(Path file, String algorithm) throws Exception {
        if (file == null) {
            throw new IllegalArgumentException("Đường dẫn tệp không được null.");
        }
        MessageDigest md = MessageDigest.getInstance(algorithm);
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) {
                md.update(buffer, 0, n);
            }
        }
        return toHex(md.digest());
    }

    /** Chuyển mảng byte sang chuỗi HEX chữ thường. */
    public static String toHex(byte[] data) {
        StringBuilder sb = new StringBuilder(data.length * 2);
        for (byte b : data) {
            sb.append(String.format("%02x", b & 0xFF));
        }
        return sb.toString();
    }
}
