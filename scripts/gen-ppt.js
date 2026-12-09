/**
 * 座舱数据采集能力现状分析 PPT
 */
const pptxgen = require('pptxgenjs');

const pptx = new pptxgen();
pptx.layout = 'LAYOUT_WIDE';           // 13.333 x 7.5 in
pptx.author = 'HKBDST2026';
pptx.title = '座舱数据采集能力现状分析';

const SLIDE_W = 13.333, SLIDE_H = 7.5;
const M = 0.62;
const CONTENT_W = SLIDE_W - M * 2;

const INK = '1F2937';
const INK2 = '374151';
const MUTED = '6B7280';
const SOFT = 'F3F4F6';
const LINE = 'D1D5DB';
const ACCENT = '0E7490';
const PAPER = 'FFFFFF';

const GREEN = '15803D', GREEN_BG = 'DCFCE7';
const AMBER = 'B45309', AMBER_BG = 'FEF3C7';
const RED = 'B91C1C', RED_BG = 'FEE2E2';

const TITLE_FONT = 'Songti SC';
const BODY_FONT = 'PingFang SC';

function base(slide, dark) {
  slide.background = { color: dark ? INK : PAPER };
  return slide;
}

function header(slide, kicker, title, dark) {
  slide.addText(kicker, {
    x: M, y: 0.42, w: CONTENT_W, h: 0.28,
    fontSize: 11, fontFace: BODY_FONT, color: dark ? '9CA3AF' : ACCENT,
    bold: true, charSpacing: 1, margin: 0
  });
  slide.addText(title, {
    x: M, y: 0.72, w: CONTENT_W, h: 0.62,
    fontSize: 28, fontFace: TITLE_FONT, bold: true,
    color: dark ? PAPER : INK, charSpacing: 1, margin: 0
  });
}

function footer(slide, n, dark) {
  slide.addText('HKBDST2026 · 座舱数据采集需求对照', {
    x: M, y: SLIDE_H - 0.5, w: 7, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', margin: 0
  });
  slide.addText(String(n).padStart(2, '0'), {
    x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.5, w: 0.6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF',
    align: 'right', margin: 0
  });
}

function statusChip(slide, x, y, w, text, kind) {
  const map = {
    done: { bg: GREEN_BG, fg: GREEN, label: text },
    part: { bg: AMBER_BG, fg: AMBER, label: text },
    none: { bg: RED_BG, fg: RED, label: text }
  };
  const c = map[kind];
  slide.addShape(pptx.ShapeType.roundRect, {
    x, y, w, h: 0.3, fill: { color: c.bg }, line: { color: c.bg }, rectRadius: 0.06
  });
  slide.addText(c.label, {
    x, y, w, h: 0.3, fontSize: 10, fontFace: BODY_FONT, bold: true,
    color: c.fg, align: 'center', valign: 'middle', margin: 0
  });
}

/* ============ 1 封面 ============ */
{
  const s = base(pptx.addSlide(), true);

  // 右侧信号柱装饰
  const bars = [1.5, 2.6, 1.9, 3.3, 2.2, 3.9, 2.8, 1.6];
  bars.forEach((h, i) => {
    s.addShape(pptx.ShapeType.rect, {
      x: 9.55 + i * 0.42, y: 5.1 - h, w: 0.16, h: h,
      fill: { color: ACCENT, transparency: 45 }, line: { color: ACCENT, transparency: 100 }
    });
  });
  s.addShape(pptx.ShapeType.rect, {
    x: 9.4, y: 5.12, w: 3.35, h: 0.02, fill: { color: '4B5563' }, line: { color: '4B5563' }
  });

  s.addText('需求对照分析 · 2026', {
    x: M, y: 1.75, w: 8, h: 0.3,
    fontSize: 12, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0
  });
  s.addText('座舱数据采集能力现状', {
    x: M, y: 2.15, w: 9, h: 1.0,
    fontSize: 44, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2.5, margin: 0
  });
  s.addText('技术方案 7.2.3 与实际代码实现的逐项核对', {
    x: M, y: 3.2, w: 9, h: 0.45,
    fontSize: 18, fontFace: TITLE_FONT, color: 'D1D5DB', charSpacing: 1, margin: 0
  });

  const stats = [
    ['12', '功能要求'],
    ['0', '完全实现'],
    ['8', '部分实现'],
    ['4', '未实现']
  ];
  stats.forEach(([v, label], i) => {
    s.addText(v, {
      x: M + i * 2.1, y: 4.55, w: 1.6, h: 0.6,
      fontSize: 30, fontFace: TITLE_FONT, bold: true,
      color: i === 1 ? 'FCA5A5' : (i >= 2 && i <= 3 ? 'FCD34D' : PAPER), margin: 0
    });
    s.addText(label, {
      x: M + i * 2.1, y: 5.15, w: 1.8, h: 0.3,
      fontSize: 11, fontFace: BODY_FONT, color: '9CA3AF', margin: 0
    });
  });

  s.addText('重点：数据采集采用 UDP 协议，代码库中 UDP 相关实现为 0', {
    x: M, y: 6.25, w: 9.6, h: 0.35,
    fontSize: 12, fontFace: BODY_FONT, color: 'FCA5A5', margin: 0
  });
}

