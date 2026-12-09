// 模拟后端接口客户端：统一请求 public/mock-api/*.json 并解析标准 REST 信封
// 研发任务域分析组件（KPI 总览 / 高风险对象）已接入真实后端，
// 其余组件仍读取演示 mock；真实接口不可用时自动回退到 mock，保证页面不空转。

const BASE = import.meta.env.BASE_URL || "/";
const API_BASE = (import.meta.env.VITE_API_URL || "").replace(/\/$/, "");
const REAL_WIDGET_IDS = new Set([
  "cmp_rd_kpi",
  "cmp_rd_overdue",
  "cmp_rd_pattern",
  "cmp_cross_heatmap",
  "cmp_rd_trend",
]);

function apiUrl(endpoint) {
  return `${BASE.replace(/\/$/, "")}/mock-api/${endpoint}`;
}

/** 读取登录态 Token（与 axios 请求头保持一致），真实接口在非免登录环境需要 */
function authHeaders() {
  try {
    const keys = [];
    for (let i = 0; i < localStorage.length; i++) {
      const key = localStorage.key(i);
      if (key === "user" || key.endsWith("-userStore")) {
        keys.push(key);
      }
    }
    for (const key of keys) {
      const raw = localStorage.getItem(key);
      const token = raw ? JSON.parse(raw).accessToken : "";
      if (token) {
        return { Authorization: `Bearer ${token}` };
      }
    }
    return {};
  } catch {
    return {};
  }
}

/** 请求分析组件真实后端接口 */
async function requestRealWidget(componentId, params = {}, apiPath = "") {
  const started = performance.now();
  const res = await fetch(`${API_BASE}/data/AnalysisWidgetData.json`, {
    method: "POST",
    headers: { "Content-Type": "application/json", Accept: "application/json", ...authHeaders() },
    body: JSON.stringify({ component_id: componentId, ...params }),
  });
  if (!res.ok) {
    throw new Error(`分析组件接口[${componentId}]请求失败: HTTP ${res.status}`);
  }
  const payload = await res.json();
  if (payload?.code !== 200 && payload?.code !== 1) {
    throw new Error(payload?.message || `分析组件接口[${componentId}]返回异常`);
  }
  const data = payload?.data;
  if (!data || typeof data !== "object") {
    throw new Error(`分析组件接口[${componentId}]返回数据为空`);
  }
  return {
    ...data,
    meta: {
      componentId,
      apiPath: apiPath || `/api/widgets/${componentId}`,
      request: params,
      requestId: data.meta?.requestId || `REQ-${stamp()}`,
      serverTime: data.meta?.serverTime || new Date().toLocaleString("zh-CN", { hour12: false }),
      latencyMs: Math.round(performance.now() - started),
    },
  };
}

async function requestJson(endpoint) {
  const url = apiUrl(endpoint);
  const res = await fetch(url, {
    headers: { Accept: "application/json" },
  });
  if (!res.ok) {
    throw new Error(`Mock API [${url}] 请求失败: HTTP ${res.status}`);
  }
  const payload = await res.json();
  if (payload.code !== 200) {
    throw new Error(payload.message || `Mock API [${endpoint}] 返回异常`);
  }
  return payload.data;
}

function pad(n) {
  return String(n).padStart(2, "0");
}

function stamp() {
  const d = new Date();
  return `${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}-${pad(d.getHours())}${pad(
    d.getMinutes(),
  )}${pad(d.getSeconds())}`;
}

/**
 * 模拟 POST 动作接口：
 * 1. 按 action 从 actions.json 取响应模板
 * 2. 按请求参数（如 datasetId）选择对应返回分支
 * 3. 补齐单据号 / 服务端时间 / 耗时，形成一次完整的接口往返
 */
