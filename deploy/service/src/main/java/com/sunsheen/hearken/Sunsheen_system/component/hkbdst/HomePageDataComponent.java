package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.text.DecimalFormat;
import java.util.*;

@Service("HomePageDataComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class HomePageDataComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "HomePageDataComponent", memo = "首页数据展示", type = "data")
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

        // 4. 构建业务系统名称映射：code -> name
        Map<String, String> businessSystemNameMap = new HashMap<>();
        if (businessSystemList != null) {
            for (Map<String, Object> bs : businessSystemList) {
                String code = bs.get("business_system_code") != null ? bs.get("business_system_code").toString() : null;
                String name = bs.get("business_system_name") != null ? bs.get("business_system_name").toString() : null;
                if (code != null && !code.isEmpty()) {
                    businessSystemNameMap.put(code, name != null ? name : code);
                }
            }
        }

        // 5. 组装返回数据
        Map<String, Object> result = new HashMap<>();

        // ========== 第一排：统计卡片数据 ==========
        Map<String, Object> statistics = buildStatistics(fileConfigList, dbConfigList);
        result.put("statistics", statistics);

        // ========== 第二排：柱状图数据 ==========
        List<Map<String, Object>> chartData = buildChartData(fileConfigList, dbConfigList, businessSystemNameMap);
        result.put("chartData", chartData);

        // ========== 第三排：数据详情表格 ==========
        List<Map<String, Object>> tableData = buildTableData(fileConfigList, dbConfigList, businessSystemNameMap);
        result.put("tableData", tableData);

        return result;
    }

    /**
     * 构建统计卡片数据
     */
    private Map<String, Object> buildStatistics(List<Map<String, Object>> fileConfigList,
                                                List<Map<String, Object>> dbConfigList) {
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

        // 总文件数（累加 data_count，来自文件配置表）
        long totalFileCount = 0;
        if (fileConfigList != null) {
            for (Map<String, Object> file : fileConfigList) {
                Object count = file.get("data_count");
                if (count != null) {
                    totalFileCount += Long.parseLong(count.toString());
                }
            }
        }
        statistics.put("totalFileCount", totalFileCount);

        // 总文件大小（累加 file_size，单位GB）
        double totalFileSizeGB = 0;
        if (fileConfigList != null) {
            for (Map<String, Object> file : fileConfigList) {
                Object fileSize = file.get("file_size");
                if (fileSize != null) {
                    try {
                        // 字节转GB
                        double sizeInGB = Double.parseDouble(fileSize.toString()) / (1024.0 * 1024.0 * 1024.0);
                        totalFileSizeGB += sizeInGB;
                    } catch (NumberFormatException e) {
                        // 忽略转换失败
                    }
                }
            }
        }
        statistics.put("totalFileSizeGB", totalFileSizeGB);
        statistics.put("totalFileSizeFormatted", formatFileSize(totalFileSizeGB));

        return statistics;
    }

    /**
     * 构建柱状图数据
     * 按业务系统名称分组，展示：总条数、总文件数、总文件大小（GB）
     * 只展示在dbConfigList和fileConfigList中有数据的业务系统
     */
    private List<Map<String, Object>> buildChartData(List<Map<String, Object>> fileConfigList,
                                                     List<Map<String, Object>> dbConfigList,
                                                     Map<String, String> businessSystemNameMap) {
        // 使用 Map 聚合各业务系统的数据
        Map<String, Map<String, Object>> businessDataMap = new LinkedHashMap<>();

        // 1. 从数据库配置表累加 dataCount
        if (dbConfigList != null) {
            for (Map<String, Object> db : dbConfigList) {
                String code = db.get("business_system_code") != null ? db.get("business_system_code").toString() : null;
                if (code == null || code.isEmpty()) continue;

                Map<String, Object> data = businessDataMap.get(code);
                if (data == null) {
                    data = new HashMap<>();
                    data.put("businessSystemCode", code);
                    // 从映射中获取业务系统名称，如果没有则使用code
                    data.put("businessSystemName", businessSystemNameMap.getOrDefault(code, code));
                    data.put("dataCount", 0L);
                    data.put("fileCount", 0L);
                    data.put("fileSizeGB", 0.0);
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
                    data = new HashMap<>();
                    data.put("businessSystemCode", code);
                    data.put("businessSystemName", businessSystemNameMap.getOrDefault(code, code));
                    data.put("dataCount", 0L);
                    data.put("fileCount", 0L);
                    data.put("fileSizeGB", 0.0);
                    businessDataMap.put(code, data);
                }
                // 累加文件数
                Object count = file.get("data_count");
                if (count != null) {
                    long currentFileCount = (long) data.get("fileCount");
                    data.put("fileCount", currentFileCount + Long.parseLong(count.toString()));
                }
                // 累加文件大小（字节转GB）
                Object fileSize = file.get("file_size");
                if (fileSize != null) {
                    try {
                        double sizeInGB = Double.parseDouble(fileSize.toString()) / (1024.0 * 1024.0 * 1024.0);
                        double currentFileSize = (double) data.get("fileSizeGB");
                        data.put("fileSizeGB", currentFileSize + sizeInGB);
                    } catch (NumberFormatException e) {
                        // 忽略转换失败
                    }
                }
            }
        }

        // 转换为 List 返回，按数据条数降序排序
        List<Map<String, Object>> chartDataList = new ArrayList<>(businessDataMap.values());
        chartDataList.sort((a, b) -> {
            long aCount = (long) a.get("dataCount");
            long bCount = (long) b.get("dataCount");
            return Long.compare(bCount, aCount);
        });

        return chartDataList;
    }

    /**
     * 构建表格数据
     * 展示：业务系统名称、数据条数、文件个数、文件大小（GB）、操作人、操作时间
     * 只展示在dbConfigList和fileConfigList中有数据的业务系统
     */
    private List<Map<String, Object>> buildTableData(List<Map<String, Object>> fileConfigList,
                                                     List<Map<String, Object>> dbConfigList,
                                                     Map<String, String> businessSystemNameMap) {
        Map<String, Map<String, Object>> businessDataMap = new LinkedHashMap<>();

        // 1. 从数据库配置表累加 dataCount，并获取操作人、操作时间
        if (dbConfigList != null) {
            for (Map<String, Object> db : dbConfigList) {
                String code = db.get("business_system_code") != null ? db.get("business_system_code").toString() : null;
                if (code == null || code.isEmpty()) continue;

                Map<String, Object> data = businessDataMap.get(code);
                if (data == null) {
                    data = new HashMap<>();
                    data.put("businessSystemCode", code);
                    data.put("businessSystemName", businessSystemNameMap.getOrDefault(code, code));
                    data.put("dataCount", 0L);
                    data.put("fileCount", 0L);
                    data.put("fileSizeGB", 0.0);
                    data.put("operator", "-");
                    data.put("operateTime", "-");
                    businessDataMap.put(code, data);
                }
                // 累加数据条数
                Object count = db.get("data_count");
                if (count != null) {
                    long currentCount = (long) data.get("dataCount");
                    data.put("dataCount", currentCount + Long.parseLong(count.toString()));
                }
                // 更新操作人（取最新的）
                Object operator = db.get("created_user_name");
                if (operator != null && !"".equals(operator.toString().trim())) {
                    data.put("operator", operator.toString());
                }
                // 更新操作时间（取最新的）
                Object operateTime = db.get("last_updated_date");
                if (operateTime != null && !"".equals(operateTime.toString().trim())) {
                    data.put("operateTime", operateTime.toString());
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
                    data = new HashMap<>();
                    data.put("businessSystemCode", code);
                    data.put("businessSystemName", businessSystemNameMap.getOrDefault(code, code));
                    data.put("dataCount", 0L);
                    data.put("fileCount", 0L);
                    data.put("fileSizeGB", 0.0);
                    data.put("operator", "-");
                    data.put("operateTime", "-");
                    businessDataMap.put(code, data);
                }
                // 累加文件数
                Object count = file.get("data_count");
                if (count != null) {
                    long currentFileCount = (long) data.get("fileCount");
                    data.put("fileCount", currentFileCount + Long.parseLong(count.toString()));
                }
                // 累加文件大小（字节转GB）
                Object fileSize = file.get("file_size");
                if (fileSize != null) {
                    try {
                        double sizeInGB = Double.parseDouble(fileSize.toString()) / (1024.0 * 1024.0 * 1024.0);
                        double currentFileSize = (double) data.get("fileSizeGB");
                        data.put("fileSizeGB", currentFileSize + sizeInGB);
                    } catch (NumberFormatException e) {
                        // 忽略转换失败
                    }
                }
            }
        }

        // 转换为 List，按数据条数降序排序
        List<Map<String, Object>> tableDataList = new ArrayList<>(businessDataMap.values());
        tableDataList.sort((a, b) -> {
            long aCount = (long) a.get("dataCount");
            long bCount = (long) b.get("dataCount");
            return Long.compare(bCount, aCount);
        });

        return tableDataList;
    }

    /**
     * 格式化文件大小（输入为GB）
     */
    private String formatFileSize(double sizeGB) {
        if (sizeGB <= 0) return "0 GB";
        DecimalFormat df = new DecimalFormat("#.##");
        return df.format(sizeGB) + " GB";
    }
}