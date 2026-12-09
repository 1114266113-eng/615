/**
 * HKBDST2026 功能操作手册（按真实菜单树）
 * 数据来源：DM 数据库 ts_resource 表 + 前端页面源码
 * 输出：项目功能手册.docx
 */

const { Document, Packer, Paragraph, TextRun, Table, TableRow, TableCell,
        Header, Footer, AlignmentType, HeadingLevel, BorderStyle, WidthType,
        ShadingType, PageNumber, PageBreak, LevelFormat, TableOfContents,
        TabStopType, LeaderType, Bookmark, InternalHyperlink, Tab } = require('docx');
const fs = require('fs');

const CJK = { ascii: 'Arial', hAnsi: 'Arial', eastAsia: 'Microsoft YaHei' };
const PAGE_W = 11906, PAGE_H = 16838, MARGIN = 1440, CW = PAGE_W - MARGIN * 2;

const styleH1 = { id: 'Heading1', name: 'Heading 1', basedOn: 'Normal', next: 'Normal', quickFormat: true,
  run: { size: 34, bold: true, font: CJK, color: '1F4E79' },
  paragraph: { spacing: { before: 400, after: 220 }, outlineLevel: 0, keepNext: false, keepLines: false } };
const styleH2 = { id: 'Heading2', name: 'Heading 2', basedOn: 'Normal', next: 'Normal', quickFormat: true,
  run: { size: 28, bold: true, font: CJK, color: '2E74B5' },
  paragraph: { spacing: { before: 300, after: 160 }, outlineLevel: 1, keepNext: false, keepLines: false } };
const styleH3 = { id: 'Heading3', name: 'Heading 3', basedOn: 'Normal', next: 'Normal', quickFormat: true,
  run: { size: 24, bold: true, font: CJK, color: '2F5597' },
  paragraph: { spacing: { before: 220, after: 120 }, outlineLevel: 2, keepNext: false, keepLines: false } };
const styleH4 = { id: 'Heading4', name: 'Heading 4', basedOn: 'Normal', next: 'Normal', quickFormat: true,
  run: { size: 22, bold: true, font: CJK, color: '404040' },
  paragraph: { spacing: { before: 180, after: 100 }, outlineLevel: 3, keepNext: false, keepLines: false } };

// 目录样式：字号更小，右侧页码使用点线前导符并右对齐
const styleTOC1 = { id: 'TOC1', name: 'TOC 1', basedOn: 'Normal', next: 'Normal',
  run: { size: 19, bold: true, font: CJK, color: '1F4E79' },
  paragraph: { spacing: { before: 120, after: 40 },
    tabStops: [{ type: TabStopType.RIGHT, position: 9026, leader: LeaderType.DOT }] } };
const styleTOC2 = { id: 'TOC2', name: 'TOC 2', basedOn: 'Normal', next: 'Normal',
  run: { size: 18, font: CJK, color: '333333' },
  paragraph: { spacing: { after: 20 }, indent: { left: 300 },
    tabStops: [{ type: TabStopType.RIGHT, position: 9026, leader: LeaderType.DOT }] } };
const styleTOC3 = { id: 'TOC3', name: 'TOC 3', basedOn: 'Normal', next: 'Normal',
  run: { size: 17, font: CJK, color: '555555' },
  paragraph: { spacing: { after: 20 }, indent: { left: 620 },
    tabStops: [{ type: TabStopType.RIGHT, position: 9026, leader: LeaderType.DOT }] } };

const R = (t, o = {}) => new TextRun({ text: t, font: CJK, size: 21, ...o });
const P = (t, o = {}) => new Paragraph({ children: [R(t)], spacing: { after: 100 }, ...o });

// 收集目录条目，并为每个标题打书签，供目录点击跳转
const tocEntries = [];
let tocSeq = 0;
const HEADING_LEVELS = [HeadingLevel.HEADING_1, HeadingLevel.HEADING_2, HeadingLevel.HEADING_3];
function heading(level, text) {
  const anchor = '_Toc' + String(++tocSeq).padStart(4, '0');
  tocEntries.push({ level, title: text, anchor });
  return new Paragraph({
    heading: HEADING_LEVELS[level - 1],
    children: [new Bookmark({ id: anchor, children: [] }), R(text)]
  });
}
const H1 = (t) => heading(1, t);
const H2 = (t) => heading(2, t);
const H3 = (t) => heading(3, t);
const H4 = (t) => new Paragraph({ heading: HeadingLevel.HEADING_4, children: [R(t)] });

const THIN = { style: BorderStyle.SINGLE, size: 1, color: 'BFBFBF' };
const BORDER = { top: THIN, bottom: THIN, left: THIN, right: THIN };

function cell(text, w, o = {}) {
  return new TableCell({
    borders: BORDER,
    width: { size: w, type: WidthType.DXA },
    margins: { top: 70, bottom: 70, left: 110, right: 110 },
    shading: o.header ? { fill: '2E74B5', type: ShadingType.CLEAR } : undefined,
    verticalAlign: 'center',
    children: [new Paragraph({
      children: [R(String(text), { bold: !!o.header, color: o.header ? 'FFFFFF' : undefined, size: o.header ? 20 : 20 })],
      spacing: { after: 0 }
    })]
  });
}

function TBL(headers, rows, widths) {
  return new Table({
    width: { size: 100, type: WidthType.PERCENTAGE },
    columnWidths: widths,
    rows: [
      new TableRow({ cantSplit: true, tableHeader: true, children: headers.map((h, i) => cell(h, widths[i], { header: true })) }),
      ...rows.map(r => new TableRow({ cantSplit: true, children: r.map((v, i) => cell(v, widths[i])) }))
    ]
  });
}

const NUM_I = [];
let numId = 1;
function steps(list) {
  return list.map(t => new Paragraph({
    numbering: { reference: 'steps', level: 0 },
    children: [R(t)],
    spacing: { after: 60 }
  }));
}
function bullets(list) {
  return list.map(t => new Paragraph({
    numbering: { reference: 'bullets', level: 0 },
    children: [R(t)],
    spacing: { after: 50 }
  }));
}
function purpose(t) {
  return new Paragraph({ children: [R('作用：', { bold: true }), R(t)], spacing: { after: 100 } });
}
function entry(t) {
  return new Paragraph({ children: [R('入口：', { bold: true }), R(t)], spacing: { after: 100 } });
}
function note(t) {
  return new Paragraph({
    children: [R(t, { italics: true, color: 'C00000' })],
    spacing: { before: 60, after: 140 }
  });
}
function label(t) {
  return new Paragraph({ children: [R(t, { bold: true, color: '1F4E79' })], spacing: { before: 120, after: 60 } });
}

const c = [];

// ======================= 封面 =======================
const front = [];
front.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { before: 2000, after: 300 },
  children: [new TextRun({ text: '核格智能化底座 · 大数据知识平台', bold: true, size: 52, font: CJK, color: '1F4E79' })] }));
front.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 200 },
  children: [new TextRun({ text: '功能操作手册', bold: true, size: 44, font: CJK, color: '2E74B5' })] }));
front.push(new Paragraph({ children: [new PageBreak()] }));
// 目录在正文构建完成后统一生成，以便收集全部标题与页码

// ======================= 第一章 数据集成 =======================
c.push(H1('第一章  数据集成'));
c.push(P('数据集成负责把外部数据接入平台，包括维护数据源、批量导入文件、配置采集任务、监控采集运行情况。'));

c.push(H2('1.1 数据源管理'));
c.push(P('统一维护平台可以访问的数据库和文件存储。所有采集任务、资料集、数据查询都依赖这里配置的连接。'));

c.push(H3('1.1.1 数据源类型维护'));
c.push(purpose('定义平台支持的数据源类型（数据库驱动），包括驱动类名、JDBC URL 模板和驱动包。相当于「驱动字典」，新增连接时从这里选择。'));
c.push(entry('数据集成 → 数据源管理 → 数据源类型维护（页面路径 /rescatalog/DbConfig）'));
c.push(label('操作步骤'));
c.push(...steps([
  '点击左侧菜单「数据集成」，展开后点击「数据源管理」，再点击「数据源类型维护」。',
  '页面顶部可按「名称」「备注」查询已有类型，点击「查询」过滤，点击「重置」清空条件。',
  '点击「新增」按钮，打开配置弹窗。',
  '填写「名称」，例如：达梦数据库。',
  '选择「数据源类型」和「数据库驱动」。',
  '填写「驱动类」，例如：dm.jdbc.driver.DmDriver。',
  '填写「URL 连接配置」，例如：jdbc:dm://{host}:{port}/{schema}。',
  '上传数据库驱动包（jar），系统自动记录驱动包名称和路径。',
  '填写「排序」（数字越小越靠前）和「备注」。',
  '点击「保存」，返回列表可看到新增记录。',
  '后续需要修改时，在行内点击「编辑」；不再使用时点击「删除」。'
]));
c.push(label('界面字段说明'));
c.push(TBL(['字段', '控件', '必填', '说明'], [
  ['名称', '文本框', '是', '数据源类型名称，如：达梦数据库、MySQL'],
  ['数据源类型', '下拉框', '是', '数据库所属分类'],
  ['数据库驱动', '下拉框', '是', '选择已上传的驱动'],
  ['驱动类', '文本框', '是', 'Java 驱动的全限定类名'],
  ['URL 连接配置', '文本框', '是', 'JDBC URL 模板，用 {host}、{port} 等占位'],
  ['驱动包名称', '文本框', '否', '驱动 jar 文件名，上传后自动带出'],
  ['驱动包路径', '文本框', '否', '驱动 jar 在服务器上的存放路径'],
  ['排序', '数字框', '否', '列表展示顺序，数值越小越靠前'],
  ['备注', '多行文本', '否', '补充说明'],
], [1700, 1200, 900, 5226]));
c.push(label('列表列'));
c.push(P('名称、备注、驱动包路径、数据库驱动、驱动包名称、URL 连接配置、排序，操作列提供编辑和删除。'));