/* ============ 2 结论速览 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'EXECUTIVE SUMMARY', '结论：平台底座可用，实时采集链路缺失');

  const cards = [
    ['12', '方案功能项', INK],
    ['0', '完全实现', RED],
    ['8', '部分实现', AMBER],
    ['4', '未实现', RED]
  ];
  cards.forEach(([v, label, color], i) => {
    const x = M + i * 3.05;
    s.addShape(pptx.ShapeType.roundRect, {
      x, y: 1.62, w: 2.85, h: 1.25, fill: { color: SOFT }, line: { color: LINE }, rectRadius: 0.08
    });
    s.addText(v, {
      x: x + 0.22, y: 1.74, w: 1.2, h: 0.62,
      fontSize: 34, fontFace: TITLE_FONT, bold: true, color, margin: 0
    });
    s.addText(label, {
      x: x + 0.24, y: 2.38, w: 2.4, h: 0.3,
      fontSize: 12, fontFace: BODY_FONT, color: MUTED, margin: 0
    });
  });

  // 实现度条形
  s.addText('各项实现度评估', {
    x: M, y: 3.15, w: 6, h: 0.3,
    fontSize: 13, fontFace: BODY_FONT, bold: true, color: INK2, margin: 0
  });

  const rows = [
    ['多源接入（航电/行为/生理）', 30, AMBER],
    ['跨平台实时读取与分类', 0, RED],
    ['结构化与报文解析', 20, AMBER],
    ['语音视频解析', 0, RED],
    ['文档解析与 OCR', 0, RED],
    ['全量/增量/实时采集', 40, AMBER],
    ['数据标识与场次信息', 25, AMBER],
    ['接口通道元数据', 30, AMBER],
    ['多源采集方案管理', 25, AMBER],
    ['采集进度控制与标记', 30, AMBER],
    ['监控指标与实时曲线', 30, AMBER],
    ['异常预警与断点续采', 0, RED]
  ];
  const barX = M + 4.05, barW = 7.4, rowH = 0.265;
  rows.forEach(([label, val, color], i) => {
    const y = 3.52 + i * rowH;
    s.addText(label, {
      x: M, y: y - 0.075, w: 3.9, h: 0.24,
      fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0
    });
    s.addShape(pptx.ShapeType.rect, {
      x: barX, y, w: barW, h: 0.115, fill: { color: 'E5E7EB' }, line: { color: 'E5E7EB' }
    });
    if (val > 0) {
      s.addShape(pptx.ShapeType.rect, {
        x: barX, y, w: barW * val / 100, h: 0.115, fill: { color }, line: { color }
      });
    }
    s.addText(val + '%', {
      x: barX + barW + 0.12, y: y - 0.08, w: 0.6, h: 0.24,
      fontSize: 9, fontFace: BODY_FONT, color: MUTED, margin: 0
    });
  });

  footer(s, 2, false);
}

/* ============ 3 范式差异 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'ROOT CAUSE', '根本差异：批处理 vs 流采集');

  const colW = 5.55;
  const cols = [
    {
      x: M, title: '现有：拉取式批处理', tag: '平台已具备', color: ACCENT,
      items: ['定时或手动触发任务', 'JDBC 游标 / 增量字段水位', '按表整批读取后写入', '文件目录扫描与上传', '任务级进度条']
    },
    {
      x: M + colW + 0.98, title: '要求：推送式流采集', tag: '座舱场景', color: RED,
      items: ['常驻监听 UDP 单播 / 组播', '按 ICD 帧结构定界与校验', '序号连续性检查、丢帧统计', '微秒级时标回填', '环形缓冲 + 位点续采']
    }
  ];

  cols.forEach(c => {
    s.addShape(pptx.ShapeType.roundRect, {
      x: c.x, y: 1.62, w: colW, h: 3.75,
      fill: { color: SOFT }, line: { color: LINE }, rectRadius: 0.08
    });
    s.addShape(pptx.ShapeType.rect, {
      x: c.x, y: 1.62, w: 0.09, h: 3.75, fill: { color: c.color }, line: { color: c.color }
    });
    s.addText(c.title, {
      x: c.x + 0.3, y: 1.82, w: colW - 0.5, h: 0.42,
      fontSize: 18, fontFace: TITLE_FONT, bold: true, color: INK, charSpacing: 1, margin: 0
    });
    s.addText(c.tag, {
      x: c.x + 0.3, y: 2.24, w: colW - 0.5, h: 0.28,
      fontSize: 10, fontFace: BODY_FONT, color: c.color, bold: true, margin: 0
    });
    c.items.forEach((t, i) => {
      s.addShape(pptx.ShapeType.ellipse, {
        x: c.x + 0.33, y: 2.72 + i * 0.5 + 0.07, w: 0.08, h: 0.08,
        fill: { color: c.color }, line: { color: c.color }
      });
      s.addText(t, {
        x: c.x + 0.55, y: 2.66 + i * 0.5, w: colW - 0.85, h: 0.3,
        fontSize: 12, fontFace: BODY_FONT, color: INK2, margin: 0
      });
    });
  });

  s.addShape(pptx.ShapeType.rightArrow, {
    x: M + colW + 0.18, y: 3.25, w: 0.62, h: 0.42,
    fill: { color: '9CA3AF' }, line: { color: '9CA3AF' }
  });

  s.addShape(pptx.ShapeType.roundRect, {
    x: M, y: 5.6, w: CONTENT_W, h: 0.95,
    fill: { color: 'FFFBEB' }, line: { color: 'FDE68A' }, rectRadius: 0.06
  });
  s.addText('结论：两者是不同范式，无法通过新增配置项补齐，必须新建 UDP 采集网关', {
    x: M + 0.3, y: 5.78, w: CONTENT_W - 0.6, h: 0.3,
    fontSize: 14, fontFace: BODY_FONT, bold: true, color: AMBER, margin: 0
  });
  s.addText('现有采集以“按表整批拉取”为假设，座舱以“数据到达即处理”为假设，二者的触发方式、时标口径与可靠性机制均不同。', {
    x: M + 0.3, y: 6.1, w: CONTENT_W - 0.6, h: 0.3,
    fontSize: 10.5, fontFace: BODY_FONT, color: INK2, margin: 0
  });

  footer(s, 3, false);
}

/* ============ 4-5 需求对照 ============ */
function comparisonSlide(pageNo, rows, partLabel) {
  const s = base(pptx.addSlide(), false);
  header(s, 'REQUIREMENT GAP', '需求对照：' + partLabel);

  const headerRow = [
    { text: '#', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '需求要点', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '项目现状', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '判定', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } }
  ];

  const body = rows.map(([no, req, cur, kind]) => {
    const chip = kind === 'done'
      ? { text: '已实现', options: { color: GREEN, fill: { color: GREEN_BG }, bold: true, align: 'center' } }
      : kind === 'part'
        ? { text: '部分', options: { color: AMBER, fill: { color: AMBER_BG }, bold: true, align: 'center' } }
        : { text: '未实现', options: { color: RED, fill: { color: RED_BG }, bold: true, align: 'center' } };
    return [
      { text: no, options: { bold: true, color: ACCENT, align: 'center' } },
      { text: req, options: { color: INK } },
      { text: cur, options: { color: INK2 } },
      chip
    ];
  });

  s.addTable([headerRow, ...body], {
    x: M, y: 1.62, w: CONTENT_W,
    colW: [0.55, 4.35, 5.9, 1.29],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 10.5, valign: 'middle',
    rowH: 0.72, autoPage: false,
    margin: 0.08
  });

  footer(s, pageNo, false);
}

