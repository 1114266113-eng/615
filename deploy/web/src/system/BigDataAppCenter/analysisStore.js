import { reactive } from "vue";
import {
  DATASET_CATALOG,
  PAGE_TEMPLATES,
  COMPONENT_LIBRARY,
  AIRWORTHINESS_DATA,
} from "./analysisData";

// 辅助：根据模板生成初始槽位装配列表
export function buildSlotsFromTemplate(templateId, overrideMap = {}) {
  const tpl =
    PAGE_TEMPLATES.find((t) => t.id === templateId) || PAGE_TEMPLATES[0];
  return tpl.slots.map((s) => {
    const compId = overrideMap[s.slotKey]?.componentId || s.defaultComponentId;
    const comp =
      COMPONENT_LIBRARY.find((c) => c.id === compId) || COMPONENT_LIBRARY[0];
    return {
      slotKey: s.slotKey,
      slotLabel: s.slotLabel,
      span: s.span,
      componentId: comp.id,
      customTitle: overrideMap[s.slotKey]?.customTitle || comp.name,
      chartType: overrideMap[s.slotKey]?.chartType || comp.defaultChartType,
      datasetId: overrideMap[s.slotKey]?.datasetId || comp.defaultDatasetId,
      metadataKeys: overrideMap[s.slotKey]?.metadataKeys || [
        ...comp.defaultMetadata,
      ],
    };
  });
}

// 机载核心业务分析页面（按业务分析场景独立配置模板与槽位内容）
const INITIAL_THEMES = [
  {
    id: "theme_airworthiness",
    name: "适航预审查分析",
    category: "适航符合性与预审查",
    routePath: "/analysis/theme/theme_airworthiness",
    templateId: "tpl_four_zone",
    datasetId: "ds_air_v2",
    metadataKeys: ["条款类别", "问题等级", "发现问题日期", "风险评分"],
    updatedAt: "2026-11-27 16:00:00",
    slots: buildSlotsFromTemplate("tpl_four_zone"),
  },
  {
    id: "theme_manufacturing",
    name: "制造过程质量分析",
    category: "制造过程与设备监控",
    routePath: "/analysis/theme/theme_manufacturing",
    templateId: "tpl_top_dual",
    datasetId: "ds_mfg_raw_v1",
    metadataKeys: ["工序编号", "设备编号", "参数名称", "参数值", "检验结果"],
    updatedAt: "2026-11-27 15:20:00",
    slots: buildSlotsFromTemplate("tpl_top_dual"),
  },
  {
    id: "theme_supply_cloud",
    name: "供应链与协同效能",
    category: "供应链风险与共性资源",
    routePath: "/analysis/theme/theme_supply_cloud",
    templateId: "tpl_dual_split",
    datasetId: "ds_sup_risk_v1",
    metadataKeys: ["供应商名称", "采购单价偏离度", "准时交付率", "风险评分"],
    updatedAt: "2026-11-27 14:10:00",
    slots: buildSlotsFromTemplate("tpl_dual_split"),
  },
];

export const analysisStore = reactive({
  themes: JSON.parse(JSON.stringify(INITIAL_THEMES)),
  activeConfigThemeId: "theme_airworthiness",
  acknowledgedAlertIds: [],
  decisionRecords: [
    {
      id: "DEC-20261126-01",
      createdAt: "2026-11-26 17:50:00",
      datasetName: "适航预审查_扩建_v2",
      priority: "高",
      action: "针对 FMC-200、IMA-800 验证阶段开展“设计特征一致性”专项预审查",
      signal:
        "C1 热力矩阵判别模式 + D1 近3月严重不符合偏离基线（25 vs 上界17）",
      impact: "预计提前拦截 35% 以上构型偏差问题",
      status: "已下发执行",
    },
  ],

  getThemeById(themeId) {
    return this.themes.find((t) => t.id === themeId) || this.themes[0];
  },

  getDatasetById(datasetId) {
    return (
      DATASET_CATALOG.find((d) => d.id === datasetId) || DATASET_CATALOG[0]
    );
  },

  // 主题级数据源覆盖
  applyThemeDataSource(themeId, datasetId, metadataKeys) {
    const theme = this.getThemeById(themeId);
    if (!theme) return;
    theme.datasetId = datasetId;
    theme.metadataKeys = [...metadataKeys];
    theme.updatedAt = nowTimeString();
  },

  // 切换页面固定模板（同时重置为该模板的默认槽位装配）
  applyTemplateToTheme(themeId, templateId) {
    const theme = this.getThemeById(themeId);
    if (!theme) return;
    theme.templateId = templateId;
    theme.slots = buildSlotsFromTemplate(templateId);
    theme.updatedAt = nowTimeString();
  },

  // 按当前模板出厂默认重置装配
  resetThemeSlots(themeId) {
    const theme = this.getThemeById(themeId);
    if (!theme) return;
    theme.slots = buildSlotsFromTemplate(theme.templateId);
    theme.updatedAt = nowTimeString();
  },

  // 更改某槽位选择的业务组件时自动联动其默认图表形态与数据集/元数据
  changeSlotComponent(themeId, slotKey, newComponentId) {
    const theme = this.getThemeById(themeId);
    if (!theme) return;
    const slot = theme.slots.find((s) => s.slotKey === slotKey);
    const comp = COMPONENT_LIBRARY.find((c) => c.id === newComponentId);
    if (!slot || !comp) return;
    slot.componentId = comp.id;
    slot.customTitle = comp.name;
    slot.chartType = comp.defaultChartType;
    slot.datasetId = comp.defaultDatasetId;
    slot.metadataKeys = [...comp.defaultMetadata];
    theme.updatedAt = nowTimeString();
  },

  // 新增自定义分析主题分类
  addCustomTheme(name, category, templateId) {
    const id = `theme_custom_${Date.now()}`;
    const newTheme = {
      id,
      name,
      category,
      routePath: `/analysis/theme/${id}`,
      templateId,
      datasetId: "ds_air_v2",
      metadataKeys: ["条款类别", "问题等级", "风险评分"],
      updatedAt: nowTimeString(),
      slots: buildSlotsFromTemplate(templateId),
    };
    this.themes.push(newTheme);
    this.activeConfigThemeId = id;
    return newTheme;
  },

  acknowledgeAlert(alertId) {
    if (!this.acknowledgedAlertIds.includes(alertId)) {
      this.acknowledgedAlertIds.push(alertId);
    }
  },

  saveRecommendationsToRecords(recs, datasetName) {
    const timeStr = nowTimeString();
    recs.forEach((r, idx) => {
      const exists = this.decisionRecords.some(
        (item) => item.action === r.action,
      );
      if (!exists) {
        this.decisionRecords.unshift({
          id: `DEC-${timeStr.slice(0, 10).replace(/-/g, "")}-${String(this.decisionRecords.length + idx + 1).padStart(2, "0")}`,
          createdAt: timeStr,
          datasetName: datasetName || "适航预审查_扩建_v2",
          priority: r.priority,
          action: r.action,
          signal: r.signal,
          impact: r.impact,
          status: "待督办落实",
        });
      }
    });
  },
});

function nowTimeString() {
  const now = new Date();
  const pad = (n) => String(n).padStart(2, "0");
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`;
}

export { AIRWORTHINESS_DATA };
