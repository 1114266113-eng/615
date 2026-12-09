/**
 * 采集需求与差距分析 PPT
 */
const pptxgen = require('pptxgenjs');

const pptx = new pptxgen();
pptx.layout = 'LAYOUT_WIDE';
pptx.author = 'HKBDST2026';
pptx.title = '采集需求与差距分析';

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
const MONO = 'Menlo';

let pageNo = 1;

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
    fontSize: 27, fontFace: TITLE_FONT, bold: true,
    color: dark ? PAPER : INK, charSpacing: 1, margin: 0
  });
}
function footer(slide, dark) {
  pageNo += 1;
  slide.addText('HKBDST2026 · 采集需求与差距分析', {
    x: M, y: SLIDE_H - 0.5, w: 7.5, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', margin: 0
  });
  slide.addText(String(pageNo).padStart(2, '0'), {
    x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.5, w: 0.6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF',
    align: 'right', margin: 0
  });
}
function box(s, x, y, w, h, opts = {}) {
  s.addShape(pptx.ShapeType.roundRect, {
    x, y, w, h,
    fill: { color: opts.fill || SOFT },
    line: { color: opts.line || LINE },
    rectRadius: opts.radius === undefined ? 0.06 : opts.radius
  });
}

/* ============ 1 封面 ============ */
{
  const s = base(pptx.addSlide(), true);
  for (let r = 0; r < 4; r++) {
    for (let c = 0; c < 9; c++) {
      s.addShape(pptx.ShapeType.rect, {
        x: 9.0 + c * 0.36, y: 1.9 + r * 0.42, w: 0.2, h: 0.12,
        fill: { color: ACCENT, transparency: Math.max(20, 70 - c * 6) },
        line: { color: ACCENT, transparency: 100 }
      });
    }
  }
  s.addText('需求分析 · 差距清单', {
    x: M, y: 1.85, w: 8, h: 0.3,
    fontSize: 12, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0
  });
  s.addText('采集需求与差距分析', {
    x: M, y: 2.25, w: 9.4, h: 0.95,
    fontSize: 42, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0
  });
  s.addText('依据技术方案 7.2.3 / 7.2.8 与《数据采集要求》a–l', {
    x: M, y: 3.3, w: 9.4, h: 0.42,
    fontSize: 16, fontFace: TITLE_FONT, color: 'D1D5DB', margin: 0
  });

  const stats = [['12 项', '功能需求'], ['0 项', '完全实现'], ['8 项', '部分实现'], ['4 项', '未实现']];
  stats.forEach(([v, label], i) => {
    s.addText(v, {
      x: M + i * 2.45, y: 4.65, w: 2.2, h: 0.55,
      fontSize: 25, fontFace: TITLE_FONT, bold: true,
      color: i === 1 ? 'FCA5A5' : (i >= 2 ? 'FCD34D' : PAPER), margin: 0
    });
    s.addText(label, { x: M + i * 2.45, y: 5.2, w: 2.3, h: 0.3, fontSize: 10.5, fontFace: BODY_FONT, color: '9CA3AF', margin: 0 });
  });

  s.addText('另有 8 项性能指标，当前 0 项达标', {
    x: M, y: 6.2, w: 9, h: 0.3,
    fontSize: 11, fontFace: BODY_FONT, color: 'FCA5A5', margin: 0
  });
}

