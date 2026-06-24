// 主题类型定义
export interface Theme {
  bgPrimary: string;
  bgSecondary: string;
  bgTertiary: string;
  textPrimary: string;
  textSecondary: string;
  textTertiary: string;
  textDisabled: string;
  borderColor: string;
  borderLight: string;
  colorPrimary: string;
}

// 明亮主题配置
export const lightTheme: Theme = {
  bgPrimary: '#ffffff',
  bgSecondary: '#f5f7fa',
  bgTertiary: '#ecf5ff',
  textPrimary: '#303133',
  textSecondary: '#606266',
  textTertiary: '#909399',
  textDisabled: '#c0c4cc',
  borderColor: '#dcdfe6',
  borderLight: '#e4e7ed',
  colorPrimary: '#409eff'
};

// 暗色主题配置
export const darkTheme: Theme = {
  bgPrimary: '#1f1f1f',
  bgSecondary: '#2c2c2c',
  bgTertiary: '#363636',
  textPrimary: '#ffffff',
  textSecondary: '#c0c4cc',
  textTertiary: '#909399',
  textDisabled: '#606266',
  borderColor: '#404349',
  borderLight: '#303133',
  colorPrimary: '#409eff'
};

// 主题类型
export type ThemeType = 'light' | 'dark';

// 获取主题配置
export function getTheme(type: ThemeType): Theme {
  return type === 'dark' ? darkTheme : lightTheme;
}
