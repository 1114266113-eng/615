package com.sunsheen.hearken.hkbdst.offlinedev;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * 离线开发 · 测试环境手动运行流程触发接口（方案 A：代理触发开发环境流程执行器）。
 *
 * <pre>
 * POST /data/DevFlowDevRun.json
 * { "flow_id": "...", "biz_date": "20261012", "trigger_type": "manual" }
 * </pre>
 *
 * <p>设计说明：
 * <ul>
 *   <li>环境约定：prod = 开发环境（流程执行器所在服务器），dev = 测试环境；</li>
 *   <li>定时调度仅在 dev 环境运行，prod 不允许；</li>
 *   <li>非 prod 环境（dev）不本机执行手工运行，本接口专门供其使用，将运行请求代理转发至开发环境（{@code prod.url}），
 *       由开发环境的 {@code DevFlowExecutor} 执行 DAG 任务；</li>
 *   <li>若当前已在 prod 环境（开发环境），本接口自动委托给本地 {@link DevFlowRunComponent} 执行。</li>
 * </ul>
 */
@Service("DevFlowDevRunComponent")
@BixComponentPackage(dirname = "hkbdst/offlinedev", type = "SYSTEM")
public class DevFlowDevRunComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(DevFlowDevRunComponent.class);

    @Autowired
    private Environment environment;

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    @Value("${prod.url:}")
    private String prodUrl;

    @Autowired
    private DevFlowRunComponent localRunComponent;

    private final RestTemplate restTemplate = createRestTemplate();

    @Override
    @WebRemote(paramsType = { "data", "json" })
    @Component(name = "DevFlowDevRunComponent", memo = "离线开发（测试环境）：手工运行流程并触发开发环境流程执行器", type = "data")
    @Params({
        @ParamItem(type = "java.lang.String", name = "flow_id", comment = "作业流程ID"),
        @ParamItem(type = "java.lang.String", name = "biz_date", comment = "业务日期 yyyyMMdd（脚本 ${bizdate} 用），选填"),
        @ParamItem(type = "java.lang.String", name = "trigger_type", comment = "触发方式：manual 手工（默认）"),
        @ParamItem(type = "java.lang.String", name = "run_batch", comment = "执行时次，选填")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "运行结果：run_id / run_batch / run_state / node_count / msg")
    })
    public Object run(Map param) {
        if (isProd()) {
            logger.info("当前运行环境为开发环境(prod)，DevFlowDevRunComponent 直接委托本地 DevFlowRunComponent 执行");
            return localRunComponent.run(param);
        }

        if (prodUrl == null || prodUrl.trim().isEmpty()) {
            throw new RuntimeException("当前环境[" + activeProfile + "]未配置 prod.url，无法代理触发开发环境流程执行器。请在 application-dev.yml 中配置 prod.url");
        }

        String flowId = DevValues.str(param.get("flow_id"));
        if (flowId.isEmpty()) {
            throw new RuntimeException("flow_id 不能为空");
        }

        String targetUrl = buildTargetUrl(prodUrl);
        logger.info("测试环境手动运行流程[{}]：代理转发至开发环境 {}", flowId, targetUrl);

        try {
            Map<?, ?> response = restTemplate.postForObject(targetUrl, param, Map.class);
            if (response == null) {
                throw new RuntimeException("开发环境流程执行器返回空响应：targetUrl=" + targetUrl);
            }

            Object code = response.get("code");
            boolean success = false;
            if (code instanceof Number number) {
                int val = number.intValue();
                success = (val == 1 || val == 200);
            }
            if (!success) {
                throw new RuntimeException("开发环境执行流程失败：" + response.get("msg"));
            }

            Object data = response.get("data");
            if (data instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> dataMap = (Map<String, Object>) data;
                return dataMap;
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("data", data);
            result.put("msg", DevValues.str(response.get("msg")));
            return result;
        } catch (Exception e) {
            logger.error("调用开发环境流程触发接口异常：targetUrl={}", targetUrl, e);
            throw new RuntimeException("调用开发环境流程执行器失败：" + e.getMessage(), e);
        }
    }

    /** 是否运行在开发环境（prod）：prod=开发环境（流程执行器所在服务器），dev=测试环境。 */
    private boolean isProd() {
        if (environment != null && environment.acceptsProfiles(Profiles.of("prod"))) {
            return true;
        }
        if (activeProfile != null) {
            for (String p : activeProfile.split("[,;\\s]+")) {
                if ("prod".equalsIgnoreCase(p.trim())) {
                    return true;
                }
            }
        }
        return false;
    }

    private String buildTargetUrl(String base) {
        String url = base.trim();
        if (!url.endsWith("/")) {
            url += "/";
        }
        if (!url.contains("/sunsheen_system/service") && !url.contains("/service")) {
            url += "sunsheen_system/service/";
        }
        return url + "json/DevFlowRun.json";
    }

    private RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(8000);
        factory.setReadTimeout(15000);
        return new RestTemplate(factory);
    }
}
