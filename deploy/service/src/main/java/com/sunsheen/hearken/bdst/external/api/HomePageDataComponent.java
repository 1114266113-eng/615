package com.sunsheen.hearken.bdst.external.api;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;

@Service("com.sunsheen.hearken.bdst.external.api.HomePageDataComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class HomePageDataComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    private static final DecimalFormat DF = new DecimalFormat("#.##");
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "com.sunsheen.hearken.bdst.external.api.HomePageDataComponent", memo = "首页数据展示", type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.Map", name = "result", comment = "返回首页展示数据")})
    public Object run(Map param) {
        // 1. 查询文件采集配置表数据 (in_file_config)
        param.put("dataId", "FileInGather.selectAll");
        List<Map<String, Object>> fileConfigList = (List<Map<String, Object>>) queryData.run(param);

        // 2. 查询数据库采集配置表数据 (in_db_config)
        param.put("dataId", "StructuredGather.selectDataCount");
        List<Map<String, Object>> dbConfigList = (List<Map<String, Object>>) queryData.run(param);

        // 3. 查询业务系统数据（用于获取业务系统名称）
        param.put("dataId", "businessSystem.selectBusinessSystem");
        List<Map<String, Object>> businessSystemList = (List<Map<String, Object>>) queryData.run(param);

        // 4. 查询非结构化资料集（用于获取每个rescatalog_id对应的文件大小列表）
        param.put("dataId", "UnRescatalogRecord.selectAll");
        List<Map<String, Object>> unRescatalogRecordList = (List<Map<String, Object>>) queryData.run(param);

        // 构建 rescatalog_id -> 文件大小列表的映射
        Map<String, List<Double>> rescatalogFileSizeMap = buildRescatalogFileSizeMap(unRescatalogRecordList);

        Map<String, String> businessSystemNameMap = buildBusinessSystemNameMap(businessSystemList);

        // 组装返回数据
        Map<String, Object> result = new HashMap<>();

        Map<String, Object> statistics = buildStatistics(fileConfigList, dbConfigList, rescatalogFileSizeMap);
        result.put("statistics", statistics);

        List<Map<String, Object>> chartData = buildChartData(fileConfigList, dbConfigList, businessSystemNameMap, rescatalogFileSizeMap);
        result.put("chartData", chartData);

        List<Map<String, Object>> tableData = buildTableData(fileConfigList, dbConfigList, businessSystemNameMap, rescatalogFileSizeMap);
        result.put("tableData", tableData);

        return result;
    }

    /**
     * 构建 rescatalog_id -> 文件大小列表的映射
     */
    private Map<String, List<Double>> buildRescatalogFileSizeMap(List<Map<String, Object>> unRescatalogRecordList) {
        Map<String, List<Double>> sizeMap = new HashMap<>();
        if (unRescatalogRecordList == null) {
            return sizeMap;
        }
        for (Map<String, Object> record : unRescatalogRecordList) {
            String rescatalogId = record.get("rescatalog_id") != null ? record.get("rescatalog_id").toString() : null;
            if (rescatalogId == null || rescatalogId.isEmpty()) {
                continue;
            }
            Object fileSizeObj = record.get("file_size");
            if (fileSizeObj == null) {
                continue;
            }
            double fileSize = getFileSizeAsDouble(fileSizeObj);
            if (fileSize <= 0) continue;

            List<Double> sizeList = sizeMap.get(rescatalogId);
            if (sizeList == null) {
                sizeList = new ArrayList<>();
                sizeMap.put(rescatalogId, sizeList);
            }
            sizeList.add(fileSize);
        }
        return sizeMap;
    }

    /**
     * 安全获取文件大小（转为 double）
     */
    private double getFileSizeAsDouble(Object fileSizeObj) {
        if (fileSizeObj == null) return 0.0;
        try {
            if (fileSizeObj instanceof Number) {
                return ((Number) fileSizeObj).doubleValue();
            } else {
                return Double.parseDouble(fileSizeObj.toString());
            }
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    /**
     * 构建业务系统名称映射
     */
    private Map<String, String> buildBusinessSystemNameMap(List<Map<String, Object>> businessSystemList) {
        Map<String, String> nameMap = new HashMap<>();
        if (businessSystemList == null) {
            return nameMap;
        }
        for (Map<String, Object> bs : businessSystemList) {
            String code = bs.get("business_system_code") != null ? bs.get("business_system_code").toString() : null;
            String name = bs.get("business_system_name") != null ? bs.get("business_system_name").toString() : null;
            if (code != null && !code.isEmpty()) {
                nameMap.put(code, name != null ? name : code);
            }
        }
        return nameMap;
    }

    /**
     * 格式化时间，去掉毫秒部分
     */
    private String formatDateTime(Object timeObj) {
        if (timeObj == null) return null;
        try {
            if (timeObj instanceof Date) {
                return DATE_FORMAT.format((Date) timeObj);
            } else {
                // 如果是字符串，尝试解析后格式化
                String str = timeObj.toString();
                // 如果包含毫秒，截取到秒
                if (str.contains(".")) {
                    str = str.substring(0, str.indexOf("."));
                }
                return str;
            }
        } catch (Exception e) {
            return timeObj.toString();
        }
    }

    /**
     * 获取某个 rescatalog_id 对应的文件总大小（字节）
     */
    private double getTotalFileSizeByRescatalogId(String rescatalogId, Map<String, List<Double>> rescatalogFileSizeMap) {
        if (rescatalogId == null || rescatalogId.isEmpty()) {
            return 0.0;
        }
        List<Double> sizeList = rescatalogFileSizeMap.get(rescatalogId);
        if (sizeList == null || sizeList.isEmpty()) {
            return 0.0;
        }
        double total = 0.0;
        for (Double size : sizeList) {
            total += size;
        }
        return total;
    }

    /**
     * 获取某个 rescatalog_id 对应的文件数量
     */
    private int getFileCountByRescatalogId(String rescatalogId, Map<String, List<Double>> rescatalogFileSizeMap) {
        if (rescatalogId == null || rescatalogId.isEmpty()) {
            return 0;
        }
        List<Double> sizeList = rescatalogFileSizeMap.get(rescatalogId);
        return sizeList == null ? 0 : sizeList.size();
    }

    /**
     * 构建统计卡片数据
     */
    private Map<String, Object> buildStatistics(List<Map<String, Object>> fileConfigList,
                                                List<Map<String, Object>> dbConfigList,
                                                Map<String, List<Double>> rescatalogFileSizeMap) {
        Map<String, Object> statistics = new HashMap<>();

        // 总业务系统个数（从dbConfigList中获取有数据的业务系统）
        Set<String> businessSystemCodes = new HashSet<>();
        if (dbConfigList != null) {
            for (Map<String, Object> db : dbConfigList) {
                Object code = db.get("business_system_code");
                if (code != null && !"".equals(code.toString().trim())) {
                    businessSystemCodes.add(code.toString());
                }
            }
        }
        // 也统计文件配置中的业务系统
        if (fileConfigList != null) {
            for (Map<String, Object> file : fileConfigList) {
                Object code = file.get("business_system_code");
                if (code != null && !"".equals(code.toString().trim())) {
                    businessSystemCodes.add(code.toString());
                }
            }
        }
        statistics.put("totalBusinessSystemCount", businessSystemCodes.size());

        // 总数据条数（累加 data_count，来自数据库配置表）
        long totalDataCount = 0;
        if (dbConfigList != null) {
            for (Map<String, Object> db : dbConfigList) {
                Object count = db.get("data_count");
                if (count != null) {
                    totalDataCount += Long.parseLong(count.toString());
                }
            }
        }
        statistics.put("totalDataCount", totalDataCount);

        // 总文件数（累加每个 rescatalog_id 对应的文件数量）
        long totalFileCount = 0;
        if (fileConfigList != null) {
            for (Map<String, Object> file : fileConfigList) {
                String rescatalogId = file.get("rescatalog_id") != null ? file.get("rescatalog_id").toString() : null;
                totalFileCount += getFileCountByRescatalogId(rescatalogId, rescatalogFileSizeMap);
            }
        }
        statistics.put("totalFileCount", totalFileCount);

        // 总文件大小（累加每个 rescatalog_id 对应的文件总大小，单位GB）
        double totalFileSizeGB = 0;
        if (fileConfigList != null) {
            for (Map<String, Object> file : fileConfigList) {
                String rescatalogId = file.get("rescatalog_id") != null ? file.get("rescatalog_id").toString() : null;
                double totalBytes = getTotalFileSizeByRescatalogId(rescatalogId, rescatalogFileSizeMap);
                totalFileSizeGB += totalBytes / (1024.0 * 1024.0 * 1024.0);
            }
        }
        statistics.put("totalFileSizeGB", totalFileSizeGB);
        statistics.put("totalFileSizeFormatted", formatFileSize(totalFileSizeGB));

        return statistics;
    }

    /**
     * 构建柱状图数据
     */
    /**
     * 构建柱状图数据
     */
    private List<Map<String, Object>> buildChartData(List<Map<String, Object>> fileConfigList,
                                                     List<Map<String, Object>> dbConfigList,
                                                     Map<String, String> businessSystemNameMap,
                                                     Map<String, List<Double>> rescatalogFileSizeMap) {
        Map<String, Map<String, Object>> businessDataMap = new LinkedHashMap<>();

        // 1. 从数据库配置表累加 dataCount
        if (dbConfigList != null) {
            for (Map<String, Object> db : dbConfigList) {
                String code = db.get("business_system_code") != null ? db.get("business_system_code").toString() : null;
                if (code == null || code.isEmpty()) continue;

                Map<String, Object> data = businessDataMap.get(code);
                if (data == null) {
                    data = initBusinessData(code, businessSystemNameMap);
                    businessDataMap.put(code, data);
                }
                Object count = db.get("data_count");
                if (count != null) {
                    long currentCount = (long) data.get("dataCount");
                    data.put("dataCount", currentCount + Long.parseLong(count.toString()));
                }
            }
        }

        // 2. 从文件配置表累加 fileCount 和 fileSizeGB
        if (fileConfigList != null) {
            for (Map<String, Object> file : fileConfigList) {
                String code = file.get("business_system_code") != null ? file.get("business_system_code").toString() : null;
                if (code == null || code.isEmpty()) continue;

                Map<String, Object> data = businessDataMap.get(code);
                if (data == null) {
                    data = initBusinessData(code, businessSystemNameMap);
                    businessDataMap.put(code, data);
                }

                String rescatalogId = file.get("rescatalog_id") != null ? file.get("rescatalog_id").toString() : null;
                int fileCount = getFileCountByRescatalogId(rescatalogId, rescatalogFileSizeMap);
                long currentFileCount = (long) data.get("fileCount");
                data.put("fileCount", currentFileCount + fileCount);

                double totalBytes = getTotalFileSizeByRescatalogId(rescatalogId, rescatalogFileSizeMap);
                double sizeGB = totalBytes / (1024.0 * 1024.0 * 1024.0);
                double currentFileSize = (double) data.get("fileSizeGB");
                data.put("fileSizeGB", currentFileSize + sizeGB);
            }
        }

        // 转换为 List 并格式化文件大小（保留两位小数）
        List<Map<String, Object>> chartDataList = new ArrayList<>();
        for (Map<String, Object> data : businessDataMap.values()) {
            Map<String, Object> formattedData = new LinkedHashMap<>(data);
            double fileSizeGB = (double) data.get("fileSizeGB");
            // 保留两位小数
            double roundedFileSizeGB = Double.parseDouble(DF.format(fileSizeGB));
            formattedData.put("fileSizeGB", roundedFileSizeGB);
            formattedData.put("fileSizeGBFormatted", formatFileSize(roundedFileSizeGB));
            chartDataList.add(formattedData);
        }

        chartDataList.sort((a, b) -> {
            long aCount = (long) a.get("dataCount");
            long bCount = (long) b.get("dataCount");
            return Long.compare(bCount, aCount);
        });

        return chartDataList;
    }

    /**
     * 构建表格数据
     */
    private List<Map<String, Object>> buildTableData(List<Map<String, Object>> fileConfigList,
                                                     List<Map<String, Object>> dbConfigList,
                                                     Map<String, String> businessSystemNameMap,
                                                     Map<String, List<Double>> rescatalogFileSizeMap) {
        Map<String, Map<String, Object>> businessDataMap = new LinkedHashMap<>();

        // 1. 从数据库配置表累加 dataCount，并获取操作人、操作时间
        if (dbConfigList != null) {
            for (Map<String, Object> db : dbConfigList) {
                String code = db.get("business_system_code") != null ? db.get("business_system_code").toString() : null;
                if (code == null || code.isEmpty()) continue;

                Map<String, Object> data = businessDataMap.get(code);
                if (data == null) {
                    data = initTableBusinessData(code, businessSystemNameMap);
                    businessDataMap.put(code, data);
                }
                Object count = db.get("data_count");
                if (count != null) {
                    long currentCount = (long) data.get("dataCount");
                    data.put("dataCount", currentCount + Long.parseLong(count.toString()));
                }
                Object operator = db.get("created_user_name");
                if (operator != null && !"".equals(operator.toString().trim())) {
                    data.put("operator", operator.toString());
                }
                Object operateTime = db.get("collection_time");
                if (operateTime != null && !"".equals(operateTime.toString().trim())) {
                    // 格式化时间，去掉毫秒
                    data.put("operateTime", formatDateTime(operateTime));
                }
            }
        }

        // 2. 从文件配置表累加 fileCount 和 fileSizeGB
        if (fileConfigList != null) {
            for (Map<String, Object> file : fileConfigList) {
                String code = file.get("business_system_code") != null ? file.get("business_system_code").toString() : null;
                if (code == null || code.isEmpty()) continue;

                Map<String, Object> data = businessDataMap.get(code);
                if (data == null) {
                    data = initTableBusinessData(code, businessSystemNameMap);
                    businessDataMap.put(code, data);
                }

                String rescatalogId = file.get("rescatalog_id") != null ? file.get("rescatalog_id").toString() : null;
                int fileCount = getFileCountByRescatalogId(rescatalogId, rescatalogFileSizeMap);
                long currentFileCount = (long) data.get("fileCount");
                data.put("fileCount", currentFileCount + fileCount);

                double totalBytes = getTotalFileSizeByRescatalogId(rescatalogId, rescatalogFileSizeMap);
                double sizeGB = totalBytes / (1024.0 * 1024.0 * 1024.0);
                double currentFileSize = (double) data.get("fileSizeGB");
                data.put("fileSizeGB", currentFileSize + sizeGB);

                // 从文件配置中取操作人/时间（如果数据库配置中没有）
                if ("-".equals(data.get("operator"))) {
                    Object operator = file.get("created_user_name");
                    if (operator != null && !"".equals(operator.toString().trim())) {
                        data.put("operator", operator.toString());
                    }
                }
                if ("-".equals(data.get("operateTime"))) {
                    Object operateTime = file.get("last_updated_date");
                    if (operateTime != null && !"".equals(operateTime.toString().trim())) {
                        // 格式化时间，去掉毫秒
                        data.put("operateTime", formatDateTime(operateTime));
                    }
                }
            }
        }

        // 转换为 List 并格式化文件大小
        List<Map<String, Object>> tableDataList = new ArrayList<>();
        for (Map<String, Object> data : businessDataMap.values()) {
            Map<String, Object> formattedData = new LinkedHashMap<>(data);
            double fileSizeGB = (double) data.get("fileSizeGB");
            formattedData.put("fileSizeGB", formatFileSize(fileSizeGB));
            tableDataList.add(formattedData);
        }

        tableDataList.sort((a, b) -> {
            long aCount = (long) a.get("dataCount");
            long bCount = (long) b.get("dataCount");
            return Long.compare(bCount, aCount);
        });

        return tableDataList;
    }

    /**
     * 初始化业务数据（用于图表）
     */
    private Map<String, Object> initBusinessData(String code, Map<String, String> businessSystemNameMap) {
        Map<String, Object> data = new HashMap<>();
        data.put("businessSystemCode", code);
        data.put("businessSystemName", businessSystemNameMap.getOrDefault(code, code));
        data.put("dataCount", 0L);
        data.put("fileCount", 0L);
        data.put("fileSizeGB", 0.0);
        return data;
    }

    /**
     * 初始化业务数据（用于表格）
     */
    private Map<String, Object> initTableBusinessData(String code, Map<String, String> businessSystemNameMap) {
        Map<String, Object> data = new HashMap<>();
        data.put("businessSystemCode", code);
        data.put("businessSystemName", businessSystemNameMap.getOrDefault(code, code));
        data.put("dataCount", 0L);
        data.put("fileCount", 0L);
        data.put("fileSizeGB", 0.0);
        data.put("operator", "-");
        data.put("operateTime", "-");
        return data;
    }

    /**
     * 格式化文件大小（保留两位小数 + GB单位）
     */
    private String formatFileSize(double sizeGB) {
        if (sizeGB <= 0) return "0 GB";
        return DF.format(sizeGB) + " GB";
    }
}