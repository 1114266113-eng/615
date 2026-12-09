// 大数据智慧应用中心 - 页面间跳转路径（替代 demo 原有的 /analysis/* 路由）
export const CONFIGURATOR_PATH = '/BigDataAppCenter/DashboardConfigurator'

const THEME_PATH_MAP = {
  theme_manufacturing: '/BigDataAppCenter/ThemeManufacturing',
  theme_supply_cloud: '/BigDataAppCenter/ThemeSupplyCloud'
}

// 主题 id → 实际页面路径（自定义主题统一落到适航预审查分析页面，通过 query 指定主题）
export function themePath(themeId) {
  const base = THEME_PATH_MAP[themeId] || '/BigDataAppCenter/ThemeAirworthiness'
  return `${base}?themeId=${themeId}`
}