c.push(H3('1.1.2 数据源连接维护'));
c.push(purpose('维护实际可访问的数据库或存储连接。每个连接代表一个具体实例，供采集任务、资料集元数据读取、数据查询使用，并支持连接测试和访问权限绑定。'));
c.push(entry('数据集成 → 数据源管理 → 数据源连接维护（页面路径 /rescatalog/DsLinkMgmt/index）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「数据源连接维护」页面。',
  '按「连接名称」「存储类型」查询已有连接。',
  '点击「新增」打开连接配置弹窗。',
  '填写「连接名称」，例如：医院 HIS 生产库。',
  '选择「数据库类型」和「存储类型」（关系库 / 文件 / Elasticsearch / Neo4j）。',
  '填写「服务器 IP」「端口」「数据库实例」「用户名」「密码」。',
  '选择「数据库分类」（ODS / DM / DW），用于资料集分层归类。',
  '填写「驱动类」和「URL 连接配置」，或选择驱动 jar 包路径。',
  '点击「选择人员」，勾选允许访问该数据源的用户，确定。',
  '点击「保存」。',
  '在列表行内点击「测试连接」，系统实时校验连通性，弹出成功或失败提示。',
  '需要修改时点击「编辑」；不再使用时点击「删除」。'
]));
c.push(label('界面字段说明'));
c.push(TBL(['字段', '控件', '必填', '说明'], [
  ['连接名称', '文本框', '是', '自定义名称，建议包含系统与库名'],
  ['数据库类型', '下拉框', '是', '关联数据源类型'],
  ['存储类型', '下拉框', '是', '关系库 / 文件 / ES / Neo4j'],
  ['服务器 IP', '文本框', '是', '数据库服务器地址'],
  ['端口', '数字框', '是', 'MySQL 3306、达梦 30536、Oracle 1521'],
  ['数据库实例', '文本框', '是', 'Schema 或 Database 名称'],
  ['用户名', '文本框', '是', '数据库账号'],
  ['密码', '密码框', '是', '数据库密码，保存时加密处理'],
  ['数据库分类', '下拉框', '否', 'ODS / DM / DW'],
  ['驱动 jar 包路径', '文本框', '否', '驱动 jar 存放路径'],
  ['驱动类', '文本框', '否', 'Java 驱动类名'],
  ['URL 连接配置', '文本框', '是', '完整 JDBC URL'],
  ['权限绑定人员', '人员选择', '否', '有权限使用该连接的用户'],
], [1800, 1200, 900, 5126]));
c.push(label('列表操作'));
c.push(P('列表展示连接名、存储类型、数据库实例、模式名、服务器 IP、端口、用户名、密码、驱动、数据库分类、驱动 jar 路径、URL 连接配置。行内提供「编辑」「测试连接」「删除」三个操作。'));
c.push(note('提示：删除前请确认该连接未被采集任务或资料集引用，否则相关任务会执行失败。'));

c.push(H3('1.1.3 文件存储管理'));

c.push(H4('1.1.3.1 文件存储方式维护'));
c.push(purpose('配置 FastDFS、MinIO 等文件存储服务的连接信息，供非结构化数据采集和文件类资料集使用。'));
c.push(entry('数据集成 → 数据源管理 → 文件存储管理 → 文件存储方式维护（页面路径 /rescatalog/FileConfig）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「文件存储方式维护」页面。',
  '按名称、存储类别查询已有配置。',
  '点击「新增」，填写「名称」和「存储类别」。',
  '填写「服务器 IP」「服务器端口」「用户名」「密码」，四项均为必填。',
  '点击「保存」。',
  '后续在行内点击「编辑」修改，或点击「删除」移除配置。'
]));
c.push(label('界面字段说明'));
c.push(TBL(['字段', '控件', '必填', '说明'], [
  ['名称', '文本框', '是', '存储服务名称'],
  ['存储类别', '下拉框', '是', 'FastDFS / MinIO / HTTP / FTP'],
  ['服务器 IP', '文本框', '是', '存储服务地址'],
  ['服务器端口', '数字框', '是', '服务监听端口'],
  ['用户名', '文本框', '是', '访问账号'],
  ['密码', '密码框', '是', '访问密码'],
], [1700, 1200, 900, 5226]));

c.push(H4('1.1.3.2 文件服务监控'));
c.push(purpose('查看各文件存储服务的运行状态、服务器信息、存储使用量和最后检测时间，及时发现存储异常。'));
c.push(entry('数据集成 → 数据源管理 → 文件存储管理 → 文件服务监控（页面路径 /rescatalog/RescatalogTypeManagement/fileServiceView）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「文件服务监控」页面。',
  '在顶部输入「文件服务名称」，或选择「存储类型」。',
  '点击「查询」加载匹配的存储服务。',
  '查看列表中的服务状态、服务器 IP 与端口、存储使用量、最后检测时间。',
  '点击「重置」清空条件并重新加载全部数据。'
]));
c.push(label('展示内容'));
c.push(P('服务状态、服务器信息、存储使用量、最后检测时间。'));

c.push(H3('1.1.4 数据库维护（隐藏菜单）'));
c.push(purpose('历史版本的数据源维护入口，当前菜单已设置为隐藏。'));
c.push(note('说明：该菜单的 component_path 指向 /index，前端没有独立页面，功能已由「数据源连接维护」替代，无需操作。'));

c.push(H2('1.2 数据导入'));
c.push(purpose('把本地 Excel 或 CSV 文件按字段映射批量写入目标资料集对应的数据表，并保留每次导入的记录和失败明细，适合手工补数据和小批量导入场景。'));
c.push(entry('数据集成 → 数据导入（页面路径 /DataIntegration/DataImport）'));
c.push(label('界面说明'));
c.push(P('页面分为左右两栏：左侧是可导入的资料集列表，支持按资源目录树分类过滤；右侧是选中资料集的导入记录列表。'));
c.push(TBL(['区域', '内容'], [
  ['左侧资料集列表', '资料集编码、名称、分类、表编码、表名称、目标连接、备注、状态'],
  ['右侧导入记录', '每次导入的文件、提交时间、状态、成功与失败行数'],
  ['右上按钮', '「从 Excel 导入」/「Excel 导入」'],
  ['行内操作', '下载原始导入文件、查看失败明细'],
], [2200, 6826]));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「数据导入」页面。',
  '在左侧目录树中定位并点选目标资料集，右侧自动加载该资料集的导入记录。',
  '点击右上角「从 Excel 导入」按钮，打开导入弹窗。',
  '点击上传区域选择本地 .xlsx 或 .csv 文件。',
  '若为 Excel，选择要导入的「工作表」；指定「表头行」（通常为第 1 行）。',
  '系统解析文件后展示「总行数」，并自动推断字段映射关系。',
  '逐行核对「字段映射」：左侧是文件列，右侧是目标表字段；不正确的行可删除后重新「新增」映射。',
  '选择「导入模式」：追加（保留原有数据）或覆盖。',
  '点击「开始导入」提交任务。',
  '回到导入记录列表，查看状态变化：待处理 → 执行中 → 完成 / 失败。',
  '如导入失败，点击「查看失败明细」定位问题；也可「下载原始文件」核对源数据。'
]));
c.push(label('导入弹窗字段'));
c.push(TBL(['字段', '控件', '必填', '说明'], [
  ['目标表', '只读', '是', '根据所选资料集自动带出'],
  ['导入模式', '下拉框', '是', '追加 / 覆盖'],
  ['Excel 文件', '文件上传', '是', '支持 .xlsx、.csv'],
  ['工作表', '下拉框', 'CSV 不适用', 'Excel 含多个 Sheet 时选择'],
  ['表头行', '数字框', '是', '哪一行是列名，通常为 1'],
  ['总行数', '只读', '—', '解析后自动显示'],
  ['字段映射', '可编辑列表', '是', '文件列与目标字段一一对应，可新增、删除映射行'],
], [1700, 1300, 900, 5126]));
c.push(label('导入状态说明'));
c.push(TBL(['状态', '含义', '建议动作'], [
  ['待处理', '任务已提交，等待后端解析', '等待片刻后刷新'],
  ['执行中', '正在写入目标表', '等待完成，不要重复提交'],
  ['完成', '全部或部分数据写入成功', '核对成功条数'],
  ['失败', '解析或写入异常', '查看失败明细，修正数据后重新导入'],
], [1700, 3400, 3926]));

