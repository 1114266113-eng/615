 package com.sunsheen.hearken.hkbdst.common.db.ddl;

 import com.github.drinkjava2.jdialects.Dialect;
 import com.github.drinkjava2.jdialects.model.ColumnModel;
 import com.github.drinkjava2.jdialects.model.TableModel;
 import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;

 import java.sql.Connection;
 import java.util.ArrayList;
 import java.util.List;
 import java.util.Map;

 /**
  * 基于jdialects的DDL生成器
  * 使用com.github.drinkjava2.jdialects.Dialect实现跨数据库DDL生成
  *
  * 注意事项：
  * - Oracle的NUMBER类型精度范围为1-38，jdialects默认将INTEGER映射为NUMBER(255,0)超出限制
  */
 public class JdialectsDDLGenerator {

     /** Oracle NUMBER精度最大值 */
     private static final int ORACLE_MAX_PRECISION = 38;
     /** Oracle NUMBER精度最小值 */
     private static final int ORACLE_MIN_PRECISION = 1;

     /**
      * 生成建表SQL
      *
      * @param tableCode       表编码/表名
      * @param tableName       表中文名（注释）
      * @param metadataRelList 字段元数据列表
      * @param dbType          数据库类型
      * @return DDLResult对象
      */
     public static DDLResult generate(String tableCode, String tableName,
                                       List<Map<String, Object>> metadataRelList,
                                       DatabaseType dbType,Connection connection) {
         // 获取jdialects方言
         Dialect dialect = convertToJdialects(dbType,connection);

         // 创建表模型
         TableModel table = new TableModel(tableCode);

         // 设置表注释
         if (tableName != null && !tableName.isEmpty()) {
             table.setComment(tableName);
         }

         // 收集注释SQL（Oracle等数据库需要单独执行COMMENT语句）
         List<String> commentSqls = new ArrayList<>();

         for (Map<String, Object> field : metadataRelList) {
             String metadataNameEn = (String) field.get("metadata_name_en");
             String dataType = (String) field.get("data_type");
             String dataLength = (String) field.get("data_length");
             String isPk = (String) field.get("is_pk");
             String metadataName = (String) field.get("metadata_name");

             // 创建列模型
             ColumnModel column = table.column(metadataNameEn);

             // 设置数据类型
             setColumnType(column, dataType, dataLength, dbType);

             // 设置主键
             if ("1".equals(isPk)) {
                 column.pkey();
             }

             // 设置字段注释
             if (metadataName != null && !metadataName.isEmpty()) {
                 column.setComment(metadataName);
             }
         }

         // 生成建表SQL
         String[] ddlArray = dialect.toCreateDDL(table);
         StringBuilder createTableSql = new StringBuilder();
         for (String ddl : ddlArray) {
             // 修复jdialects生成的MySQL旧语法：TYPE=MyISAM -> ENGINE=MyISAM
             if (dbType == DatabaseType.MYSQL) {
                 ddl = ddl.replaceAll("(?i)\\btype\\s*=\\s*", "ENGINE=");
             }
             createTableSql.append(ddl).append(";\n");
         }

         // 提取注释SQL
         extractCommentSqls(table, dbType, commentSqls);

         return new DDLResult(createTableSql.toString().trim(), commentSqls);
     }

     /**
      * 转换DatabaseType到jdialects Dialect
      */
     private static Dialect convertToJdialects(DatabaseType dbType,Connection connection) {
         switch (dbType) {
             case MYSQL:
                 return Dialect.MySQLDialect;
             case ORACLE:
                 return Dialect.OracleDialect;
             case POSTGRESQL:
                 return Dialect.PostgreSQLDialect;
             case SQLSERVER:
                 return Dialect.SQLServerDialect;
             case DB2:
                 return Dialect.DB2Dialect;
             case SQLITE:
                 return Dialect.SQLiteDialect;
             default:
                 //达梦 / 人大金仓 / OceanBase/虚谷等，不能使用以下方式自动获取方言
                 return Dialect.guessDialect(connection);
         }
     }

     /**
      * 设置列数据类型
      * 注意：jdialects在Oracle下将INTEGER()映射为NUMBER(255,0)，超出Oracle精度限制(1-38)
      * 因此对Oracle的int/integer特殊使用DECIMAL(10,0)替代
      */
     private static void setColumnType(ColumnModel column, String dataType, String dataLength, DatabaseType dbType) {
         if (dataType == null) {
             column.VARCHAR(255);
             return;
         }

         String type = dataType.toLowerCase();

         switch (type) {
             case "varchar":
             case "nvarchar":
             case "char":
                 String length = (dataLength != null && !dataLength.isEmpty()) ? dataLength : "255";
                 column.VARCHAR(parseInt(length, 255));
                 break;
             case "int":
             case "integer":
                 if (dbType == DatabaseType.ORACLE) {
                     // Oracle: 根据data_length设置精度，默认10，最大38
                     String intLength = (dataLength != null && !dataLength.isEmpty()) ? dataLength : "10";
                     int intPrecision = parseInt(intLength, 10);
                     intPrecision = clampPrecision(intPrecision, 10);
                     column.DECIMAL(intPrecision, 0);
                 } else {
                     column.INTEGER();
                 }
                 break;
             case "bigint":
                 if (dbType == DatabaseType.ORACLE) {
                     column.DECIMAL(19, 0);
                 } else {
                     column.BIGINT();
                 }
                 break;
             case "decimal":
             case "numeric":
                 String decimalLength = (dataLength != null && !dataLength.isEmpty()) ? dataLength : "10,2";
                 String[] parts = decimalLength.split(",");
                 int precision = parseInt(parts[0], 10);
                 int scale = parts.length > 1 ? parseInt(parts[1], 2) : 0;

                 if (dbType == DatabaseType.ORACLE) {
                     // Oracle NUMBER精度范围1-38
                     precision = clampPrecision(precision, 10);
                     scale = clampScale(scale, precision);
                 }

                 column.DECIMAL(precision, scale);
                 break;
             case "date":
                 column.DATE();
                 break;
             case "datetime":
             case "timestamp":
                 column.TIMESTAMP();
                 break;
             case "text":
             case "clob":
                 column.CLOB();
                 break;
             case "blob":
                 column.BLOB();
                 break;
             case "float":
             case "double":
                 column.DOUBLE();
                 break;
             case "boolean":
             case "bit":
                 column.BOOLEAN();
                 break;
             default:
                 column.VARCHAR(255);
         }
     }

     /**
      * 限制Oracle精度在有效范围内
      */
     private static int clampPrecision(int precision, int defaultPrecision) {
         if (precision < ORACLE_MIN_PRECISION || precision > ORACLE_MAX_PRECISION) {
             return defaultPrecision;
         }
         return precision;
     }

     /**
      * 限制scale不超过precision且不小于0
      */
     private static int clampScale(int scale, int precision) {
         if (scale < 0) {
             return 0;
         }
         if (scale > precision) {
             return precision;
         }
         return scale;
     }

     /**
      * 解析整数，失败返回默认值
      */
     private static int parseInt(String str, int defaultValue) {
         try {
             return Integer.parseInt(str.trim());
         } catch (NumberFormatException e) {
             return defaultValue;
         }
     }

     /**
      * 提取注释SQL（对于需要单独执行注释的数据库）
      * jdialects在DDL中会自动包含COMMENT ON语句（如Oracle），
      * 但某些情况下需要额外处理
      */
     private static void extractCommentSqls(TableModel table, DatabaseType dbType, List<String> commentSqls) {
         // jdialects已自动在DDL中包含注释
         // 如果未来发现某些方言的注释未正确生成，可在此处补充
     }
 }