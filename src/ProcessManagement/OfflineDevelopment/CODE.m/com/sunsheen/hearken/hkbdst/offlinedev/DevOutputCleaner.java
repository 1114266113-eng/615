package com.sunsheen.hearken.hkbdst.offlinedev;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevNodeOutput;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevNodeOutputStore;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevStagingTables;
import com.sunsheen.hearken.hkbdst.offlinedev.execute.DevTargetResolver;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 节点输出清理任务（设计二期 §4.6）：
 *
 * <pre>
 * 1) 选 managed='10' 且（expire_date &lt; now 或 status='creating' 且 creation_date &lt; now-1h）的记录，分批处理
 * 2) output_kind='table' 且 table_name 含 bdst_stg_：用记录的 connect_id 解析数据源 → DROP TABLE
 *    provider='file'：删除登记的文件
 * 3) 删除输出记录
 * </pre>
 *
 * <p><b>安全红线</b>：只处理 {@code managed='10'}、表名带 {@code bdst_stg_} 前缀且能在
 * {@code bdst_dev_node_output} 里查到登记的表；{@code external} 的业务表即使登记了也永不删除。
 * 绝不按前缀扫描全库。
 *
 * <p>单实例部署（Q6），因此不加分布式锁；批内失败只跳过当前记录，不阻断后续。
 */
@Component("DevOutputCleaner")
public class DevOutputCleaner {

    private static final Logger logger = LoggerFactory.getLogger(DevOutputCleaner.class);

    /** 一批最多处理多少条（避免一次查询把过期记录全量拉进内存） */
    @Value("${dev.flow.output-clean-batch:200}")
    private int batchSize;

    /** 是否启用清理（联调环境可关闭，避免误删共享库里的 staging 表） */
    @Value("${dev.flow.output-clean-enabled:true}")
    private boolean enabled;

    @Autowired
    private DevNodeOutputStore outputStore;

    @Autowired
    private DevTargetResolver targetResolver;

    @Scheduled(cron = "${dev.flow.output-clean-cron:0 0 3 * * ?}")
    public void clean() {
        if (!enabled) {
            logger.info("节点输出清理任务已关闭（dev.flow.output-clean-enabled=false）");
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        List<DevNodeOutput> expired;
        try {
            expired = outputStore.findExpired(now, now.minusHours(1));
        } catch (Exception e) {
            logger.error("查询过期节点输出失败，本次清理跳过", e);
            return;
        }
        if (expired.isEmpty()) {
            logger.debug("没有需要清理的节点输出");
            return;
        }
        int limit = Math.max(1, batchSize);
        int dropped = 0;
        int records = 0;
        int attempted = 0;
        // 额度按「实际删掉的记录」算而不是「扫过的记录」算：删不掉的记录（库不可达/无权限）
        // 会一直停留在结果集最前面，按扫描条数截断的话会让整批清理永远卡在这几条上
        for (int index = 0; index < expired.size(); index++) {
            if (records >= limit) {
                break;
            }
            if (attempted >= limit * 5) {
                // 大量记录都删不掉时不再空转，剩下的留到下一轮
                break;
            }
            attempted++;
            DevNodeOutput output = expired.get(index);
            try {
                if (dropTable(output)) {
                    dropped++;
                }
                deleteFile(output);
                outputStore.delete(output.getOutputId());
                records++;
            } catch (Exception e) {
                // 表删不掉（库不可达 / 权限）就保留记录，下次再试，避免"记录没了、表还在"
                logger.warn("清理节点输出失败，保留记录下次重试：output_id={}，table={}，原因={}",
                        output.getOutputId(), output.getTableName(), e.getMessage());
            }
        }
        logger.info("节点输出清理完成：扫描 {} 条，删除表 {} 张，删除记录 {} 条（批大小 {}）",
                expired.size(), dropped, records, limit);
    }

    /** 只删登记过、带 bdst_stg_ 前缀、且托管类型为 staging 的表 */
    private boolean dropTable(DevNodeOutput output) throws Exception {
        if (!output.isTable()) {
            return false;
        }
        String table = output.getTableName();
        if (table == null || table.trim().isEmpty()) {
            return false;
        }
        if (!DevNodeConstants.OUTPUT_MANAGED_STAGING.equals(output.getManaged())) {
            logger.warn("拒绝清理非代管输出表：{}（managed={}）", table, output.getManaged());
            return false;
        }
        if (!table.toLowerCase().contains("bdst_stg_")) {
            logger.warn("拒绝清理非 staging 表：{}", table);
            return false;
        }
        DevTargetResolver.Target target = targetResolver.resolve(output.getConnectId());
        try (Connection conn = target.getDataSource().getConnection()) {
            DevStagingTables.dropStagingTable(conn, table);
            // dropStagingTable 内部吞异常（降级再试一次），所以这里要回查一次：
            // 表还在就保留记录，等下一轮重试，避免「记录删了、表还在」再也清不掉
            if (DevStagingTables.exists(conn, table)) {
                throw new IllegalStateException("DROP TABLE 未生效，表仍存在：" + table);
            }
        }
        logger.info("已清理 staging 表：{}（output_id={}）", table, output.getOutputId());
        return true;
    }

    /** file 输出：删除登记的文件（只认 provider=file，避免误删 external 业务文件） */
    private void deleteFile(DevNodeOutput output) {
        if (!DevNodeConstants.OUTPUT_PROVIDER_FILE.equalsIgnoreCase(output.getProvider())) {
            return;
        }
        String path = filePath(output.getInlineJson());
        if (path == null || path.isEmpty()) {
            return;
        }
        try {
            Path file = Paths.get(path);
            boolean deleted = Files.deleteIfExists(file);
            logger.info("{}文件输出：{}", deleted ? "已清理" : "文件已不存在，跳过", path);
        } catch (Exception e) {
            logger.warn("删除输出文件失败：{}（{}）", path, e.getMessage());
        }
    }

    private String filePath(String inlineJson) {
        if (inlineJson == null || inlineJson.trim().isEmpty()) {
            return null;
        }
        try {
            JSONArray array = JSONUtil.parseArray(inlineJson);
            if (array.isEmpty()) {
                return null;
            }
            JSONObject row = array.getJSONObject(0);
            return row == null ? null : row.getStr(DevNodeConstants.OUTPUT_FILE_KEY);
        } catch (Exception e) {
            return null;
        }
    }
}