/* ============ 2 需求来源 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'SOURCE', '需求从哪里来：三份输入 + 一条基线');

  const cards = [
    ['技术方案 7.2.3', '座舱数据采集', '13 个三级小节：业务流程、多源接入、实时读取、报文解析、音视频、文档、全量增量实时、标识、接口、方案、进度、监控、异常'],
    ['技术方案 7.2.8', '性能指标', '采集：延迟 <1s、菜单 ≤3 层；治理：清洗 ≥7 种、转换 ≥5 种；安全：并发 ≥20、恢复 ≤15min、故障 <1/1000h、备份 ≥3h'],
    ['数据采集要求', 'a) – l) 共 12 项', '多源接入、实时读取、报文解析、音视频、文档 OCR、采集方式、标识场次、接口元数据、方案管理、进度控制、监控指标、异常续采'],
    ['代码基线', 'HKBDST2026 当前实现', '关系库/文件/Excel/API 推送 5 条通道，全部为拉取式批处理；无 socket、无帧模板、无报文位点']
  ];
  cards.forEach(([tag, title, desc], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 1.7 + row * 2.55;
    box(s, x, y, 5.9, 2.3, { fill: SOFT, line: LINE });
    s.addText(tag, { x: x + 0.24, y: y + 0.2, w: 4.2, h: 0.26, fontSize: 9, fontFace: BODY_FONT, color: ACCENT, bold: true, margin: 0 });
    s.addText(title, { x: x + 0.24, y: y + 0.5, w: 5.4, h: 0.34, fontSize: 15, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(desc, { x: x + 0.24, y: y + 0.92, w: 5.45, h: 1.2, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('分析口径：以技术方案的“功能条款 + 性能条款”为验收依据，以代码事实（类、接口、依赖、菜单）判定是否实现。', {
    x: M, y: 6.62, w: CONTENT_W, h: 0.28,
    fontSize: 9.5, fontFace: BODY_FONT, color: MUTED, margin: 0
  });

  footer(s, false);
}

/* ============ 3 功能需求清单 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'FUNCTIONAL REQUIREMENTS', '功能需求清单：a – l 共 12 项');

  const head = [
    { text: '#', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '能力', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '需求描述', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '验收要点', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['a', '多源业务数据接入', '航电、仿真场景、行为（杆/油门/音视频）、生理（9 类）、领域知识', '五类源均有适配器且可接入'],
    ['b', '跨平台实时读取与分类', 'DDS/UDP 组播、1553B、RTSP 多路并发，按设备号区分', '多平台、多飞行员并行不串道'],
    ['c', '结构化与报文解析', 'CSV/Excel/JSON/ACMI/txt/自定义二进制', '各格式均可解析，异常帧跳过'],
    ['d', '语音视频解析', 'WAV/MP3/MP4/AVI 解码、切片、特征提取', '切片时标对齐、特征可用'],
    ['e', '文档处理与 OCR', 'PDF/DOCX 解析，扫描件 OCR', '章节表格可还原'],
    ['f', '全量 / 增量 / 实时采集', '数据库、API、消息队列三类接口', '三种模式可配置切换'],
    ['g', '数据标识与场次信息', '标识 CRUD；场次 10 项信息；复制历史场次', '场次可复制、可检索'],
    ['h', '数据接口元数据', '通道、类型、范围、采样频率、物理单位', '通道台账完整可维护'],
    ['i', '多源采集方案管理', '接入模式、采集方式、模板、冲突检查、下发', '方案可冻结下发'],
    ['j', '进度控制与事件标记', '开始/暂停/继续/结束；点击或按键打标记', '四动作可控、标记可回溯'],
    ['k', '监控指标与实时曲线', '链路/节点/数据层指标、阈值、曲线预览', '指标可配、曲线实时'],
    ['l', '异常预警与断点续采', '心跳+数据面判据、三级告警、位点续采', '断源后可补回、无重复']
  ];
  const body = rows.map(([no, name, desc, acc]) => [
    { text: no, options: { color: ACCENT, bold: true, align: 'center' } },
    { text: name, options: { color: INK, bold: true } },
    { text: desc, options: { color: INK2 } },
    { text: acc, options: { color: MUTED } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.46, w: CONTENT_W,
    colW: [0.5, 2.35, 5.6, 3.6],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 8.8, valign: 'middle',
    rowH: 0.4, autoPage: false, margin: 0.04
  });

  footer(s, false);
}

/* ============ 4 现状总览 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'STATUS', '实现现状：0 项完全达标');

  const cards = [['12', '功能需求', INK], ['0', '完全实现', RED], ['8', '部分实现', AMBER], ['4', '未实现', RED]];
  cards.forEach(([v, label, color], i) => {
    const x = M + i * 3.05;
    box(s, x, 1.6, 2.85, 1.2, { fill: SOFT, line: LINE });
    s.addText(v, { x: x + 0.22, y: 1.72, w: 1.2, h: 0.55, fontSize: 32, fontFace: TITLE_FONT, bold: true, color, margin: 0 });
    s.addText(label, { x: x + 0.24, y: 2.32, w: 2.4, h: 0.3, fontSize: 11.5, fontFace: BODY_FONT, color: MUTED, margin: 0 });
  });

  const groups = [
    ['完全未实现', ['b 实时读取与分类', 'd 音视频解析', 'e 文档与 OCR', 'l 异常与断点续采'], RED, RED_BG],
    ['部分实现', ['a 多源接入（仅库/文件/Excel）', 'c 解析（仅 Excel/CSV）', 'f 采集（无实时/MQ/API 拉取）', 'g 标识与场次（无场次模型）', 'h 接口元数据（无采样率/单位）', 'i 方案（仅单任务）', 'j 进度（无暂停/继续）', 'k 监控（无指标配置）'], AMBER, AMBER_BG]
  ];
  groups.forEach(([title, items, fg, bg], gi) => {
    const x = M + gi * 6.15;
    box(s, x, 3.05, 5.95, 3.3, { fill: bg, line: bg });
    s.addText(title, { x: x + 0.22, y: 3.16, w: 4, h: 0.3, fontSize: 12.5, fontFace: TITLE_FONT, bold: true, color: fg, margin: 0 });
    s.addText(String(items.length) + ' 项', { x: x + 5.0, y: 3.17, w: 0.75, h: 0.26, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: fg, align: 'right', margin: 0 });
    items.forEach((t, i) => {
      s.addText(t, { x: x + 0.24, y: 3.56 + i * 0.33, w: 5.5, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
    });
  });

  footer(s, false);
}

/* ============ 5 未实现四项 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'NOT IMPLEMENTED', '四项完全未实现');

  const items = [
    ['b', '跨平台实时读取与分类', '缺：UDP/DDS/1553B/RTSP 监听、按设备号分类', '影响：所有实时数据进不来', '验收风险：实时性条款直接不通过'],
    ['d', '语音视频解析', '缺：FFmpeg 解码、切片、端点检测、MFCC', '影响：音视频只能存文件，无法识别', '验收风险：行为分析类功能无法交付'],
    ['e', '文档处理与 OCR', '缺：PDFBox/iText、Tesseract、分块向量化', '影响：手册书籍无法转为知识', '验收风险：领域知识接入不成立'],
    ['l', '异常预警与断点续采', '缺：心跳判据、三级告警、位点、环形缓冲', '影响：中断即丢数，无法证明完整', '验收风险：可靠性条款不通过']
  ];
  items.forEach(([no, title, gap, impact, risk], i) => {
    const y = 1.55 + i * 1.32;
    box(s, M, y, CONTENT_W, 1.18, { fill: 'FEF2F2', line: 'FECACA' });
    s.addText(no, { x: M + 0.22, y: y + 0.16, w: 0.5, h: 0.4, fontSize: 20, fontFace: TITLE_FONT, bold: true, color: RED, margin: 0 });
    s.addText(title, { x: M + 0.8, y: y + 0.14, w: 3.6, h: 0.32, fontSize: 13.5, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(gap, { x: M + 0.8, y: y + 0.5, w: 6.4, h: 0.55, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addText(impact, { x: M + 7.35, y: y + 0.2, w: 2.55, h: 0.42, fontSize: 9.2, fontFace: BODY_FONT, color: RED, margin: 0 });
    s.addText(risk, { x: M + 9.95, y: y + 0.2, w: 2.1, h: 0.7, fontSize: 8.5, fontFace: BODY_FONT, color: MUTED, margin: 0 });
  });

  footer(s, false);
}

/* ============ 6 部分实现八项 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PARTIALLY DONE', '八项部分实现：已做到什么，还缺什么');

  const head = [
    { text: '#', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '能力', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '已做到', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '仍缺', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['a', '多源接入', '关系库、文件、Excel/CSV、外部 API 推送', '航电总线、生理仪、仿真场景专用适配器'],
    ['c', '报文解析', 'Excel/CSV 导入并映射入库', 'JSON、ACMI、txt、自定义二进制模板'],
    ['f', '全量/增量/实时', '数据库全量清表 + 增量水位；文件按 mtime 增量', '实时订阅、消息队列、API 分页拉取'],
    ['g', '标识与场次', '资料集、元数据、数据元、业务系统管理', '数据标识定义、场次 10 项信息、复制历史场次'],
    ['h', '接口元数据', '数据源连接信息、字段名/类型/长度', '通道、采样频率、物理单位、量程、协议类型'],
    ['i', '采集方案', '单任务配置：源库、源表、方式、Cron、目标资料集', '方案编排、模板复用、端口/通道冲突检查、冻结下发'],
    ['j', '进度控制', '手动触发采集、WebSocket 进度推送', '开始/暂停/继续/结束、鼠标与按键事件标记'],
    ['k', '监控指标', '任务状态、下次执行时间、采集记录、服务监控', '指标自定义、阈值、滑动窗口、实时参数曲线']
  ];
  const body = rows.map(([no, name, done, todo]) => [
    { text: no, options: { color: ACCENT, bold: true, align: 'center' } },
    { text: name, options: { color: INK, bold: true } },
    { text: done, options: { color: INK2 } },
    { text: todo, options: { color: RED } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.5, w: CONTENT_W,
    colW: [0.5, 2.0, 4.9, 4.65],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 9, valign: 'middle',
    rowH: 0.52, autoPage: false, margin: 0.05
  });

  s.addText('共性：已实现的部分都在“批处理”范式内；缺的部分都指向“流式、帧级、可续采”。', {
    x: M, y: 6.5, w: CONTENT_W, h: 0.28,
    fontSize: 9.5, fontFace: BODY_FONT, color: AMBER, margin: 0
  });

  footer(s, false);
}

/* ============ 7 关键缺口 UDP ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CRITICAL GAP', '关键缺口：UDP 链路为 0');

  const left = ['Cron / 手动触发', 'JDBC 游标拉取', '整批写入目标表'];
  s.addText('现有链路', { x: M, y: 1.55, w: 4, h: 0.28, fontSize: 11, fontFace: BODY_FONT, bold: true, color: MUTED, margin: 0 });
  left.forEach((t, i) => {
    const y = 1.95 + i * 0.78;
    box(s, M, y, 3.4, 0.6, { fill: SOFT, line: LINE });
    s.addText(t, { x: M + 0.16, y: y + 0.15, w: 3.1, h: 0.3, fontSize: 10.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addShape(pptx.ShapeType.rect, { x: 6.5, y: 1.7, w: 0.02, h: 3.6, fill: { color: LINE }, line: { color: LINE } });
  s.addText('UDP', { x: 5.95, y: 3.1, w: 1.1, h: 0.34, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: RED, align: 'center', margin: 0 });
  s.addText('0 行', { x: 5.95, y: 3.44, w: 1.1, h: 0.26, fontSize: 9, fontFace: BODY_FONT, color: RED, align: 'center', margin: 0 });

  const right = ['UDP 单播/组播监听', '帧定界与序号校验', '位域换算与时标回填', '位点与环形缓冲'];
  s.addText('要求链路', { x: 6.95, y: 1.55, w: 4, h: 0.28, fontSize: 11, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
  right.forEach((t, i) => {
    const y = 1.95 + i * 0.62;
    box(s, 6.95, y, 5.75, 0.5, { fill: 'ECFEFF', line: 'A5F3FC' });
    s.addText(t, { x: 7.1, y: y + 0.12, w: 5.4, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 5.35, CONTENT_W, 1.35, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('三个“零”', { x: M + 0.24, y: 5.46, w: 3, h: 0.3, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: AMBER, margin: 0 });
  s.addText('0 行 socket 代码（DatagramSocket / MulticastSocket 全仓 0 命中）｜0 套帧解析模板｜0 个报文级位点', {
    x: M + 0.24, y: 5.8, w: CONTENT_W - 0.48, h: 0.3,
    fontSize: 10.5, fontFace: BODY_FONT, color: INK2, margin: 0
  });
  s.addText('结论：缺的不是配置项，而是一整条接入链路；b / c / f / l 四项均卡在这里。', {
    x: M + 0.24, y: 6.15, w: CONTENT_W - 0.48, h: 0.3,
    fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: RED, margin: 0
  });

  footer(s, false);
}

/* ============ 8 性能指标要求与现状 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PERFORMANCE', '性能指标：8 项要求，0 项达标');

  const head = [
    { text: '类别', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '指标', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '要求', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '现状', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '判定', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } }
  ];
  const rows = [
    ['采集', '实时采集延迟', '＜ 1s', '无实时链路，无端到端打点', 'none', '未实现'],
    ['采集', '功能菜单深度', '≤ 3 层', '实测 4 层（数据集成→采集任务→采集配置管理→手动采集配置）', 'none', '不满足'],
    ['治理', '内置清洗规则', '≥ 7 种', '仅质量校验（唯一性/枚举），无插补/滤波/时标同步/去重/规范化', 'none', '不满足'],
    ['治理', '内置转换规则', '≥ 5 种', '无格式/编码/类型/单位/坐标转换算子', 'none', '不满足'],
    ['安全', '并发访问人数', '≥ 20 人', '单体服务理论可支撑，无压测数据', 'part', '待验证'],
    ['安全', '断电重启恢复', '≤ 15 min', '无容器自启与检查点，冷启动约 1 分钟，未演练', 'part', '部分具备'],
    ['安全', '系统故障次数', '＜ 1 次/1000h', '单实例部署，无冗余与自动拉起', 'none', '不满足'],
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
    x: M, y: 1.5, w: CONTENT_W,
    colW: [0.95, 2.0, 1.7, 5.7, 1.75],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 9.2, valign: 'middle',
    rowH: 0.5, autoPage: false, margin: 0.05
  });

  s.addText('注：延迟与故障率两项依赖实时链路；菜单深度、规则数量、备份属可独立整改项。', {
    x: M, y: 6.62, w: CONTENT_W, h: 0.28,
    fontSize: 9.5, fontFace: BODY_FONT, color: AMBER, margin: 0
  });

  footer(s, false);
}

/* ============ 9 达标路径 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'HOW TO MEET', '性能怎么达标：逐项给做法');

  const items = [
    ['延迟 < 1s', '分段预算：源端 50 + 解析 100 + 分发 100 + 流处理 100 + 推送 300 = 650ms，留 35% 余量；链路资源独占、旁路监控', RED],
    ['菜单 ≤ 3 层', '合并“采集配置管理”这一层：把结构化/非结构化配置改为采集任务下的页签，深度降为 3', AMBER],
    ['清洗 ≥ 7 种', '补齐算子：缺失值插补、滤波、时间戳同步、冗余去重、文本规范化、值域校正、单位换算', AMBER],
    ['转换 ≥ 5 种', '补齐算子：格式转换、编码转换、类型转换、单位转换、坐标转换（可扩展自定义表达式）', AMBER],
    ['并发 ≥ 20', '无状态化 + 连接池调优，按 1.5 倍压力做压测，出拐点报告', ACCENT],
    ['恢复 ≤ 15min', '容器化 + 开机自启 + 数据库检查点，做强制断电演练并计时', ACCENT],
    ['故障 < 1/1000h', '关键服务双实例 + 健康检查 + 异常自动拉起，统计连续运行故障记录', ACCENT],
    ['备份 ≥ 3h', '新增定时备份任务，明确全量/增量策略与保留窗口，按实际窗口核对', ACCENT]
  ];
  items.forEach(([name, how, color], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 1.62 + row * 1.26;
    box(s, x, y, 5.9, 1.1, { fill: SOFT, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y, w: 0.06, h: 1.1, fill: { color }, line: { color } });
    s.addText(name, { x: x + 0.22, y: y + 0.12, w: 2.6, h: 0.28, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(how, { x: x + 0.22, y: y + 0.44, w: 5.5, h: 0.58, fontSize: 8.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, false);
}

/* ============ 10 非功能与集成要求 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'NON-FUNCTIONAL', '非功能与集成要求');

  const items = [
    ['网络', '采集网与办公网隔离；组播需交换机开启 IGMP，跨网段配组播路由；端口按设备类型分段规划'],
    ['时钟', '采集节点与设备统一 NTP/PTP，误差控制在毫秒内，否则 μs 时标与跨模态对齐无意义'],
    ['缓冲与磁盘', '内核接收缓冲、队列、环形缓冲按峰值 1.5 倍预留；原始报文单独分区，避免与批任务争 IO'],
    ['安全', '组播加入与端口开放需登记；原始报文按密级存储；采集动作写审计日志，权限沿用现有 RBAC'],
    ['部署', '采集网关独立进程、独立端口，不与现有批任务混部；支持单机起步、后续多实例租约扩展'],
    ['接口', '对上游提供通道元数据与场次查询；对下游提供标准消息（场次/通道/时标/序号/质量位）'],
    ['可观测', '链路、节点、数据三层指标；指标旁路采集；日志带 trace_id，可分段定位时延']
  ];
  items.forEach(([t, d], i) => {
    const y = 1.58 + i * 0.72;
    box(s, M, y, CONTENT_W, 0.62, { fill: i % 2 === 0 ? SOFT : PAPER, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x: M, y, w: 0.06, h: 0.62, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.22, y: y + 0.15, w: 1.40, h: 0.3, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: M + 1.65, y: y + 0.12, w: 10.2, h: 0.4, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, false);
}

/* ============ 11 验收要求 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'ACCEPTANCE', '验收要求：怎么测、判什么');

  const head = [
    { text: '验收项', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '测试方法', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '判定准则', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['功能 a–l', '逐条现场演示，模拟源与录播数据结合', '12 项全部通过'],
    ['实时延迟', '采集入口与治理入口分别打时间戳，统计分布', '端到端 < 1s'],
    ['菜单深度', '菜单树逐层点数，核对最长路径', '≤ 3 层'],
    ['清洗/转换规则', '算子清单核对 + 每类构造样本验证结果', '清洗 ≥7、转换 ≥5'],
    ['并发访问', '多终端逐步加压，观测响应时间与错误率拐点', '≥ 20 人且错误率达标'],
    ['断电恢复', '强制断电后重新上电计时', '≤ 15 min 恢复可用'],
    ['故障次数', '连续运行期间故障记录统计', '＜ 1 次 / 1000 小时'],
    ['备份与续采', '核对保留窗口；人为断源验证补回率', '备份 ≥3h；补回率 ≥99%、重复 = 0']
  ];
  const body = rows.map(r => [
    { text: r[0], options: { color: INK, bold: true } },
    { text: r[1], options: { color: INK2 } },
    { text: r[2], options: { color: '115E59', bold: true } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.5, w: CONTENT_W,
    colW: [2.1, 6.4, 3.6],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 9.5, valign: 'middle',
    rowH: 0.55, autoPage: false, margin: 0.06
  });

  s.addText('测试记录需包含：时间、负载条件、观测值、结论、测试人，形成性能测试报告并与验收用例一并归档。', {
    x: M, y: 6.55, w: CONTENT_W, h: 0.28,
    fontSize: 9.2, fontFace: BODY_FONT, color: MUTED, margin: 0
  });

  footer(s, false);
}

/* ============ 12 优先级与结论 ============ */
{
  const s = base(pptx.addSlide(), true);

  s.addText('PRIORITY', {
    x: M, y: 1.15, w: 6, h: 0.28,
    fontSize: 11, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0
  });
  s.addText('先补卡验收的，再补锦上添花的', {
    x: M, y: 1.5, w: 10.5, h: 0.6,
    fontSize: 28, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 1.5, margin: 0
  });

  const phases = [
    ['P0', '阻塞验收', ['UDP 接入与帧解析（b/c）', '位点与断点续采（l）', '实时延迟达标（性能）'], RED],
    ['P1', '功能补齐', ['场次与通道元数据（g/h）', '采集方案与冲突检查（i）', '开始/暂停/继续/结束（j）'], AMBER],
    ['P2', '体验与规模', ['音视频与文档解析（d/e）', '指标与实时曲线（k）', '多实例与租约扩展'], ACCENT]
  ];
  phases.forEach(([p, name, items, color], i) => {
    const x = M + i * 4.05;
    box(s, x, 2.45, 3.85, 2.2, { fill: '273244', line: '374151' });
    s.addText(p, { x: x + 0.22, y: 2.58, w: 0.8, h: 0.32, fontSize: 12, fontFace: MONO, bold: true, color, margin: 0 });
    s.addText(name, { x: x + 0.92, y: 2.58, w: 2.8, h: 0.32, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: PAPER, margin: 0 });
    items.forEach((t, k) => {
      s.addShape(pptx.ShapeType.ellipse, { x: x + 0.26, y: 3.18 + k * 0.44 + 0.06, w: 0.07, h: 0.07, fill: { color }, line: { color } });
      s.addText(t, { x: x + 0.44, y: 3.1 + k * 0.44, w: 3.2, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color: 'D1D5DB', margin: 0 });
    });
  });

  s.addText('三条结论', { x: M, y: 4.95, w: 4, h: 0.3, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: '9CA3AF', margin: 0 });
  const pts = [
    '功能上：4 项完全缺失、8 项部分实现，没有一项可判“完全达标”',
    '性能上：8 项指标 0 项达标，延迟与故障率强依赖实时链路',
    '路径上：先做 UDP 网关与位点（P0），其余可并行或随迭代补齐'
  ];
  pts.forEach((t, i) => {
    s.addShape(pptx.ShapeType.rect, { x: M, y: 5.34 + i * 0.5, w: 0.05, h: 0.18, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.2, y: 5.3 + i * 0.5, w: 11.6, h: 0.32, fontSize: 11, fontFace: BODY_FONT, color: 'E5E7EB', margin: 0 });
  });

  s.addText('HKBDST2026 · 采集需求与差距分析', {
    x: M, y: SLIDE_H - 0.55, w: 7, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: '6B7280', margin: 0
  });
  s.addText(String(pageNo + 1), {
    x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.55, w: 0.6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: '6B7280', align: 'right', margin: 0
  });
}

const out = '/Users/wangwei/IdeaProjects/HKBDST2026/采集需求与差距分析.pptx';
pptx.writeFile({ fileName: out }).then(() => console.log('OK', out));
