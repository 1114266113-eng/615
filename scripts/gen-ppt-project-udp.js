/**
 * 项目采集现状与 UDP 采集方案 PPT
 */
const pptxgen = require('pptxgenjs');

const pptx = new pptxgen();
pptx.layout = 'LAYOUT_WIDE';
pptx.author = 'HKBDST2026';
pptx.title = '项目采集现状与 UDP 采集方案';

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

function footer(slide, n, dark) {
  slide.addText('HKBDST2026 · 采集现状与 UDP 改造', {
    x: M, y: SLIDE_H - 0.5, w: 7.5, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', margin: 0
  });
  slide.addText(String(n).padStart(2, '0'), {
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

function arrow(s, x, y, w = 0.3, h = 0.2, dir = 'right') {
  const type = dir === 'right' ? pptx.ShapeType.rightArrow : pptx.ShapeType.downArrow;
  s.addShape(type, { x, y, w, h, fill: { color: '9CA3AF' }, line: { color: '9CA3AF' } });
}

/* ============ 1 封面 ============ */
{
  const s = base(pptx.addSlide(), true);

  for (let r = 0; r < 4; r++) {
    for (let c = 0; c < 9; c++) {
      s.addShape(pptx.ShapeType.rect, {
        x: 9.0 + c * 0.36, y: 1.9 + r * 0.42, w: 0.2, h: 0.12,
        fill: { color: ACCENT, transparency: Math.max(15, 70 - c * 7) },
        line: { color: ACCENT, transparency: 100 }
      });
    }
  }
  s.addShape(pptx.ShapeType.roundRect, {
    x: 12.35, y: 2.6, w: 0.62, h: 1.5,
    fill: { color: ACCENT, transparency: 20 }, line: { color: ACCENT }
  });

  s.addText('现状 · 差距 · 改造路径', {
    x: M, y: 1.85, w: 8, h: 0.3,
    fontSize: 12, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0
  });
  s.addText('项目采集现状与 UDP 改造', {
    x: M, y: 2.25, w: 9.4, h: 0.95,
    fontSize: 40, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0
  });
  s.addText('现在的采集怎么跑 · UDP 应该怎么接 · 需要满足什么', {
    x: M, y: 3.28, w: 9.4, h: 0.42,
    fontSize: 16, fontFace: TITLE_FONT, color: 'D1D5DB', margin: 0
  });

  const stats = [
    ['5 条', '现有采集通道'],
    ['0 行', 'UDP 相关代码'],
    ['< 1s', '目标端到端时延'],
    ['10 项', '采集功能要求']
  ];
  stats.forEach(([v, label], i) => {
    s.addText(v, {
      x: M + i * 2.45, y: 4.65, w: 2.2, h: 0.55,
      fontSize: 25, fontFace: TITLE_FONT, bold: true,
      color: i === 1 ? 'FCA5A5' : PAPER, margin: 0
    });
    s.addText(label, {
      x: M + i * 2.45, y: 5.2, w: 2.3, h: 0.3,
      fontSize: 10.5, fontFace: BODY_FONT, color: '9CA3AF', margin: 0
    });
  });

  s.addText('基于当前代码库与《数据采集要求》逐条对照', {
    x: M, y: 6.25, w: 9, h: 0.3,
    fontSize: 11, fontFace: BODY_FONT, color: '6B7280', margin: 0
  });
}

/* ============ 2 现状总览 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CURRENT STATE', '现在有 5 条采集通道');

  const cards = [
    ['①', '关系库结构化采集', '按表配置任务，全量清表 / 增量水位', 'SDatainConfig', ACCENT],
    ['②', '文件采集', 'FastDFS / MinIO / HTTP / FTP', 'FileinConfig', ACCENT],
    ['③', '人工导入', 'Excel / CSV 上传，字段映射后入库', 'DataImport', AMBER],
    ['④', '外部 API 推送', '外部系统把数据推进 ODS', 'StructuredDataPush', AMBER],
    ['⑤', '离线开发同步', 'SQL / Sync / Spark 节点跑批搬运', 'OfflineDevelopment', MUTED]
  ];

  cards.forEach(([no, name, desc, path, color], i) => {
    const col = i % 3, row = Math.floor(i / 3);
    const x = M + col * 4.05, y = 1.62 + row * 2.42;
    box(s, x, y, 3.85, 2.2, { fill: SOFT, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y, w: 3.85, h: 0.07, fill: { color }, line: { color } });
    s.addText(no, { x: x + 0.22, y: y + 0.22, w: 0.5, h: 0.3, fontSize: 13, fontFace: BODY_FONT, color, bold: true, margin: 0 });
    s.addText(name, { x: x + 0.68, y: y + 0.22, w: 3.0, h: 0.32, fontSize: 13.5, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(desc, { x: x + 0.24, y: y + 0.7, w: 3.35, h: 0.85, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addText(path, { x: x + 0.24, y: y + 1.65, w: 3.35, h: 0.28, fontSize: 8.5, fontFace: MONO, color: MUTED, margin: 0 });
  });

  s.addText('统一入口：数据集成 → 数据源管理 / 数据导入 / 采集任务 / 采集监控', {
    x: M, y: 6.55, w: CONTENT_W, h: 0.3,
    fontSize: 10.5, fontFace: BODY_FONT, color: MUTED, margin: 0
  });

  footer(s, 2, false);
}

/* ============ 3 现状一：结构化采集 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CHANNEL 1', '现状一：关系库结构化采集');

  const steps = [
    ['配置任务', '选源库连接、源表、目标资料集'],
    ['选采集方式', '全量：每次清空目标表\n增量：按增量字段水位'],
    ['上线 / 触发', 'Cron 定时或手动点“采集”'],
    ['读取写入', '流式游标分块读，批量写目标表'],
    ['进度与记录', 'WebSocket 推送进度，落采集记录']
  ];
  steps.forEach(([name, desc], i) => {
    const y = 1.62 + i * 0.95;
    box(s, M, y, 5.4, 0.88, { fill: i === 4 ? INK : SOFT, line: i === 4 ? INK : LINE });
    s.addText(String(i + 1), { x: M + 0.16, y: y + 0.1, w: 0.4, h: 0.28, fontSize: 10, fontFace: MONO, color: i === 4 ? '67E8F9' : ACCENT, margin: 0 });
    s.addText(name, { x: M + 0.55, y: y + 0.08, w: 1.6, h: 0.3, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: i === 4 ? PAPER : INK, margin: 0 });
    s.addText(desc, { x: M + 2.1, y: y + 0.12, w: 3.1, h: 0.62, fontSize: 9, fontFace: BODY_FONT, color: i === 4 ? 'D1D5DB' : MUTED, margin: 0 });
  });

  // 右侧：关键实现
  s.addText('关键实现', { x: 6.4, y: 1.55, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  const impl = [
    ['StructuredGatherDataComponent', '资料集采集构件入口'],
    ['DatabaseStructuredGatherDataComponent', '全量清表 / 增量水位推进'],
    ['IncrementalPlanner + Dialect', '增量字段校验、六种数据库方言'],
    ['QuickGatherScheduler', 'Cron 定时触发采集任务'],
    ['GatherLatestStatusComponent', '最近一次采集状态查询'],
    ['DataTransferProgress', '按用户维护进度，WebSocket 推送']
  ];
  impl.forEach(([cls, desc], i) => {
    const y = 1.95 + i * 0.72;
    box(s, 6.4, y, 6.3, 0.6, { fill: PAPER, line: LINE });
    s.addText(cls, { x: 6.52, y: y + 0.06, w: 4.1, h: 0.24, fontSize: 8.5, fontFace: MONO, color: ACCENT, margin: 0 });
    s.addText(desc, { x: 6.52, y: y + 0.3, w: 5.9, h: 0.24, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 6.42, CONTENT_W, 0.48, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('注意：增量用的是“时间戳 / 自增主键”水位，不是 binlog；写入失败时水位不推进，避免数据被跳过。', {
    x: M + 0.22, y: 6.54, w: CONTENT_W - 0.44, h: 0.28,
    fontSize: 9.5, fontFace: BODY_FONT, color: AMBER, margin: 0
  });

  footer(s, 3, false);
}

/* ============ 4 现状二：文件与导入 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CHANNEL 2-4', '现状二：文件采集与人工导入');

  const cols = [
    {
      title: '文件采集', tag: 'FastDFS / MinIO / HTTP / FTP',
      steps: ['配置源路径与通配符', '可选子目录递归', '按文件 mtime 增量', '上传到对象存储', '写入文件资料集'],
      cls: 'UnstructuredGatherDataComponent'
    },
    {
      title: 'Excel / CSV 导入', tag: '人工补数、小批量',
      steps: ['选择目标资料集', '上传文件并选工作表', '指定表头行', '核对字段映射', '分批写入并留失败明细'],
      cls: 'ExcelImportParseComponent'
    },
    {
      title: '外部 API 推送', tag: '外部系统主动推',
      steps: ['外部系统调用推送接口', '按约定报文提交', '校验后写入 ODS', '记录推送流水'],
      cls: 'StructuredDataPushComponent'
    }
  ];

  cols.forEach((c, i) => {
    const x = M + i * 4.05;
    box(s, x, 1.62, 3.85, 4.55, { fill: SOFT, line: LINE });
    s.addText(c.title, { x: x + 0.22, y: 1.76, w: 3.4, h: 0.34, fontSize: 14, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(c.tag, { x: x + 0.22, y: 2.1, w: 3.4, h: 0.3, fontSize: 9, fontFace: BODY_FONT, color: ACCENT, margin: 0 });
    c.steps.forEach((t, k) => {
      const y = 2.55 + k * 0.6;
      s.addShape(pptx.ShapeType.ellipse, { x: x + 0.24, y: y + 0.07, w: 0.07, h: 0.07, fill: { color: ACCENT }, line: { color: ACCENT } });
      s.addText(t, { x: x + 0.42, y: y - 0.02, w: 3.25, h: 0.45, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
    });
    s.addText(c.cls, { x: x + 0.24, y: 5.72, w: 3.35, h: 0.28, fontSize: 8, fontFace: MONO, color: MUTED, margin: 0 });
  });

  box(s, M, 6.35, CONTENT_W, 0.5, { fill: INK, line: INK });
  s.addText('三条通道的共同点：都以“文件 / 请求”为单位，整包进来，不做帧内解析与时标对齐', {
    x: M + 0.25, y: 6.47, w: CONTENT_W - 0.5, h: 0.28,
    fontSize: 10.5, fontFace: BODY_FONT, color: PAPER, margin: 0
  });

  footer(s, 4, false);
}

/* ============ 5 四条共性 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PATTERN', '四条共性：都是“拉”出来的');

  const items = [
    ['任务制', '先建任务、再上下线，靠 Cron 或人工触发；没有“会话”概念'],
    ['拉取式', '主动查源库、遍历目录；数据源不会主动把数据推给平台'],
    ['批量处理', '分块读、批量写；一次处理一张表或一个文件'],
    ['粒度到表', '最小单位是表 / 文件，没有帧、通道、采样点这一层']
  ];
  items.forEach(([t, d], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 1.72 + row * 1.75;
    box(s, x, y, 5.9, 1.5, { fill: SOFT, line: LINE });
    s.addText(t, { x: x + 0.25, y: y + 0.18, w: 2.2, h: 0.4, fontSize: 16, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: x + 0.25, y: y + 0.66, w: 5.4, h: 0.7, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('对批式数据够用，对流式数据不成立', {
    x: M, y: 5.35, w: CONTENT_W, h: 0.4,
    fontSize: 15, fontFace: TITLE_FONT, bold: true, color: ACCENT, margin: 0
  });

  const flow = ['源端主动发', '常驻监听', '按帧处理', '毫秒级时标'];
  flow.forEach((t, i) => {
    const x = M + i * 3.05;
    box(s, x, 5.9, 2.85, 0.6, { fill: 'ECFEFF', line: 'A5F3FC' });
    s.addText(t, { x, y: 6.05, w: 2.85, h: 0.3, fontSize: 10.5, fontFace: BODY_FONT, color: '115E59', align: 'center', margin: 0 });
  });

  footer(s, 5, false);
}

/* ============ 6 三条硬差距 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'GAP', '三条硬差距：流式数据进不来');

  const gaps = [
    ['0 行', '没有任何 socket 监听', '全仓检索 DatagramSocket / MulticastSocket / DatagramPacket 均为 0 命中，设备发过来的 UDP 包平台收不到'],
    ['0 套', '没有帧解析模板', '现有映射是“表字段 ↔ 表字段”，没有同步字、帧长、位域、字节序、线性系数这套报文模板'],
    ['0 位', '没有报文级位点', '增量水位是“上次时间戳”，不能表达“某通道第 N 帧”；中断后无法按序号续接']
  ];
  gaps.forEach(([big, title, desc], i) => {
    const y = 1.68 + i * 1.62;
    box(s, M, y, CONTENT_W, 1.4, { fill: 'FEF2F2', line: 'FECACA' });
    s.addText(big, { x: M + 0.3, y: y + 0.3, w: 1.4, h: 0.6, fontSize: 26, fontFace: TITLE_FONT, bold: true, color: RED, margin: 0 });
    s.addText(title, { x: M + 1.85, y: y + 0.2, w: 3.4, h: 0.35, fontSize: 14, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(desc, { x: M + 1.85, y: y + 0.62, w: 9.8, h: 0.6, fontSize: 10.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('结论：不是配置项缺失，是缺失一整条接入链路', {
    x: M, y: 6.55, w: CONTENT_W, h: 0.3,
    fontSize: 11, fontFace: BODY_FONT, bold: true, color: AMBER, margin: 0
  });

  footer(s, 6, false);
}

/* ============ 7 目标架构 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'TARGET', '目标：UDP 网关旁挂，不改现有主流程');

  // 泳道
  s.addText('设备侧', { x: M, y: 1.62, w: 1.5, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: MUTED, bold: true, margin: 0 });
  s.addText('采集网关', { x: M, y: 2.62, w: 1.5, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: ACCENT, bold: true, margin: 0 });
  s.addText('现有平台', { x: M, y: 4.72, w: 1.5, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: GREEN, bold: true, margin: 0 });

  // 设备
  const devs = ['飞控 / 传感器', '生理监测仪', '座舱音视频'];
  devs.forEach((t, i) => {
    const x = 1.9 + i * 3.6;
    box(s, x, 1.55, 3.2, 0.72, { fill: SOFT, line: LINE });
    s.addText(t, { x, y: 1.75, w: 3.2, h: 0.3, fontSize: 10.5, fontFace: BODY_FONT, color: INK2, align: 'center', margin: 0 });
  });
  // 协议标注
  ['UDP 单播', 'UDP 组播', 'RTSP'].forEach((t, i) => {
    const x = 1.9 + i * 3.6;
    s.addText(t, { x, y: 2.28, w: 3.2, h: 0.22, fontSize: 8.5, fontFace: MONO, color: ACCENT, align: 'center', margin: 0 });
    s.addShape(pptx.ShapeType.downArrow, { x: x + 1.52, y: 2.5, w: 0.16, h: 0.14, fill: { color: '9CA3AF' }, line: { color: '9CA3AF' } });
  });

  // 网关
  box(s, 1.9, 2.7, 10.8, 1.75, { fill: 'ECFEFF', line: 'A5F3FC' });
  const gw = ['接入', '定界校验', '解帧换算', '位点缓冲', '指标告警'];
  gw.forEach((t, i) => {
    const x = 2.05 + i * 2.14;
    box(s, x, 2.9, 1.95, 0.6, { fill: PAPER, line: '67E8F9' });
    s.addText(t, { x, y: 3.06, w: 1.95, h: 0.28, fontSize: 10, fontFace: BODY_FONT, color: '115E59', align: 'center', margin: 0 });
    if (i < 4) arrow(s, x + 1.96, 3.14, 0.16, 0.14);
  });
  s.addText('独立进程 · 独立端口 · 独立缓冲', {
    x: 2.05, y: 3.65, w: 10.5, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: '0E7490', margin: 0
  });

  // 平台
  s.addShape(pptx.ShapeType.downArrow, { x: 6.9, y: 4.48, w: 0.2, h: 0.18, fill: { color: '9CA3AF' }, line: { color: '9CA3AF' } });
  const plat = ['资料集 / 时序表', '对象存储（原始包）', '监控与告警', '权限与审计'];
  plat.forEach((t, i) => {
    const x = 1.9 + i * 2.75;
    box(s, x, 4.72, 2.55, 0.7, { fill: SOFT, line: LINE });
    s.addText(t, { x, y: 4.9, w: 2.55, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: INK2, align: 'center', margin: 0 });
  });

  s.addText('改造范围：新增 1 个网关 + 3 张元数据表（通道 / 场次 / 位点），现有采集任务、资料集、权限不动', {
    x: M, y: 5.75, w: CONTENT_W, h: 0.3,
    fontSize: 10.5, fontFace: BODY_FONT, color: ACCENT, margin: 0
  });

  box(s, M, 6.2, CONTENT_W, 0.5, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('为什么不改造现有采集：批任务与实时流争用 CPU / 磁盘 / 连接，混在一起会同时拖累两边', {
    x: M + 0.22, y: 6.32, w: CONTENT_W - 0.44, h: 0.28,
    fontSize: 9.5, fontFace: BODY_FONT, color: AMBER, margin: 0
  });

  footer(s, 7, false);
}

/* ============ 8 UDP 七步 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'HOW UDP', 'UDP 采集七步：从字节到可用数据');

  const steps = [
    ['监听', 'bind 端口 / join 组播组\n独立收包线程'],
    ['定界', '找 0xEB90 同步字\n按帧长截整帧'],
    ['校验', '帧长一致 / CRC\n失败丢帧并记录'],
    ['解帧', '按模板取位域\n处理字节序'],
    ['换算', '系数 + 偏移\n得工程量'],
    ['回填', 'μs 时标 + 质量位\n补场次与通道'],
    ['分发', '批量异步\n写入/推送下游']
  ];
  const bw = 1.55, gap = 0.19;
  steps.forEach(([name, desc], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.8, bw, 1.6, { fill: i === 6 ? INK : SOFT, line: i === 6 ? INK : LINE });
    s.addText(String(i + 1), { x: x + 0.1, y: 1.9, w: 0.35, h: 0.25, fontSize: 9, fontFace: MONO, color: i === 6 ? '67E8F9' : ACCENT, margin: 0 });
    s.addText(name, { x: x + 0.1, y: 2.12, w: bw - 0.2, h: 0.3, fontSize: 12.5, fontFace: TITLE_FONT, bold: true, color: i === 6 ? PAPER : INK, margin: 0 });
    s.addText(desc, { x: x + 0.1, y: 2.5, w: bw - 0.2, h: 0.8, fontSize: 8.5, fontFace: BODY_FONT, color: i === 6 ? 'D1D5DB' : MUTED, margin: 0 });
    if (i < 6) arrow(s, x + bw + 0.045, 2.5, 0.1, 0.16);
  });

  // 帧结构
  s.addText('帧结构（示例）', { x: M, y: 3.62, w: 4, h: 0.28, fontSize: 11, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  const segs = [
    ['同步字', '2B', 1.35], ['帧长', '2B', 1.35], ['帧计数', '4B', 1.5],
    ['μs 时标', '8B', 1.9], ['通道参数区', '16bit × N', 5.6]
  ];
  let x = M;
  segs.forEach(([n, sz, w], i) => {
    s.addShape(pptx.ShapeType.rect, {
      x, y: 3.98, w, h: 0.78,
      fill: { color: i >= 3 ? 'F0FDFA' : SOFT },
      line: { color: i === 0 ? INK : ACCENT, width: 1 }
    });
    s.addText(n, { x: x + 0.05, y: 4.08, w: w - 0.1, h: 0.26, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: INK, align: 'center', margin: 0 });
    s.addText(sz, { x: x + 0.05, y: 4.36, w: w - 0.1, h: 0.24, fontSize: 8.5, fontFace: MONO, color: ACCENT, align: 'center', margin: 0 });
    x += w + 0.02;
  });

  const keys = [
    ['为什么先找同步字', 'UDP 可能从任意位置开始收，同步字是唯一可靠的帧起点标记'],
    ['为什么校验帧长', '同步字可能巧合出现，帧长一致才能确认这是真帧'],
    ['为什么要序号', '帧计数跳变是判断丢包的唯一依据，也是续采的位点'],
    ['为什么带 μs 时标', '跨模态对齐（飞参 / 生理 / 音视频）都依赖同一时间基准']
  ];
  keys.forEach(([t, d], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const bx = M + col * 6.1, by = 5.0 + row * 0.75;
    s.addShape(pptx.ShapeType.rect, { x: bx, y: by + 0.05, w: 0.05, h: 0.2, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: bx + 0.16, y: by - 0.02, w: 2.3, h: 0.28, fontSize: 10, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: bx + 2.5, y: by - 0.02, w: 3.5, h: 0.5, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, 8, false);
}

/* ============ 9 六个集成点 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'INTEGRATION', '与现有平台的六个集成点');

  const points = [
    ['数据源管理', '把 IP / 端口 / 组播组登记为数据源，复用现有连接台账与权限', '复用'],
    ['通道元数据', '新增通道表：名称、类型、位宽、系数、量程、单位、采样率', '新增'],
    ['任务与调度', '开始 / 暂停 / 继续 / 结束四个动作挂到现有采集任务页', '扩展'],
    ['进度与监控', '复用 WebSocket 推送进度；指标走独立采集', '复用'],
    ['存储', '解析结果进资料集/时序表，原始报文进对象存储', '复用'],
    ['权限与审计', '沿用 Sa-Token 与项目权限，采集动作写审计日志', '复用']
  ];
  points.forEach(([t, d, tag], i) => {
    const col = i % 3, row = Math.floor(i / 3);
    const x = M + col * 4.05, y = 1.7 + row * 2.35;
    box(s, x, y, 3.85, 2.1, { fill: SOFT, line: LINE });
    const color = tag === '新增' ? RED : tag === '扩展' ? AMBER : GREEN;
    const bg = tag === '新增' ? RED_BG : tag === '扩展' ? AMBER_BG : GREEN_BG;
    s.addShape(pptx.ShapeType.roundRect, { x: x + 0.22, y: y + 0.2, w: 0.76, h: 0.26, fill: { color: bg }, line: { color: bg }, rectRadius: 0.05 });
    s.addText(tag, { x: x + 0.22, y: y + 0.24, w: 0.76, h: 0.22, fontSize: 8.5, fontFace: BODY_FONT, bold: true, color, align: 'center', margin: 0 });
    s.addText(t, { x: x + 1.1, y: y + 0.18, w: 2.6, h: 0.3, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: x + 0.24, y: y + 0.7, w: 3.4, h: 1.2, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, 9, false);
}

/* ============ 10 功能要求 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'REQUIREMENTS', '功能要求：十项能力');

  const head = [
    { text: '#', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '能力', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '具体要求', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: 'UDP 场景下的落点', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['a', '多源接入', '航电、生理、行为、仿真、文档', 'UDP 单播/组播 + RTSP + 文件'],
    ['b', '实时读取与分类', '多平台、多飞行员并行', '按设备号/通道分组，独立线程组'],
    ['c', '报文解析', 'CSV/Excel/JSON/ACMI/txt/二进制', '同步字+帧长+位域模板'],
    ['f', '全量 / 增量 / 实时', '数据库、API、消息队列', '实时=常驻订阅，不做轮询'],
    ['g', '标识与场次', '业务领域、日期、人员、设备、科目…', '场次 ID 贯穿消息头与存储'],
    ['h', '接口元数据', '通道、类型、范围、采样率、单位', '通道台账，与帧模板分离'],
    ['i', '采集方案', '接入模式、采集方式、模板、下发', '端口/组播/模板/通道一致性检查'],
    ['j', '进度控制与标记', '开始/暂停/继续/结束、事件标记', '订阅生命周期 + 标记写入时标'],
    ['k', '监控指标', '链路/节点/数据层、阈值、曲线', '秒级采样，旁路统计'],
    ['l', '异常与续采', '中断告警、断点续采', '序号位点 + 环形缓冲 + 去重']
  ];
  const body = rows.map(([no, name, req, udp]) => [
    { text: no, options: { color: ACCENT, bold: true, align: 'center' } },
    { text: name, options: { color: INK, bold: true } },
    { text: req, options: { color: INK2 } },
    { text: udp, options: { color: '115E59' } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.58, w: CONTENT_W,
    colW: [0.55, 2.1, 4.5, 4.95],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 9.5, valign: 'middle',
    rowH: 0.43, autoPage: false, margin: 0.06
  });

  s.addText('说明：这十项与《数据采集要求》a–l 对齐，其中 d（音视频解析）、e（文档 OCR）不依赖 UDP，可独立并行推进。', {
    x: M, y: 6.62, w: CONTENT_W, h: 0.28,
    fontSize: 9.5, fontFace: BODY_FONT, color: MUTED, margin: 0
  });

  footer(s, 10, false);
}

/* ============ 11 接口与元数据要求 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'INTERFACE', '接口与元数据要求');

  const head = [
    { text: '层级', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '字段', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '说明', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['接口级', '协议类型', 'UDP 单播 / UDP 组播 / TCP'],
    ['接口级', 'IP 与端口', '接收地址、端口；组播组地址'],
    ['接口级', '网卡', '组播必须绑定接收网卡'],
    ['接口级', '标称频率', 'Hz，用于判断数据是否中断'],
    ['通道级', '通道名称 / 编码', '全局唯一，禁止同名不同义'],
    ['通道级', '数据类型', 'bool / int / float / 复合报文'],
    ['通道级', '位域', '起始位、位宽、字节序、符号'],
    ['通道级', '换算', '线性系数、偏移'],
    ['通道级', '量程与单位', '越界判定；物理单位写入元数据'],
    ['通道级', '采样率', '时标连续性校验基准']
  ];
  const body = rows.map(([lv, f, d]) => [
    { text: lv, options: { color: lv === '接口级' ? ACCENT : '2F5597', bold: true } },
    { text: f, options: { color: INK } },
    { text: d, options: { color: INK2 } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.58, w: 7.4,
    colW: [1.35, 2.1, 3.95],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 9.5, valign: 'middle',
    rowH: 0.44, autoPage: false, margin: 0.06
  });

  box(s, 8.3, 1.58, 4.4, 2.25, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('消息头要求', { x: 8.5, y: 1.7, w: 4.0, h: 0.3, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  [
    '场次 ID：贯穿采集、治理、评估',
    '通道标识：与通道台账一一对应',
    '采样时标：μs 级，源端时标优先',
    '到达时标：网关收到时刻',
    '帧序号 + 质量位',
    '链路追踪号：用于分段定位时延'
  ].forEach((t, i) => {
    s.addText(t, { x: 8.52, y: 2.08 + i * 0.29, w: 4.0, h: 0.26, fontSize: 9, fontFace: BODY_FONT, color: '115E59', margin: 0 });
  });

  box(s, 8.3, 4.0, 4.4, 1.85, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('三条硬约束', { x: 8.5, y: 4.12, w: 4.0, h: 0.3, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: AMBER, margin: 0 });
  [
    '同名不同义的通道禁止注册',
    '同一通道只允许一个实例落库',
    '位点值必须与通道绑定，不能全局共用一个'
  ].forEach((t, i) => {
    s.addText(t, { x: 8.52, y: 4.5 + i * 0.42, w: 4.0, h: 0.38, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, 11, false);
}

/* ============ 12 性能要求 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PERFORMANCE', '性能要求与延迟预算');

  const stages = [
    ['源端读取', '50ms'], ['协议解析', '100ms'], ['中转分发', '100ms'], ['流处理', '100ms'], ['前端推送', '300ms']
  ];
  const bw = 2.16, gap = 0.28;
  stages.forEach(([n, t], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.7, bw, 1.1, { fill: i === 4 ? INK : SOFT, line: i === 4 ? INK : LINE });
    s.addText(n, { x: x + 0.12, y: 1.82, w: bw - 0.24, h: 0.28, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: i === 4 ? PAPER : INK, align: 'center', margin: 0 });
    s.addText(t, { x: x + 0.12, y: 2.14, w: bw - 0.24, h: 0.42, fontSize: 17, fontFace: TITLE_FONT, bold: true, color: i === 4 ? '67E8F9' : ACCENT, align: 'center', margin: 0 });
    if (i < 4) arrow(s, x + bw + 0.03, 2.14, 0.22, 0.18);
  });

  s.addText('合计 650ms（红线 1000ms）', { x: M, y: 2.95, w: 5, h: 0.35, fontSize: 14, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  s.addText('余量 35%，留给网络抖动与突发流量', { x: M + 3.4, y: 3.0, w: 5, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: MUTED, margin: 0 });

  const kpis = [
    ['< 1s', '端到端时延', '采集入口与治理入口各打时间戳，按段统计'],
    ['≤ 3 层', '采集菜单深度', '现状实测 4 层，需合并一层'],
    ['≥ 20 人', '并发访问', '单体服务理论可支撑，需压测佐证'],
    ['0 重复', '落库去重后', '唯一约束 + 位点补传'],
    ['≥ 99%', '中断补回率', '断源演练，按不同中断时长验证']
  ];
  kpis.forEach(([v, name, note], i) => {
    const col = i % 3, row = Math.floor(i / 3);
    const x = M + col * 4.05, y = 3.55 + row * 1.45;
    box(s, x, y, 3.85, 1.25, { fill: PAPER, line: LINE });
    s.addText(v, { x: x + 0.22, y: y + 0.14, w: 1.6, h: 0.42, fontSize: 19, fontFace: TITLE_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(name, { x: x + 1.85, y: y + 0.18, w: 1.9, h: 0.3, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
    s.addText(note, { x: x + 0.22, y: y + 0.65, w: 3.45, h: 0.5, fontSize: 8.5, fontFace: BODY_FONT, color: MUTED, margin: 0 });
  });

  footer(s, 12, false);
}

/* ============ 13 实施约束 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CONSTRAINTS', '实施约束：上线前必须确认的事');

  const items = [
    ['网络', '采集网与办公网隔离；组播要求交换机开启 IGMP，跨网段需配置组播路由'],
    ['端口', '按设备类型分段规划端口；方案下发前做占用冲突检查'],
    ['时钟', '采集节点与设备时钟同步（NTP/PTP），否则 μs 时标无意义'],
    ['缓冲', '接收缓冲与环形缓冲都要按“峰值 1.5 倍”预留，磁盘单独分区'],
    ['资源', '网关独占 CPU 核组与网卡队列，不与批任务混部'],
    ['安全', '组播加入需鉴权登记；原始报文按密级存储，审计留痕']
  ];
  items.forEach(([t, d], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 1.72 + row * 1.55;
    box(s, x, y, 5.9, 1.32, { fill: SOFT, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y, w: 0.07, h: 1.32, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: x + 0.28, y: y + 0.16, w: 1.2, h: 0.32, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: x + 0.28, y: y + 0.58, w: 5.35, h: 0.6, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 6.35, CONTENT_W, 0.5, { fill: 'FEF2F2', line: 'FECACA' });
  s.addText('最容易踩的坑：交换机未开 IGMP 导致组播收不到；设备与服务器时钟不同步导致时标对不上。', {
    x: M + 0.22, y: 6.47, w: CONTENT_W - 0.44, h: 0.28,
    fontSize: 9.5, fontFace: BODY_FONT, color: RED, margin: 0
  });

  footer(s, 13, false);
}

/* ============ 14 落地路径 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'ROADMAP', '落地路径：先通一条链路');

  const phases = [
    ['P0', '最小闭环', ['1 类生理 + 1 类遥测', '单播与组播各验一遍', '打通解析→落库→指标'], RED],
    ['P1', '可靠性', ['位点表 + 环形缓冲', '断源演练看补回率', '三级告警联调'], AMBER],
    ['P2', '规模化', ['多设备 / 多飞行员', '通道模板批量导入', '双实例与租约'], ACCENT]
  ];
  phases.forEach(([p, name, items, color], i) => {
    const x = M + i * 4.05;
    box(s, x, 1.72, 3.85, 2.15, { fill: SOFT, line: LINE });
    s.addText(p, { x: x + 0.22, y: 1.85, w: 0.8, h: 0.32, fontSize: 12, fontFace: MONO, bold: true, color, margin: 0 });
    s.addText(name, { x: x + 0.95, y: 1.85, w: 2.7, h: 0.32, fontSize: 13.5, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    items.forEach((t, k) => {
      s.addShape(pptx.ShapeType.ellipse, { x: x + 0.26, y: 2.4 + k * 0.4 + 0.06, w: 0.07, h: 0.07, fill: { color }, line: { color } });
      s.addText(t, { x: x + 0.44, y: 2.32 + k * 0.4, w: 3.2, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
    });
  });

  s.addText('改造清单', { x: M, y: 4.15, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  const list = [
    ['新增', 'UDP 接入网关（独立进程 / 独立端口）'],
    ['新增', '通道表、场次表、位点表'],
    ['扩展', '采集任务页增加开始 / 暂停 / 继续 / 结束'],
    ['扩展', '菜单合并到 3 层以内'],
    ['复用', '资料集、对象存储、WebSocket 进度、权限']
  ];
  list.forEach(([tag, t], i) => {
    const y = 4.55 + i * 0.4;
    const color = tag === '新增' ? RED : tag === '扩展' ? AMBER : GREEN;
    s.addText(tag, { x: M, y, w: 0.7, h: 0.28, fontSize: 9, fontFace: BODY_FONT, bold: true, color, margin: 0 });
    s.addText(t, { x: M + 0.8, y, w: 6.5, h: 0.28, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, 8.3, 4.15, 4.4, 1.95, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('验收口径', { x: 8.5, y: 4.27, w: 4.0, h: 0.3, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  ['时延 < 1s（分段打点可复算）', '补回率 ≥ 99%', '重复率 = 0（去重后）', '缺失区间可列清单'].forEach((t, i) => {
    s.addText(t, { x: 8.52, y: 4.65 + i * 0.34, w: 4.0, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, color: '115E59', margin: 0 });
  });

  footer(s, 14, false);
}

/* ============ 15 结论 ============ */
{
  const s = base(pptx.addSlide(), true);

  s.addText('SUMMARY', {
    x: M, y: 1.25, w: 6, h: 0.28,
    fontSize: 11, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0
  });
  s.addText('现有能力是“批”，\nUDP 要补的是“流”。', {
    x: M, y: 1.65, w: 9, h: 1.55,
    fontSize: 32, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0
  });

  const points = [
    ['01', '现状：5 条通道，全部是任务制、拉取式、批量处理'],
    ['02', '差距：无 socket、无帧模板、无报文位点，缺的是一整条链路'],
    ['03', '方案：旁挂 UDP 网关，复用平台存储、权限、进度、资料集'],
    ['04', '要求：10 项功能 + 时延 650ms/1s + 补回率 99% + 3 层菜单']
  ];
  points.forEach(([no, t], i) => {
    const y = 3.6 + i * 0.62;
    s.addText(no, { x: M, y, w: 0.55, h: 0.3, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(t, { x: M + 0.6, y: y - 0.03, w: 10.8, h: 0.34, fontSize: 12.5, fontFace: BODY_FONT, color: 'E5E7EB', margin: 0 });
  });

  s.addShape(pptx.ShapeType.rect, { x: M, y: 6.15, w: 0.06, h: 0.5, fill: { color: ACCENT }, line: { color: ACCENT } });
  s.addText('先打通一条 UDP 链路，再谈通道规模。', {
    x: M + 0.25, y: 6.22, w: 10, h: 0.38,
    fontSize: 14, fontFace: TITLE_FONT, bold: true, color: PAPER, margin: 0
  });

  s.addText('HKBDST2026 · 采集现状与 UDP 改造', {
    x: M, y: SLIDE_H - 0.55, w: 7, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: '6B7280', margin: 0
  });
  s.addText('15', {
    x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.55, w: 0.6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: '6B7280', align: 'right', margin: 0
  });
}

const out = '/Users/wangwei/IdeaProjects/HKBDST2026/项目采集现状与UDP采集方案.pptx';
pptx.writeFile({ fileName: out }).then(() => console.log('OK', out));
