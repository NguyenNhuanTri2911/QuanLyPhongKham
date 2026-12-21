package vn.udn.ute.quanlyphongkham.database

/**
 * Cấu hình tham số kết nối Microsoft SQL Server qua JDBC (jtds-1.3.1).
 * Mặc định ở BC3 bật chế độ Mock Data tức thì (USE_SQL_SERVER = false) để không gọi mạng trên Main Thread
 * gây treo cảm ứng / ANR trên máy ảo. Khi cần kết nối SQL Server thật, người dùng bật trong hộp thoại "Cấu hình SQL".
 */
object DbConfig {
    var USE_SQL_SERVER: Boolean = false
    var HOST: String = "10.0.2.2"
    var PORT: Int = 1433
    var DB_NAME: String = "HealthMateDB"
    var USER: String = "sa"
    var PASS: String = "291106"

    fun getConnectionString(): String {
        return "jdbc:jtds:sqlserver://$HOST:$PORT/$DB_NAME;loginTimeout=1;socketTimeout=2;"
    }
}