comparisonSlide(4, [
  ['a', '多源接入：航电（飞控/传感器/武器/电抗）、仿真场景、行为（杆/油门/音视频）、生理（9 类）、领域知识', '支持数据库、文件（FastDFS/MinIO/HTTP/FTP）、Excel/CSV、外部 API 推送；无航电与生理专用适配器', 'part'],
  ['b', '跨平台实时读取与分类：DDS/UDP 组播、1553B、RTSP 多路并发，按设备号区分', '无实时监听、无协议适配、无多飞行员分类', 'none'],
  ['c', '结构化与报文解析：CSV/Excel/JSON/ACMI/txt/自定义二进制（0xEB90 帧、位域换算）', '仅 Excel/CSV 导入（POI）；无 JSON/ACMI/txt，无报文模板引擎', 'part'],
  ['d', '语音视频解析：WAV/MP3/MP4/AVI 解码、切片、端点检测、MFCC 特征', '前端有播放器组件，后端无 FFmpeg 解码与特征提取', 'none'],
  ['e', '文档处理与 OCR：PDF/DOCX 解析，纸质扫描件文字识别', '无 PDFBox/iText/Tesseract 依赖，仅 POI 处理 Excel', 'none'],
  ['f', '全量 / 增量 / 实时采集，支持数据库、API、消息队列', '数据库全量+增量水位、文件 mtime 增量；无实时订阅、无 MQ、无 API 分页拉取', 'part']
], '（一）a — f');

