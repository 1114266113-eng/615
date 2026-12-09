/**
 * 座舱数据采集业务方案 PPT（业务视角）
 */
const pptxgen = require('pptxgenjs');

const pptx = new pptxgen();
pptx.layout = 'LAYOUT_WIDE';
pptx.author = 'HKBDST2026';
pptx.title = '座舱数据采集业务方案';

const SLIDE_W = 13.333, SLIDE_H = 7.5;
const M = 0.62;
const CONTENT_W = SLIDE_W - M * 2;

const INK = '1F2937', INK2 = '374151', MUTED = '6B7280';
const SOFT = 'F3F4F6', LINE = 'D1D5DB', ACCENT = '0E7490', PAPER = 'FFFFFF';
const GREEN = '15803D', GREEN_BG = 'DCFCE7';
const AMBER = 'B45309', AMBER_BG = 'FEF3C7';
const RED = 'B91C1C', RED_BG = 'FEE2E2';

const TITLE_FONT = 'PingFang SC';
const BODY_FONT = 'PingFang SC';
const MONO = 'Menlo';

let pageNo = 1;

function base(s, dark) { s.background = { color: dark ? INK : PAPER }; return s; }
function header(s, kicker, title, dark) {
  s.addText(kicker, { x: M, y: 0.42, w: CONTENT_W, h: 0.28, fontSize: 11, fontFace: BODY_FONT,
    color: dark ? '9CA3AF' : ACCENT, bold: true, charSpacing: 1, margin: 0 });
  s.addText(title, { x: M, y: 0.72, w: CONTENT_W, h: 0.62, fontSize: 26, fontFace: TITLE_FONT,
    bold: true, color: dark ? PAPER : INK, charSpacing: 1, margin: 0 });
}
function footer(s, dark) {
  pageNo += 1;
  s.addText('座舱数据采集 · 业务方案', { x: M, y: SLIDE_H - 0.5, w: 7, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', margin: 0 });
  s.addText(String(pageNo).padStart(2, '0'), { x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.5, w: 0.6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', align: 'right', margin: 0 });
}
function box(s, x, y, w, h, o = {}) {
  s.addShape(pptx.ShapeType.roundRect, { x, y, w, h, fill: { color: o.fill || SOFT },
    line: { color: o.line || LINE }, rectRadius: o.radius === undefined ? 0.06 : o.radius });
}
function arrow(s, x, y, w = 0.18, h = 0.15, dir = 'right') {
  const t = dir === 'right' ? pptx.ShapeType.rightArrow : pptx.ShapeType.downArrow;
  s.addShape(t, { x, y, w, h, fill: { color: '9CA3AF' }, line: { color: '9CA3AF' } });
}
function chip(s, x, y, w, text, fg, bg) {
  s.addShape(pptx.ShapeType.roundRect, { x, y, w, h: 0.3, fill: { color: bg }, line: { color: bg }, rectRadius: 0.06 });
  s.addText(text, { x, y, w, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: fg, align: 'center', valign: 'middle', margin: 0 });
}

/* ============ 1 封面 ============ */
{
  const s = base(pptx.addSlide(), true);
  for (let r = 0; r < 4; r++) for (let c = 0; c < 9; c++) {
    s.addShape(pptx.ShapeType.rect, { x: 9.0 + c * 0.36, y: 1.9 + r * 0.42, w: 0.2, h: 0.12,
      fill: { color: ACCENT, transparency: Math.max(20, 70 - c * 6) }, line: { color: ACCENT, transparency: 100 } });
  }
  s.addText('飞行试验 · 座舱实验 · 训练复盘', {
    x: M, y: 1.9, w: 8, h: 0.3, fontSize: 12, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0 });
  s.addText('座舱数据采集', {
    x: M, y: 2.3, w: 9.4, h: 0.8, fontSize: 44, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0 });
  s.addText('业务方案', {
    x: M, y: 3.1, w: 9.4, h: 0.6, fontSize: 30, fontFace: TITLE_FONT, bold: true, color: 'D1D5DB', charSpacing: 1.5, margin: 0 });
  s.addText('一场实验从准备到归档，数据从设备到平台', {
    x: M, y: 3.85, w: 9, h: 0.35, fontSize: 13, fontFace: BODY_FONT, color: '9CA3AF', margin: 0 });

  const stats = [['五阶段', '业务流程'], ['两类', '数据接入'], ['四动作', '采集控制'], ['一链', '全程可回溯']];
  stats.forEach(([v, l], i) => {
    s.addText(v, { x: M + i * 2.45, y: 4.7, w: 2.2, h: 0.55, fontSize: 24, fontFace: TITLE_FONT, bold: true, color: PAPER, margin: 0 });
    s.addText(l, { x: M + i * 2.45, y: 5.25, w: 2.3, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: '9CA3AF', margin: 0 });
  });

  s.addText('依据技术方案 7.2.3 座舱数据采集 · 技术协议书', {
    x: M, y: 6.4, w: 9, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: '6B7280', margin: 0 });
}

/* ============ 2 业务背景 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'BUSINESS', '业务背景：采集什么，为什么采集');

  const cards = [
    ['航电遥测', '飞控、传感器、武器、电子对抗', '从飞机平台实时发来', '飞行状态评估、故障分析', ACCENT],
    ['行为数据', '操作杆、油门、座舱音视频', 'RTSP 视频流 + 操纵模拟量', '操作习惯分析、训练复盘', GREEN],
    ['生理数据', '脑电、眼动、心电、肌电等 9 类', '生理监测仪按帧上报', '人机工效、负荷评估', '2F5597'],
    ['领域知识', '手册、书籍、技术文档', 'PDF / DOCX / 扫描件', '知识检索、智能问答', AMBER]
  ];
  cards.forEach(([t, src, via, use, color], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 1.66 + row * 2.05;
    box(s, x, y, 5.9, 1.82, { fill: SOFT, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y, w: 0.07, h: 1.82, fill: { color }, line: { color } });
    s.addText(t, { x: x + 0.24, y: y + 0.16, w: 3.4, h: 0.34, fontSize: 15, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(src, { x: x + 0.24, y: y + 0.56, w: 5.4, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addText(via, { x: x + 0.24, y: y + 0.88, w: 5.4, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: MUTED, margin: 0 });
    s.addText(use, { x: x + 0.24, y: y + 1.2, w: 5.4, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color, bold: true, margin: 0 });
  });

  s.addText('业务底线：完整不丢、读数准确、端到端延迟小于 1 秒、每一帧都能回溯到采集时刻。', {
    x: M, y: 6.15, w: CONTENT_W, h: 0.35, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });

  footer(s, false);
}

/* ============ 3 业务流程五阶段 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PROCESS', '业务流程：五个阶段，两个强制分支');

  const stages = [
    ['场次准备', '建场次、录实验信息', '场次 ID'],
    ['方案与配置', '选源、配通道、下发', '采集方案'],
    ['启动与采集', '自检、一键开始', '实时数据'],
    ['监控与处置', '看曲线、处告警', '处置记录'],
    ['结束与归档', '收口、完整性报告', '场次报告']
  ];
  const bw = 2.18, gap = 0.28;
  stages.forEach(([n, d, out], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.8, bw, 1.55, { fill: i === 2 ? INK : SOFT, line: i === 2 ? INK : LINE });
    s.addText(String(i + 1), { x: x + 0.13, y: 1.9, w: 0.35, h: 0.26, fontSize: 9, fontFace: MONO, color: i === 2 ? '67E8F9' : ACCENT, margin: 0 });
    s.addText(n, { x: x + 0.13, y: 2.16, w: bw - 0.26, h: 0.34, fontSize: 12.5, fontFace: TITLE_FONT, bold: true, color: i === 2 ? PAPER : INK, margin: 0 });
    s.addText(d, { x: x + 0.13, y: 2.52, w: bw - 0.26, h: 0.4, fontSize: 8.8, fontFace: BODY_FONT, color: i === 2 ? 'D1D5DB' : INK2, margin: 0 });
    s.addText('产出 · ' + out, { x: x + 0.13, y: 2.94, w: bw - 0.26, h: 0.28, fontSize: 8.2, fontFace: BODY_FONT, color: i === 2 ? '67E8F9' : MUTED, margin: 0 });
    if (i < 4) arrow(s, x + bw + 0.03, 2.5, 0.22, 0.18);
  });

  s.addText('两个强制分支', { x: M, y: 3.7, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  box(s, M, 4.08, 5.95, 1.15, { fill: AMBER_BG, line: 'FDE68A' });
  s.addText('分支一 · 启动前自检不通过', { x: M + 0.22, y: 4.2, w: 5.5, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: AMBER, margin: 0 });
  s.addText('端口被占用、通道重名、缓冲容量不足 → 退回「方案与配置」整改，不得强行启动', {
    x: M + 0.22, y: 4.52, w: 5.5, h: 0.6, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });

  box(s, 6.78, 4.08, 5.95, 1.15, { fill: RED_BG, line: 'FECACA' });
  s.addText('分支二 · 采集判异触发告警', { x: 7.0, y: 4.2, w: 5.5, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: RED, margin: 0 });
  s.addText('按故障是否影响数据正确性分流：可恢复 → 断点续采；部分通道失效 → 降级采集，其余通道继续', {
    x: 7.0, y: 4.52, w: 5.5, h: 0.6, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });

  s.addText('上一阶段的产出物，就是下一阶段的输入物；任何阶段不通过，都不得带病进入下一阶段。', {
    x: M, y: 5.6, w: CONTENT_W, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: ACCENT, margin: 0 });

  footer(s, false);
}

/* ============ 4 阶段一 场次准备 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PHASE 1', '场次准备：一次实验一张场次卡');

  box(s, M, 1.55, 6.3, 4.9, { fill: SOFT, line: LINE });
  s.addText('场次信息（10 项）', { x: M + 0.24, y: 1.68, w: 5, h: 0.3, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  const fields = [
    ['业务领域', '飞行试验 / 座舱实验'],
    ['实验日期', '2026-08-12'],
    ['实验时段', '09:00 — 11:30'],
    ['人员信息', '飞行员、操作员'],
    ['设备信息', '飞机平台、生理仪'],
    ['实验任务', '科目代号'],
    ['任务时段', '任务内分段'],
    ['实验科目', '起飞 / 巡航 / 特技'],
    ['实验轮次', '第 3 轮'],
    ['备注信息', '天气、特殊条件']
  ];
  fields.forEach(([k, v], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + 0.24 + col * 3.05, y = 2.1 + row * 0.62;
    s.addText(k, { x, y, w: 1.2, h: 0.26, fontSize: 8.5, fontFace: BODY_FONT, color: MUTED, margin: 0 });
    s.addText(v, { x: x + 1.15, y, w: 1.9, h: 0.26, fontSize: 8.5, fontFace: BODY_FONT, color: INK2, bold: true, margin: 0 });
  });
  s.addText('场次 ID 生成后，贯穿采集、治理、评估全链路', {
    x: M + 0.24, y: 5.6, w: 5.8, h: 0.55, fontSize: 9.5, fontFace: BODY_FONT, color: ACCENT, margin: 0 });

  box(s, 7.1, 1.55, 5.62, 4.9, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('复制历史场次', { x: 7.32, y: 1.68, w: 4, h: 0.3, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  s.addText('同一科目重复实验时，不必逐项重填', { x: 7.32, y: 2.0, w: 5.2, h: 0.3, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  ['选择历史场次', '改日期、轮次、人员', '方案随场次一并复用', '生成新场次 ID'].forEach((t, i) => {
    s.addShape(pptx.ShapeType.ellipse, { x: 7.34, y: 2.5 + i * 0.55 + 0.07, w: 0.07, h: 0.07, fill: { color: '0E7490' }, line: { color: '0E7490' } });
    s.addText(t, { x: 7.52, y: 2.42 + i * 0.55, w: 4.9, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addShape(pptx.ShapeType.roundRect, { x: 7.7, y: 5.0, w: 4.4, h: 0.95, fill: { color: PAPER }, line: { color: LINE }, rectRadius: 0.05 });
  s.addText('场次卡示例', { x: 7.88, y: 5.08, w: 4.0, h: 0.24, fontSize: 8.5, fontFace: BODY_FONT, color: MUTED, margin: 0 });
  s.addText('S20260812-03 · 起飞科目 · 第 3 轮', { x: 7.88, y: 5.34, w: 4.05, h: 0.26, fontSize: 9.5, fontFace: MONO, color: '115E59', margin: 0 });
  s.addText('飞行员 张某 · AC-01 · 09:00 起', { x: 7.88, y: 5.62, w: 4.05, h: 0.24, fontSize: 8.5, fontFace: BODY_FONT, color: INK2, margin: 0 });

  footer(s, false);
}

/* ============ 5 阶段二 方案与配置 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PHASE 2', '方案与配置：三类数据源，一份方案下发');

  const cards = [
    ['遥测 / 生理', 'UDP 实时', '登记端口与组播，选通道', '实时采集，帧级解析', ACCENT],
    ['座舱音视频', 'RTSP / 文件', '登记流地址或目录', '切片 + 特征提取', GREEN],
    ['文档 / 手册', '文件', '登记目录与类型', 'OCR 与向量化', '2F5597']
  ];
  cards.forEach(([t, mode, cfg, way, color], i) => {
    const x = M + i * 4.05;
    box(s, x, 1.6, 3.85, 2.35, { fill: SOFT, line: LINE });
    s.addText(t, { x: x + 0.22, y: 1.72, w: 3.4, h: 0.34, fontSize: 14, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(mode, { x: x + 0.22, y: 2.06, w: 3.4, h: 0.26, fontSize: 9, fontFace: MONO, color, bold: true, margin: 0 });
    s.addText(cfg, { x: x + 0.22, y: 2.4, w: 3.4, h: 0.28, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addText(way, { x: x + 0.22, y: 2.7, w: 3.4, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: MUTED, margin: 0 });
    s.addShape(pptx.ShapeType.rect, { x, y: 3.2, w: 3.85, h: 0.05, fill: { color }, line: { color } });
    s.addText('采集方式可选：全量 / 增量 / 实时', { x: x + 0.2, y: 3.36, w: 3.45, h: 0.5, fontSize: 8.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('下发前自检', { x: M, y: 4.15, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const checks = ['端口是否被占用', '通道是否有重名', '缓冲容量是否足够', '同一通道是否被两个方案同时实时采集'];
  checks.forEach((t, i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 4.52 + row * 0.5;
    s.addShape(pptx.ShapeType.rect, { x, y: y + 0.08, w: 0.05, h: 0.16, fill: { color: AMBER }, line: { color: AMBER } });
    s.addText(t, { x: x + 0.16, y, w: 5.7, h: 0.3, fontSize: 9.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 5.62, CONTENT_W, 0.9, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('业务操作：方案配置完成后冻结，下发到各采集节点；各节点按同一份方案启动，方案版本与启动时刻一并记录。', {
    x: M + 0.22, y: 5.8, w: CONTENT_W - 0.44, h: 0.55, fontSize: 9.8, fontFace: BODY_FONT, color: '115E59', margin: 0 });

  footer(s, false);
}

/* ============ 6 阶段三 启动与采集 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PHASE 3', '启动与采集：一键开始，两类数据同时接入');

  const steps = [
    ['自检', '端口、通道、缓冲、重复采集四项检查'],
    ['一键开始', '操作员点“开始”，系统同时启动两类接入'],
    ['结构化', 'UDP 端口监听 + 帧解析，实时上曲线'],
    ['非结构化', '拉流 / 扫目录，切片与 OCR 并行'],
    ['写场次', '场次 ID、方案版本、开始时刻入档']
  ];
  const bw = 2.18, gap = 0.28;
  steps.forEach(([n, d], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.75, bw, 1.45, { fill: i === 1 ? INK : SOFT, line: i === 1 ? INK : LINE });
    s.addText(String(i + 1), { x: x + 0.12, y: 1.85, w: 0.35, h: 0.26, fontSize: 9, fontFace: MONO, color: i === 1 ? '67E8F9' : ACCENT, margin: 0 });
    s.addText(n, { x: x + 0.12, y: 2.12, w: bw - 0.24, h: 0.32, fontSize: 12.5, fontFace: TITLE_FONT, bold: true, color: i === 1 ? PAPER : INK, margin: 0 });
    s.addText(d, { x: x + 0.12, y: 2.5, w: bw - 0.24, h: 0.62, fontSize: 8.8, fontFace: BODY_FONT, color: i === 1 ? 'D1D5DB' : MUTED, margin: 0 });
    if (i < 4) arrow(s, x + bw + 0.03, 2.4, 0.22, 0.18);
  });

  s.addText('启动后，操作员在总控页面看到：', { x: M, y: 3.5, w: 6, h: 0.3, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  const views = [
    ['实时曲线', '各通道遥测参数按采样率滚动刷新'],
    ['生理波形', '脑电、心电等 9 类信号实时预览'],
    ['切片进度', '音视频切片完成数与切片队列'],
    ['链路状态', '各数据源连接状态与接收速率']
  ];
  views.forEach(([t, d], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 3.9 + row * 1.15;
    box(s, x, y, 5.9, 1.0, { fill: PAPER, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y, w: 0.06, h: 1.0, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: x + 0.22, y: y + 0.14, w: 1.6, h: 0.3, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: x + 0.22, y: y + 0.5, w: 5.45, h: 0.4, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, false);
}

/* ============ 7 采集控制 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CONTROL', '采集控制：四个按钮，两类数据一起管');

  const head = [
    { text: '动作', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '结构化（遥测 / 生理）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '非结构化（音视频 / 文档）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '两类共同动作', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['开始', '绑定端口 / 加入组播；启动收包与解析；建位点', '启动拉流 / 扫目录；打开首文件；建切片任务', '写场次、方案版本、开始时刻'],
    ['暂停', '停解析与入库；冻结缓冲；位点不动', '挂起读取与解码；已传分片保留', '状态置已暂停，停止计时'],
    ['继续', '先消化缓冲，再切实时；位点校验后推进', '按偏移 / 切片序号续读', '先比对位点，再继续'],
    ['结束', '关 socket、退组播；刷缓冲；写最终位点', '停流、关文件；补齐末片；出清单', '落场次汇总，置已结束']
  ];
  const body = rows.map(([a, b, cc, d]) => [
    { text: a, options: { color: ACCENT, bold: true, align: 'center', fontSize: 10.5 } },
    { text: b, options: { color: INK } },
    { text: cc, options: { color: INK } },
    { text: d, options: { color: MUTED } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.5, w: CONTENT_W, colW: [1.1, 5.0, 4.4, 1.6],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 8.8, valign: 'middle',
    rowH: 0.82, autoPage: false, margin: 0.05
  });

  box(s, M, 6.42, CONTENT_W, 0.5, { fill: 'FEF2F2', line: 'FECACA' });
  s.addText('业务规则：暂停超过 60 秒自动转“降级”——继续收包、只停入库，避免静默丢数；已结束是终态，续采需新建场次。', {
    x: M + 0.22, y: 6.54, w: CONTENT_W - 0.44, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: RED, margin: 0 });

  footer(s, false);
}

/* ============ 8 事件标记 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'EVENT MARK', '事件标记：业务时刻一键留痕');

  const scenes = ['起飞', '进入特技', '告警出现', '科目切换', '飞行员报告异常'];
  s.addText('业务场景', { x: M, y: 1.55, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  scenes.forEach((t, i) => {
    const x = M + i * 2.45;
    box(s, x, 1.95, 2.25, 0.6, { fill: SOFT, line: LINE });
    s.addText(t, { x, y: 2.1, w: 2.25, h: 0.3, fontSize: 10, fontFace: BODY_FONT, bold: true, color: INK, align: 'center', margin: 0 });
  });

  s.addText('怎么标记', { x: M, y: 2.9, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const steps = [
    ['触发', '鼠标点击面板按钮，或按快捷键 F9，不打断采集'],
    ['双时标', '记录客户端时刻与服务端时刻，偏差用于校准'],
    ['绑定位点', '快照各通道当前序号与时标，可定位到帧'],
    ['入事件表', '写库并进入统一时间轴，供回放与复盘']
  ];
  steps.forEach(([t, d], i) => {
    const y = 3.24 + i * 0.78;
    box(s, M, y, 6.0, 0.7, { fill: SOFT, line: LINE });
    s.addText(String(i + 1), { x: M + 0.18, y: y + 0.18, w: 0.35, h: 0.3, fontSize: 10, fontFace: MONO, color: ACCENT, margin: 0 });
    s.addText(t, { x: M + 0.58, y: y + 0.1, w: 1.4, h: 0.32, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: M + 0.58, y: y + 0.4, w: 5.2, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, 6.85, 2.9, 5.87, 2.72, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('标记记录字段', { x: 7.05, y: 3.02, w: 5.4, h: 0.3, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  ['event_id：标记唯一标识', 'session_id：所属场次', 'type：起飞 / 告警 / 科目切换', 'operator：操作人', 'client_ts / server_ts：双时刻', 'channel_seq：各通道位点快照'].forEach((t, i) => {
    s.addText(t, { x: 7.07, y: 3.38 + i * 0.36, w: 5.4, h: 0.3, fontSize: 9, fontFace: MONO, color: '115E59', margin: 0 });
  });

  s.addText('回放时按标记定位：选中“起飞”标记，遥测曲线、生理波形与座舱视频同时切到那一刻。', {
    x: M, y: 6.55, w: CONTENT_W, h: 0.3, fontSize: 10, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });

  footer(s, false);
}

/* ============ 9 监控与处置 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PHASE 4', '监控与处置：告警来了怎么办');

  s.addText('看什么', { x: M, y: 1.55, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const views = ['链路：连接状态、速率、丢包', '节点：CPU、内存、队列深度', '数据：通道速率、时标连续性、空值率', '参数曲线实时预览'];
  views.forEach((t, i) => {
    const y = 1.95 + i * 0.52;
    s.addShape(pptx.ShapeType.rect, { x: M, y: y + 0.08, w: 0.05, h: 0.16, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.18, y, w: 5.4, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('告警三级', { x: 6.9, y: 1.55, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  [['提示', '单帧异常、偶发乱序', '界面记录，不打断', GREEN, GREEN_BG],
   ['告警', '连续丢帧、速率下降', '声光提示，通知值班', AMBER, AMBER_BG],
   ['严重', '心跳中断、链路无数据', '自动挂起该通道', RED, RED_BG]].forEach(([t, c, a, fg, bg], i) => {
    const y = 1.95 + i * 0.62;
    s.addShape(pptx.ShapeType.roundRect, { x: 6.9, y, w: 0.72, h: 0.44, fill: { color: bg }, line: { color: bg }, rectRadius: 0.05 });
    s.addText(t, { x: 6.9, y: y + 0.1, w: 0.72, h: 0.26, fontSize: 9, fontFace: BODY_FONT, bold: true, color: fg, align: 'center', margin: 0 });
    s.addText(c, { x: 7.75, y: y - 0.02, w: 2.2, h: 0.28, fontSize: 8.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addText(a, { x: 7.75, y: y + 0.24, w: 4.8, h: 0.26, fontSize: 8.8, fontFace: BODY_FONT, color: MUTED, margin: 0 });
  });

  s.addText('两条处置路径', { x: M, y: 4.2, w: 5, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  box(s, M, 4.58, 5.95, 1.6, { fill: SOFT, line: LINE });
  s.addText('路径一 · 断点续采（可恢复）', { x: M + 0.22, y: 4.7, w: 5.5, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
  s.addText('读位点 → 补传缓冲 → 接入实时流 → 唯一约束去重', { x: M + 0.22, y: 5.02, w: 5.5, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  s.addText('结论：补回条数、缺失条数与缺失区间，如实列出', { x: M + 0.22, y: 5.32, w: 5.5, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: AMBER, bold: true, margin: 0 });
  s.addText('断源演练按不同中断时长分别验证补回率', { x: M + 0.22, y: 5.62, w: 5.5, h: 0.4, fontSize: 8.5, fontFace: BODY_FONT, color: MUTED, margin: 0 });

  box(s, 6.78, 4.58, 5.95, 1.6, { fill: SOFT, line: LINE });
  s.addText('路径二 · 降级采集（部分通道失效）', { x: 7.0, y: 4.7, w: 5.5, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: AMBER, margin: 0 });
  s.addText('失效通道挂起，其余通道继续采集', { x: 7.0, y: 5.02, w: 5.5, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  s.addText('避免为单个通道故障中断整场实验', { x: 7.0, y: 5.32, w: 5.5, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: AMBER, bold: true, margin: 0 });
  s.addText('失效通道在报告中单独列出，恢复后按位点补采', { x: 7.0, y: 5.62, w: 5.5, h: 0.4, fontSize: 8.5, fontFace: BODY_FONT, color: MUTED, margin: 0 });

  footer(s, false);
}

/* ============ 10 阶段五 结束与归档 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PHASE 5', '结束与归档：一场实验的数据收口');

  const steps = [
    ['结束动作', '结构化关 socket、退组播；非结构化停流、关文件'],
    ['刷出缓冲', '最后一帧与最后一个切片全部落库'],
    ['完整性结论', '总帧数、成功数、失败数、补回条数、缺失区间'],
    ['场次报告', '本场数据全景与质量概览'],
    ['归档', '数据入库，原始报文与切片入对象存储']
  ];
  const bw = 2.18, gap = 0.28;
  steps.forEach(([n, d], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.75, bw, 1.6, { fill: i === 4 ? INK : SOFT, line: i === 4 ? INK : LINE });
    s.addText(String(i + 1), { x: x + 0.13, y: 1.85, w: 0.35, h: 0.26, fontSize: 9, fontFace: MONO, color: i === 4 ? '67E8F9' : ACCENT, margin: 0 });
    s.addText(n, { x: x + 0.13, y: 2.12, w: bw - 0.26, h: 0.34, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: i === 4 ? PAPER : INK, margin: 0 });
    s.addText(d, { x: x + 0.13, y: 2.52, w: bw - 0.26, h: 0.72, fontSize: 8.5, fontFace: BODY_FONT, color: i === 4 ? 'D1D5DB' : MUTED, margin: 0 });
    if (i < 4) arrow(s, x + bw + 0.03, 2.45, 0.22, 0.18);
  });

  s.addText('归档后的数据长什么样', { x: M, y: 3.6, w: 6, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const head = [
    { text: '数据', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '存放', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '业务用途', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['遥测与生理（结构化）', '资料集 / 时序表，带 μs 时标', '曲线回放、飞行评估'],
    ['音视频切片与特征', '对象存储 + 特征表', '行为分析、训练复盘'],
    ['文档与 OCR 结果', '对象存储 + 向量库', '知识检索、问答'],
    ['原始报文与日志', '对象存储，按场次归档', '问题定位、证据留存']
  ];
  const body = rows.map(r => [
    { text: r[0], options: { color: INK, bold: true } },
    { text: r[1], options: { color: INK2 } },
    { text: r[2], options: { color: MUTED } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 4.0, w: CONTENT_W, colW: [4.2, 4.6, 3.3],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 9.5, valign: 'middle',
    rowH: 0.52, autoPage: false, margin: 0.06
  });

  s.addText('业务规则：已结束是终态。若同一场次需要继续采集，必须新建场次并关联原场次，形成“续场”关系。', {
    x: M, y: 6.6, w: CONTENT_W, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: AMBER, margin: 0 });

  footer(s, false);
}

/* ============ 11 数据全景 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'DATA VIEW', '一场实验的数据全景：一条时间轴，三类数据');

  const lane1 = ['遥测帧 → 解析 → 时序记录 → 曲线回放'];
  const lane2 = ['生理帧 → 解析 → 波形记录 → 负荷评估'];
  const lane3 = ['视频流 → 切片 → 特征 → 行为分析'];
  const lane4 = ['文档 → OCR → 向量 → 知识检索'];

  s.addText('结构化', { x: M, y: 1.55, w: 1.2, h: 0.3, fontSize: 9, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
  s.addText('非结构化', { x: M, y: 4.15, w: 1.2, h: 0.3, fontSize: 9, fontFace: BODY_FONT, bold: true, color: GREEN, margin: 0 });

  const lanes = [
    { y: 1.95, items: lane1, color: ACCENT },
    { y: 2.85, items: lane2, color: '2F5597' },
    { y: 4.55, items: lane3, color: GREEN },
    { y: 5.45, items: lane4, color: AMBER }
  ];
  lanes.forEach(({ y, items, color }) => {
    const bw = 2.28, gap = 0.32;
    items[0].split(' → ').forEach((seg, i) => {
      const x = 2.1 + i * (bw + gap);
      box(s, x, y, bw, 0.68, { fill: SOFT, line: color });
      s.addText(seg, { x, y: y + 0.2, w: bw, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: INK, align: 'center', margin: 0 });
      if (i < 3) arrow(s, x + bw + 0.08, y + 0.26, 0.16, 0.16);
    });
  });

  s.addText('关联方式', { x: M, y: 6.15, w: 3, h: 0.3, fontSize: 11, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  s.addText('结构化带 sample_ts（μs），切片带起止时刻，全部挂同一 session_id——回放时拖动时间轴，曲线、波形与视频同步走。', {
    x: M, y: 6.5, w: CONTENT_W, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color: ACCENT, margin: 0 });

  footer(s, false);
}

/* ============ 12 角色与界面 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'ROLES', '三个业务角色，各自看到什么');

  const cards = [
    ['采集操作员', ['场次管理与复制', '一键开始 / 暂停 / 继续 / 结束', '事件标记（按钮 / F9）', '实时曲线与告警处置', '断点续采确认'], ACCENT],
    ['数据管理员', ['数据源与端口登记', '通道台账与帧模板', '采集方案编排与下发', '自检与冲突检查', '备份与归档策略'], GREEN],
    ['分析 / 审核人员', ['按场次检索数据', '时间轴联动回放', '按事件标记定位', '数据申请与下载', '完整性结论核对'], '2F5597']
  ];
  cards.forEach(([t, items, color], i) => {
    const x = M + i * 4.05;
    box(s, x, 1.6, 3.85, 4.3, { fill: SOFT, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y: 1.6, w: 3.85, h: 0.07, fill: { color }, line: { color } });
    s.addText(t, { x: x + 0.22, y: 1.8, w: 3.4, h: 0.36, fontSize: 14.5, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    items.forEach((item, k) => {
      s.addShape(pptx.ShapeType.ellipse, { x: x + 0.24, y: 2.42 + k * 0.55 + 0.07, w: 0.07, h: 0.07, fill: { color }, line: { color } });
      s.addText(item, { x: x + 0.42, y: 2.34 + k * 0.55, w: 3.2, h: 0.34, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
    });
  });

  box(s, M, 6.1, CONTENT_W, 0.72, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('权限沿用平台 Sa-Token 与项目权限；所有采集动作写审计日志，标记写入后不可修改，全程可追溯。', {
    x: M + 0.24, y: 6.3, w: CONTENT_W - 0.48, h: 0.35, fontSize: 9.5, fontFace: BODY_FONT, color: '115E59', margin: 0 });

  footer(s, false);
}

/* ============ 13 验收 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'ACCEPTANCE', '验收口径：数据对得上、说得清、找得到');

  const kpis = [['＜ 1s', '端到端时延'], ['≥ 99%', '中断补回率'], ['0 重复', '落库去重后'], ['≤ 3 层', '采集菜单深度'], ['≥ 20 人', '并发访问']];
  kpis.forEach(([v, l], i) => {
    const x = M + i * 2.45;
    box(s, x, 1.6, 2.25, 1.15, { fill: SOFT, line: LINE });
    s.addText(v, { x: x + 0.12, y: 1.72, w: 2.0, h: 0.45, fontSize: 19, fontFace: TITLE_FONT, bold: true, color: ACCENT, align: 'center', margin: 0 });
    s.addText(l, { x: x + 0.12, y: 2.2, w: 2.0, h: 0.3, fontSize: 9, fontFace: BODY_FONT, color: MUTED, align: 'center', margin: 0 });
  });

  const items = [
    ['功能验收', '一场完整场次现场演示：准备 → 配置 → 开始 → 暂停 / 继续 → 标记 → 结束 → 归档，全流程走通'],
    ['数据验收', '通道读数与设备面板一致；帧计数连续；缺失区间可列清单，不允许“无法解释的缺口”'],
    ['回溯验收', '选中任意事件标记，曲线、波形与座舱视频同步切到对应时刻'],
    ['性能验收', '时延、补回率、重复率、并发四项达标，测试记录完整可复算'],
    ['文档验收', '接口登记表、通道台账、联调报告、场次报告、性能测试报告齐备']
  ];
  items.forEach(([t, d], i) => {
    const y = 3.1 + i * 0.62;
    s.addShape(pptx.ShapeType.rect, { x: M, y: y + 0.06, w: 0.05, h: 0.18, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.18, y: y - 0.02, w: 1.5, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: M + 1.75, y: y - 0.02, w: 10.1, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, false);
}

/* ============ 14 结尾 ============ */
{
  const s = base(pptx.addSlide(), true);
  s.addText('SUMMARY', { x: M, y: 1.3, w: 6, h: 0.28, fontSize: 11, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0 });
  s.addText('一场实验，一条链路，\n每一帧都可回溯。', {
    x: M, y: 1.7, w: 10.5, h: 1.5, fontSize: 34, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0 });

  const points = [
    ['01', '五阶段流程：场次准备 → 方案配置 → 启动采集 → 监控处置 → 结束归档'],
    ['02', '两类数据：结构化实时上曲线，非结构化切片归档，同一时间轴关联'],
    ['03', '四动作控制：开始 / 暂停 / 继续 / 结束，同时管住两类数据'],
    ['04', '可靠性兜底：三级告警、断点续采、事件标记，缺失区间可列清单']
  ];
  points.forEach(([no, t], i) => {
    const y = 3.7 + i * 0.6;
    s.addText(no, { x: M, y, w: 0.55, h: 0.3, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(t, { x: M + 0.6, y: y - 0.03, w: 11.2, h: 0.34, fontSize: 12.5, fontFace: BODY_FONT, color: 'E5E7EB', margin: 0 });
  });

  s.addShape(pptx.ShapeType.rect, { x: M, y: 6.15, w: 0.06, h: 0.5, fill: { color: ACCENT }, line: { color: ACCENT } });
  s.addText('数据完整性是底线：不丢、不重、可证明。', {
    x: M + 0.25, y: 6.22, w: 10, h: 0.38, fontSize: 14, fontFace: TITLE_FONT, bold: true, color: PAPER, margin: 0 });

  s.addText('座舱数据采集 · 业务方案', { x: M, y: SLIDE_H - 0.55, w: 7, h: 0.25, fontSize: 9, fontFace: BODY_FONT, color: '6B7280', margin: 0 });
  s.addText(String(pageNo + 1), { x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.55, w: 0.6, h: 0.25, fontSize: 9, fontFace: BODY_FONT, color: '6B7280', align: 'right', margin: 0 });
}

const out = '/Users/wangwei/IdeaProjects/HKBDST2026/座舱数据采集业务方案.pptx';
pptx.writeFile({ fileName: out }).then(() => console.log('OK', out));
