import { reactive } from "vue";
import { mockApi } from "#bdac-demo/api/mockClient";
import { appCenterApi } from "#bdac-demo/api/appCenterApi";
import { defaultSlotConfig, getDatasetFields } from "#bdac-demo/data/widgetContracts";
import { buildDefaultPageConfig, normalizeSlotBinding } from "#bdac-demo/data/pageSchema";
import { APP_RUNTIME } from "#bdac-demo/data/appRuntime";

export function nowTimeString() {
  const now = new Date();
  const pad = (n) => String(n).padStart(2, "0");
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`;
}

export function buildSlotsFromTemplate(
  templateId,
  pageTemplates = [],
  componentLibrary = [],
  overrideMap = {},
) {
  const tpl =
    pageTemplates.find((t) => t.id === templateId) || pageTemplates[0];
  if (!tpl) return [];
  return tpl.slots.map((s) => {
    const compId = overrideMap[s.slotKey]?.componentId || s.defaultComponentId;
    const comp =
      componentLibrary.find((c) => c.id === compId) || componentLibrary[0];
    return {
      slotKey: s.slotKey,
      slotLabel: s.slotLabel,
      span: s.span,
      componentId: comp?.id || s.defaultComponentId,
      customTitle:
        overrideMap[s.slotKey]?.customTitle || comp?.name || s.slotLabel,
      chartType:
        overrideMap[s.slotKey]?.chartType ||
        comp?.defaultChartType ||
        "default",
      datasetId:
        overrideMap[s.slotKey]?.datasetId ||
        comp?.defaultDatasetId ||
        "ds_rd_proc_v1",
      metadataKeys: overrideMap[s.slotKey]?.metadataKeys || [
        ...(comp?.defaultMetadata || []),
      ],
      config: {
        ...defaultSlotConfig(comp?.id),
        ...(overrideMap[s.slotKey]?.config || {}),
      },
    };
  });
}

/**
 * 优化成效基线随分析口径变化：数据源类型、风险阈值、时间窗口都会影响闭环前基线。
 * 保证“数据驱动决策”在闭环台账里可复现，而不是写死常量。
 */
export function buildOptimizationCompare(scope = {}) {
  const typeFactor =
    scope.datasetType === "raw"
      ? 1.12
      : scope.datasetType === "anomaly"
        ? 0.34
        : 1;
  const rangeFactor =
    scope.timeRange === "3m" ? 0.62 : scope.timeRange === "6m" ? 0.81 : 1;
  const th = Number(scope.threshold ?? 75);
  const thFactor = 1 + ((75 - th) / 100) * 1.6;
  // 平均超期天数（天）/ 高风险任务对象（个）/ 长尾滞留任务（个）
  const days = Number((11.4 * typeFactor * thFactor).toFixed(1));
  const riskObjects = Math.max(
    3,
    Math.round(27 * typeFactor * rangeFactor * thFactor),
  );
  const backlog = Number((128.0 * thFactor).toFixed(1));
  const target = {
    days: Number((days * 0.67).toFixed(1)),
    riskObjects: Math.max(1, Math.round(riskObjects * 0.62)),
    backlog: Number((backlog * 0.45).toFixed(1)),
  };
  const beforeRate = Number((78.4 - (th - 75) * 0.12).toFixed(1));
  const afterRate = Number(
    (beforeRate + (beforeRate < 80 ? 6.2 : 3.1)).toFixed(1),
  );
  return {
    metricName: "任务按期完成率",
    before: `${beforeRate}%`,
    after: "待闭环验证",
    afterValue: `${afterRate}%`,
    delta: `预期 +${(afterRate - beforeRate).toFixed(1)}pct`,
    cycleBefore: `${days} 天`,
    cycleAfter: `预计 ${target.days} 天`,
    baseline: { days, riskObjects, backlog },
    target,
  };
}

let initPromise = null;

export const analysisStore = reactive({
  initialized: false,
  loading: false,
  loadError: "",

  // 数据集与预处理
  datasets: [],
  metadataDomains: [],
  samplesByDataset: {},
  preprocessOperators: [],

  // 自动化流程与规则
  operatorPalette: [],
  flows: [],
  ruleAssets: [],
  executionLogs: [],

  // 算法模型与算力
  algorithms: [],
  models: [],
  computeQueues: [],

  // NLP 与标签画像
  nlpDocuments: [],
  qaPresets: [],
  auditLogs: [],
  tagCatalog: [],
  userPortraits: [],

  // 智慧应用与配置
  apps: [],
  appChangeLogs: [
    {
      id: "CHG-01",
      appName: "研发过程运行趋势分析",
      version: "v2.1",
      action: "发布上线",
      operator: "张工",
      time: "2026-12-01 09:00:00",
      note: "新增 What-If 业务优化推演与信息提纯漏斗，对齐招标 7.2.3.4 管理系统趋势分析",
    },
    {
      id: "CHG-02",
      appName: "工程评审与变更闭环分析",
      version: "v1.4",
      action: "绑定模型",
      operator: "李工",
      time: "2026-11-30 17:10:00",
      note: "关联已发布模型 mdl_eng_review_v1 (v1.8)，对齐 7.2.3.5 工程管理系统数据展示",
    },
  ],
  pageTemplates: [],
  componentLibrary: [],
  guidedSteps: [],
  stdFiles: [],
  airKbCases: [],
  themes: [],
  activeConfigThemeId: "theme_rd_process",

  // 主题分析数据（对齐机载研云信息化系统数据湖）
  rdProcessData: null,
  engReviewData: null,
  portalOpsData: null,
  flightQualityData: null,
  /** 飞控质量分析 ADS 结果（页面编排流程执行后写入的 4 张结果表数据） */
  flightQualityAds: null,

  // 决策闭环与产物
  acknowledgedAlertIds: [],
  alerts: [],
  decisionRecords: [],
  artifacts: [],

  async ensureInitialized() {
    if (this.initialized) return;
    if (initPromise) return initPromise;

    this.loading = true;
    this.loadError = "";
    initPromise = (async () => {
      try {
        const [dsData, wfData, mdlData, nlpData, appData, themeData, decData, fqData] =
          await Promise.all([
            mockApi.fetchDatasets(),
            mockApi.fetchWorkflows(),
            mockApi.fetchModels(),
            mockApi.fetchNlpTags(),
            mockApi.fetchApps(),
            mockApi.fetchAnalysisThemes(),
            mockApi.fetchDecisions(),
            mockApi.fetchFlightRndQuality(),
          ]);

        this.datasets = dsData.catalog || [];
        // 飞控遥测真实表：智能洞察按 flight_control_data 表结构与字段做真实分析
        if (!this.datasets.some((d) => d.id === "flight_control_data")) {
          this.datasets.push({
            id: "flight_control_data",
            code: "FLIGHT_CONTROL_DATA",
            name: "飞控遥测数据（flight_control_data）",
            domain: "飞控数据管理域",
            sourceStage: "ODS 原始遥测数据",
            status: "已发布",
            recordCount: 1000,
            validCount: 1000,
            anomalyCount: 0,
            storageSize: "—",
            partitions: 1,
            cleanRate: 100,
            sampleCount: 1000,
            updateTime: "2026-11-30 11:39:30",
            defaultMetadata: ["bat_volt", "warn_code", "link_rssi", "gps_fix", "flight_mode"],
            availableFields: [
              "id", "flight_no", "data_ts", "frame_seq", "device_sn", "link_rssi", "flight_mode",
              "ctrl_source", "is_armed", "is_landed", "roll", "pitch", "yaw", "lat", "lon", "alt",
              "rel_alt", "vx", "vy", "vz", "throttle", "bat_volt", "bat_current", "bat_remain",
              "fault_code", "warn_code", "gps_fix", "gps_sat_num", "create_time",
            ],
            summary: "飞控遥测原始表，含姿态、位置、电池、GPS 与告警码等 58 个字段",
            datasetType: "raw",
            version: "v1",
            versionNote: "ODS 原始表",
          })
        }
        this.metadataDomains = dsData.metadataDomains || [];
        this.samplesByDataset = dsData.samplesByDataset || {};
        this.preprocessOperators = dsData.preprocessOperators || [];

        this.operatorPalette = wfData.operatorPalette || [];
        this.flows = wfData.flows || [];
        this.ruleAssets = wfData.ruleAssets || [];
        this.executionLogs = wfData.executionLogs || [];

        this.algorithms = mdlData.algorithms || [];
        this.models = mdlData.models || [];
        this.computeQueues = mdlData.computeQueues || [];

        this.nlpDocuments = nlpData.documents || [];
        this.qaPresets = nlpData.qaPresets || [];
        this.auditLogs = nlpData.auditLogs || [];
        this.tagCatalog = nlpData.tagCatalog || [];
        this.userPortraits = nlpData.userPortraits || [];

        this.apps = appData.apps || [];
        this.pageTemplates = appData.pageTemplates || [];
        this.componentLibrary = appData.componentLibrary || [];
        this.guidedSteps = appData.guidedSteps || [];
        this.stdFiles = appData.appSpecificData?.stdFiles || [];
        this.airKbCases = appData.appSpecificData?.airKbCases || [];
        this.themes = [
          {
            id: "theme_rd_process",
            name: "研发过程运行趋势分析",
            category: "管理系统数据趋势与可视化",
            routePath: "/bdac_app/result/app_rd_process",
            templateId: "tpl_four_zone",
            datasetId: "ds_rd_proc_v1",
            metadataKeys: [
              "计划节点",
              "任务类型",
              "超期天数",
              "综合风险分",
              "任务聚类标签",
            ],
            updatedAt: "2026-12-01 09:00:00",
            slots: buildSlotsFromTemplate(
              "tpl_four_zone",
              this.pageTemplates,
              this.componentLibrary,
            ),
          },
          {
            id: "theme_eng_review",
            name: "工程评审与变更闭环",
            category: "工程管理系统数据展示",
            routePath: "/bdac_app/result/app_eng_review",
            templateId: "tpl_top_dual",
            datasetId: "ds_eng_review_v1",
            metadataKeys: ["评审类型", "变更影响域", "评审时长", "综合风险分"],
            updatedAt: "2026-11-30 17:10:00",
            slots: buildSlotsFromTemplate(
              "tpl_top_dual",
              this.pageTemplates,
              this.componentLibrary,
            ),
          },
          {
            id: "theme_portal_ops",
            name: "研发协同工具效能与活跃分析",
            category: "研发协同效能",
            routePath: "/bdac_app/result/app_portal_ops",
            templateId: "tpl_dual_split",
            datasetId: "ds_portal_log_v1",
            metadataKeys: [
              "用户单位",
              "研发角色",
              "模块名称",
              "驻留时长",
              "活跃标识",
            ],
            updatedAt: "2026-11-29 14:30:00",
            slots: buildSlotsFromTemplate(
              "tpl_dual_split",
              this.pageTemplates,
              this.componentLibrary,
            ),
          },
          {
            id: "theme_flight_quality",
            name: "飞控航电研制质量分析",
            category: "飞控研制质量",
            routePath: "/bdac_analysis/bdac_app_flight_quality",
            templateId: "tpl_flight_quality",
            datasetId: "ds_flight_rnd_quality",
            metadataKeys: [
              "项目编号",
              "计划节点",
              "责任单位",
              "计划完成日期",
              "超期天数",
              "综合风险分",
              "清洗场景",
              "遥测异常类型",
              "飞控故障码",
            ],
            updatedAt: "2026-12-07 17:30:00",
            slots: buildSlotsFromTemplate(
              "tpl_flight_quality",
              this.pageTemplates,
              this.componentLibrary,
            ),
          },
        ];

        this.rdProcessData = themeData.rd_process || null;
        this.engReviewData = themeData.eng_review || null;
        this.portalOpsData = themeData.portal_ops || null;
        this.flightQualityData = fqData || null;

        this.decisionRecords = decData.records || [];
        this.alerts = decData.alerts || [];
        this.artifacts = decData.artifacts || [];

        this.initialized = true;
      } catch (err) {
        this.loadError = err?.message || "接口数据加载失败";
      } finally {
        this.loading = false;
      }
    })();

    return initPromise;
  },

  /** 读取飞控质量 ADS 结果表（供组件库 / 配置台预览使用） */
  async ensureFlightQualityAds(force = false) {
    if (this.flightQualityAds && !force) return this.flightQualityAds;
    try {
      const res = await appCenterApi.flightQualityAds();
      const data = res?.data ?? res;
      if (data && typeof data === "object") {
        this.flightQualityAds = data;
      }
    } catch (err) {
      console.warn("[飞控质量] ADS 结果加载失败：", err?.message || err);
    }
    return this.flightQualityAds;
  },

  /** 执行页面编排流程并刷新 ADS 结果（飞控质量分析页使用） */
  async runPageFlowAndRefresh(flowId) {
    if (!flowId) return null;
    await appCenterApi.pageFlowRun({ flow_id: flowId });
    return this.ensureFlightQualityAds(true);
  },

  getThemeById(themeId) {
    return this.themes.find((t) => t.id === themeId) || this.themes[0];
  },

  /* ---------------- 应用页面配置：表单页 / 步骤页 / 结果页（7.2.2.3.2⑥⑦ / 3.3） ---------------- */
  ensurePageConfig(appId) {
    const app = this.apps.find((a) => a.id === appId);
    if (!app) return null;
    const theme = this.themes.find((t) => t.id === app.themeId) || null;
    const def = buildDefaultPageConfig(app, {
      theme,
      guidedSteps: this.guidedSteps,
    });
    if (!app.pageConfig) {
      app.pageConfig = def;
    } else {
      // 兼容历史配置：补齐缺失的页面分区，避免配置台某页签空白
      if (!app.pageConfig.form?.fields) app.pageConfig.form = def.form;
      if (!Array.isArray(app.pageConfig.steps))
        app.pageConfig.steps = def.steps;
      if (!app.pageConfig.sources) app.pageConfig.sources = def.sources;
      if (!app.pageConfig.result) app.pageConfig.result = def.result;
      if (!app.pageConfig.result.outputs)
        app.pageConfig.result.outputs = def.result.outputs;
      // 看板与报告是结果页的固定形态（无开关），历史配置一律保证有值；报告可导出与否由配置决定
      app.pageConfig.result.outputs.dashboard = true;
      if (!app.pageConfig.result.outputs.report)
        app.pageConfig.result.outputs.report = def.result.outputs.report;
      app.pageConfig.result.outputs.report.enabled = true;
      if (
        typeof app.pageConfig.result.outputs.report.exportable !== "boolean"
      ) {
        app.pageConfig.result.outputs.report.exportable = true;
      }
      // 迁移历史「选模型/规则」步骤为业务表单引导步骤（含 fieldKeys）
      const hasLegacySteps =
        !app.pageConfig.steps.length ||
        app.pageConfig.steps.every((s) => !Array.isArray(s.fieldKeys));
      if (hasLegacySteps) {
        app.pageConfig.steps = def.steps;
      }
    }
    // 结果页槽位：优先沿用应用自身已保存的槽位，保证生成页严格按配置顺序；
    // 应用还没有槽位时，才以 theme 装配作为初始来源
    if (theme) {
      const runtime = APP_RUNTIME[app.id] || {};
      theme.slots.forEach((slot) => normalizeSlotBinding(slot, app, runtime));
      app.pageConfig.result.templateId = theme.templateId;
      if (
        !Array.isArray(app.pageConfig.result.slots) ||
        !app.pageConfig.result.slots.length
      ) {
        app.pageConfig.result.slots = theme.slots;
      } else {
        app.pageConfig.result.slots.forEach((slot) =>
          normalizeSlotBinding(slot, app, runtime),
        );
      }
    }
    return app.pageConfig;
  },

  setAppPageConfig(appId, patch = {}) {
    const cfg = this.ensurePageConfig(appId);
    if (!cfg) return null;
    if (patch.form) cfg.form = { ...cfg.form, ...patch.form };
    if (patch.steps) cfg.steps = patch.steps;
    if (patch.sources) cfg.sources = { ...cfg.sources, ...patch.sources };
    if (patch.result) {
      cfg.result = {
        ...cfg.result,
        ...patch.result,
        outputs: { ...cfg.result.outputs, ...(patch.result.outputs || {}) },
      };
    }
    const app = this.apps.find((a) => a.id === appId);
    if (app) {
      if (cfg.sources?.model?.modelId) {
        const model = this.models.find(
          (m) => m.id === cfg.sources.model.modelId,
        );
        if (model) app.boundModel = `${model.name} (${model.version})`;
      }
      app.updatedAt = nowTimeString();
    }
    return cfg;
  },

  getDatasetById(datasetId) {
    return this.datasets.find((d) => d.id === datasetId) || this.datasets[0];
  },

  datasetFields(datasetId) {
    return getDatasetFields(this.getDatasetById(datasetId));
  },

  /** 同域数据集：分析主题只允许选择本业务域的数据源 */
  datasetsByDomain(domain) {
    if (!domain) return [...this.datasets];
    const list = this.datasets.filter((d) => d.domain === domain);
    return list.length ? list : [...this.datasets];
  },

  applyThemeDataSource(themeId, datasetId, metadataKeys) {
    const theme = this.getThemeById(themeId);
    if (!theme) return;
    theme.datasetId = datasetId;
    theme.metadataKeys = [...metadataKeys];
    theme.slots.forEach((s) => {
      s.datasetId = datasetId;
      s.metadataKeys = [...metadataKeys];
    });
    theme.updatedAt = nowTimeString();
  },

  applyTemplateToTheme(themeId, templateId) {
    const theme = this.getThemeById(themeId);
    if (!theme) return;
    theme.templateId = templateId;
    theme.slots = buildSlotsFromTemplate(
      templateId,
      this.pageTemplates,
      this.componentLibrary,
    );
    theme.updatedAt = nowTimeString();
  },

  resetThemeSlots(themeId) {
    const theme = this.getThemeById(themeId);
    if (!theme) return;
    theme.slots = buildSlotsFromTemplate(
      theme.templateId,
      this.pageTemplates,
      this.componentLibrary,
    );
    theme.updatedAt = nowTimeString();
  },

  changeSlotComponent(themeId, slotKey, newComponentId) {
    const theme = this.getThemeById(themeId);
    if (!theme) return;
    const slot = theme.slots.find((s) => s.slotKey === slotKey);
    const comp = this.componentLibrary.find((c) => c.id === newComponentId);
    if (!slot || !comp) return;
    slot.componentId = comp.id;
    slot.customTitle = comp.name;
    slot.chartType = comp.defaultChartType;
    slot.datasetId = comp.defaultDatasetId;
    slot.metadataKeys = [...comp.defaultMetadata];
    slot.config = defaultSlotConfig(comp.id);
    // 换组件即换接口：区块取数地址跟随组件默认契约，用户仍可手改
    slot.apiPath = comp.apiPath || "";
    theme.updatedAt = nowTimeString();
  },

  addThemeSlot(themeId, componentId, span = 12) {
    const theme = this.getThemeById(themeId);
    const comp = this.componentLibrary.find((c) => c.id === componentId);
    if (!theme || !comp) return null;
    let seq = theme.slots.length + 1;
    while (theme.slots.some((s) => s.slotKey === `slot_add_${seq}`)) seq += 1;
    const slot = {
      slotKey: `slot_add_${seq}`,
      slotLabel: `自定义区块 ${seq}`,
      span,
      componentId: comp.id,
      customTitle: comp.name,
      chartType: comp.defaultChartType,
      datasetId: theme.datasetId,
      metadataKeys: [...(theme.metadataKeys || [])],
      config: defaultSlotConfig(comp.id),
      apiPath: comp.apiPath || "",
    };
    theme.slots.push(slot);
    theme.updatedAt = nowTimeString();
    return slot;
  },

  removeThemeSlot(themeId, slotKey) {
    const theme = this.getThemeById(themeId);
    if (!theme || theme.slots.length <= 1) return false;
    const idx = theme.slots.findIndex((s) => s.slotKey === slotKey);
    if (idx < 0) return false;
    theme.slots.splice(idx, 1);
    theme.updatedAt = nowTimeString();
    return true;
  },

  moveThemeSlot(themeId, fromKey, toKey) {
    const theme = this.getThemeById(themeId);
    if (!theme) return false;
    const from = theme.slots.findIndex((s) => s.slotKey === fromKey);
    const to = theme.slots.findIndex((s) => s.slotKey === toKey);
    if (from < 0 || to < 0 || from === to) return false;
    const [moved] = theme.slots.splice(from, 1);
    theme.slots.splice(to, 0, moved);
    theme.updatedAt = nowTimeString();
    return true;
  },

  addCustomTheme(name, category, templateId) {
    const id = `theme_custom_${Date.now()}`;
    const newTheme = {
      id,
      name,
      category,
      routePath: `/bdac_app/theme/${id}`,
      templateId,
      datasetId: "ds_rd_proc_v1",
      metadataKeys: ["计划节点", "任务类型", "超期天数", "综合风险分"],
      updatedAt: nowTimeString(),
      slots: buildSlotsFromTemplate(
        templateId,
        this.pageTemplates,
        this.componentLibrary,
      ),
    };
    this.themes.push(newTheme);
    this.activeConfigThemeId = id;
    return newTheme;
  },

  runPreprocessJob(datasetId, selectedOperatorIds) {
    const ds = this.getDatasetById(datasetId);
    if (!ds) return null;
    const ops = this.preprocessOperators.filter((o) =>
      selectedOperatorIds.includes(o.id),
    );
    const dropRate = ops.reduce((sum, o) => sum + (o.dropRatio || 0), 0);
    const inputRows = ds.recordCount;
    const filteredRows = Math.round(inputRows * dropRate);
    const outputRows = Math.max(0, inputRows - filteredRows);
    const duration = (1.8 + ops.length * 0.65).toFixed(2);
    const job = {
      taskId: `JOB-${Date.now().toString().slice(-6)}`,
      name: `${ds.name} 分布式清洗与特征加工 (${ops.length} 算子)`,
      queue: "high-priority",
      priority: "高",
      cores: "64 vCPU / 256 GB",
      progress: 100,
      status: "已完成",
      duration: `${duration}s`,
      inputRows,
      filteredRows,
      outputRows,
      operators: ops.map((o) => o.name),
    };
    this.computeQueues.unshift(job);
    return job;
  },

  solidifyInsightToRule(insight, extra = {}) {
    const existing = this.ruleAssets.find((r) => r.expr === insight.ruleExpr);
    if (existing) {
      insight.ruleNo = existing.id;
      const existingFlow = this.flows.find((f) => f.sourceRuleId === existing.id) || null;
      return { created: false, rule: existing, flow: existingFlow };
    }
    const backtest = extra.backtest || {};
    const ruleId =
      extra.ruleNo ||
      `RUL-${String(this.ruleAssets.length + 1).padStart(3, "0")}`;
    const ruleName = extra.ruleName || `${insight.type}固化：${insight.conclusion.slice(0, 18)}…`;
    const domain = extra.domain || "研发过程管理域";
    const expr = insight.ruleExpr || `pattern == '${insight.id}' AND risk_score >= 75`;
    const accuracy = backtest.accuracy
      ? `${(backtest.accuracy * 100).toFixed(1)}%`
      : "90.5%";
    const coverage = backtest.coverage
      ? `${(backtest.coverage * 100).toFixed(1)}%`
      : "86.0%";

    const newRule = {
      id: ruleId,
      name: ruleName,
      domain,
      version: "v1.0",
      expr,
      accuracy,
      coverage,
      hits: backtest.sampleSize
        ? Math.round(backtest.sampleSize * (backtest.coverage || 0.86))
        : 42,
      status: "待审核",
    };
    this.ruleAssets.unshift(newRule);
    insight.ruleNo = newRule.id;

    let createdFlow = null;
    if (extra.createFlow !== false) {
      const dsId = extra.datasetId || (domain.includes("工程") ? "ds_eng_review_v1" : "ds_rd_proc_v1");
      const ds = this.getDatasetById(dsId);
      const flowId = `wf_auto_${ruleId.toLowerCase().replace(/[^a-z0-9]/g, "")}`;
      createdFlow = {
        id: flowId,
        sourceRuleId: ruleId,
        name: `${insight.cluster || insight.type}自动预警与派单流`,
        version: "v1.0",
        status: "草稿",
        schedule: extra.schedule || "每 30 分钟增量检测 / 事件触发",
        domain,
        lastRunAt: "待首次调度",
        hitRate: accuracy,
        coverageRate: coverage,
        apiPath: `/api/v2/workflows/${flowId}/trigger`,
        nodes: [
          {
            id: "n1",
            type: "flowNode",
            position: { x: 40, y: 140 },
            data: {
              kind: "source",
              title: `加载${ds?.name || "目标业务数据集"}`,
              subtitle: `${ds?.name || dsId} · 增量分区扫描`,
              status: "ready",
              config: { datasetId: dsId, partition: "最新增量分区" },
            },
          },
          {
            id: "n2",
            type: "flowNode",
            position: { x: 320, y: 140 },
            data: {
              kind: "preprocess",
              title: "关联字段非空与字典标准化校验",
              subtitle: (insight.fields || []).join(" · ") || "核心特征字段",
              status: "ready",
              config: { fields: insight.fields || [] },
            },
          },
          {
            id: "n3",
            type: "flowNode",
            position: { x: 600, y: 140 },
            data: {
              kind: "rule",
              title: `模式规则判定（${ruleId}）`,
              subtitle: expr,
              status: "ready",
              config: { ruleId, expr, conflictCheck: "通过(0冲突)" },
            },
          },
          {
            id: "n4",
            type: "flowNode",
            position: { x: 880, y: 140 },
            data: {
              kind: "action",
              title: "标记高风险并推送决策建议单",
              subtitle: insight.action || "写入预警台账 + 开放受控 API",
              status: "ready",
              config: { emitAlert: true, emitDecision: true, api: true },
            },
          },
        ],
        edges: [
          { id: "e1-2", source: "n1", target: "n2", animated: true },
          { id: "e2-3", source: "n2", target: "n3", animated: true },
          { id: "e3-4", source: "n3", target: "n4", animated: true },
        ],
      };
      this.flows.unshift(createdFlow);
    }
    return { created: true, rule: newRule, flow: createdFlow };
  },

  /** 页面级操作留痕：用于“操作后可见结果”，而不是只弹提示 */
  activityLogs: [],

  pushActivity(entry) {
    this.activityLogs.unshift({
      id: `ACT-${Date.now().toString().slice(-6)}`,
      time: nowTimeString(),
      ...entry,
    });
    if (this.activityLogs.length > 40) this.activityLogs.pop();
    return this.activityLogs[0];
  },

  triggerWorkflowRun(flowId, thresholdValue = 75) {
    const flow = this.flows.find((f) => f.id === flowId) || this.flows[0];
    if (!flow) return null;
    const tStr = nowTimeString();
    const isAir = flow.domain !== "工程管理域";
    const baseHits = isAir
      ? Math.max(8, Math.round(27 + (75 - thresholdValue) * 1.4))
      : 14;
    const runLog = {
      runId: `RUN-${Date.now().toString().slice(-6)}`,
      flowId: flow.id,
      flowName: flow.name,
      triggerType: "手动即时触发",
      inputRows: isAir ? 8640000 : 1842000,
      filteredRows: isAir ? 128000 : 27000,
      hitObjects: baseHits,
      duration: isAir ? "4.2s" : "2.6s",
      status: "成功",
      createdAt: tStr,
    };
    flow.lastRunAt = tStr;
    this.executionLogs.unshift(runLog);

    const alertId = `ALT-AUTO-${Date.now().toString().slice(-4)}`;
    this.alerts.unshift({
      id: alertId,
      level: "danger",
      sourceType: `自动化流程 (${flow.id})`,
      title: `[自动触发] ${flow.name} 命中 ${baseHits} 个高风险目标（阈值 ≥ ${thresholdValue}）`,
      detail: `流水线于 ${tStr} 自动完成数据集扫描与规则碰撞，已同步生成待督办决策建议单。`,
      targetObjId: isAir ? "OBJ-TSK-10428" : "REV-2026-3182",
      time: "刚刚",
    });

    const decId = `DEC-AUTO-${Date.now().toString().slice(-4)}`;
    const runScope = {
      datasetId: isAir ? "ds_rd_proc_v1" : "ds_eng_review_v1",
      datasetName: isAir
        ? "研发过程_计划与任务_治理v2"
        : "工程管理_评审与变更_治理v1",
      datasetType: "extended",
      metadata: isAir
        ? ["计划节点", "任务类型", "综合风险分"]
        : ["评审类型", "变更影响域", "评审时长"],
      threshold: Number(thresholdValue),
      timeRange: "12m",
      granularity: "month",
    };
    this.decisionRecords.unshift({
      id: decId,
      createdAt: tStr,
      sourceType: `自动化流程触发 (${flow.id})`,
      datasetName: runScope.datasetName,
      priority: "高",
      targetUnit: isAir
        ? "飞控系统研究所 / 航电研发中心"
        : "工程管理部 / 质量与适航部",
      action: isAir
        ? `依据阈值 ${thresholdValue} 分自动筛出 ${baseHits} 个高风险任务对象，启动验证阶段试验与评审任务专项排期复核`
        : `自动筛出 ${baseHits} 个超期/未通过评审单，前置配置项影响分析并同步系统与软件评审`,
      signal: `自动化流水线 ${flow.name} · 实时规则命中 (${baseHits} 项)`,
      impact: "自动化派单响应时间由小时级降至秒级，预计按期完成率回升 5~7pct",
      status: "待督办落实",
      scope: runScope,
      optimizationCompare: buildOptimizationCompare(runScope),
    });
    return runLog;
  },

  acknowledgeAlert(alertId) {
    if (!this.acknowledgedAlertIds.includes(alertId)) {
      this.acknowledgedAlertIds.push(alertId);
    }
  },

  saveRecommendationsToRecords(
    recs,
    datasetName,
    targetUnit = "飞控系统研究所 / 协同单位",
    scope = {},
  ) {
    const timeStr = nowTimeString();
    const dataset = this.getDatasetById(scope.datasetId || "ds_rd_proc_v1");
    const effectiveScope = {
      datasetId: dataset?.id || scope.datasetId || "ds_rd_proc_v1",
      datasetName: dataset?.name || datasetName || "研发过程_计划与任务_治理v2",
      datasetType: dataset?.datasetType || "extended",
      metadata: [...(scope.metadata || [])],
      threshold: Number(scope.threshold ?? 75),
      timeRange: scope.timeRange || "12m",
      granularity: scope.granularity || "month",
      // 3.2⑦：建议单要能回溯到「哪个应用、用了哪几类成果」
      appName: scope.appName || "",
      sources: scope.sources || null,
    };
    recs.forEach((r, idx) => {
      const exists = this.decisionRecords.some(
        (item) => item.action === r.action,
      );
      if (!exists) {
        this.decisionRecords.unshift({
          id: `DEC-${timeStr.slice(0, 10).replace(/-/g, "")}-${String(this.decisionRecords.length + idx + 1).padStart(2, "0")}`,
          createdAt: timeStr,
          sourceType: r.sourceType || "What-If 智能推演下发",
          datasetName: effectiveScope.datasetName,
          priority: r.priority || "高",
          targetUnit,
          action: r.action,
          signal: r.signal,
          impact: r.impact,
          status: "待督办落实",
          scope: effectiveScope,
          optimizationCompare: buildOptimizationCompare(effectiveScope),
        });
      }
    });
  },
});