c.push(H2('1.3 快速创建采集任务'));
c.push(purpose('为简化采集配置而规划的向导式入口，可一步完成建库连接、建资料集、建采集任务。'));
c.push(entry('数据集成 → 快速创建采集任务（菜单已注册，component_path 为 /DIConfigManage/QuicklyCreateTasks）'));
c.push(note('当前前端未提供该页面，点击菜单无法打开。后端已具备 QuickGatherSave、QuickGatherUpdate、QuickGatherPublish、QuickGatherExecute 组件与对应接口，可通过接口调用；界面操作请使用「采集任务 → 结构化数据采集配置」。'));

c.push(H2('1.4 采集任务'));
c.push(P('采集任务负责把源库或文件源的数据按规则同步到平台。按数据形态分为结构化（数据库表）和非结构化（文件）两类。'));

c.push(H3('1.4.1 结构化数据采集配置'));
c.push(purpose('配置关系型数据库到平台资料集的数据抽取任务，支持全量抽取和增量抽取，可设置 Cron 定时执行，也可随时手动触发一次。'));
c.push(entry('数据集成 → 采集任务 → 结构化数据采集配置（页面路径 /DIConfigManage/SDatainConfig）'));
c.push(label('界面说明'));
c.push(P('页面左侧是资源目录树和资料集列表，右侧是选中资料集下的采集任务列表。'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「结构化数据采集配置」页面。',
  '在左侧目录树中点击目标资料集，右侧加载该资料集已有的采集任务。',
  '在查询区按「配置名称」「关联资料集」「创建时间」过滤任务，点击「查询」或「重置」。',
  '点击「新增任务配置」，打开配置弹窗。',
  '填写「配置名称」。',
  '选择「业务系统」「源库分类」「源库连接」。',
  '填写「数据表名」，即源端 Schema.表名。',
  '选择「采集方式」：全量或增量。',
  '若为增量，选择「增量字段」（时间戳或自增主键字段）。',
  '选择「目标资源」，即数据写入的目标资料集。',
  '如需定时执行，配置「定时采集」Cron 表达式，例如 0 0 * * * ? 表示每小时整点执行。',
  '填写「备注」后点击「保存」。',
  '在任务行内点击「采集」立即手动执行一次。',
  '确认数据无误后点击「上线」启用定时调度；需要暂停时点击「下线」。',
  '进入「采集监控 → 采集任务监控」查看执行状态和采集记录。'
]));
c.push(label('配置字段说明'));
c.push(TBL(['字段', '控件', '必填', '说明'], [
  ['配置名称', '文本框', '是', '任务名称，建议体现源系统与表名'],
  ['业务系统', '下拉框', '是', '数据来源的业务系统'],
  ['源库分类', '下拉框', '是', 'ODS / DM / DW'],
  ['源库连接', '下拉框', '是', '选择已配置的数据源连接'],
  ['数据表名', '文本框', '是', '源端 Schema.表名'],
  ['采集方式', '下拉框', '是', '全量 / 增量'],
  ['增量字段', '下拉框', '增量必填', '用于识别新增数据的字段'],
  ['目标资源', '下拉框', '是', '目标资料集'],
  ['定时采集', 'Cron 选择器', '否', '留空表示不定时，仅手动采集'],
  ['备注', '多行文本', '否', '补充说明'],
], [1700, 1300, 900, 5126]));
c.push(label('列表与操作'));
c.push(P('任务列表展示：配置名称、采集方式、关联资料集名称、关联目标表、创建人、创建时间。行内提供「编辑」「删除」「采集」「上线/下线」四个操作。'));
c.push(label('增量策略'));
c.push(TBL(['数据库类型', '增量实现方式'], [
  ['MySQL', 'binlog 监听 + 时间戳字段'],
  ['Oracle', 'ROWID 游标 + 时间戳字段'],
  ['达梦 DM', 'ROWID / 时间戳'],
  ['PostgreSQL', '时间戳字段'],
  ['人大金仓 Kingbase', '时间戳字段'],
  ['其他数据库', '时间戳字段兜底'],
], [2600, 6426]));
c.push(note('注意：选择增量采集时，源表必须有可用于比较的增量字段（时间戳或自增 ID），否则会退化为全量或采集不到新增数据。'));

c.push(H3('1.4.2 非结构化数据采集配置'));
c.push(purpose('配置从 FastDFS、MinIO、HTTP、FTP 等文件源把文件接入平台，支持文件名通配符过滤、子目录递归和按文件修改时间增量采集。'));
c.push(entry('数据集成 → 采集任务 → 非结构化数据采集配置（页面路径 /DIConfigManage/FileinConfig）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「非结构化数据采集配置」页面。',
  '按「配置名称」「资料集名称」「创建时间」查询已有配置。',
  '点击「新增配置」，打开配置弹窗。',
  '选择「采集方式」：FastDFS / MinIO / HTTP / FTP。',
  '填写「配置名称」，选择目标「资料集」。',
  '设置「是否增量」：开启后只采集新增或修改过的文件。',
  '填写「源文件路径」，即文件源的根路径。',
  '按需开启「是否包含子目录」，实现递归扫描。',
  '填写「文件名规则」，例如 *.pdf；如有子目录独立规则，填写「子目录文件名规则」。',
  '选择「业务系统」；若文件源需要认证，填写「用户名」「密码」。',
  '填写「备注」后点击「保存」。',
  '在列表行内点击「采集」立即执行一次。',
  '需要修改时点击「修改」；不再使用时点击「删除」。'
]));
c.push(label('配置字段说明'));
c.push(TBL(['字段', '控件', '必填', '说明'], [
  ['采集方式', '下拉框', '是', 'FastDFS / MinIO / HTTP / FTP'],
  ['配置名称', '文本框', '是', '任务名称'],
  ['资料集', '下拉框', '是', '采集后的文件归属资料集'],
  ['是否增量', '开关', '是', '开启后按文件修改时间增量采集'],
  ['源文件路径', '文本框', '是', '文件源根路径'],
  ['是否包含子目录', '开关', '否', '开启后递归扫描子目录'],
  ['文件名规则', '文本框', '否', '通配符，如 *.pdf、*.jpg'],
  ['子目录文件名规则', '文本框', '否', '子目录使用独立规则时填写'],
  ['业务系统', '下拉框', '否', '数据来源业务系统'],
  ['用户名 / 密码', '文本框', '条件必填', 'HTTP、FTP 需要认证时填写'],
  ['备注', '多行文本', '否', '补充说明'],
], [1900, 1200, 900, 5026]));
c.push(label('列表与操作'));
c.push(P('列表展示：序号、配置名称、资料集名称、采集方式、采集路径、创建者、创建时间。行内提供「修改」「删除」「采集」三个操作。'));
c.push(note('提示：路径与账号密码错误是最常见的失败原因，配置后建议先点「采集」做一次小范围验证，再放开全量采集。'));

c.push(H3('1.4.3 采集配置管理'));
c.push(purpose('采集配置的分组容器菜单，用于归类半结构化数据的采集配置入口。'));
c.push(entry('数据集成 → 采集任务 → 采集配置管理'));
c.push(P('该菜单本身没有独立页面（仅作为父节点）。其下子菜单「半结构化数据手动采集配置」为隐藏菜单，页面与非结构化数据采集配置相同。'));
c.push(note('说明：半结构化数据手动采集配置的 component_path 为 /DIConfigManage/FileinConfig，与 1.4.2 是同一个页面，只是入口不同，无需单独配置。'));

c.push(H3('1.4.4 采集任务管理'));
c.push(purpose('规划用于统一管理采集任务及其调度规则的入口。'));
c.push(entry('数据集成 → 采集任务 → 采集任务管理（子菜单：采集任务调度）'));
c.push(note('当前该菜单的 component_path 为 /inedx/index（路径拼写有误，应为 /index/index），前端没有可用页面。采集任务的查看、编辑、上线、下线请在「结构化数据采集配置」中操作，运行情况请在「采集监控」中查看。'));

c.push(H2('1.5 采集监控'));
c.push(P('采集监控用于观察采集任务是否按预期运行，以及每次采集的数据量和成功率。'));

c.push(H3('1.5.1 采集任务监控'));
c.push(purpose('查看采集任务的定时规则、下次执行时间、当前状态，并可联动查看某个任务的采集记录，快速定位未按时跑或跑失败的任务。'));
c.push(entry('数据集成 → 采集监控 → 采集任务监控（页面路径 /rescatalog/RescatalogTypeManagement/gatherMonitor）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「采集任务监控」页面。',
  '在顶部按「任务名称」「资料集名称」输入关键字。',
  '点击「查询」加载匹配的任务，点击「重置」恢复全部。',
  '查看任务列表的采集方式、定时规则、下次执行时间与状态。',
  '点击某条任务行，页面下方自动联动展示该任务的采集记录。',
  '根据下次执行时间和状态判断是否需要人工介入。'
]));
c.push(label('列表内容'));
c.push(P('任务名称、资料集、源表、目标表、采集方式、定时规则、下次执行时间、状态、创建人、创建时间。'));

