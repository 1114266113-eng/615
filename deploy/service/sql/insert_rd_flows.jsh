import java.sql.*;
var conn = DriverManager.getConnection("jdbc:dm://47.108.116.189:5236", "hkbdst_db", "Hk@2026#b!*Test");
String tpl = """
{"nodes":[
{"id":"start","type":"start","label":"开始"},
{"id":"query","type":"das","label":"服务（查询 FLIGHT_CONTROL_DATA）","config":{"table":"FLIGHT_CONTROL_DATA","targetConnectId":"14","limit":200}},
{"id":"llm","type":"llm","label":"大模型","config":{"outputTable":"%s"}},
{"id":"save","type":"service","label":"服务（写入 %s）","config":{"table":"%s"}},
{"id":"end","type":"end","label":"结束"}
],
"edges":[{"source":"start","target":"query"},{"source":"query","target":"llm"},{"source":"llm","target":"save"},{"source":"save","target":"end"}]}
""";
String[][] flows = {
  {"flow_rd_risk", "研发风险对象与阈值预警生成", "cmp_rd_overdue", "BDST_RD_RISK_WARNING"},
  {"flow_rd_kpi", "研发任务运行基线KPI生成", "cmp_rd_kpi", "BDST_RD_KPI_OVERVIEW"},
  {"flow_rd_matrix", "维度交叉密度矩阵生成", "cmp_rd_pattern", "BDST_RD_DENSITY_MATRIX"},
  {"flow_rd_trend", "按期率趋势与结构诊断生成", "cmp_rd_trend", "BDST_RD_TREND_DIAGNOSIS"}
};
var st = conn.createStatement();
for (String[] f : flows) {
  st.executeUpdate("DELETE FROM BDST_DATA_FLOW WHERE FLOW_ID='" + f[0] + "'");
  String flowJson = String.format(tpl, f[3], f[3], f[3]);
  PreparedStatement ps = conn.prepareStatement("INSERT INTO BDST_DATA_FLOW (FLOW_ID, FLOW_NAME, BIZ_DOMAIN, FLOW_TYPE, DATASET_ID, FLOW_JSON, OUTPUT_SCHEMA_JSON, STATUS, VERSION, DESCRIPTION, CREATION_DATE, LAST_UPDATED_DATE) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)");
  ps.setString(1, f[0]);
  ps.setString(2, f[1]);
  ps.setString(3, "研发过程管理域");
  ps.setString(4, f[2]);
  ps.setString(5, "flight_control_data");
  ps.setString(6, flowJson);
  ps.setString(7, "{\"table\":\"" + f[3] + "\"}");
  ps.setString(8, "已发布");
  ps.setString(9, "v1.0");
  ps.setString(10, "查询 FLIGHT_CONTROL_DATA → 大模型 → 写入 " + f[3]);
  ps.setTimestamp(11, new Timestamp(System.currentTimeMillis()));
  ps.setTimestamp(12, new Timestamp(System.currentTimeMillis()));
  ps.executeUpdate();
  ps.close();
}
var rs = st.executeQuery("SELECT FLOW_ID, FLOW_NAME, FLOW_TYPE, STATUS FROM BDST_DATA_FLOW WHERE FLOW_ID LIKE 'flow_rd_%' ORDER BY FLOW_ID");
while (rs.next()) System.out.println(rs.getString(1) + " | " + rs.getString(2) + " | " + rs.getString(3) + " | " + rs.getString(4));
rs.close();
st.close(); conn.close();
/exit
