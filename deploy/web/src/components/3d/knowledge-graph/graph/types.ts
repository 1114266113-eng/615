// 定义节点和关系的类型
export interface NodeItem {
  id: string | number;
  name: string;
  type: string; // 添加type属性以匹配NodeList组件要求
  fill?: string;
  x?: number;
  y?: number;
  z?: number;
  collapsed?: boolean;
  childLinks?: any[];
  [key: string]: any;
  // 可以添加其他属性
}

export interface RelationItem {
  id: string | number;
  source: string | number;
  target: string | number;
  relation?: string; // 关系名称
  name?: string;
  [key: string]: any;
}

// ForceGraph3D类型定义
export type ForceGraph3DInstance = any;

// MeshMap类型定义
export type MeshMap = Record<string | number, any>;