c.push(H3('1.5.2 采集记录'));
c.push(purpose('查询历史采集明细，通过数据条数、成功条数、成功率、耗时评估采集质量，为数据核对和问题排查提供依据。'));
c.push(entry('数据集成 → 采集监控 → 采集记录（页面路径 /rescatalog/RescatalogTypeManagement/gatherRecord）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「采集记录」页面。',
  '在左侧资源目录树中选择资料集分类。',
  '选择「采集任务」，填写「创建人」，选择「采集时间」范围。',
  '点击「查询」。',
  '查看每条记录的源表、目标表、数据条数、成功条数、成功率、耗时。',
  '成功率低于预期或耗时为 0 的记录，需回源核对数据。',
  '点击「重置」清空条件。'
]));
c.push(label('列表内容'));
c.push(P('资料集名称、采集任务、源库、源表、目标库、目标表、数据条数、成功条数、成功率、耗时、采集时间、创建人。'));

c.push(H3('1.5.3 各单位数据增量情况'));
c.push(entry('数据集成 → 采集监控 → 各单位数据增量情况'));
c.push(note('该菜单已注册但 component_path 为 /inedx/index，前端无可用页面。若需按单位统计增量，请暂时通过「采集记录」按资料集筛选后人工汇总。'));

c.push(H2('1.6 手动采集'));
c.push(entry('数据集成 → 手动采集'));
c.push(note('该菜单已注册但 component_path 为 /underdevelopment，前端无可用页面。手动触发采集请在「结构化数据采集配置」或「非结构化数据采集配置」的任务行内点击「采集」。'));

c.push(H2('1.7 生命周期管理'));
c.push(purpose('规划用于管理数据的销毁与回收，满足数据生命周期合规要求。'));
c.push(H3('1.7.1 数据销毁'));
c.push(entry('数据集成 → 生命周期管理 → 数据销毁'));
c.push(note('菜单已注册，前端页面尚未实现，当前无法从界面操作。'));
c.push(H3('1.7.2 数据回收站'));
c.push(entry('数据集成 → 生命周期管理 → 数据回收站'));
c.push(note('菜单已注册，前端页面尚未实现，当前无法从界面操作。'));
c.push(new Paragraph({ children: [new PageBreak()] }));

// ======================= 第二章 数据建模 =======================
c.push(H1('第二章  数据建模'));
c.push(P('数据建模按数仓分层管理资料集：ODS 贴源层保留业务库原始结构，DM 汇总层存放主题汇总数据，DW 数仓层面向分析场景组织宽表。资料集是平台对外提供数据的基本单位。'));

c.push(H2('2.1 ODS 资料集管理'));
c.push(purpose('维护贴源层（ODS）资料集，即业务系统原始数据在平台中的镜像表。负责定义资料集名称、编码、所属分类、绑定的物理表和发布状态，并配置数据入库与推送。'));
c.push(entry('数据建模 → ODS 资料集管理（页面路径 /rescatalog/RescatalogTypeManagement/odsManage）'));
c.push(label('界面说明'));
c.push(P('左侧为资料集分类树，右侧为资料集列表。分类树支持新增根分类、新增子级、删除节点。'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「ODS 资料集管理」页面。',
  '在左侧分类树上维护目录：点击「新增根分类」创建一级分类，在节点上右键或点击图标新增子级，点击删除可移除节点。',
  '在右侧按「状态」（已发布/未发布）、「资料集名称」、「资料集编码」查询。',
  '点击「新增」，填写资料集信息并选择所属分类，保存。',
  '在列表中勾选一条资料集，点击「数据入库设置」，配置该资料集的入库目标。',
  '需要对外提供时，行内点击「发布」，或勾选多条后点击「批量发布」。',
  '发布后如需收回，行内点击「撤回」，资料集回到未发布状态。',
  '点击行内「获取数据推送」，查看或配置该资料集的数据推送信息。',
  '不再使用的资料集，行内点击删除，或勾选后「批量删除」。'
]));
c.push(label('列表内容'));
c.push(P('状态、资料集名称、资料集编码、英文名、资料集摘要、版本号、更新时间、操作。'));
c.push(label('行内操作'));
c.push(P('发布、撤回、获取数据推送、删除。'));
c.push(note('注意：未发布的资料集不会出现在数据共享、数据查询等下游功能中；数据入库设置每次只能勾选一条资料集。'));

c.push(H2('2.2 DW 数据仓库（资料集）'));
c.push(purpose('维护数仓层（DW）资料集，面向分析场景的宽表和指标表，是数据分析和对外共享的主要数据来源。'));
c.push(entry('数据建模 → DW 数据仓库（页面路径 /rescatalog/RescatalogTypeManagement/dwManage）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「DW 数据仓库」页面。',
  '按「状态」「资料集名称」「资料集编码」查询。',
  '点击「新增」，填写资料集信息并选择分类，保存。',
  '行内点击「编辑」修改资料集信息。',
  '需要对外提供时，行内点击「发布」，或勾选多条后「批量发布」。',
  '不再使用时，行内点击删除。'
]));
c.push(label('列表内容'));
c.push(P('状态、资料集名称、资料集编码、英文名称、资料集摘要、版本号、更新时间、操作。'));

c.push(H2('2.3 DM 资料集管理'));
c.push(purpose('维护汇总层（DM）资料集，用于存放多个源系统合并、轻度清洗后的主题数据，向上支撑 DW 层建模。'));
c.push(entry('数据建模 → DM 资料集管理（页面路径 /rescatalog/RescatalogTypeManagement/dmManage）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「DM 资料集管理」页面。',
  '在左侧分类树维护目录。',
  '按状态、资料集名称、资料集编码查询。',
  '点击「新增」创建资料集，或行内「编辑」修改。',
  '勾选资料集后点击「数据入库设置」，配置入库目标。',
  '对需要清洗的数据，配置清洗规则（清洗配置）。',
  '行内「发布」或勾选后「批量发布」，必要时「撤回」。',
  '不再使用时删除或批量删除。'
]));
c.push(label('列表内容'));
c.push(P('状态、资料集名称、资料集编码、英文名、资料集摘要、版本号、更新时间、操作。'));

c.push(H2('2.4 DW 表管理'));
c.push(purpose('展示 DW 库中的物理表清单和字段结构，用于核对建表结果、确认表行数与字段类型是否与设计一致。'));
c.push(entry('数据建模 → DW数据仓库（页面路径 /DataDeveloment/DwTableCreate）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「DW 数据仓库 · 表管理」页面，列表自动加载 DW 库物理表。',
  '查看每张表的表英文名、表注释、行数、字段数。',
  '点击某一行表，页面下方加载该表的字段详情。',
  '在字段详情中核对字段名、字段注释、类型、长度、是否可为空。'
]));
c.push(label('列表与详情'));
c.push(TBL(['区域', '内容'], [
  ['表列表', '表英文名、表注释、行数、字段数'],
  ['字段详情', '字段名、字段注释、类型、长度、是否为空'],
], [2200, 6826]));
c.push(note('说明：「DW 数据仓库（资料集）」管理业务元信息，「DW数据仓库（表管理）」查看物理表结构，两者配合使用。'));

c.push(H2('2.5 非结构化资料集管理'));
c.push(purpose('管理文件类资料集（PDF、图片、医学影像等），配置文件存储位置、清洗规则和数据推送方式。'));
c.push(entry('数据建模 → 非结构化资料集管理（页面路径 /rescatalog/UnstructuredDataSetManagement）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「非结构化资料集管理」页面。',
  '按资料集名称、编码等条件查询。',
  '点击「新增」，填写资料集基本信息并选择分类和文件存储方式，保存。',
  '选中资料集后点击「清洗配置」，配置文件的清洗规则。',
  '点击「数据推送」，配置该资料集的数据推送目标。',
  '勾选多条资料集点击「批量发布」，对外提供。',
  '不再使用时点击「批量删除」。'
]));
c.push(label('主要按钮'));
c.push(P('查询、重置、新增、批量发布、批量删除；行内及弹窗提供清洗配置、数据推送、分类维护。'));

c.push(H2('2.6 资料集检索（隐藏菜单）'));
c.push(entry('数据建模 → 资料集检索'));
c.push(note('该菜单已设置为隐藏，component_path 为 /inedx/index，前端无可用页面。检索资料集请使用「数据分析 → 多元数据检索」或各分层资料集管理页的查询功能。'));
c.push(new Paragraph({ children: [new PageBreak()] }));

// ======================= 第三章 数据治理 =======================
c.push(H1('第三章  数据治理'));
c.push(P('数据治理围绕元数据和数据质量展开，目标是让平台的每一份数据都可追溯、可理解、可信任。'));