comparisonSlide(5, [
  ['g', '数据标识定义与管理；场次信息（领域/日期/时段/人员/设备/任务/科目/轮次/条件/备注）；复制历史场次', '有资料集、元数据、数据元、业务系统管理；无“数据标识”概念，无场次模型', 'part'],
  ['h', '数据接口元数据：通道名称、数据类型、数据范围、采样频率、物理单位', '有连接信息与字段元数据（名称/类型/长度）；缺采样率、物理单位、量程、协议类型', 'part'],
  ['i', '多源采集方案：接入模式/采集方式/接口配置、方案模板、冲突检查、冻结下发', '仅单任务配置（源库→资料集、全量/增量、Cron）；无方案编排与下发', 'part'],
  ['j', '采集进度控制：一键开始/暂停/继续/结束；鼠标点击、键盘按键事件标记', '可手动触发、WebSocket 推送进度；无会话控制与事件标记', 'part'],
  ['k', '监控指标设置：链路/节点/数据层指标、阈值、滑动窗口；参数曲线实时预览', '有任务状态、采集记录、服务监控；无指标配置、阈值与实时曲线', 'part'],
  ['l', '异常预警与断点续采：心跳+数据面判据、三级告警、环形缓冲、补传去重、完整性结论', '仅有失败状态与错误日志；无心跳检测、告警分级、位点与续采', 'none']
], '（二）g — l');

