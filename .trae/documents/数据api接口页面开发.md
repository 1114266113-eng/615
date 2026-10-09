# 数据 API 接口管理 — 实现计划

## Context（背景）

需要开发「数据湖·自定义查询接口」功能：管理员可在页面上配置一个对外查询 API（选数据源→选表/字段→配筛选条件→定输出格式与白名单），保存后发布供外部按 IP 白名单调用，调用记录写入异步任务表。

5 张库表：
- `BDST_API_INTERFACE` 主表（接口名/数据层/表名/URL/方法/格式/异步/分页/压缩/发布状态）
- `BDST_API_FIELD` 输出字段（接口→字段名/别名/类型/说明/顺序）
- `BDST_API_CONDITION` 筛选条件树（group/condition 节点 + 父子 + 逻辑连接符）
- `BDST_API_IP` IP 白名单（接口→IP/CIDR）
- `BDST_API_TASK` 异步导出任务（正式调用写库）

参考原型：桌面 `数据api接口.html`（列表）+ `数据api接口-弹框.html`（4 步弹框）。

## 项目约定（已确认）

- 前端：Vue3 + TS + Element Plus + 自定义 `ss:*` 组件（`HViewPort/HFormPanel/HGridPanel/HGridColumn/HPagination/HDialog/HButton/HIcon/HTag/HTextField/HComboField/HFormItem`）。参考 [fileServiceView/index.vue](file:///d:/sunsheen/HKBDST2026/deploy/web/src/system/rescatalog/RescatalogTypeManagement/fileServiceView/index.vue)。
- 前端 HTTP：`@/utils/http` 的 `request.get/post`，业务 api 放 `deploy/web/src/api/rescatalog/`，参考 [datacatalogs.ts](file:///d:/sunsheen/HKBDST2026/deploy/web/src/api/rescatalog/datacatalogs.ts)。
- 后端 dataId 数据驱动：SQL 配置在 `deploy/service/src/main/resources/rescatalog/RescatalogTypeManagement/<Ns>.ns/<id>.database.dm`（XML `<sqlMap namespace><database id>`，支持 `#if($P.x)` 与 `:param`）。参考 [selectRescatalog.database.dm](file:///d:/sunsheen/HKBDST2026/deploy/service/src/main/resources/rescatalog/RescatalogTypeManagement/Rescatalog.ns/selectRescatalog.database.dm)。通用端点：`/data/QueryDataForList.json?dataId=<ns>.<id>`、`/data/GridData.json?dataId=...`、`/data/SaveData.json`（body 带 `dataId`+`data`）、`/data/DeleteMetadata.json` 等。
- ODS/DW 数据源映射：通过 `bdst_rescatalog` 资料集。`getRescatalogType(name, belongTo)`（[rescatalogType.ts](file:///d:/sunsheen/HKBDST2026/deploy/web/src/api/rescatalog/rescatalogType.ts)）按 `belongTo` 取资料集树（ODS 用 `"A"`、DW 用 `"D"`）；资料集行含 `table_code`、`table_name`、`rescatalog_id`、`rescatalog_name`、`target_connect_id`。选表后用 `selectMetaDataByRescatalogId({rescatalog_id})`（dataId `Rescatalog.selectMetaDataByRescatalogId`，SQL 见 [selectMetaDataByRescatalogId.database.dm](file:///d:/sunsheen/HKBDST2026/deploy/service/src/main/resources/rescatalog/RescatalogTypeManagement/Rescatalog.ns/selectMetaDataByRescatalogId.database.dm)）取字段元数据，返回 `metadata_code`(英文名)/`metadata_name`(中文)/`data_type`/`data_length` 等。
- 菜单位置：用户要求放「数据共享」菜单下。dwManage/fileServiceView 同属数据共享域，置于 `RescatalogTypeManagement/` 下。新模块同置。

## 开发范围（已与用户确认）

前端页面全部开发；后端有现成接口用现成（取资料集/取元数据复用），没有的开发：CRUD 走 dataId SQL 配置（XML 文件，可直接落库注册）；测试运行、正式调用（动态连目标库执行查询 + 写任务表）需要 Java，按现有 `AuthController` 模式新增 Controller。

## 文件清单

### 前端
1. [deploy/web/src/api/rescatalog/apiInterface.ts](file:///d:/sunsheen/HKBDST2026/deploy/web/src/api/rescatalog/apiInterface.ts) — 新建 API 层。
2. [deploy/web/src/system/rescatalog/RescatalogTypeManagement/apiInterfaceManage/index.vue](file:///d:/sunsheen/HKBDST2026/deploy/web/src/system/rescatalog/RescatalogTypeManagement/apiInterfaceManage/index.vue) — 列表页（页面1）。
3. [deploy/web/src/system/rescatalog/RescatalogTypeManagement/apiInterfaceManage/components/apiEditDialog.vue](file:///d:/sunsheen/HKBDST2026/deploy/web/src/system/rescatalog/RescatalogTypeManagement/apiInterfaceManage/components/apiEditDialog.vue) — 编辑弹框（页面2，4 步向导）。
4. [deploy/web/src/system/rescatalog/RescatalogTypeManagement/apiInterfaceManage/components/ConditionTree.vue](file:///d:/sunsheen/HKBDST2026/deploy/web/src/system/rescatalog/RescatalogTypeManagement/apiInterfaceManage/components/ConditionTree.vue) — 条件树子组件（递归分组 + 行首连接词），从弹框拆出便于复用。
5. [deploy/web/src/system/rescatalog/RescatalogTypeManagement/apiInterfaceManage/components/TestRunPanel.vue](file:///d:/sunsheen/HKBDST2026/deploy/web/src/system/rescatalog/RescatalogTypeManagement/apiInterfaceManage/components/TestRunPanel.vue) — 测试运行面板（参数自动生成 + 结果 Tabs）。
6. 路由/菜单注册：在数据共享菜单配置中新增「数据 API 接口」项指向 `apiInterfaceManage/index.vue`（实现时定位具体 router 文件）。

### 后端 dataId SQL 配置（新建命名空间 `ApiInterface.ns`）
目录 `deploy/service/src/main/resources/rescatalog/RescatalogTypeManagement/ApiInterface.ns/`，每个文件一个 `<database id>`：
- `selectApiList.database.dm` — 列表查询（按 api_name/source/state 模糊过滤；用 `LISTAGG` 子查询拼 `params` 字符串、`field_count`）。分页走 `GridData.json`。
- `selectApiById.database.dm` — 编辑回显：单条主表 + 关联取 fields/conditions(树)/ips（前端组装树）。
- `insertApi.database.dm` / `updateApi.database.dm` / `deleteApi.database.dm` — 主表 CRUD。
- `updateApiPublishState.database.dm` — 发布/下线（PUBLISH_STATE 10↔20↔30）。
- `deleteFieldsByApiId.database.dm` + `insertField.database.dm`（批量循环或前端逐条调 SaveData）。
- `deleteConditionsByApiId.database.dm` + `insertCondition.database.dm`。
- `deleteIpsByApiId.database.dm` + `insertIp.database.dm`。
- `selectApiTaskByApiId.database.dm` — 任务记录查询（可选，用于列表/详情）。

### 后端 Java（测试运行 + 正式调用）
目录参考 `deploy/src/sysman/LoginManagement/CODE.m/...` 模式，新建 `deploy/src/rescatalog/CODE.m/com/sunsheen/hearken/hkbdst/api/controller/ApiController.java` 与 service：
- `POST /api/interface/test.json` — 入参 apiId 或完整 spec；复用 rescatalog→`target_connect_id` 解析（参考 [DataImportTargetResolver.java](file:///d:/sunsheen/HKBDST2026/src/DataIntegration/DataImport/code/com/sunsheen/hearken/hkbdst/dataimport/util/DataImportTargetResolver.java) 的连接获取逻辑）；按 fields/where 执行查询（同步返回，不分页/分页），不写库。
- `POST /api/interface/invoke.json` — 正式调用：校验 `PUBLISH_STATE='20'`、校验请求 IP 在 `BDST_API_IP` 内（空白名单默认放行）、执行查询；`ASYNC_FLAG='10'` 时插入 `BDST_API_TASK`（state=running）并异步跑，返回 task_id；否则同步返回并写一条 success/failed 任务记录。
- 复用统一响应 `R<T>`（参考 [R.java](file:///d:/sunsheen/HKBDST2026/deploy/src/sysman/LoginManagement/CODE.m/login/common/constant/R.java)）。

> 若 Java 连接目标库的 plumbing 在实现时无法快速打通，正式调用先做「校验 + 写 task(running)」+ 同步执行返回，异步轮询留 TODO；不影响前端页面联调（前端用 mock 兜底，见下）。

## 页面1：列表页 index.vue

镜像 fileServiceView 结构：
- `ss:HViewPort`（vbox）：cell-0 查询条件 `HFormPanel`（接口名称、数据来源层 ODS/DW 下拉、发布状态下拉 + 查询/重置按钮）；cell-1 表格区。
- 表头「新增」`ss:HButton` → 打开弹框（add 模式）。
- `ss:HGridPanel` 列：状态(HTag:未发布 info/已发布 success/已下线 danger)、接口名称、数据来源(HTag ODS/DW)、表名称、表备注、接口URL、参数、返回值类型、操作(编辑/删除/发布|下线 图标按钮)。
- `ss:HPagination` 走 `GridData.json?dataId=ApiInterface.selectApiList`，用 ref reload（参考 odsManage `gridPaging.value.reload(url, params)`）。
- 编辑 → 打开 apiEditDialog（edit 模式，传 api_id）；删除 → `deleteApi`；发布/下线 → `updateApiPublishState` 切换状态后 reload。

## 页面2：编辑弹框 apiEditDialog.vue

大尺寸 `ss:HDialog`（width 1100px、top 5vh、内层固定高度 calc、关闭清状态），标题「新增/编辑数据 API 接口」。顶部 steps bar（4 步，全部可见，仅高亮提示）。布局：左列 340px（步骤1+2）、右列 1fr（步骤3+4）。头部「保存接口」按钮。

### Step1 数据源 / 表
- ODS / DW 两张卡片（设 `DATA_LAYER`）；切换时调 `getRescatalogType('', belongTo)`（ODS→'A'、DW→'D'）取资料集列表 → 渲染为「表列表」（每项显示 `table_name`/`rescatalog_name`，value=`rescatalog_id`+`table_code`）。搜索框本地过滤。
- 选中资料集 → 触发 Step2 加载字段；同时把 `TABLE_CODE`/`TABLE_REMARK`/`rescatalog_id`/`target_connect_id` 写入主表单。

### Step2 字段（多选/清空）
- 选中表后调 `selectMetaDataByRescatalogId({rescatalog_id})`，返回项映射为 `{name: metadata_code, type: data_type, desc: metadata_name}`。
- 复选框列表 + 「全选」「清空」按钮；勾选写入 `selectedFields`（对应 BDST_API_FIELD：FIELD_NAME=metadata_code、FIELD_ALIAS=metadata_name、FIELD_TYPE=data_type、FIELD_DESC=metadata_name、FIELD_SEQ=索引）。
- 字段同时驱动 Step3 条件字段下拉与 Step4 测试参数生成。

### Step3 筛选条件（ConditionTree.vue）
- 状态：`filterRoot = {id, logic:'AND', conditions:[...]}`，节点 `{type:'group'|'condition', ...}`。
- 根分组逻辑 radio（AND/OR）→ `setRootLogic`；按钮：+条件 / +子分组(AND) / +子分组(OR)。
- 递归渲染分组（左边框按 AND 蓝/OR 黄着色）：每行 = 行首连接词(首行除外) + 字段下拉 + 操作符下拉(按字段类型动态：date/number→[=,>,<,>=,<=,BETWEEN,!=]，string→[=,!=,LIKE,NOT LIKE,IN,NOT IN]) + 值输入 + 删除。
- 逻辑预览框（实时文本）。
- 保存时扁平化树 → `BDST_API_CONDITION` 行：CONDITION_ID(前端生成)、API_ID、PARENT_ID(父组 id，根 '0')、NODE_KIND、LOGIC(组)、FIELD_NAME/OPERATOR/CONDITION_VALUE/CONNECTOR/CONDITION_SEQ。

### Step4 输出格式与接口定义（Tab 切换）
- Tab「输出格式」：JSON/CSV/Excel 卡片(设 `OUTPUT_FORMAT`+`CONTENT_TYPE`)；选项 `ASYNC_FLAG`/`PAGE_FLAG`/`COMPRESS_FLAG`（10是/00否）。
- Tab「接口定义」：接口名称(`API_NAME`)、HTTP方法(`HTTP_METHOD` 默认 POST)、接口URL(`API_URL`，可自动生成 `/api/v1/query/{layer}/{table}` 并允许覆盖)、API 端点预览（实时 spec）。
- IP 白名单：输入框 + 新增按钮（前端校验 IPv4/CIDR）→ 标签列表 → `BDST_API_IP`。
- TestRunPanel.vue：从条件树自动生成请求参数表单；分页/页码/每页条数/异步 选项；「测试运行」调 `/api/interface/test.json`，结果 Tabs（返回值JSON / 表格预览 / 请求报文）+ 状态/耗时/命中数 meta。后端未就绪时前端 mock 兜底（与原型一致）。

### 保存（handleSave）
按顺序调：主表 upsert（拿 api_id）→ `deleteFieldsByApiId`+`insertField` 批 → `deleteConditionsByApiId`+`insertCondition` 批 → `deleteIpsByApiId`+`insertIp` 批 → 关闭弹框 + 列表 reload + ElMessage。编辑模式：先 delete 再 insert（简单稳定），或用 upsert。

## API 层 apiInterface.ts（接口签名）

```
selectApiList(params)            // GET GridData.json?dataId=ApiInterface.selectApiList
selectApiById(api_id)            // GET QueryDataForList.json?dataId=ApiInterface.selectApiById
insertApi(data)/updateApi(data)/deleteApi(api_id)   // POST SaveData.json (dataId)
updateApiPublishState(api_id, state)
saveApiFields(api_id, fields[])  // 前端串行 delete+insert，或单条 insertField
saveApiConditions(api_id, tree[])
saveApiIps(api_id, ips[])
selectApiTasks(api_id)
runApiTest(spec)                 // POST /api/interface/test.json
invokeApi(api_id, params, callerIp)  // POST /api/interface/invoke.json
```
资料集/元数据复用 `getRescatalogType`、`selectMetaDataByRescatalogId`（从 rescatalogType.ts）。

## 验证（端到端）

1. 前端启动后访问「数据共享 → 数据 API 接口」菜单 → 列表页加载（GridData 返回 BDST_API_INTERFACE 行；空表显示空态）。
2. 新增 → 弹框 → 选 ODS → 出现资料集列表 → 选表 → 字段加载 → 勾字段 → 加条件（含子分组 + 行首连接词切换）→ 切输出格式/接口定义 → 加 IP → 保存 → 列表多一行。
3. 编辑该行 → 数据回填（主表 + 字段 + 条件树重建 + IP）→ 改动 → 保存 → 列表刷新。
4. 测试运行 → 参数自动出现 → 运行 → 结果三 Tab（JSON/表格/报文）显示（后端 test.json 就绪则真实数据，未就绪 mock）。
5. 发布 → 状态变「已发布」；正式 invoke（带白名单 IP）→ 写 BDST_API_TASK；非白名单 IP → 拒绝。
6. 下线 → 状态「已下线」；invoke 被拒。
7. 删除 → 主表 + 子表级联清理（deleteXxxByApiId）。

## 实现顺序

1. 建 apiInterface.ts（含 mock 兜底开关）。
2. 建列表页 index.vue（先 mock 数据跑通 UI，再接 selectApiList）。
3. 建弹框 apiEditDialog.vue + ConditionTree + TestRunPanel（先 mock 跑通 4 步交互）。
4. 落后端 dataId SQL 配置（ApiInterface.ns/*.dm），前端切真接口。
5. 落 Java Controller（test/invoke），前端切真后端。
6. 菜单/路由注册 + 端到端验证。
