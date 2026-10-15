package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 离线开发 · 审核通过 / 驳回（设计 §2.2 #18、第 6 章）。
 *
 * <pre>
 * POST /data/DevAudit.json
 * { "submit_id": "...", "audit_state": "20", "audit_reason": "选填" }   // 20 通过 / 30 驳回
 * → { "submit_id": "...", "audit_state": "20", "release_state": "20", "msg": "审核通过，已发布" }
 * </pre>
 *
 * <p><b>通过</b>：单据置 {@code audit_state='20'}，并把该流程下所有节点任务置
 * {@code release_state='20'}（已发布，进入调度范围）；单节点提交只发布该节点。
 * <b>驳回</b>：单据置 {@code audit_state='30'}（{@code audit_reason} 必填），
 * {@code release_state} 保持 {@code '10'}，不影响既有已发布版本。
 *
 * <p><b>并发审核</b>：{@code updateAudit} 的 WHERE 里带 {@code audit_state='10'}，
 * 构件再前置校验一次当前状态，两个人同时点通过时后到的那次会拿到「已被处理」提示。
 * 审核人只落 {@code auditor_id}（当前登录 account，Q9），姓名由审核页 join {@code ts_user} 带出。
 */
@Service("DevAuditComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevAuditComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevAuditComponent.class);

    @Autowired
    private DevDataPort dataPort;

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevAuditComponent", memo = "离线开发：审核通过 / 驳回（通过即发布进入调度）", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "submit_id", comment = "提交单ID"),
        @ParamItem(type = "java.lang.String", name = "audit_state", comment = "审核结论：20 通过 / 30 驳回"),
        @ParamItem(type = "java.lang.String", name = "audit_reason", comment = "审核意见，驳回时必填")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "审核结果：submit_id / audit_state / release_state / msg")
    })
    @Transactional
    public Object run(Map param) {
        String submitId = DevValues.str(param.get("submit_id"));
        if (submitId.isEmpty()) {
            throw new RuntimeException("参数 submit_id 必传");
        }
        String auditState = DevValues.str(param.get("audit_state"));
        if (!DevNodeConstants.AUDIT_PASS.equals(auditState) && !DevNodeConstants.AUDIT_REJECT.equals(auditState)) {
            throw new RuntimeException("审核结论不合法：" + auditState + "，仅支持 20 通过 / 30 驳回");
        }
        String reason = DevValues.str(param.get("audit_reason"));
        if (DevNodeConstants.AUDIT_REJECT.equals(auditState) && reason.isEmpty()) {
            throw new RuntimeException("驳回必须填写审核意见（audit_reason）");
        }

        Map<String, Object> submit = dataPort.selectById(DevNodeConstants.ID_SELECT_SUBMIT_BY_ID, "submit_id", submitId);
        if (submit.isEmpty()) {
            throw new RuntimeException("提交单不存在：" + submitId);
        }
        String currentState = DevValues.str(submit.get("audit_state"));
        if (!DevNodeConstants.AUDIT_WAIT.equals(currentState)) {
            throw new RuntimeException("该提交已被处理（当前状态：" + auditStateLabel(currentState) + "），无需重复审核");
        }

        dataPort.save(DevNodeConstants.ID_UPDATE_AUDIT, row(
                "submit_id", submitId,
                "audit_state", auditState,
                "audit_reason", DevValues.trimToNull(reason)));

        String bizType = DevValues.str(submit.get("biz_type"));
        String bizId = DevValues.str(submit.get("biz_id"));
        String releaseState = DevNodeConstants.RELEASE_UNPUBLISHED;
        String message;
        if (DevNodeConstants.AUDIT_PASS.equals(auditState)) {
            if (DevNodeConstants.BIZ_FLOW.equals(bizType)) {
                dataPort.save(DevNodeConstants.ID_PUBLISH_FLOW_TASKS, row("flow_id", bizId));
            } else {
                dataPort.save(DevNodeConstants.ID_PUBLISH_NODE_TASK, row("biz_id", bizId));
            }
            releaseState = DevNodeConstants.RELEASE_PUBLISHED;
            message = "审核通过，已发布（进入定时调度范围）";
        } else {
            message = "已驳回，任务保持未发布状态";
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("submit_id", submitId);
        result.put("biz_type", bizType);
        result.put("biz_id", bizId);
        result.put("biz_name", submit.get("biz_name"));
        result.put("audit_state", auditState);
        result.put("release_state", releaseState);
        result.put("msg", message);
        logger.info("审核离线开发成果：submit_id={}，对象={}（{}），结论={}，发布状态={}",
                submitId, bizId, submit.get("biz_name"), auditState, releaseState);
        return result;
    }

    private String auditStateLabel(String state) {
        if (DevNodeConstants.AUDIT_PASS.equals(state)) {
            return "已通过";
        }
        if (DevNodeConstants.AUDIT_REJECT.equals(state)) {
            return "已驳回";
        }
        return "待审核";
    }

    private Map<String, Object> row(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