c.push(H2('3.1 元数据管理'));
c.push(H3('3.1.1 元数据血缘分析'));
c.push(purpose('按状态、业务域和关键字检索元数据，查看字段级的数据来源与流向（血缘关系），用于影响分析和问题溯源。'));
c.push(entry('数据治理 → 元数据管理 → 元数据血缘分析（页面路径 /rescatalog/MetadataTypeManagement/itemAnalysis）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「元数据血缘分析」页面。',
  '选择「状态」「业务域」，或输入「关键字搜索」。',
  '点击「查询」加载匹配的元数据。',
  '点选目标字段或元数据项，查看其上下游血缘关系。',
  '点击「重置」清空条件。'
]));

c.push(H3('3.1.2 数据溯源'));
c.push(entry('数据治理 → 元数据管理 → 数据溯源'));
c.push(note('菜单已注册，component_path 为 dataTraceability，前端页面尚未实现。当前可通过「元数据血缘分析」查看数据来源关系。'));

c.push(H3('3.1.3 其他隐藏菜单'));
c.push(P('以下菜单已注册但设置为隐藏，前端无独立页面：元数据管理（itemmanage）、元数据资源集查询（itemcatalogselect）、元数据对比（metadataCompare）、元数据采集结果（metadataresult）。相关能力当前由「元数据血缘分析」和「元数据库」承载。'));

c.push(H2('3.2 元数据库'));
c.push(purpose('维护数据元（元数据项）字典，定义字段的中文名、英文名、数据类型、长度等标准信息，是资料集建表和元数据采集的基础。支持 AI 采集、批量导入和批量删除。'));
c.push(entry('数据治理 → 元数据库（页面路径 /rescatalog/MetadataTypeManagement/itemtypeman）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「元数据库」页面。',
  '按名称或编码等条件查询已有数据元，点击「查询」或「重置」。',
  '逐条维护：点击「新增」，填写数据元信息后保存。',
  '批量维护：点击「导入」，下载模板，按模板填写后上传。',
  '需要自动识别时，点击「AI采集」，由系统根据样本数据推断数据元。',
  '勾选多条无用数据元，点击「批量删除」。'
]));
c.push(label('主要按钮'));
c.push(P('查询、重置、AI采集、新增、导入、批量删除。'));

c.push(H2('3.3 数据质量'));
c.push(H3('3.3.1 规则管理'));
c.push(purpose('维护数据质量校验规则。可按数据元、入库任务、数据源、目标表维度配置规则类型、质量阈值和异常处理方式，系统在数据入库时自动校验。'));
c.push(entry('数据治理 → 数据质量 → 规则管理（页面路径 /rescatalog/RescatalogTypeManagement/ruleManage）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「规则管理」页面。',
  '在查询区选择「数据元」「入库任务」，或填写「规则名称」「所属数据源」「目标数据表」，选择「入库状态」「触发方式」「执行方式」「负责人」。',
  '点击「查询」过滤规则列表。',
  '点击「新增规则」，填写规则名称、选择目标字段。',
  '选择「规则类型」和「规则子类型」，配置「校验规则」表达式。',
  '设置「质量阈值」，超过阈值即判定为异常。',
  '选择「异常处理」方式（阻断入库 / 记录异常 / 告警）。',
  '保存后规则生效，可在列表中启用或停用。',
  '点击「重置」清空查询条件。'
]));
c.push(label('列表内容'));
c.push(P('字段名称、规则类型、规则子类型、校验规则、质量阈值、异常处理、状态、操作。'));
c.push(note('提示：规则阈值设置过严会导致大量正常数据被拦截，建议先用「记录异常」模式观察一段时间再调整。'));

c.push(H3('3.3.2 质量报告'));
c.push(purpose('按周期生成数据质量报告，以异常记录为单位展示质量问题，并按风险等级排序，支持逐条处理闭环。'));
c.push(entry('数据治理 → 数据质量 → 质量报告（页面路径 /rescatalog/DataQuality/qualityReport）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「质量报告」页面。',
  '选择「报告周期」（近 7 天 / 近 30 天）、「数据对象类型」、「质量报表」和「生成时间」。',
  '点击「查询」加载报告数据。',
  '点击「生成报告」，系统按当前条件重新汇总生成。',
  '查看异常列表的异常类型、异常详情、记录数、风险等级。',
  '点击行内「查看详情」，查看异常数据明细。',
  '点击「处理」，填写处理意见并提交，处理状态随之更新。'
]));
c.push(label('列表内容'));
c.push(P('数据表、字段名称、异常类型、异常详情、记录数、风险等级、处理状态、操作。'));
c.push(new Paragraph({ children: [new PageBreak()] }));

// ======================= 第四章 数据开发 =======================
c.push(H1('第四章  数据开发'));
c.push(P('数据开发提供可视化离线作业编排能力，通过拖拽节点组成 DAG（有向无环图），支持手动运行、Cron 定时调度、上线审核和运行监控。'));

c.push(H2('4.1 离线开发'));
c.push(purpose('以流程图方式编排离线计算作业。可组合 Hive、SparkSQL、PySpark、HiveDDL 建表和数据同步五类节点，定义依赖关系后整体运行或定时调度。'));
c.push(entry('数据开发 → 离线开发（页面路径 /ProcessManagement/OfflineDevelopment）'));
c.push(label('界面布局'));
c.push(TBL(['区域', '位置', '说明'], [
  ['目录树', '左侧', '项目 → 目录 → 流程 → 节点 四级结构，可新增文件夹和流程'],
  ['画布', '中间', 'LogicFlow 流程图，拖拽节点并连线定义依赖'],
  ['属性面板', '右侧', '当前节点的脚本、执行库、调度等配置'],
  ['运行结果', '底部', '节点执行日志与数据结果集'],
], [1600, 1200, 6226]));
c.push(label('支持的节点类型'));
c.push(TBL(['节点类型', '用途', '说明'], [
  ['Hive', '执行 Hive SQL', '提交到 Hive 执行引擎'],
  ['SparkSQL', '执行 Spark SQL', '适合大数据量分析计算'],
  ['PySpark', '执行 Python 脚本', '通过 spark-submit 提交，适合复杂加工逻辑'],
  ['HiveDDL 建表', '创建物理表', '自动生成 DDL 并执行建表'],
  ['数据同步', '跨库搬运数据', '配置源表与目标表后同步数据'],
], [1800, 2800, 4426]));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「离线开发」页面。',
  '在左侧目录树中新建文件夹或流程，组织好项目结构。',
  '在画布中创建节点，选择节点类型并填写节点名称。',
  '在右侧属性面板编写脚本：SQL 类节点写 SQL，PySpark 节点写 Python 代码，同步节点配置源表与目标表。',
  '从节点端口拖拽连线到下一节点，定义执行依赖关系。',
  '单节点调试：在脚本编辑器中点击「运行」，底部查看执行日志和结果集。',
  '整体保存：画布右上角点击「保存」。',
  '确认无误后点击「提交」，把流程提交审核。',
  '审核通过后，在流程属性中配置 Cron 定时规则，实现自动调度。',
  '运行情况在「流程运行监控」中查看。'
]));
c.push(note('注意：流程提交审核后，画布会提示「已提交审核，暂不可修改」，此时修改需先撤回或等审核结果。'));

c.push(H2('4.2 离线开发审核'));
c.push(purpose('对已提交的离线流程进行上线前审核。审核人可查看 DAG、节点脚本和调度配置，先试运行验证，再决定通过或驳回，避免有问题的流程进入定时调度。'));
c.push(entry('数据开发 → 离线开发审核（页面路径 /ProcessManagement/OfflineDevelopmentReview）'));
c.push(label('界面说明'));
c.push(P('左侧为「项目 → 流程 → 节点」三级审核树，只展示已提交审核的流程和节点，节点上标注审核状态、提交人、调度信息和节点类型。'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「离线开发审核」页面。',
  '在左侧树中选择待审核流程，默认选中第一个流程。',
  '在右侧查看流程 DAG、各节点脚本内容和调度配置。',
  '如需验证，点击「运行」试运行该流程，查看执行结果。',
  '确认无误后点击「通过」，流程状态变为已审核，定时调度开始生效。',
  '如发现问题，点击「驳回」，填写驳回原因，流程退回作者修改。',
  '作者修改后可重新提交，再次进入审核列表。'
]));
c.push(label('审核状态'));
c.push(TBL(['状态', '含义', '后续动作'], [
  ['待审核', '已提交，等待审核人处理', '审核人查看并处理'],
  ['已驳回', '审核不通过，附有原因', '作者修改后重新提交'],
  ['已审核', '审核通过', '流程可运行，定时调度生效'],
], [1600, 3400, 4026]));
c.push(note('重要：当配置项 dev.flow.flow-schedule-require-audit 为 true 时，流程必须先审核通过，Cron 定时才会触发；未提交或已驳回的流程只能手动运行。'));

