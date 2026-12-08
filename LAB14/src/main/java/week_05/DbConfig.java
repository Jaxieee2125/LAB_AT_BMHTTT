package week_05;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * Lưu thông tin kết nối SQL Server trong bộ nhớ khi chạy (không ghi mật khẩu ra mã nguồn hoặc đĩa).
 */
public final class DbConfig {

    private static String server;
    private static int port;
    private static String database;
    private static String user;
    private static char[] password;

    private DbConfig() {
    }

    public static synchronized void set(String newServer, int newPort, String newDatabase,
            String newUser, char[] newPassword) {
        if (newServer == null || newServer.isBlank()
                || newDatabase == null || newDatabase.isBlank()
                || newUser == null || newUser.isBlank()) {
            throw new IllegalArgumentException("Server, Database và User không được để trống.");
        }
        if (newPort < 1 || newPort > 65535) {
            throw new IllegalArgumentException("Port phải nằm trong khoảng 1 - 65535.");
        }
        clear();
        server = newServer.trim();
        port = newPort;
        database = newDatabase.trim();
        user = newUser.trim();
        password = newPassword == null ? new char[0] : newPassword.clone();
    }

    public static synchronized void clear() {
        server = null;
        database = null;
        user = null;
        if (password != null) {
            Arrays.fill(password, '\0');
            password = null;
        }
    }

    public static synchronized boolean isReady() {
        return server != null;
    }

    /** Mở một kết nối JDBC mới; bên gọi phải đóng bằng try-with-resources. */
    public static synchronized Connection open() throws SQLException {
        if (server == null) {
            throw new SQLException("Chưa cấu hình SQL Server. Hãy mở form Kết nối SQL Server và bấm Test Connection.");
        }
        // trustServerCertificate=true chấp nhận chứng chỉ tự ký của SQL Server Express trên máy thực hành.
        String url = "jdbc:sqlserver://" + server + ":" + port
                + ";databaseName=" + database
                + ";encrypt=true;trustServerCertificate=true;loginTimeout=5";
        return DriverManager.getConnection(url, user, new String(password));
    }

    public static String test() throws SQLException {
        try (Connection con = open()) {
            DatabaseMetaData md = con.getMetaData();
            return "Kết nối thành công: " + md.getDatabaseProductName() + " "
                    + md.getDatabaseProductVersion() + " - database " + con.getCatalog();
        }
    }
}
