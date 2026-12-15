package vn.udn.ute.quanlyphongkham.database

import android.os.StrictMode
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Statement
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Quản lý kết nối và thực thi câu lệnh SQL trực tiếp tới Microsoft SQL Server.
 * - Khi DbConfig.USE_SQL_SERVER = false (Mặc định cho BC3 chạy giao diện Mock Data): trả về ngay lập tức trong 0ms,
 *   tuyệt đối không mở kết nối tới 10.0.2.2 trên Main Thread (tránh lỗi QEMU SLIRP làm treo ANR và mất bàn phím/cảm ứng).
 * - Khi bật SQL Server: sử dụng bộ kiểm tra có giới hạn thời gian 600ms trên luồng phụ, nếu không phản hồi sẽ tự động
 *   chuyển về Mock Data để không bao giờ gây đơ giao diện.
 */
object SqlServerManager {

    private var sharedConnection: Connection? = null
    private val executor = Executors.newSingleThreadExecutor()

    init {
        try {
            Class.forName("net.sourceforge.jtds.jdbc.Driver")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Đóng kết nối cũ và thử kết nối lại khi người dùng lưu cấu hình SQL Server.
     */
    fun resetConnectionCache() {
        try {
            sharedConnection?.close()
        } catch (_: Exception) {
        }
        sharedConnection = null
    }

    /**
     * Mở hoặc tái sử dụng kết nối JDBC tới Microsoft SQL Server.
     * Nếu USE_SQL_SERVER = false hoặc quá 600ms không phản hồi -> tự động về chế độ Mock Data (null) ngay lập tức.
     */
    fun getConnection(): Connection? {
        if (!DbConfig.USE_SQL_SERVER) return null

        val policy = StrictMode.ThreadPolicy.Builder().permitAll().build()
        StrictMode.setThreadPolicy(policy)

        try {
            val existing = sharedConnection
            if (existing != null && !existing.isClosed) {
                return existing
            }
        } catch (_: Exception) {
            sharedConnection = null
        }

        return try {
            val future = executor.submit<Connection?> {
                Class.forName("net.sourceforge.jtds.jdbc.Driver")
                DriverManager.getConnection(
                    DbConfig.getConnectionString(),
                    DbConfig.USER,
                    DbConfig.PASS
                )
            }
            val conn = future.get(600, TimeUnit.MILLISECONDS)
            sharedConnection = conn
            conn
        } catch (_: Exception) {
            // Tự động tắt cờ SQL Server nếu máy tính chưa bật SQL Server để không làm khựng các màn hình sau
            DbConfig.USE_SQL_SERVER = false
            sharedConnection = null
            null
        }
    }

    /**
     * Kiểm tra kết nối tới SQL Server có hoạt động hay không.
     */
    fun isConnected(): Boolean {
        if (!DbConfig.USE_SQL_SERVER) return false
        return getConnection() != null
    }

    /**
     * Thực thi câu lệnh SELECT và ánh xạ ResultSet thành danh sách đối tượng Model.
     */
    fun <T> executeQuery(
        sql: String,
        params: List<Any?> = emptyList(),
        mapper: (ResultSet) -> T
    ): List<T> {
        if (!DbConfig.USE_SQL_SERVER) return emptyList()
        val resultList = mutableListOf<T>()
        var stmt: PreparedStatement? = null
        var rs: ResultSet? = null
        try {
            val conn = getConnection() ?: return emptyList()
            stmt = conn.prepareStatement(sql)
            params.forEachIndexed { index, param ->
                stmt.setObject(index + 1, param)
            }
            rs = stmt.executeQuery()
            while (rs.next()) {
                resultList.add(mapper(rs))
            }
        } catch (e: Exception) {
            sharedConnection = null
            DbConfig.USE_SQL_SERVER = false
            e.printStackTrace()
        } finally {
            try { rs?.close() } catch (_: Exception) {}
            try { stmt?.close() } catch (_: Exception) {}
        }
        return resultList
    }

    /**
     * Thực thi câu lệnh INSERT, UPDATE, DELETE và trả về số dòng bị ảnh hưởng.
     */
    fun executeUpdate(
        sql: String,
        params: List<Any?> = emptyList()
    ): Int {
        if (!DbConfig.USE_SQL_SERVER) return 0
        var stmt: PreparedStatement? = null
        var affectedRows = 0
        try {
            val conn = getConnection() ?: return 0
            stmt = conn.prepareStatement(sql)
            params.forEachIndexed { index, param ->
                stmt.setObject(index + 1, param)
            }
            affectedRows = stmt.executeUpdate()
        } catch (e: Exception) {
            sharedConnection = null
            DbConfig.USE_SQL_SERVER = false
            e.printStackTrace()
        } finally {
            try { stmt?.close() } catch (_: Exception) {}
        }
        return affectedRows
    }

    /**
     * Thực thi câu lệnh INSERT và trả về khóa chính tự tăng (IDENTITY) vừa sinh ra.
     */
    fun executeInsertGetId(
        sql: String,
        params: List<Any?> = emptyList()
    ): Int? {
        if (!DbConfig.USE_SQL_SERVER) return null
        var stmt: PreparedStatement? = null
        var rs: ResultSet? = null
        var generatedId: Int? = null
        try {
            val conn = getConnection() ?: return null
            stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
            params.forEachIndexed { index, param ->
                stmt.setObject(index + 1, param)
            }
            stmt.executeUpdate()
            rs = stmt.generatedKeys
            if (rs.next()) {
                generatedId = rs.getInt(1)
            }
        } catch (e: Exception) {
            sharedConnection = null
            DbConfig.USE_SQL_SERVER = false
            e.printStackTrace()
        } finally {
            try { rs?.close() } catch (_: Exception) {}
            try { stmt?.close() } catch (_: Exception) {}
        }
        return generatedId
    }
}