c.push(H2('4.3 流程运行监控'));
c.push(purpose('查看离线流程每一次运行的详细情况，包括整体状态、每个节点的执行状态、耗时和日志，并支持失败后整体重跑或从指定节点向下重跑。'));
c.push(entry('数据开发 → 流程运行监控（页面路径 /ProcessManagement/ProcessOperationMonitoring）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「流程运行监控」页面。',
  '在左侧任务树中选择流程，展开后选择某一次运行（时次）。',
  '在右侧画布查看各节点状态：绿色为成功、红色为失败、蓝色为运行中、灰色为等待。',
  '点击某个节点，底部展示该节点的执行日志、开始结束时间与耗时。',
  '出现失败节点时，可点击「重跑」重跑整个时次。',
  '也可右键失败节点，选择「从该节点开始重跑」，只重跑该节点及其下游。'
]));
c.push(label('节点状态说明'));
c.push(TBL(['状态', '颜色', '含义'], [
  ['成功', '绿色', '节点执行完成且无异常'],
  ['失败', '红色', '节点执行报错，需查看日志'],
  ['运行中', '蓝色', '节点正在执行'],
  ['等待', '灰色', '上游节点未完成或未开始'],
], [1600, 1400, 6026]));

c.push(H2('4.4 任务执行统计'));
c.push(purpose('从项目、任务、趋势和明细四个维度统计离线任务运行情况，帮助判断作业稳定性、发现高频失败任务和耗时瓶颈。'));
c.push(entry('数据开发 → 任务执行统计（页面路径 /ProcessManagement/TaskExecutionStatistics）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「任务执行统计」页面。',
  '选择「时间范围」，并按需选择成功或失败状态。',
  '点击「查询」加载统计数据。',
  '查看执行趋势图，判断成功与失败数量的变化趋势。',
  '查看项目分布饼图，了解各项目的任务占比。',
  '查看任务柱状图，定位耗时最长或失败次数最多的任务。',
  '在明细列表中核对具体任务记录。',
  '点击「导出」把统计明细导出为文件。',
  '点击「重置」清空条件。'
]));

c.push(H2('4.5 构件管理'));
c.push(purpose('管理可复用的开发构件包，记录构件名称、编码、类型、版本、上传人和状态，便于在流程中引用统一封装的逻辑。'));
c.push(entry('数据开发 → 构件管理（页面路径 /rescatalog/RescatalogTypeManagement/componentsManage）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「构件管理」页面。',
  '在搜索框输入构件名称或编码，点击查询。',
  '点击「添加」，填写构件信息并上传构件包，保存。',
  '在列表行内点击「编辑」修改构件信息。',
  '不再使用的构件，点击「删除」。',
  '点击「重置」清空搜索条件。'
]));
c.push(label('列表内容'));
c.push(P('构件名称、构件编码、构件类型、版本号、所属构件包、上传人、上传时间、状态、操作。'));

c.push(H2('4.6 数据开发任务'));
c.push(entry('数据开发 → 数据开发任务'));
c.push(note('菜单已注册，component_path 为 /rescatalog/RescatalogTypeManagement/dataCleaning，前端无对应页面。数据清洗与开发任务请通过「离线开发」编排实现。'));

c.push(H2('4.7 流程管理'));
c.push(H3('4.7.1 调度中心'));
c.push(purpose('统一查看和调度工作流实例，掌握每个作业流中各任务节点的执行情况。'));
c.push(H4('4.7.1.1 作业流调度'));
c.push(entry('数据开发 → 流程管理 → 调度中心 → 作业流调度（页面路径 /rescatalog/RescatalogTypeManagement/processManage/workflow）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「作业流调度」页面。',
  '按「按名称」「按日期」检索，或切换「运行中」「子流程」视图。',
  '查看任务列表的办理人、开始时间、结束时间、类型和备注。',
  '点击具体任务查看流转详情。'
]));
c.push(label('列表内容'));
c.push(P('ID、任务名称、办理人、开始时间、结束时间、类型、备注信息。'));
c.push(H4('4.7.1.2 流程运行监控（旧入口）'));
c.push(entry('数据开发 → 流程管理 → 调度中心 → 流程运行监控'));
c.push(note('该菜单的 component_path 为 /rescatalog/RescatalogTypeManagement/dispatchCenter/ProcessOperationMonitoring，前端未提供该文件。查看运行监控请使用「数据开发 → 流程运行监控」。'));
c.push(new Paragraph({ children: [new PageBreak()] }));

// ======================= 第五章 数据共享 =======================
c.push(H1('第五章  数据共享'));
c.push(P('数据共享负责把平台的数据以标准接口方式对外提供，并监控服务运行状态。'));

c.push(H2('5.1 数据 API 接口'));
c.push(purpose('管理对外发布的 REST 数据接口。可基于平台中的表配置接口名称、URL、请求参数和返回类型，发布后外部系统即可按地址调用；支持在线调试和下线管理。'));
c.push(entry('数据共享 → 数据 API 接口（页面路径 /rescatalog/RescatalogTypeManagement/apiInterfaceManage）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「数据 API 接口」页面。',
  '列表展示所有已配置接口及状态：10 未发布、20 已发布、30 已下线。',
  '点击「新增」，填写接口名称，选择「数据来源」表，配置「参数」和「返回值类型」。',
  '保存后在行内点击「发布」，接口状态变为已发布。',
  '点击「复制调用地址」，把接口 URL 提供给外部系统。',
  '接口调试：打开调试对话框，填入参数执行测试，查看返回数据。',
  '需要修改时点击「编辑」。',
  '需要停止对外提供服务时，点击「下线」，状态变为 30。',
  '不再使用时点击「删除」。'
]));
c.push(label('列表内容'));
c.push(P('接口名称、接口 URL、数据来源、表名称、表备注、参数、返回值类型、状态、操作。'));
c.push(note('注意：未发布或已下线的接口地址无法访问；复制地址时会给出提示但不阻止复制，请确认状态后再交付给外部系统。'));

c.push(H2('5.2 服务监控'));
c.push(purpose('监控数据服务的整体健康状况，包括调用趋势、接口响应耗时和各服务实例的资源占用，用于发现性能瓶颈和异常实例。'));
c.push(entry('数据共享 → 服务监控（页面路径 /rescatalog/ServiceMonitoring）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「服务监控」页面。',
  '在顶部选择「服务名称」「服务类型」「运行状态」「所属系统」，并选择时间范围（近 7 天 / 近 30 天）。',
  '点击「查询」加载监控数据。',
  '查看「服务调用趋势」判断流量变化。',
  '查看「接口响应耗时」定位慢接口。',
  '在「服务实例列表」中核对实例状态、CPU 使用率、内存使用率、最近上报时间和健康检查结果。',
  '点击「重置」清空筛选条件。'
]));

c.push(H2('5.3 系统信息管理'));
c.push(purpose('维护接入平台的业务系统信息（如 HIS、EMR、LIS、PACS），作为数据来源标识被采集任务和资料集引用。'));
c.push(entry('数据共享 → 系统信息管理（页面路径 /rescatalog/BusinessSystem）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「系统信息管理」页面。',
  '按名称等条件查询已有业务系统。',
  '点击「新增」，填写业务系统名称、业务系统编码、所属机构、系统描述。',
  '保存后在列表可见。',
  '行内点击「编辑」修改信息；点击「删除」移除业务系统。',
  '点击「重置」清空查询条件。'
]));
c.push(label('字段说明'));
c.push(TBL(['字段', '控件', '必填', '说明'], [
  ['业务系统名称', '文本框', '是', '如：医院 HIS 系统'],
  ['业务系统编码', '文本框', '是', '唯一标识，建议用英文缩写'],
  ['所属机构', '组织选择', '否', '关联组织架构'],
  ['系统描述', '多行文本', '否', '系统用途说明'],
], [1800, 1400, 900, 4926]));

c.push(H2('5.4 业务系统管理'));
c.push(H3('5.4.1 数据申请'));
c.push(purpose('查看各业务部门提交的数据资源申请单及审批进度，作为数据共享的申请入口和台账。'));
c.push(entry('数据共享 → 业务系统管理 → 数据申请（页面路径 /rescatalog/RescatalogTypeManagement/dataApply）'));
c.push(label('列表内容'));
c.push(P('申请单号、资源编码、数据资源名称、申请类型、申请人、所属部门、版本号、申请时间、审批状态、操作。'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「数据申请」页面。',
  '按申请单号、资源名称或审批状态筛选申请单。',
  '查看申请类型、申请人、所属部门和申请时间。',
  '点击行内「操作」查看申请详情或处理审批。'
]));
c.push(H3('5.4.2 系统账户管理'));
c.push(entry('数据共享 → 业务系统管理 → 系统账户管理'));
c.push(note('菜单已注册，component_path 为 /underdevelopment，前端页面尚未实现，当前无法从界面操作。'));

