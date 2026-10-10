package com.sunsheen.hearken.hkbdst.dataimport.util;

/**
 * Excel 导入模块的公共常量：目标表与字段名、状态码、导入方式与 DATA.m 数据映射 dataId。
 *
 * 表结构与字段名严格对齐系统主库中的最终设计（bdst_data_import_record / bdst_data_import_record_error），
 * 状态码：10 进行中 / 20 全部成功 / 30 部分失败 / 40 失败。
 */
public final class ImportRecordState {

    private ImportRecordState() {
    }

    // ==================== 表名 ====================

    /** 导入记录表 */
    public static final String TABLE_RECORD = "bdst_data_import_record";

    /** 导入失败明细表 */
    public static final String TABLE_ERROR = "bdst_data_import_record_error";

    // ==================== 主键字段名 ====================

    /** 导入记录主键字段 */
    public static final String FIELD_RECORD_ID = "data_import_record_id";

    /** 失败明细主键字段 */
    public static final String FIELD_ERROR_ID = "data_import_record_error_id";

    /** 目标库连接ID字段（导入记录中记录的目标库，异步执行/重跑时使用） */
    public static final String FIELD_TARGET_CONNECT_ID = "target_connect_id";

    /**
     * 落盘文件标识字段（落盘文件名）。
     * 解析接口返回该标识，提交时按它解析真实路径，前端自始至终不接触服务器磁盘路径。
     */
    public static final String FIELD_FILE_ID = "file_id";

    // ==================== 导入记录状态 ====================

    /** 进行中（提交后异步执行期间） */
    public static final String RUNNING = "10";

    /** 全部成功 */
    public static final String SUCCESS = "20";

    /** 部分失败（存在失败行，失败原因见失败明细） */
    public static final String PARTIAL = "30";

    /** 失败（任务级异常或全部数据行失败） */
    public static final String FAILED = "40";

    // ==================== 导入方式 ====================

    /** 全量覆盖：先清空目标表再整批写入 */
    public static final String MODE_FULL = "full";

    /** 增量导入：仅追加新数据 */
    public static final String MODE_INCR = "incr";

    // ==================== 表来源 / 建表标识 ====================

    /** 目标表来源：下拉选择 */
    public static final String TABLE_SOURCE_SELECT = "0";

    /** 目标表来源：手动输入 */
    public static final String TABLE_SOURCE_MANUAL = "1";

    /** 建表标识：未新建（目标表已存在） */
    public static final String CREATE_TABLE_NO = "0";

    /** 建表标识：新建了目标表 */
    public static final String CREATE_TABLE_YES = "1";

    // ==================== 提示文案 ====================

    /**
     * 目标表不存在（或无权限访问）时的统一提示。
     *
     * 解析与提交共用同一句话：解析阶段只提示不改流程（表不存在仍先解析文件表头），
     * 提交阶段由「从 Excel 导入」手工输入的表名按字段映射自动建表，其余入口按此提示让用户核对表名。
     */
    public static final String MSG_TABLE_MISSING = "未找到目标表，保存时请确认数据库表名称项输入是否正确。";

    // ==================== 执行参数 ====================

    /** 批量提交行数 */
    public static final int BATCH_SIZE = 500;

    /** 失败明细最多记录行数，避免脏数据把明细表写爆 */
    public static final int MAX_ERROR_ROWS = 2000;

    /** 失败明细中单行原始数据的最大长度 */
    public static final int MAX_ERROR_ROW_DATA_LENGTH = 2000;

    // ==================== DATA.m 数据映射 dataId ====================

    /** 新增导入记录 */
    public static final String ID_INSERT_RECORD = "DataImport.insertRecord";

    /** 导入开始（置为进行中并记录数据量） */
    public static final String ID_UPDATE_RECORD_START = "DataImport.updateRecordStart";

    /** 导入完成（终态：20 全部成功 / 30 部分失败） */
    public static final String ID_UPDATE_RECORD_FINISH = "DataImport.updateRecordFinish";

    /** 导入失败（终态 40，带错误信息） */
    public static final String ID_UPDATE_RECORD_FAIL = "DataImport.updateRecordFail";

    /** 修正导入记录的目标库连接ID（执行时按表名重新解析出与记录不一致的目标库） */
    public static final String ID_UPDATE_RECORD_TARGET = "DataImport.updateRecordTarget";

    /** 导入记录列表查询 */
    public static final String ID_SELECT_RECORD = "DataImport.selectRecord";

    /** 按主键查询导入记录（含字段映射，供重跑使用） */
    public static final String ID_SELECT_RECORD_BY_ID = "DataImport.selectRecordById";

    /** 新增失败明细 */
    public static final String ID_INSERT_ERROR = "DataImport.insertError";

    /** 按导入记录查询失败明细 */
    public static final String ID_SELECT_ERROR = "DataImport.selectErrorByRecordId";

    // ==================== 关联资料集自动创建的 dataId（与平台新增资料集 / 快速采集同一套口径） ====================

    /** 新增资料集（bdst_rescatalog_record，资料集列表读的就是这张表） */
    public static final String ID_INSERT_RESCATALOG = "Rescatalog.insertRescatalog";

    /** 新增资料集分类关系（bdst_catalog_type_rel，资料集必须挂在分类节点下才能被列表查到） */
    public static final String ID_INSERT_RESCATALOG_TYPE = "Rescatalog.insertRescatalogAndType";

    /**
     * 删除资料集分类关系（bdst_catalog_type_rel）。
     * 「开始导入」回写弹框里选的资料集分类时，先删旧关系再插新关系，
     * 口径与平台「修改资料集」（UpdateRescatalogComponent）保持一致。
     */
    public static final String ID_DELETE_RESCATALOG_TYPE = "Rescatalog.deleteRescatalogAndType";

    /** 资料集置为已发布（bdst_rescatalog_record.rescatalog_state = '20'） */
    public static final String ID_PUBLISH_RESCATALOG = "RescatalogRecord.pub";

    /** 新增字段元数据（bdst_metadata） */
    public static final String ID_INSERT_METADATA = "QuickGather.insertMetaData";

    /** 新增资料集-元数据关系（bdst_catalog_metadata_rel） */
    public static final String ID_INSERT_METADATA_REL = "RescatalogRecord.metadata_rel";
}
