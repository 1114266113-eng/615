package com.sunsheen.hearken.hkbdst.offlinedev;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动自愈（设计 §5.8 B5）：清理上次进程留下的 {@code running} 僵尸实例。
 *
 * <p>进程内的运行登记（{@code DevFlowRunningRegistry}）重启即失忆，而库里的实例状态不会自己回滚——
 * 于是重启后那些「上次还在跑」的实例会永远停在 {@code running}，把画布染成运行中、把删除保护卡死。
 * 所以启动时做一次收尾：
 * <ol>
 *   <li>先把 {@code start_time} 早于本次启动时间的 {@code running} <b>节点</b>实例置
 *       {@code failed}（{@code error_code=PROCESS_RESTARTED}，日志写明「可重跑」）；</li>
 *   <li>再把同样条件的 {@code running} <b>流程</b>实例置 {@code failed}。</li>
 * </ol>
 * 只处理 {@code running}；{@code waiting} 的实例<b>不</b>自动执行（避免重启瞬间同时涌起一批流程），
 * 需要补跑时由用户在监控页重跑或手工运行。
 */
@Component("DevFlowStartupRecovery")
public class DevFlowStartupRecovery implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowStartupRecovery.class);

    @Autowired
    private DevDataPort dataPort;

    @Override
    public void run(ApplicationArguments args) {
        LocalDateTime startupTime = LocalDateTime.now().minusSeconds(5);
        try {
            int nodes = recoverNodeRuns(startupTime);
            int runs = recoverFlowRuns(startupTime);
            int waiting = countWaitingRuns();
            if (nodes > 0 || runs > 0) {
                logger.warn("离线开发启动自愈完成：清理 running 节点实例 {} 个、流程实例 {} 个（error_code=PROCESS_RESTARTED，可在监控页重跑）",
                        nodes, runs);
            }
            if (waiting > 0) {
                logger.info("离线开发启动自愈：存在 {} 个 waiting 实例，未自动执行（需手工运行或重跑）", waiting);
            }
        } catch (Exception e) {
            logger.error("离线开发启动自愈失败（不影响应用启动）", e);
        }
    }

    /** running 节点实例 → failed */
    private int recoverNodeRuns(LocalDateTime startupTime) {
        int count = 0;
        String message = "应用重启导致本次执行中断，节点未完成；可在监控页重跑该时次";
        String log = "[ERROR] " + message + "（error_code=PROCESS_RESTARTED）\n";
        for (Map<String, Object> nodeRun : dataPort.select(DevNodeConstants.ID_SELECT_RUNNING_NODE_RUNS, null)) {
            LocalDateTime startTime = DevValues.toLocalDateTime(nodeRun.get("start_time"));
            if (startTime == null) {
                startTime = DevValues.toLocalDateTime(nodeRun.get("flow_start_time"));
            }
            if (startTime != null && startTime.isAfter(startupTime)) {
                continue;
            }
            Map<String, Object> param = new HashMap<>();
            param.put("node_run_id", DevValues.str(nodeRun.get("node_run_id")));
            param.put("duration_sec", DevValues.secondsBetween(startTime, LocalDateTime.now()));
            param.put("error_msg", message);
            param.put("log_text", log);
            dataPort.save(DevNodeConstants.ID_UPDATE_NODE_RUN_FAIL_AFTER_RESTART, param);
            count++;
        }
        return count;
    }

    /** running 流程实例 → failed */
    private int recoverFlowRuns(LocalDateTime startupTime) {
        int count = 0;
        for (Map<String, Object> run : dataPort.select(DevNodeConstants.ID_SELECT_RUNNING_FLOW_RUNS, null)) {
            LocalDateTime startTime = DevValues.toLocalDateTime(run.get("start_time"));
            if (startTime == null) {
                startTime = DevValues.toLocalDateTime(run.get("creation_date"));
            }
            if (startTime != null && startTime.isAfter(startupTime)) {
                continue;
            }
            Map<String, Object> param = new HashMap<>();
            param.put("run_id", DevValues.str(run.get("run_id")));
            param.put("duration_sec", DevValues.secondsBetween(startTime, LocalDateTime.now()));
            dataPort.save(DevNodeConstants.ID_UPDATE_FLOW_RUN_FAIL_AFTER_RESTART, param);
            count++;
        }
        return count;
    }

    /** waiting 实例数（启动时不自动执行，只记一条日志让人知道有积压） */
    private int countWaitingRuns() {
        Map<String, Object> param = new HashMap<>();
        param.put("run_state", DevNodeConstants.RUN_WAITING);
        List<Map<String, Object>> rows = dataPort.select(DevNodeConstants.ID_SELECT_FLOW_RUN_LIST, param);
        return rows.size();
    }
}
