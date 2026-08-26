package com.sunsheen.hearken.bdst.external.api;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 数据清理定时任务
 * 每隔 60 秒扫描一次所有已开启（enabled='1'）的数据清理规则，
 * 对达到执行时刻（clean_time，默认每天一次）且当天尚未执行的资料集执行数据清理。
 * 通过 @EnableScheduling 启用（见 Sunsheen_systemApplication）。
 */
@Component("CleanDataScheduler")
@Slf4j
public class CleanDataScheduler {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("CleanDataExecutorComponent")
    CleanDataExecutorComponent cleanDataExecutor;

    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    public void scanAndClean() {
        List<Map<String, Object>> rules = queryEnabledCleanRules();
        if (rules == null || rules.isEmpty()) {
            return;
        }
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String today = now.substring(0, 10);
        String nowHm = now.substring(11, 16);
        for (Map<String, Object> rule : rules) {
            try {
                String rescatalogId = rule.get("rescatalog_id") == null ? "" : rule.get("rescatalog_id").toString();
                String cleanTime = rule.get("clean_time") == null ? "02:00" : rule.get("clean_time").toString();
                Object lastClean = rule.get("last_clean_time");
                boolean executedToday = lastClean != null && lastClean.toString().startsWith(today);
                if (executedToday) {
                    continue;
                }
                if (nowHm.compareTo(cleanTime) >= 0) {
                    log.info("数据清理定时任务触发：资料集 {} 执行时刻 {}", rescatalogId, cleanTime);
                    long deleted = cleanDataExecutor.executeClean(rescatalogId);
                    log.info("数据清理定时任务完成：资料集 {} 删除 {} 条", rescatalogId, deleted);
                }
            } catch (Exception e) {
                log.error("数据清理定时任务执行异常", e);
            }
        }
    }

    private List<Map<String, Object>> queryEnabledCleanRules() {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "DataPush.selectEnabledCleanRules");
        return (List<Map<String, Object>>) queryDataForList.run(param);
    }
}
