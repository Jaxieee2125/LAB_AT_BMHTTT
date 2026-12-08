package week_05;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Đăng ký và đăng nhập với bảng dbo.PasswordUsers, chỉ lưu chuỗi BCrypt 60 ký tự. */
public final class UserDao {

    private UserDao() {
    }

    public static void register(String username, String password) throws SQLException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Hãy nhập Username.");
        }
        // Băm mật khẩu trước khi mở kết nối để không giữ transaction/connection trong lúc lặp 2^12 vòng.
        String passwordHash = BCryptUtil.hash(password);
        String sql = "INSERT INTO dbo.PasswordUsers(Username, PasswordHash) VALUES (?, ?)";
        try (Connection con = DbConfig.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, passwordHash);
            ps.executeUpdate();
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 2627 || ex.getErrorCode() == 2601) {
                throw new IllegalArgumentException("Username đã tồn tại.");
            }
            throw ex;
        }
    }

    public static boolean login(String username, String password) throws SQLException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Hãy nhập Username.");
        }
        String sql = "SELECT PasswordHash FROM dbo.PasswordUsers WHERE Username = ?";
        try (Connection con = DbConfig.open(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && BCryptUtil.verify(password, rs.getString(1));
            }
        }
    }
}
