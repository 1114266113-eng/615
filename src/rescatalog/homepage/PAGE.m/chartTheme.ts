// 图表主题色：浅色 / 深色各一套
export interface ChartThemeColors {
  text: string;          // 通用文字
  textSecondary: string; // 次要文字 / 坐标轴标签
  axisLine: string;      // 坐标轴线
  splitLine: string;     // 分割线
  tooltipBg: string;     //  tooltip 背景
  tooltipBorder: string; // tooltip 边框
  tooltipText: string;   // tooltip 文字
  barGradient: [string, string]; // 柱状图渐变
  pieColors: string[];   // 饼图色板
}

export const lightChartTheme: ChartThemeColors = {
  text: "#152233",
  textSecondary: "#3a556b",
  axisLine: "rgba(72, 165, 197, 0.3)",
  splitLine: "rgba(72, 165, 197, 0.1)",
  tooltipBg: "rgba(255, 255, 255, 0.96)",
  tooltipBorder: "#48a5c5",
  tooltipText: "#152233",
  barGradient: ["#36c5e8", "#3a7ca5"],
  pieColors: ["#3B82F6", "#14B8A6", "#6366F1", "#F59E0B", "#EC4899", "#06B6D4", "#8B5CF6"],
};

export const darkChartTheme: ChartThemeColors = {
  text: "#C5E5EB",
  textSecondary: "#82B8C4",
  axisLine: "#305868",
  splitLine: "rgba(54, 180, 189, 0.1)",
  tooltipBg: "rgba(15, 46, 61, 0.92)",
  tooltipBorder: "#36B4BD",
  tooltipText: "#C5E5EB",
  barGradient: ["#24E0E9", "#0a6b7a"],
  pieColors: ["#60A5FA", "#2DD4BF", "#818CF8", "#FBBF24", "#F472B6", "#22D3EE", "#A78BFA"],
};

export function getChartTheme(): ChartThemeColors {
  return document.documentElement.classList.contains("dark")
    ? darkChartTheme
    : lightChartTheme;
}