/* ============ 6 性能指标 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PERFORMANCE', '性能指标：8 项要求，暂无一项完全达标');

  const head = [
    { text: '类别', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '指标', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '要求', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '项目现状', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '判定', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } }
  ];

  const rows = [
    ['采集', '实时采集延迟', '＜ 1s', '无实时采集链路，无端到端时延打点', 'none', '未实现'],
    ['采集', '功能菜单深度', '≤ 3 层', '实测 4 层：数据集成→采集任务→采集配置管理→半结构化配置', 'none', '不满足'],
    ['治理', '内置清洗规则', '≥ 7 种', '仅质量校验（唯一性、枚举等），无插补/滤波/时标同步/去重/规范化算子', 'none', '不满足'],
    ['治理', '内置转换规则', '≥ 5 种', '无格式/编码/类型/单位/坐标转换算子', 'none', '不满足'],
    ['安全', '并发访问人数', '≥ 20 人', '单体服务，Tomcat 默认线程池理论可支撑，无压测数据', 'part', '待验证'],
    ['安全', '断电重启恢复', '≤ 15 min', '无容器自启与检查点，冷启动约 1 分钟，未做断电演练', 'part', '部分具备'],
    ['安全', '系统故障次数', '＜ 1 次 / 1000h', '单实例部署，无冗余与自动拉起', 'none', '不满足'],
    ['安全', '自动备份时长', '≥ 3 小时', '无备份模块', 'none', '未实现']
  ];

  const body = rows.map(([cat, name, req, cur, kind, label]) => {
    const chip = kind === 'part'
      ? { text: label, options: { color: AMBER, fill: { color: AMBER_BG }, bold: true, align: 'center' } }
      : { text: label, options: { color: RED, fill: { color: RED_BG }, bold: true, align: 'center' } };
    return [
      { text: cat, options: { color: MUTED, align: 'center' } },
      { text: name, options: { color: INK, bold: true } },
      { text: req, options: { color: INK2, align: 'center' } },
      { text: cur, options: { color: INK2 } },
      chip
    ];
  });

  s.addTable([head, ...body], {
    x: M, y: 1.54, w: CONTENT_W,
    colW: [0.95, 2.05, 1.75, 5.6, 1.75],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 9.5, valign: 'middle',
    rowH: 0.5, autoPage: false, margin: 0.06
  });

  s.addShape(pptx.ShapeType.roundRect, {
    x: M, y: 6.2, w: CONTENT_W, h: 0.58,
    fill: { color: 'FFFBEB' }, line: { color: 'FDE68A' }, rectRadius: 0.05
  });
  s.addText('关键仍是实时链路：延迟与故障率依赖 UDP 网关与位点机制；菜单深度、规则数量、备份属可快速整改项。', {
    x: M + 0.22, y: 6.34, w: CONTENT_W - 0.44, h: 0.3,
    fontSize: 10, fontFace: BODY_FONT, color: AMBER, margin: 0
  });

  footer(s, 6, false);
}

/* ============ 7 已具备能力 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'REUSABLE ASSETS', '可直接复用的六项底座能力');

  const items = [
    ['结构化采集主流程', '全量清表 / 增量水位推进，异步执行与失败回滚', 'DatabaseStructuredGatherDataComponent'],
    ['多库增量方言', 'MySQL / Oracle / 达梦 / PostgreSQL / 人大金仓', 'IncrementalDialectFactory'],
    ['文件采集', 'FastDFS / MinIO / HTTP / FTP，按 mtime 增量', 'UnstructuredGatherDataComponent'],
    ['进度实时推送', 'WebSocket 推送文件与数据传输进度', 'FileTransferWebSocketHandler'],
    ['Excel / CSV 解析', '工作表识别、表头定位、字段映射、失败明细', 'ExcelImportParseComponent'],
    ['调度与元数据', 'Cron 调度、资料集、元数据库、Sa-Token 权限', 'QuickGatherScheduler']
  ];

  items.forEach(([title, desc, file], i) => {
    const col = i % 3, row = Math.floor(i / 3);
    const x = M + col * 4.05, y = 1.7 + row * 2.45;
    s.addShape(pptx.ShapeType.roundRect, {
      x, y, w: 3.85, h: 2.2, fill: { color: SOFT }, line: { color: LINE }, rectRadius: 0.08
    });
    s.addShape(pptx.ShapeType.rect, {
      x, y, w: 3.85, h: 0.07, fill: { color: ACCENT }, line: { color: ACCENT }
    });
    s.addText(title, {
      x: x + 0.25, y: y + 0.28, w: 3.35, h: 0.35,
      fontSize: 15, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0
    });
    s.addText(desc, {
      x: x + 0.25, y: y + 0.72, w: 3.35, h: 0.72,
      fontSize: 11, fontFace: BODY_FONT, color: INK2, margin: 0
    });
    s.addText(file, {
      x: x + 0.25, y: y + 1.6, w: 3.35, h: 0.3,
      fontSize: 8.5, fontFace: BODY_FONT, color: MUTED, margin: 0
    });
  });

  s.addText('注意：方案称 MySQL 增量使用 binlog，实际代码仅为流式游标 + 增量字段水位，未接入 binlog。', {
    x: M, y: 6.55, w: CONTENT_W, h: 0.3,
    fontSize: 10, fontFace: BODY_FONT, color: AMBER, margin: 0
  });

  footer(s, 7, false);
}

/* ============ 8 未实现明细 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'HARD GAPS', '四项完全缺失的能力');

  const items = [
    ['b', '跨平台实时读取与分类', '无 UDP / DDS / 1553B / RTSP 监听；无按设备号的通道分类', '所有实时数据无法入平台'],
    ['d', '语音视频解析', '无 FFmpeg 依赖，不做切片、端点检测、MFCC', '座舱音视频只能存文件，无法用于识别'],
    ['e', '文档解析与 OCR', '无 PDFBox / Tesseract，DOCX 仅能人工阅读', '航空手册、书籍无法转结构化知识'],
    ['l', '异常预警与断点续采', '无心跳判据、无告警分级、无位点与环形缓冲', '中断即丢数，无法证明数据完整']
  ];

  items.forEach(([no, title, gap, impact], i) => {
    const y = 1.68 + i * 1.28;
    s.addShape(pptx.ShapeType.roundRect, {
      x: M, y, w: CONTENT_W, h: 1.1, fill: { color: 'FEF2F2' }, line: { color: 'FECACA' }, rectRadius: 0.06
    });
    s.addText(no, {
      x: M + 0.22, y: y + 0.2, w: 0.5, h: 0.5,
      fontSize: 22, fontFace: TITLE_FONT, bold: true, color: RED, margin: 0
    });
    s.addText(title, {
      x: M + 0.82, y: y + 0.16, w: 3.4, h: 0.34,
      fontSize: 14, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0
    });
    s.addText(gap, {
      x: M + 0.82, y: y + 0.56, w: 6.3, h: 0.34,
      fontSize: 10.5, fontFace: BODY_FONT, color: INK2, margin: 0
    });
    s.addText('影响', {
      x: M + 7.6, y: y + 0.2, w: 0.6, h: 0.25,
      fontSize: 9, fontFace: BODY_FONT, color: MUTED, margin: 0
    });
    s.addText(impact, {
      x: M + 7.6, y: y + 0.5, w: 3.9, h: 0.4,
      fontSize: 11, fontFace: BODY_FONT, bold: true, color: RED, margin: 0
    });
  });

  footer(s, 8, false);
}

/* ============ 9 UDP 缺口 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CRITICAL GAP', 'UDP 采集链路：从 0 到 1');

  // 现有
  s.addText('现有采集链路', {
    x: M, y: 1.62, w: 5, h: 0.3,
    fontSize: 12, fontFace: BODY_FONT, bold: true, color: MUTED, margin: 0
  });
  const left = ['Cron / 手动触发', 'JDBC 游标拉取', '整批写入目标表'];
  left.forEach((t, i) => {
    const y = 2.05 + i * 0.78;
    s.addShape(pptx.ShapeType.roundRect, {
      x: M, y, w: 3.5, h: 0.6, fill: { color: SOFT }, line: { color: LINE }, rectRadius: 0.05
    });
    s.addText(t, {
      x: M + 0.15, y: y + 0.15, w: 3.2, h: 0.3,
      fontSize: 11, fontFace: BODY_FONT, color: INK2, margin: 0
    });
    if (i < 2) {
      s.addShape(pptx.ShapeType.downArrow, {
        x: M + 1.6, y: y + 0.62, w: 0.28, h: 0.14,
        fill: { color: '9CA3AF' }, line: { color: '9CA3AF' }
      });
    }
  });

  // 中线
  s.addShape(pptx.ShapeType.rect, {
    x: 6.55, y: 1.7, w: 0.02, h: 4.2, fill: { color: LINE }, line: { color: LINE }
  });
  s.addText('UDP', {
    x: 6.05, y: 3.62, w: 1.0, h: 0.36,
    fontSize: 13, fontFace: TITLE_FONT, bold: true, color: RED, align: 'center', margin: 0
  });
  s.addText('0 行代码', {
    x: 5.95, y: 3.98, w: 1.2, h: 0.28,
    fontSize: 9, fontFace: BODY_FONT, color: RED, align: 'center', margin: 0
  });

  // 要求
  s.addText('方案要求的采集链路', {
    x: 7.05, y: 1.62, w: 5.5, h: 0.3,
    fontSize: 12, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0
  });
  const right = ['UDP 单播 / 组播监听', '帧定界（0xEB90）+ 校验', '序号连续性与丢帧统计', '物理量换算 + μs 时标'];
  right.forEach((t, i) => {
    const y = 2.05 + i * 0.66;
    s.addShape(pptx.ShapeType.roundRect, {
      x: 7.05, y, w: 5.4, h: 0.52, fill: { color: 'ECFEFF' }, line: { color: 'A5F3FC' }, rectRadius: 0.05
    });
    s.addText(t, {
      x: 7.2, y: y + 0.12, w: 5.1, h: 0.3,
      fontSize: 11, fontFace: BODY_FONT, color: INK2, margin: 0
    });
  });

  s.addShape(pptx.ShapeType.roundRect, {
    x: M, y: 5.95, w: CONTENT_W, h: 0.72,
    fill: { color: INK }, line: { color: INK }, rectRadius: 0.05
  });
  s.addText('全仓检索 DatagramSocket / MulticastSocket / DatagramPacket：0 命中；pom.xml 无任何 UDP、FFmpeg、OCR、MQ 依赖', {
    x: M + 0.25, y: 6.14, w: CONTENT_W - 0.5, h: 0.35,
    fontSize: 11, fontFace: BODY_FONT, color: PAPER, margin: 0
  });

  footer(s, 9, false);
}

/* ============ 10 补齐方案 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'TARGET DESIGN', '补齐方案：UDP 采集网关最小闭环');

  const boxes = [
    ['UDP 接入', '单播/组播绑定\n线程组 + 有界队列'],
    ['帧解析', '同步字/帧长/帧计数\n位域模板换算'],
    ['通道与场次', '通道元数据\n场次信息'],
    ['位点与缓冲', 'last_seq / last_ts\n环形缓冲补传'],
    ['指标与告警', '链路/节点/数据层\n三级告警'],
    ['平台存储', '资料集 + 对象存储\n对外 API']
  ];

  const bw = 1.86, gap = 0.19;
  boxes.forEach(([title, desc], i) => {
    const x = M + i * (bw + gap);
    s.addShape(pptx.ShapeType.roundRect, {
      x, y: 1.75, w: bw, h: 1.55,
      fill: { color: i === 5 ? INK : SOFT }, line: { color: i === 5 ? INK : LINE }, rectRadius: 0.07
    });
    s.addText(title, {
      x: x + 0.12, y: 1.88, w: bw - 0.24, h: 0.3,
      fontSize: 12.5, fontFace: TITLE_FONT, bold: true,
      color: i === 5 ? PAPER : INK, align: 'center', margin: 0
    });
    s.addText(desc, {
      x: x + 0.1, y: 2.28, w: bw - 0.2, h: 0.85,
      fontSize: 9, fontFace: BODY_FONT, color: i === 5 ? 'D1D5DB' : MUTED,
      align: 'center', margin: 0
    });
    if (i < 5) {
      s.addShape(pptx.ShapeType.rightArrow, {
        x: x + bw + 0.02, y: 2.43, w: gap - 0.04, h: 0.2,
        fill: { color: '9CA3AF' }, line: { color: '9CA3AF' }
      });
    }
  });

  s.addText('可直接复用的平台能力', {
    x: M, y: 3.62, w: 6, h: 0.28,
    fontSize: 11, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0
  });

  const reuse = ['数据源连接管理', '采集任务调度', 'WebSocket 进度推送', '资料集与元数据', 'Sa-Token 权限', '外部 API 推送'];
  reuse.forEach((t, i) => {
    const x = M + i * 2.02;
    s.addShape(pptx.ShapeType.roundRect, {
      x, y: 3.98, w: 1.9, h: 0.5, fill: { color: 'F0FDFA' }, line: { color: '99F6E4' }, rectRadius: 0.05
    });
    s.addText(t, {
      x, y: 4.08, w: 1.9, h: 0.3,
      fontSize: 9.5, fontFace: BODY_FONT, color: '115E59', align: 'center', margin: 0
    });
  });

  s.addText('关键设计约束', {
    x: M, y: 4.78, w: 6, h: 0.28,
    fontSize: 11, fontFace: BODY_FONT, bold: true, color: AMBER, margin: 0
  });
  const notes = [
    '网关独立进程，避免实时流与平台批任务争用资源',
    '原始报文与解析结果分离存储，便于回放与重算',
    '位点表按通道维护，恢复后先补传再切实时，唯一约束去重',
    '心跳 3 周期判中断，告警分提示 / 告警 / 严重三级'
  ];
  notes.forEach((t, i) => {
    const y = 5.15 + i * 0.36;
    s.addShape(pptx.ShapeType.rect, {
      x: M, y: y + 0.08, w: 0.05, h: 0.16, fill: { color: AMBER }, line: { color: AMBER }
    });
    s.addText(t, {
      x: M + 0.18, y, w: CONTENT_W - 0.3, h: 0.3,
      fontSize: 10.5, fontFace: BODY_FONT, color: INK2, margin: 0
    });
  });

  footer(s, 10, false);
}

/* ============ 11 优先级 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'ROADMAP', '落地优先级建议');

  const head = [
    { text: '优先级', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '建设内容', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '对应需求', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '依赖', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];

  const rows = [
    ['P0', 'UDP 接入网关：单播/组播监听、帧定界校验、序号检查、时标回填', 'b / c / f', '无（阻塞项）', RED, RED_BG],
    ['P1', '通道与场次元数据、采集方案编排与下发', 'g / h / i', 'P0', AMBER, AMBER_BG],
    ['P1', '位点表 + 环形缓冲 + 补传去重', 'l', 'P0', AMBER, AMBER_BG],
    ['P2', '指标配置、实时参数曲线、三级告警', 'k / l', 'P0', ACCENT, 'E0F2FE'],
    ['P2', '进度控制会话（开始/暂停/继续/结束）与事件标记', 'j', 'P0', ACCENT, 'E0F2FE'],
    ['P2', '音视频解码与特征、文档解析与 OCR', 'd / e', '独立可并行', ACCENT, 'E0F2FE']
  ];

  const body = rows.map(([p, name, req, dep, fg, bg]) => [
    { text: p, options: { bold: true, color: fg, fill: { color: bg }, align: 'center' } },
    { text: name, options: { color: INK } },
    { text: req, options: { color: INK2, align: 'center' } },
    { text: dep, options: { color: MUTED } }
  ]);

  s.addTable([head, ...body], {
    x: M, y: 1.56, w: CONTENT_W,
    colW: [0.95, 6.6, 2.3, 2.24],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 10.5, valign: 'middle',
    rowH: 0.56, autoPage: false, margin: 0.08
  });

  s.addShape(pptx.ShapeType.roundRect, {
    x: M, y: 5.92, w: CONTENT_W, h: 0.66,
    fill: { color: SOFT }, line: { color: LINE }, rectRadius: 0.05
  });
  s.addText('建议：先打通 P0 一条链路（1 类生理信号 + 1 类遥测），验证时标、丢帧与续采，再横向扩展通道数。', {
    x: M + 0.25, y: 6.1, w: CONTENT_W - 0.5, h: 0.32,
    fontSize: 11, fontFace: BODY_FONT, color: INK2, margin: 0
  });

  footer(s, 11, false);
}

/* ============ 12 结论 ============ */
{
  const s = base(pptx.addSlide(), true);

  s.addText('CONCLUSION', {
    x: M, y: 1.35, w: 6, h: 0.28,
    fontSize: 11, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0
  });
  s.addText('平台能承接“管、存、查”，\n承接不了“实时采”。', {
    x: M, y: 1.75, w: 8.5, h: 1.55,
    fontSize: 34, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0
  });

  const points = [
    ['01', '12 项功能要求：0 项完全实现，8 项部分实现，4 项完全缺失'],
    ['02', 'UDP 是断点：代码库无任何 UDP 实现，实时采集链路需从零建设'],
    ['03', '8 项性能指标 0 项达标：延迟、菜单深度、规则数量、备份均不满足'],
    ['04', '4 项缺失中 3 项属解析类（音视频/文档/告警），可独立并行推进']
  ];
  points.forEach(([no, t], i) => {
    const y = 3.62 + i * 0.6;
    s.addText(no, {
      x: M, y, w: 0.55, h: 0.3,
      fontSize: 12, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0
    });
    s.addText(t, {
      x: M + 0.6, y: y - 0.03, w: 10.5, h: 0.34,
      fontSize: 13, fontFace: BODY_FONT, color: 'E5E7EB', margin: 0
    });
  });

  s.addShape(pptx.ShapeType.rect, {
    x: M, y: 6.05, w: 0.06, h: 0.55, fill: { color: ACCENT }, line: { color: ACCENT }
  });
  s.addText('补齐 1 个 UDP 网关 + 位点机制，即可让 8 项“部分实现”中的 6 项达到验收水平。', {
    x: M + 0.25, y: 6.15, w: 11.2, h: 0.4,
    fontSize: 13, fontFace: TITLE_FONT, bold: true, color: PAPER, margin: 0
  });

  s.addText('HKBDST2026 · 需求对照分析', {
    x: M, y: SLIDE_H - 0.55, w: 6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: '6B7280', margin: 0
  });
  s.addText('12', {
    x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.55, w: 0.6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: '6B7280', align: 'right', margin: 0
  });
}

const out = '/Users/wangwei/IdeaProjects/HKBDST2026/座舱数据采集能力现状分析.pptx';
pptx.writeFile({ fileName: out }).then(() => console.log('OK', out));
