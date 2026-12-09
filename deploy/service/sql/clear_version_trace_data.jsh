// 清空「多维度建模版本管理」「数据清洗效果追踪」以及「智能洞察分析/决策建议与优化」数据
// （达梦 DM8，库 hkbdst_db）
// 运行方式（本地无需安装 disql，使用达梦 JDBC 驱动）：
// jshell --class-path /tmp/dmcli/DmJdbcDriver18-8.1.3.140.jar -q deploy/service/sql/clear_version_trace_data.jsh
//
// 注意：后端重启时若洞察/决策/预警表为空，会自动回填初始化示例数据；
//       如需保持清空状态，请在重启后再执行一次本脚本。

import java.sql.*;

Connection c = DriverManager.getConnection(
        "jdbc:dm://47.108.116.189:5236", "hkbdst_db", "Hk@2026#b!*Test");
c.setAutoCommit(false);
Statement s = c.createStatement();

String[] tables = {
        "BDST_TABLE_VERSION", "BDST_TABLE_VERSION_CHANGE", "BDST_TABLE_OPERATION_LOG",
        "BDST_DEDUP_TRACE_RUN", "BDST_DEDUP_TRACE_REMOVED", "BDST_TRANSFORM_TRACE_CHANGED",
        "BDST_INSIGHT_TASK", "BDST_DECISION_RECORD", "BDST_ALERT_EVENT"
};
System.out.println("== 清空前 ==");
for (String t : tables) {
    ResultSet r = s.executeQuery("SELECT COUNT(*) FROM " + t);
    r.next();
    System.out.println(t + " = " + r.getInt(1));
}

String[] deletes = {
        "DELETE FROM BDST_TABLE_VERSION_CHANGE",
        "DELETE FROM BDST_TABLE_VERSION",
        "DELETE FROM BDST_TABLE_OPERATION_LOG",
        "DELETE FROM BDST_TRANSFORM_TRACE_CHANGED",
        "DELETE FROM BDST_DEDUP_TRACE_REMOVED",
        "DELETE FROM BDST_DEDUP_TRACE_RUN",
        "DELETE FROM BDST_ALERT_EVENT",
        "DELETE FROM BDST_DECISION_RECORD",
        "DELETE FROM BDST_INSIGHT_TASK"
};
System.out.println("== 执行清空 ==");
for (String sql : deletes) {
    System.out.println(sql + " -> " + s.executeUpdate(sql) + " 行");
}
c.commit();

System.out.println("== 清空后 ==");
for (String t : tables) {
    ResultSet r = s.executeQuery("SELECT COUNT(*) FROM " + t);
    r.next();
    System.out.println(t + " = " + r.getInt(1));
}
c.close();
/exit