c.push(H2('5.5 服务管理'));
c.push(H3('5.5.1 API 管理'));
c.push(entry('数据共享 → 服务管理 → API管理'));
c.push(note('菜单已注册但未配置 component_path，前端无独立页面。API 的创建发布请使用「数据共享 → 数据 API 接口」。'));
c.push(H3('5.5.2 订阅管理'));
c.push(entry('数据共享 → 服务管理 → 订阅管理'));
c.push(note('菜单已注册，component_path 为 SubscribeMan，前端页面尚未实现。'));
c.push(H3('5.5.3 服务统计'));
c.push(entry('数据共享 → 服务管理 → 服务统计'));
c.push(note('菜单已注册，component_path 为 ServiceStatistics，前端页面尚未实现。服务调用统计可参考「数据共享 → 服务监控」。'));
c.push(new Paragraph({ children: [new PageBreak()] }));

// ======================= 第六章 数据分析 =======================
c.push(H1('第六章  数据分析'));
c.push(P('数据分析面向业务人员提供数据浏览、按需获取和检索能力，无需编写代码即可查看平台内的数据。'));

c.push(H2('6.1 SQL 查询'));
c.push(H3('6.1.1 数据浏览'));
c.push(purpose('按资料集浏览已入库的数据。左侧目录树选择资料集，右侧可自由添加查询条件，支持复制查询 URL 分享给他人，以及把结果下载为文件。'));
c.push(entry('数据分析 → SQL 查询 → 数据浏览（页面路径 /DIConfigManage/DataPreview）'));
c.push(label('界面说明'));
c.push(P('左侧为可折叠的资源目录树，支持搜索和懒加载；右侧为字段列表、查询条件区和结果表格。'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「数据浏览」页面。',
  '在左侧目录树中逐级展开，点击目标资料集。',
  '右侧加载该资料集的字段列表和样例数据。',
  '点击「添加条件」，选择字段和条件类型（文本 / 数字 / 日期），填写条件值。',
  '可重复添加多个条件，形成组合过滤。',
  '点击「查询」加载结果，点击「重置」恢复全量，点击「清空条件」清除已加条件。',
  '点击「复制URL」，把当前查询条件编码进地址，分享给其他用户直接打开。',
  '在结果表行内点击「下载」导出数据（仅文件类叶子节点提供下载）。'
]));
c.push(label('查询条件类型'));
c.push(TBL(['类型', '适用场景', '示例'], [
  ['文本', '姓名、编码、名称等字符字段', '姓名 等于 张三'],
  ['数字', '年龄、金额、数量', '年龄 大于 60'],
  ['日期', '入院时间、采集时间', '采集时间 介于 2026-01-01 至 2026-11-09'],
], [1400, 3600, 4026]));

c.push(H2('6.2 数据按需获取'));
c.push(H3('6.2.1 结构化数据'));
c.push(purpose('面向业务的结构化数据检索页面，可选择数据库实例和资料集，按字段条件查询并下载结果，也可直接编写 SQL 执行。'));
c.push(entry('数据分析 → 数据按需获取 → 结构化数据（页面路径 /rescatalog/DataQuery/structuredData）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「结构化数据」页面。',
  '在顶部选择「数据库实例」和「资料集」。',
  '系统带出资料集标识和可用字段列表。',
  '勾选字段并填写条件，或直接在 SQL 区域编写查询语句。',
  '点击「执行」运行查询。',
  '在下方结果列表查看数据，可点击「下载」导出。',
  '点击「复制URL」保存本次查询地址。'
]));
c.push(H3('6.2.2 非结构化数据'));
c.push(purpose('检索非结构化（文件类）资料集中的数据，支持按条件过滤并下载对应文件。'));
c.push(entry('数据分析 → 数据按需获取 → 非结构化数据（页面路径 /rescatalog/DataQuery/unstructuredData）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「非结构化数据」页面。',
  '选择资料集并设置查询条件。',
  '点击查询加载文件记录列表。',
  '在行内点击「下载」获取对应文件。'
]));

c.push(H2('6.3 数据可视化（首页）'));
c.push(purpose('系统首页仪表盘，汇总展示各业务系统的数据来源概览、数据与文件数量、文件大小以及最近采集时间，帮助管理者快速掌握平台数据资产状况。'));
c.push(entry('登录后默认进入，或点击菜单「首页」（页面路径 /rescatalog/homepage）'));
c.push(label('页面内容'));
c.push(P('统计卡片、资源卡片轮播、各业务系统数据来源列表（含数据量、文件数、文件大小、最近采集时间），每行提供「查看详情」入口。'));
c.push(label('操作步骤'));
c.push(...steps([
  '登录系统，默认进入首页。',
  '查看顶部统计卡片，了解数据资源总量与文件占用。',
  '浏览资源卡片轮播，查看重点资料集。',
  '在业务系统数据来源列表中，关注最近采集时间异常的系统。',
  '点击「查看详情」进入对应资料集页面进一步查看。'
]));

c.push(H2('6.4 多元数据检索'));
c.push(purpose('统一检索入口，可同时从关系库、Elasticsearch 和 Neo4j 中搜索数据，左侧展示命中结果列表，右侧展示选中数据详情，避免在多个系统中反复切换。'));
c.push(entry('数据分析 → 多元数据检索（页面路径 /DIConfigManage/MultivariateDataRetrieval）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「多元数据检索」页面。',
  '在左侧搜索框输入关键字，点击「搜索」。',
  '点击「高级筛选」，按数据类型、来源系统、更新时间等维度缩小范围。',
  '查看左侧结果列表的序号、数据类型、来源系统、更新时间。',
  '点击某条结果，右侧展示该数据的详细内容和预览图表。'
]));
c.push(label('列表内容'));
c.push(P('序号、数据类型、来源系统、更新时间、操作；右侧展示数据标题、详情和相关数据资源。'));
c.push(new Paragraph({ children: [new PageBreak()] }));

// ======================= 第七章 系统管理 =======================
c.push(H1('第七章  系统管理'));
c.push(P('系统管理提供基于角色的访问控制能力。权限模型为：用户 → 角色 → 菜单/按钮权限，用户最终权限等于其所有角色权限的并集，另可对单个人员做个性化授权。'));

c.push(H2('7.1 用户管理'));
c.push(H3('7.1.1 用户维护'));
c.push(purpose('维护系统登录账号，包括新增、修改、删除、启用禁用和批量导入。账号必须归属到一个组织，才能正确参与权限和项目管理。'));
c.push(entry('系统管理 → 用户管理 → 用户维护（页面路径 /sysman/UserManagement/UserManagement）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「用户维护」页面。',
  '按「姓名」「账号」「所属单位」查询用户。',
  '单个新增：点击「新增」，填写姓名、账号、所属单位（三项必填），按需填写电话、备注和初始密码，保存。',
  '批量新增：点击「一键导入」，下载模板，按模板填好用户信息后上传，点击「开始导入」。',
  '修改：在行内点击「修改」，更新信息后保存。',
  '删除：在行内点击「删除」，确认后移除账号。',
  '点击「重置」清空查询条件。'
]));
c.push(label('用户表单字段'));
c.push(TBL(['字段', '控件', '必填', '说明'], [
  ['姓名', '文本框', '是', '用户真实姓名'],
  ['账号', '文本框', '是', '登录账号，需唯一'],
  ['所属单位', '组织选择', '是', '关联组织架构'],
  ['电话', '文本框', '否', '联系方式'],
  ['备注', '多行文本', '否', '补充说明'],
  ['密码', '密码框', '否', '初始登录密码，建议首次登录后修改'],
], [1600, 1400, 900, 5126]));
c.push(note('提示：账号一旦被业务数据引用（如创建人、采集人），建议停用而不是删除，避免历史记录失去关联。'));

c.push(H3('7.1.2 用户入网'));
c.push(purpose('查看新用户入网情况，掌握账号开通与入网状态，作为用户准入管理的台账。'));
c.push(entry('系统管理 → 用户管理 → 用户入网（页面路径 /sysman/UserManagement/UserAccess）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「用户入网」页面。',
  '填写查询条件。',
  '点击「查询」加载入网记录。',
  '查看用户账号和入网状态。',
  '点击「重置」清空条件。'
]));

c.push(H2('7.2 角色管理'));
c.push(H3('7.2.1 角色维护'));
c.push(purpose('维护角色。角色是权限的载体，先建角色并分配菜单权限，再把角色授予用户，即可批量管理权限。'));
c.push(entry('系统管理 → 角色管理 → 角色维护（页面路径 /sysman/RoleManagement/RoleMaintenance）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「角色维护」页面。',
  '按角色名称查询。',
  '点击「新增」，填写角色名称、排序和备注，保存。',
  '在行内点击「修改」调整角色信息。',
  '需要删除时点击「删除」，确认后移除。',
  '角色建好后，进入「权限管理 → 角色权限」为该角色分配菜单权限。',
  '点击「重置」清空查询条件。'
]));
c.push(label('列表内容'));
c.push(P('角色 id、名称、排序、备注、操作。'));

c.push(H3('7.2.2 角色人员'));
c.push(purpose('查询每个角色下包含哪些用户，用于核对授权结果和人员归属。'));
c.push(entry('系统管理 → 角色管理 → 角色人员（页面路径 /sysman/RoleManagement/RolePersonnel）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「角色人员」页面。',
  '在角色区域按条件查询角色。',
  '选择角色后，在人员区域查询该角色下的人员。',
  '查看角色代码、角色名、用户账号、用户名称。',
  '点击「重置」清空条件。'
]));

