export interface treeData {
  id: string;
  text: string;
  children?: treeData[];
  data?: any;
  [key: string]: any;
}


/**
 * 资源目录信息接口定义
 */
export interface RescatalogInfo {
  rescatalog_id: string;
  comrescatalogrel: null;
  db_connect_id: string;
  data_class_url: string;
  table_type: string;
  rescatalog_code: string;
  rescatalog_en: string;
  rescatalog_name: string;
  target_table_name: string;
  dep_name: string;
  // 表编码
  table_code: string;
  // 表名称
  table_name: string;
  // 共享范围ID
  sharescope_id: string;
  // 共享方式ID
  shareway_id: string;
  // 资源目录类型
  rescatalog_type: string;
  // 资源目录排序
  rescatalog_seq: number;
  // 资源目录状态
  rescatalog_state: string;
  // 版本号
  version: string;
  // 部门电话
  dep_number: string;
  // 关键词
  keywords: string;
  // 周期数值
  CYCLE: number;
  // 周期单位
  cycle_unit: string;
  // 安全级别
  safe_level: string;
  // 线上地址
  online_url: string;
  // 服务类型
  service_info: string;
  // 服务地址
  service_url: string;
  // 语言
  LANGUAGE: string;
  // 记录数量
  record_num: number;
  // 存储类型
  save_type: string;
  // 备注说明
  comment: string;
  // 申请次数
  apply: number;
  
  source_table_name: string;
  // 备注信息
  memo: string;
  last_updated_ip: string;
  // 源连接ID
  source_connect_id: string;
  // 目标连接ID
  target_connect_id: string;
  // 目标表名称
  id: string;
  // 配置状态
  config_status: string;
}

//数据采集表
export interface DataExtractConfigMapping {
  // 采集配置ID
  in_db_config_id: string;
  // 资料集ID
  rescatalog_id: string;
  // 采集配置名称
  in_db_config_name: string;
  // 目标连接ID
  target_connect_id: string;
  // 目标表名
  target_table_name: string;
  // 表编码
  table_code: string;
  // 表名称
  table_name: string | null;
  // 源连接ID
  source_connect_id: string;
  // 源表名
  source_table_name: string;
  // 采集方式：0全量每次清空表 1全量不清空表 2增量
  gather_mode: string | null;
  // 增量类型
  incremental_type: string | null;
  // 增量字段
  incremental_field: string | null;
  // 创建人ID
  created_user_id: string | null;
  // 创建人名称
  created_user_name: string | null;
  // 创建时间
  created_date: string;
  // 最后更新时间
  last_updated_date: string;
  // 备注
  memo: string | null;
  // cron表达式
  cron_expr: string | null;
  // 发布状态 1-上线 0-下线
  publish_state: string | null;
  // 资源目录名称
  rescatalog_name: string;
  // 配置字段映射ID
  in_config_fieldmapping_id: string;
  // 源字段
  source_field: string;
  // 目标字段
  target_field: string;
  // 源字段名称
  source_field_name: string | null;
  // 目标字段名称
  target_field_name: string | null;
  // 源字段类型
  source_field_type: string | null;
  // 目标字段类型
  target_field_type: string | null;
}