async function postAction(action, params = {}) {
  const actions = await requestJson("actions.json");
  const tpl = actions[action];
  if (!tpl) {
    throw new Error(`Mock API [${action}] 未定义动作接口`);
  }

  const started = performance.now();
  await new Promise((resolve) => setTimeout(resolve, tpl.latencyMs ?? 320));
  const roundTripMs = Math.round(performance.now() - started);

  const body = { ...tpl };
  delete body.latencyMs;
  delete body.byDataset;
  delete body.fallback;

  if (action === "recompute") {
    const key = params.datasetId || "";
    Object.assign(body, tpl.byDataset?.[key] || tpl.fallback || {});
  }

  if (action === "algExplore") {
    const key = params.datasetId || "ds_rd_proc_v1";
    const branch = tpl.byDataset?.[key] || tpl.byDataset?.ds_rd_proc_v1 || {};
    Object.assign(body, JSON.parse(JSON.stringify(branch)));
    const minConf = Number(params.minConfidence || 0);
    if (minConf > 0 && Array.isArray(body.patterns)) {
      body.patterns = body.patterns.filter((p) => Number(p.confidence || 100) >= minConf);
    }
    const periods = Number(params.forecastPeriods || 3);
    if (body.trend && Array.isArray(body.trend.months)) {
      const keepLen = 7 + (periods === 6 ? 6 : 3);
      body.trend.months = body.trend.months.slice(0, keepLen);
      body.trend.actual = body.trend.actual.slice(0, keepLen);
      body.trend.baseline = body.trend.baseline.slice(0, keepLen);
      body.trend.forecast = body.trend.forecast.slice(0, keepLen);
    }
  }

  if (body.rulePrefix) body.ruleNo = `${body.rulePrefix}-${stamp().slice(9)}`;
  if (body.ticketPrefix)
    body.ticketNo = `${body.ticketPrefix}-${stamp().slice(9)}`;
  if (body.releasePrefix)
    body.releaseNo = `${body.releasePrefix}-${stamp().slice(0, 8)}.${stamp().slice(9)}`;

  return {
    ...body,
    action,
    requestId: `REQ-${stamp()}`,
    serverTime: `${new Date().toLocaleString("zh-CN", { hour12: false })}`,
    roundTripMs,
    request: params,
  };
}

/**
 * 模拟 GET 区块数据接口（每个区块组件一个独立接口）：
 * 1. 接口地址形如 /api/widgets/{componentId}，mock 层映射到 widget-data/{componentId}.json
 * 2. 每份接口数据只包含该区块渲染所需的字段（不再下发整域数据）
 * 3. 请求参数（数据源/元数据/阈值等）回显到 meta.request，便于在配置台核对数据契约
 * 4. 补齐 requestId / serverTime / 耗时，形成一次完整的接口往返
 */
async function fetchWidgetData(componentId, params = {}, apiPath = "") {
  if (REAL_WIDGET_IDS.has(componentId)) {
    try {
      return await requestRealWidget(componentId, params, apiPath);
    } catch (err) {
      console.warn(`[分析组件] ${componentId} 真实接口请求失败，回退演示数据：`, err?.message || err);
    }
  }

  const started = performance.now();
  await new Promise((resolve) =>
    setTimeout(resolve, 180 + Math.round(Math.random() * 160)),
  );
  const data = await requestJson(`widget-data/${componentId}.json`);
  return {
    ...data,
    meta: {
      componentId,
      apiPath: apiPath || `/api/widgets/${componentId}`,
      request: params,
      requestId: `REQ-${stamp()}`,
      serverTime: new Date().toLocaleString("zh-CN", { hour12: false }),
      latencyMs: Math.round(performance.now() - started),
    },
  };
}

export const mockApi = {
  fetchDatasets: () => requestJson("datasets.json"),
  fetchWorkflows: () => requestJson("workflows.json"),
  fetchModels: () => requestJson("models.json"),
  fetchNlpTags: () => requestJson("nlp-tags.json"),
  fetchApps: () => requestJson("apps.json"),
  fetchAnalysisThemes: () => requestJson("analysis-themes.json"),
  fetchFlightRndQuality: () => requestJson("flight-rnd-quality.json"),
  fetchDecisions: () => requestJson("decisions.json"),
  fetchWidgetData,
  postAction,
};