c.push(H2('7.3 菜单管理'));
c.push(purpose('维护系统左侧导航菜单树，包括目录、菜单的层级、名称、图标、路由路径、显示与排序。新增功能页面后，必须在这里注册菜单并授权，用户才能看到入口。'));
c.push(entry('系统管理 → 菜单管理（页面路径 /sysman/MenuManagement）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「菜单管理」页面。',
  '在顶部输入「菜单名称」，点击「查询」定位菜单。',
  '点击「新增」，打开菜单弹窗。',
  '选择「父节点」，不选则为一级菜单。',
  '填写「模块 id」（菜单编码）和「名称」。',
  '选择「图标」，设置「是否显示」「是否外部链接」「排序」。',
  '填写「路由」和「路径」：路由为前端路由名，路径为组件路径，例如 /sysman/LogQuery。',
  '点击确定保存，刷新页面后左侧导航出现新菜单。',
  '修改菜单：行内点击「修改」，调整后保存。',
  '删除菜单：行内点击「删除」；若存在子菜单，需先删除子菜单。'
]));
c.push(label('菜单表单字段'));
c.push(TBL(['字段', '控件', '必填', '说明'], [
  ['父节点', '树选择', '否', '不选则为一级菜单'],
  ['模块 id', '文本框', '是', '菜单唯一编码'],
  ['名称', '文本框', '是', '导航上显示的文字'],
  ['图标', '图标选择', '否', 'Element Plus 图标'],
  ['是否显示', '单选', '是', '隐藏后不在导航显示，但可直接访问'],
  ['是否外部链接', '单选', '是', '选择是则点击后跳转外部地址'],
  ['排序', '数字框', '否', '同级菜单的显示顺序'],
  ['路由', '文本框', '是', '前端路由名称'],
  ['路径', '文本框', '否', '组件路径，如 /sysman/LogQuery'],
], [1600, 1300, 900, 5226]));
c.push(note('注意：菜单注册完成后还需到「权限管理」把菜单授权给角色或人员，否则用户登录后仍看不到该菜单。'));

c.push(H2('7.4 组织管理'));
c.push(purpose('维护企业组织架构树，支持多级部门。用户和资料集可归属到组织，实现按单位的数据隔离和统计。支持 Excel 一键导入整棵组织树。'));
c.push(entry('系统管理 → 组织管理（页面路径 /sysman/OrganizationManagement/index）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「组织管理」页面。',
  '按条件查询已有组织。',
  '点击「新增」，选择上级组织，填写组织名称和编码，保存。',
  '批量维护：点击「一键导入」，下载模板，填写后上传，点击「开始导入」。',
  '修改：行内点击「修改」。',
  '删除：行内点击「删除」，确认后移除；存在下级或人员时需先处理。',
  '点击「重置」清空查询条件。'
]));

c.push(H2('7.5 权限管理'));
c.push(P('权限管理分为四个入口：人员权限、角色权限、人员项目权限、角色项目权限。前三者控制菜单与功能，项目权限控制离线开发中可访问的项目。'));
c.push(H3('7.5.1 人员权限'));
c.push(purpose('为单个用户直接授予菜单和功能权限，适用于临时授权或个别用户的特殊权限。'));
c.push(entry('系统管理 → 权限管理 → 人员权限（页面路径 /sysman/PermissionManagement/PersonnelPermissions）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「人员权限」页面。',
  '在人员列表中按姓名、账号、所属单位查询，选中目标用户。',
  '在权限树中勾选该用户可访问的菜单和按钮（勾选父级会自动包含下级）。',
  '点击「保存」提交。',
  '点击「重置」可清空当前选择后重新配置。'
]));
c.push(H3('7.5.2 角色权限'));
c.push(purpose('为角色批量授予菜单和功能权限，角色下所有用户自动继承，是权限管理的主要方式。'));
c.push(entry('系统管理 → 权限管理 → 角色权限（页面路径 /sysman/PermissionManagement/RolePermissions）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「角色权限」页面。',
  '在角色列表中查询并选中目标角色。',
  '在权限树中勾选该角色可访问的菜单与按钮。',
  '点击「保存」提交，该角色下所有用户重新登录后生效。',
  '点击「重置」清空当前选择。'
]));
c.push(label('列表内容'));
c.push(P('角色 id、名称、排序、备注。'));
c.push(H3('7.5.3 人员项目权限'));
c.push(purpose('为单个用户分配可访问的离线开发项目，控制其在「离线开发」中能看到和操作哪些项目。'));
c.push(entry('系统管理 → 权限管理 → 人员项目权限（页面路径 /sysman/PermissionManagement/PersonnelProjectPermissions）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「人员项目权限」页面。',
  '在人员列表中查询并选中用户。',
  '在项目列表中勾选该用户可访问的项目。',
  '点击「保存」提交。'
]));
c.push(label('列表内容'));
c.push(P('人员区：姓名、账号、所属单位；项目区：项目编码、项目名称、负责人、描述。'));
c.push(H3('7.5.4 角色项目权限'));
c.push(purpose('为角色批量分配可访问的离线开发项目，适用于按项目组统一授权。'));
c.push(entry('系统管理 → 权限管理 → 角色项目权限（页面路径 /sysman/PermissionManagement/RoleProjectPermissions）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「角色项目权限」页面。',
  '在角色列表中查询并选中角色。',
  '在项目列表中勾选该角色可访问的项目。',
  '点击「保存」提交。'
]));
c.push(label('列表内容'));
c.push(P('角色区：角色编码、名称、排序、备注；项目区：项目编码、项目名称、负责人、描述。'));

c.push(H2('7.6 日志管理'));
c.push(purpose('查询系统登录日志和数据操作日志，用于安全审计和问题追查。日志记录操作人、账号、IP、操作内容和时间。'));
c.push(entry('系统管理 → 日志管理（页面路径 /sysman/LogQuery）'));
c.push(label('操作步骤'));
c.push(...steps([
  '进入「日志管理」页面。',
  '选择「日志分类」和「单位」，按需填写其他查询条件。',
  '点击「查询」加载日志列表。',
  '查看日志分类、单位、IP、内容、操作人、账号、操作时间。',
  '点击「重置」清空条件。'
]));
c.push(label('列表内容'));
c.push(P('日志分类、单位、IP、内容、操作人、账号、操作时间。'));
// ======================= 生成目录（含真实页码 + 点击跳转） =======================
const norm = (s) => s.replace(/\s+/g, '');
let pageMap = {};
const pageMapFile = '/Users/wangwei/IdeaProjects/HKBDST2026/scripts/toc-pages.json';
if (fs.existsSync(pageMapFile)) {
  pageMap = JSON.parse(fs.readFileSync(pageMapFile, 'utf8'));
}

const tocParas = [];
tocParas.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { before: 120, after: 260 },
  children: [new TextRun({ text: '目　录', bold: true, size: 28, font: CJK, color: '1F4E79' })] }));

for (const e of tocEntries) {
  const page = pageMap[norm(e.title)];
  tocParas.push(new Paragraph({
    style: 'TOC' + e.level,
    children: [
      new InternalHyperlink({
        anchor: e.anchor,
        children: [new TextRun({ text: e.title, font: CJK })]
      }),
      new TextRun({ children: [new Tab()], font: CJK }),
      new TextRun({ text: page === undefined ? '' : String(page), font: CJK })
    ]
  }));
}
tocParas.push(new Paragraph({ children: [new PageBreak()] }));

// ======================= 生成 =======================
const doc = new Document({
  styles: { default: { document: { run: { font: CJK, size: 21 } } },
    paragraphStyles: [styleH1, styleH2, styleH3, styleH4, styleTOC1, styleTOC2, styleTOC3] },
  numbering: {
    config: [
      { reference: 'steps', levels: [{ level: 0, format: LevelFormat.DECIMAL, text: '%1.', alignment: AlignmentType.LEFT,
          style: { paragraph: { indent: { left: 500, hanging: 300 } } } }] },
      { reference: 'bullets', levels: [{ level: 0, format: LevelFormat.BULLET, text: '\u2022', alignment: AlignmentType.LEFT,
          style: { paragraph: { indent: { left: 500, hanging: 300 } } } }] }
    ]
  },
  sections: [{
    properties: { page: { size: { width: PAGE_W, height: PAGE_H }, margin: { top: MARGIN, right: MARGIN, bottom: MARGIN, left: MARGIN } } },
    footers: { default: new Footer({ children: [new Paragraph({ alignment: AlignmentType.CENTER,
      children: [R('第 ', { size: 18 }), new TextRun({ children: [PageNumber.CURRENT], font: CJK, size: 18 }), R(' 页', { size: 18 })] })] }) },
    children: [...front, ...tocParas, ...c]
  }]
});

Packer.toBuffer(doc).then(buf => {
  const out = '/Users/wangwei/IdeaProjects/HKBDST2026/项目功能操作手册.docx';
  fs.writeFileSync(out, buf);
  console.log('OK', out, buf.length);
});
