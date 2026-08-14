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
  pieColors: ["#36D1B3", "#FFB020", "#FF8FA3", "#AAB7C4", "#2EC4B6", "#00E0FF", "#2563EB"],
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
  pieColors: ["#00E5FF", "#4BB8FF", "#2563EB", "#10B981", "#00FFD1", "#6366F1", "#94A3B8"],
};

export function getChartTheme(): ChartThemeColors {
  return document.documentElement.classList.contains("dark")
    ? darkChartTheme
    : lightChartTheme;
}
