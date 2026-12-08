package week_05;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Bài 5.5 - Băm mật khẩu bằng BCrypt với cost = 12 (2^12 vòng lặp).
 * Mỗi lần gọi hash() tự sinh salt ngẫu nhiên 128 bit, tạo chuỗi 60 ký tự dạng $2a$12$...
 */
public final class BCryptUtil {

    public static final int COST = 12;

    private BCryptUtil() {
    }

    public static String hash(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 8 ký tự.");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(COST));
    }

    public static boolean verify(String password, String hash) {
        if (hash == null || !hash.startsWith("$2")) {
            throw new IllegalArgumentException("Chuỗi BCrypt không hợp lệ (phải bắt đầu bằng $2).");
        }
        return password != null && BCrypt.checkpw(password, hash);
    }
}
