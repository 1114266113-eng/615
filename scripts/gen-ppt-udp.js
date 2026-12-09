/**
 * UDP 实时数据采集方案 PPT
 */
const pptxgen = require('pptxgenjs');

const pptx = new pptxgen();
pptx.layout = 'LAYOUT_WIDE';
pptx.author = 'HKBDST2026';
pptx.title = 'UDP 实时数据采集方案';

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

let pageNo = 1;

function footer(slide, n, dark) {
  pageNo += 1;
  slide.addText('HKBDST2026 · UDP 实时数据采集方案', {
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

function arrowRight(s, x, y, w = 0.34, h = 0.22) {
  s.addShape(pptx.ShapeType.rightArrow, {
    x, y, w, h, fill: { color: '9CA3AF' }, line: { color: '9CA3AF' }
  });
}

/* ============ 1 封面 ============ */
{
  const s = base(pptx.addSlide(), true);

  // 报文流装饰：一排小方块由外向端口汇聚
  const dots = [];
  for (let r = 0; r < 4; r++) {
    for (let c = 0; c < 9; c++) {
      dots.push([c, r]);
    }
  }
  dots.forEach(([c, r]) => {
    const alpha = 20 + c * 8;
    s.addShape(pptx.ShapeType.rect, {
      x: 9.0 + c * 0.36, y: 1.9 + r * 0.42, w: 0.2, h: 0.12,
      fill: { color: ACCENT, transparency: Math.max(15, 80 - alpha) },
      line: { color: ACCENT, transparency: 100 }
    });
  });
  s.addShape(pptx.ShapeType.roundRect, {
    x: 12.35, y: 2.6, w: 0.62, h: 1.5,
    fill: { color: ACCENT, transparency: 20 }, line: { color: ACCENT }
  });
  s.addText('PORT', {
    x: 12.35, y: 4.2, w: 0.62, h: 0.22,
    fontSize: 8, fontFace: MONO, color: '9CA3AF', align: 'center', margin: 0
  });

  s.addText('技术方案 · 实时采集', {
    x: M, y: 1.85, w: 8, h: 0.3,
    fontSize: 12, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0
  });
  s.addText('UDP 实时数据采集方案', {
    x: M, y: 2.25, w: 9.2, h: 0.95,
    fontSize: 42, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2.5, margin: 0
  });
  s.addText('从设备出数到平台落库的一条完整链路', {
    x: M, y: 3.28, w: 9, h: 0.42,
    fontSize: 17, fontFace: TITLE_FONT, color: 'D1D5DB', margin: 0
  });

  const stats = [
    ['< 1s', '端到端延迟红线'],
    ['6 步', '报文集解析'],
    ['3 级', '异常告警'],
    ['0 丢失', '目标：可证明完整']
  ];
  stats.forEach(([v, label], i) => {
    s.addText(v, {
      x: M + i * 2.45, y: 4.65, w: 2.2, h: 0.55,
      fontSize: 26, fontFace: TITLE_FONT, bold: true, color: PAPER, margin: 0
    });
    s.addText(label, {
      x: M + i * 2.45, y: 5.2, w: 2.3, h: 0.3,
      fontSize: 10.5, fontFace: BODY_FONT, color: '9CA3AF', margin: 0
    });
  });

  s.addText('适用：航电遥测 · 生理信号 · 飞行员行为数据', {
    x: M, y: 6.25, w: 9, h: 0.3,
    fontSize: 11, fontFace: BODY_FONT, color: '6B7280', margin: 0
  });
}

/* ============ 2 为什么用 UDP 与代价 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'WHY UDP', 'UDP 的取舍：用可靠性换时延');

  const head = [
    { text: 'UDP 特性', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '带来的问题', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '采集侧的处理', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['无连接、无握手', '发送即走，链路异常不会立刻暴露', '心跳 + 数据面双判据检测中断'],
    ['不保证送达', '网络拥塞或缓冲满时静默丢包', '序号连续性检查、丢帧统计、丢包率告警'],
    ['不保证顺序', '多路径或调度导致乱序到达', '按序号滑动窗口重排，超时窗口判定丢帧'],
    ['报文边界天然保留', '不存在 TCP 粘包，但需防错位', '同步字 + 帧长双校验，错位即丢弃并定位'],
    ['开销小、时延低', '适合高频遥测与生理信号', '独立线程组 + 有界队列 + 批量异步分发']
  ];
  const body = rows.map(([a, b, c]) => [
    { text: a, options: { color: INK, bold: true } },
    { text: b, options: { color: INK2 } },
    { text: c, options: { color: '115E59' } }
  ]);

  s.addTable([head, ...body], {
    x: M, y: 1.62, w: CONTENT_W,
    colW: [3.2, 4.3, 4.6],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 11, valign: 'middle',
    rowH: 0.72, autoPage: false, margin: 0.1
  });

  box(s, M, 5.85, CONTENT_W, 0.85, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('UDP 不是“不可靠协议不可用”，而是把可靠性从传输层上移到采集层：由序号、位点与环形缓冲共同保证不丢、不重、可证明。', {
    x: M + 0.25, y: 6.05, w: CONTENT_W - 0.5, h: 0.45,
    fontSize: 11.5, fontFace: BODY_FONT, color: '115E59', margin: 0
  });

  footer(s, 2, false);
}


/* ============ 业务对接 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'ONBOARDING', '业务对接：从拿到 ICD 到上线');

  const rows = [
    ['01', '接口登记', '登记协议（UDP 单播 / 组播）、IP 与端口、组播组、接收网卡、标称频率', '接口 ID + 连接参数', ACCENT],
    ['02', '通道映射', '按 ICD 逐条录入：通道名、位域、数据类型、系数、量程、单位、采样率', '通道台账', ACCENT],
    ['03', '模板配置', '把通道绑定到帧模板：同步字、帧长、帧计数、时标位置、校验方式', '帧模板', GREEN],
    ['04', '网络开通', '交换机开 IGMP、防火墙放行端口、采集机绑定网卡、设备与服务器时钟同步', '网络开通单', AMBER],
    ['05', '联调验证', '模拟源连发 30 分钟：看丢帧与错帧、比对设备面板读数、打事件标记验证回溯', '联调报告', RED]
  ];
  rows.forEach(([no, name, desc, out, color], i) => {
    const y = 1.56 + i * 1.0;
    box(s, M, y, CONTENT_W, 0.9, { fill: SOFT, line: LINE });
    s.addText(no, { x: M + 0.18, y: y + 0.24, w: 0.5, h: 0.3, fontSize: 11, fontFace: MONO, color, bold: true, margin: 0 });
    s.addText(name, { x: M + 0.72, y: y + 0.22, w: 1.55, h: 0.32, fontSize: 12.5, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(desc, { x: M + 2.35, y: y + 0.2, w: 6.6, h: 0.56, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addShape(pptx.ShapeType.roundRect, { x: M + 9.25, y: y + 0.28, w: 2.5, h: 0.34, fill: { color: PAPER }, line: { color: LINE }, rectRadius: 0.05 });
    s.addText(out, { x: M + 9.25, y: y + 0.34, w: 2.5, h: 0.24, fontSize: 9, fontFace: BODY_FONT, color, bold: true, align: 'center', margin: 0 });
  });

  box(s, M, 6.54, CONTENT_W, 0.42, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('对接合格判定：连续 30 分钟无丢帧、通道读数与设备面板一致、事件标记能在回放中定位到帧', {
    x: M + 0.22, y: 6.63, w: CONTENT_W - 0.44, h: 0.26,
    fontSize: 9.5, fontFace: BODY_FONT, color: '115E59', margin: 0
  });

  footer(s, 0, false);
}

/* ============ 3 端到端链路 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PIPELINE', '端到端链路与延迟预算');

  const stages = [
    ['设备出数', '50ms', '源端推送'],
    ['协议解析', '100ms', '零拷贝 + 预编译模板'],
    ['中转分发', '100ms', '批量窗口 20ms'],
    ['流处理', '100ms', '增量计算'],
    ['存储/推送', '300ms', 'WebSocket 500ms 推变化量']
  ];

  const bw = 2.16, gap = 0.28;
  stages.forEach(([name, t, desc], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.85, bw, 1.75, { fill: i === 4 ? INK : SOFT, line: i === 4 ? INK : LINE });
    s.addText(name, {
      x: x + 0.15, y: 2.0, w: bw - 0.3, h: 0.32,
      fontSize: 13, fontFace: TITLE_FONT, bold: true,
      color: i === 4 ? PAPER : INK, align: 'center', margin: 0
    });
    s.addText(t, {
      x: x + 0.15, y: 2.38, w: bw - 0.3, h: 0.5,
      fontSize: 22, fontFace: TITLE_FONT, bold: true,
      color: i === 4 ? '67E8F9' : ACCENT, align: 'center', margin: 0
    });
    s.addText(desc, {
      x: x + 0.12, y: 2.98, w: bw - 0.24, h: 0.45,
      fontSize: 9.5, fontFace: BODY_FONT,
      color: i === 4 ? 'D1D5DB' : MUTED, align: 'center', margin: 0
    });
    if (i < 4) arrowRight(s, x + bw + 0.03, 2.62, 0.22, 0.2);
  });

  // 延迟合计条
  s.addText('合计 650ms', {
    x: M, y: 3.85, w: 2.4, h: 0.4,
    fontSize: 15, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0
  });
  s.addText('红线 1000ms，余量 35%', {
    x: M + 2.35, y: 3.93, w: 3.6, h: 0.3,
    fontSize: 11, fontFace: BODY_FONT, color: MUTED, margin: 0
  });

  s.addShape(pptx.ShapeType.rect, { x: M, y: 4.3, w: 11.4, h: 0.16, fill: { color: 'E5E7EB' }, line: { color: 'E5E7EB' } });
  s.addShape(pptx.ShapeType.rect, { x: M, y: 4.3, w: 11.4 * 0.65, h: 0.16, fill: { color: ACCENT }, line: { color: ACCENT } });
  s.addText('650ms', { x: M + 11.4 * 0.65 - 0.75, y: 4.55, w: 0.7, h: 0.25, fontSize: 9, fontFace: BODY_FONT, color: ACCENT, align: 'right', margin: 0 });
  s.addText('1000ms', { x: M + 11.4 - 0.55, y: 4.55, w: 0.9, h: 0.25, fontSize: 9, fontFace: BODY_FONT, color: AMBER, margin: 0 });

  // 三条保障
  const guards = [
    ['资源独占', '采集与中转绑定独立 CPU 核组与网卡队列，不与批任务争用'],
    ['全链路追踪', '消息头携带 trace id，各环节记到达时间，堆积可定位到段'],
    ['旁路监控', '指标统计走旁路采样，不占用主链路']
  ];
  guards.forEach(([t, d], i) => {
    const x = M + i * 4.05;
    box(s, x, 5.15, 3.85, 1.15, { fill: PAPER, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y: 5.15, w: 0.06, h: 1.15, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: x + 0.2, y: 5.28, w: 3.5, h: 0.28, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: x + 0.2, y: 5.62, w: 3.5, h: 0.55, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, 3, false);
}

/* ============ 4 接入方式 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'INGEST', '三种接入方式怎么选');

  const cards = [
    ['单播', 'Unicast', '点对点：一台生理仪对应一个端口', ['bind(ip, port)', '每设备独立端口', '适合仪器直连'], ACCENT],
    ['组播', 'Multicast', '一对多：遥测总线被多个消费者订阅', ['joinMulticastGroup()', '指定接收网卡', '适合航电总线'], GREEN],
    ['广播', 'Broadcast', '同网段发现，一般不用于生产采集', ['setBroadcast(true)', '易被防火墙拦截', '仅做设备发现'], AMBER]
  ];

  cards.forEach(([name, en, desc, items, color], i) => {
    const x = M + i * 4.05;
    box(s, x, 1.62, 3.85, 2.7, { fill: SOFT, line: LINE });
    s.addText(en.toUpperCase(), { x: x + 0.22, y: 1.74, w: 3.4, h: 0.22, fontSize: 9, fontFace: BODY_FONT, color: MUTED, bold: true, charSpacing: 1.5, margin: 0 });
    s.addText(name, { x: x + 0.22, y: 1.98, w: 3.4, h: 0.4, fontSize: 19, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(desc, { x: x + 0.22, y: 2.42, w: 3.4, h: 0.55, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
    items.forEach((t, k) => {
      s.addShape(pptx.ShapeType.ellipse, { x: x + 0.24, y: 3.12 + k * 0.36 + 0.06, w: 0.07, h: 0.07, fill: { color }, line: { color } });
      s.addText(t, { x: x + 0.42, y: 3.04 + k * 0.36, w: 3.2, h: 0.28, fontSize: 9.5, fontFace: MONO, color: INK2, margin: 0 });
    });
  });

  s.addText('工程要点', { x: M, y: 4.55, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: AMBER, margin: 0 });

  const notes = [
    ['端口分段规划', '按设备类型/通道段分配端口区间，避免冲突；方案下发前做端口占用检查'],
    ['接收缓冲', '调大 SO_RCVBUF，降低突发流量下的内核丢包'],
    ['网卡与队列', '多网卡时指定接收网卡；组播必须显式绑定网卡，否则可能收不到'],
    ['多实例', '同一组播组可由多实例订阅，但同一通道只允许一个实例落库（分片租约）']
  ];
  notes.forEach(([t, d], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 4.95 + row * 0.82;
    s.addShape(pptx.ShapeType.rect, { x, y: y + 0.05, w: 0.05, h: 0.2, fill: { color: AMBER }, line: { color: AMBER } });
    s.addText(t, { x: x + 0.16, y, w: 2.0, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: x + 1.95, y: y + 0.01, w: 4.05, h: 0.45, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, 4, false);
}

/* ============ 5 帧结构 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'FRAME', '报文长什么样：以 0xEB90 帧为例');

  const segs = [
    ['同步字', '2 B', '0xEB90', 1.5, INK],
    ['帧长', '2 B', '整帧字节数', 1.5, INK2],
    ['帧计数', '4 B', '序号，用于判丢', 1.7, ACCENT],
    ['采样时标', '8 B', 'μs 级', 2.1, ACCENT],
    ['遥测参数区', '16 bit × N', '每个参数附 1 bit 有效位', 5.4, GREEN]
  ];

  let x = M;
  segs.forEach(([name, size, note, w, color], i) => {
    s.addShape(pptx.ShapeType.rect, {
      x, y: 2.15, w: w, h: 1.0,
      fill: { color: i >= 3 ? 'F0FDFA' : SOFT },
      line: { color: color, width: 1 }
    });
    s.addText(name, { x: x + 0.06, y: 2.3, w: w - 0.12, h: 0.3, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: INK, align: 'center', margin: 0 });
    s.addText(size, { x: x + 0.06, y: 2.62, w: w - 0.12, h: 0.25, fontSize: 9, fontFace: MONO, color: color, align: 'center', margin: 0 });
    s.addText(note, { x: x + 0.06, y: 2.86, w: w - 0.12, h: 0.22, fontSize: 8, fontFace: BODY_FONT, color: MUTED, align: 'center', margin: 0 });
    x += w + 0.02;
  });

  // 字节刻度
  s.addText('1 帧 = 2 + 2 + 4 + 8 + (2 × N) 字节，帧长字段用于二次校验', {
    x: M, y: 3.3, w: CONTENT_W, h: 0.3,
    fontSize: 10, fontFace: BODY_FONT, color: MUTED, margin: 0
  });

  // 解析规则
  const rules = [
    ['定界', '先找同步字 0xEB90，读帧长字段，按帧长截取整帧'],
    ['校验', '帧长与实收长度一致；可叠加 CRC / 校验和'],
    ['序号', '帧计数连续则正常；跳变则按差值计丢帧'],
    ['取值', '按模板取起始位与位宽，按字节序拼值'],
    ['换算', '工程量 = 原值 × 系数 + 偏移'],
    ['时标', '取 8 字节 μs 时标，缺失时用到达时间回填']
  ];
  rules.forEach(([t, d], i) => {
    const col = i % 3, row = Math.floor(i / 3);
    const bx = M + col * 4.05, by = 3.85 + row * 1.35;
    box(s, bx, by, 3.85, 1.15, { fill: PAPER, line: LINE });
    s.addText(String(i + 1), { x: bx + 0.18, y: by + 0.14, w: 0.4, h: 0.35, fontSize: 18, fontFace: TITLE_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(t, { x: bx + 0.62, y: by + 0.16, w: 3.0, h: 0.28, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: bx + 0.62, y: by + 0.5, w: 3.05, h: 0.55, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, 5, false);
}

/* ============ 6 解析流水线 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'PARSER', '解析六步：从原始报文到可用数据');

  const steps = [
    ['接收', 'DatagramPacket\n绑定端口 / 组播组'],
    ['定界', '同步字 + 帧长\n截取完整帧'],
    ['校验', '长度 / CRC\n失败即丢弃'],
    ['解帧', '位域模板\n拼接原始值'],
    ['换算', '系数 + 偏移\n得到工程量'],
    ['回填', 'μs 时标\n质量位']
  ];

  const bw = 1.85, gap = 0.15;
  steps.forEach(([name, desc], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.85, bw, 1.5, { fill: i === 5 ? INK : SOFT, line: i === 5 ? INK : LINE });
    s.addText(String(i + 1), { x: x + 0.14, y: 1.95, w: 0.4, h: 0.28, fontSize: 10, fontFace: MONO, color: i === 5 ? '67E8F9' : ACCENT, margin: 0 });
    s.addText(name, { x: x + 0.14, y: 2.2, w: bw - 0.28, h: 0.32, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: i === 5 ? PAPER : INK, margin: 0 });
    s.addText(desc, { x: x + 0.14, y: 2.58, w: bw - 0.28, h: 0.62, fontSize: 9, fontFace: BODY_FONT, color: i === 5 ? 'D1D5DB' : MUTED, margin: 0 });
    if (i < 5) arrowRight(s, x + bw + 0.01, 2.5, 0.13, 0.18);
  });

  // 输出结构
  s.addText('解析输出：一条标准消息', { x: M, y: 3.62, w: 6, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  const fields = [
    ['session_id', '场次'],
    ['channel_id', '通道'],
    ['sample_ts', '采样时标 μs'],
    ['ingest_ts', '到达时标'],
    ['seq', '帧序号'],
    ['value', '工程量'],
    ['quality', '有效位/校验位'],
    ['trace_id', '链路追踪号']
  ];
  fields.forEach(([k, v], i) => {
    const col = i % 4, row = Math.floor(i / 4);
    const x = M + col * 3.05, y = 4.02 + row * 0.62;
    box(s, x, y, 2.9, 0.5, { fill: 'F9FAFB', line: LINE });
    s.addText(k, { x: x + 0.12, y: y + 0.12, w: 1.4, h: 0.26, fontSize: 9, fontFace: MONO, color: ACCENT, bold: true, margin: 0 });
    s.addText(v, { x: x + 1.35, y: y + 0.12, w: 1.45, h: 0.26, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 5.45, CONTENT_W, 1.0, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('异常处理原则：解析出错只跳过当前帧，不中断整条链路', {
    x: M + 0.25, y: 5.58, w: CONTENT_W - 0.5, h: 0.3,
    fontSize: 12, fontFace: BODY_FONT, bold: true, color: AMBER, margin: 0
  });
  s.addText('同步字错位、校验失败、字段越界均记录位置与原因，解析结束后输出质量报告：总帧数、成功数、失败数、失败分布。', {
    x: M + 0.25, y: 5.92, w: CONTENT_W - 0.5, h: 0.42,
    fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0
  });

  footer(s, 6, false);
}


/* ============ 7 结构化数据举例 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'EXAMPLE · STRUCTURED', '结构化数据：一条报文怎么变成一行记录');

  // 报文原文
  box(s, M, 1.55, CONTENT_W, 1.12, { fill: '0B1220', line: '0B1220' });
  s.addText('原始报文（UDP 数据报，十六进制）', {
    x: M + 0.22, y: 1.62, w: 6, h: 0.24,
    fontSize: 8.5, fontFace: BODY_FONT, color: '9CA3AF', margin: 0
  });
  s.addText('EB 90  00 34  00 00 30 39  00 00 01 91 3C 5D 8E 44  1F 40  00 FA  00 48', {
    x: M + 0.22, y: 1.9, w: CONTENT_W - 0.44, h: 0.3,
    fontSize: 13, fontFace: MONO, color: '67E8F9', margin: 0
  });
  s.addText('同步字   帧长   帧计数              采样时标(μs)                 参数1  参数2  参数3', {
    x: M + 0.22, y: 2.24, w: CONTENT_W - 0.44, h: 0.24,
    fontSize: 8, fontFace: BODY_FONT, color: '6B7280', margin: 0
  });

  // 四步解析
  const steps = [
    ['定界', '找到 EB90，读帧长 0x0034 = 52 字节，截取整帧'],
    ['校验', '帧长与实收一致；帧计数 12345 连续'],
    ['换算', '按模板取位域，乘系数加偏移'],
    ['落库', '带 session / channel / ts 写入时序表']
  ];
  steps.forEach(([t, d], i) => {
    const w = 2.86, gap = 0.22, x = M + i * (w + gap);
    box(s, x, 2.85, w, 0.92, { fill: SOFT, line: LINE });
    s.addText(t, { x: x + 0.14, y: 2.94, w: 0.9, h: 0.26, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: x + 0.14, y: 3.22, w: w - 0.28, h: 0.5, fontSize: 8.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
    if (i < 3) arrowRight(s, x + w + 0.035, 3.22, 0.15, 0.14);
  });

  // 解析结果
  s.addText('解析结果（3 个通道）', { x: M, y: 3.95, w: 5, h: 0.28, fontSize: 11, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  const head = [
    { text: '通道', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '原始值', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '换算规则', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '结果', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '单位', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } }
  ];
  const rows = [
    ['ENG_RPM', '0x1F40（8000）', '× 0.25', '2000.0', 'rpm'],
    ['PITCH', '0x00FA（250）', '× 0.01 − 90', '−87.5', 'deg'],
    ['HEART_RATE', '0x0048（72）', '× 1', '72', 'bpm']
  ];
  const body = rows.map(r => [
    { text: r[0], options: { color: INK, bold: true, fontFace: MONO } },
    { text: r[1], options: { color: INK2, fontFace: MONO } },
    { text: r[2], options: { color: ACCENT, fontFace: MONO } },
    { text: r[3], options: { color: INK, align: 'center', bold: true } },
    { text: r[4], options: { color: MUTED, align: 'center' } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 4.3, w: CONTENT_W,
    colW: [2.5, 3.1, 3.1, 1.9, 1.5],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 10, valign: 'middle',
    rowH: 0.5, autoPage: false, margin: 0.08
  });

  box(s, M, 6.42, CONTENT_W, 0.48, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('落库一行：session_id=S20260812-03、channel_id=ENG_RPM、ts=1723456789060μs、value=2000.0、quality=1', {
    x: M + 0.22, y: 6.54, w: CONTENT_W - 0.44, h: 0.28,
    fontSize: 9.5, fontFace: MONO, color: '115E59', margin: 0
  });

  footer(s, 7, false);
}

/* ============ 8 非结构化数据举例 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'EXAMPLE · UNSTRUCTURED', '非结构化文件：怎么接入与归档');

  // 左：音视频
  box(s, M, 1.55, 5.95, 3.0, { fill: SOFT, line: LINE });
  s.addText('座舱音视频', { x: M + 0.24, y: 1.68, w: 3.2, h: 0.34, fontSize: 14, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  s.addText('RTSP 拉流 / MP4 · AVI 文件', { x: M + 0.24, y: 2.02, w: 4.6, h: 0.26, fontSize: 9, fontFace: MONO, color: ACCENT, margin: 0 });
  ['FFmpeg 解码，按关键帧对齐切 30s 片', '音频端点检测，滤除静默与座舱噪声', '提取 MFCC、音高、能量包络', '切片写对象存储，特征写特征表', '切片起止时刻对齐 μs 时间基准'].forEach((t, i) => {
    s.addShape(pptx.ShapeType.ellipse, { x: M + 0.26, y: 2.45 + i * 0.4 + 0.07, w: 0.07, h: 0.07, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.44, y: 2.37 + i * 0.4, w: 5.2, h: 0.34, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  // 右：文档
  box(s, 6.78, 1.55, 5.95, 3.0, { fill: SOFT, line: LINE });
  s.addText('领域文档', { x: 7.02, y: 1.68, w: 3.2, h: 0.34, fontSize: 14, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  s.addText('PDF · DOCX · 纸质扫描件', { x: 7.02, y: 2.02, w: 4.6, h: 0.26, fontSize: 9, fontFace: MONO, color: ACCENT, margin: 0 });
  ['文本抽取，保留章节层级', '表格识别，还原行列关系', '扫描件走 OCR，输出文字与坐标', '按段落分块并向量化', '文本、表格与向量分别入库'].forEach((t, i) => {
    s.addShape(pptx.ShapeType.ellipse, { x: 7.04, y: 2.45 + i * 0.4 + 0.07, w: 0.07, h: 0.07, fill: { color: GREEN }, line: { color: GREEN } });
    s.addText(t, { x: 7.22, y: 2.37 + i * 0.4, w: 5.2, h: 0.34, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  // 对照表
  const head = [
    { text: '类型', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '原始形态', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '处理动作', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '产物', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '存放', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['音视频', 'RTSP / MP4 / AVI', '解码、切片、特征', '切片文件 + MFCC 特征', '对象存储 + 特征表'],
    ['文档', 'PDF / DOCX / 扫描件', '抽取、OCR、向量化', '文本 + 表格 + 向量', '对象存储 + 向量库']
  ];
  const body = rows.map(r => r.map((v, i) => ({
    text: v,
    options: { color: i === 0 ? INK : INK2, bold: i === 0 }
  })));
  s.addTable([head, ...body], {
    x: M, y: 4.78, w: CONTENT_W,
    colW: [1.5, 3.0, 3.2, 2.9, 2.5],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 9, valign: 'middle',
    rowH: 0.4, autoPage: false, margin: 0.04
  });

  s.addText('注意：音视频与文档不走 UDP（走 RTSP / 文件通道）；UDP 只承载结构化报文，两类数据在平台侧用 session_id 与 file_id 关联。', {
    x: M, y: 6.5, w: CONTENT_W, h: 0.3,
    fontSize: 9, fontFace: BODY_FONT, color: AMBER, margin: 0
  });

  footer(s, 8, false);
}


/* ============ 采集控制 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CONTROL', '一个开关，两类数据：开始 / 暂停 / 继续 / 结束');

  const head = [
    { text: '动作', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '结构化数据（UDP 报文）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '非结构化数据（文件 / RTSP）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '两类都必须做', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['开始', '绑定端口 / 加入组播组；启动收包线程与解析；开始记录位点', '启动目录扫描或 RTSP 拉流；打开首个文件 / 首帧；创建切片任务', '写场次 ID、方案版本、开始时刻'],
    ['暂停', '停止解析与入库，冻结接收缓冲；位点保持不变（内核仍在收）', '挂起当前文件读取与解码；已传分片保留，不删除', '状态置“已暂停”，前端停止计时'],
    ['继续', '恢复解析；先消化缓冲数据再切实时；位点校验后推进', '从文件 offset / 切片序号续读；跳过已完成分片', '先比对位点，再继续，避免重复'],
    ['结束', '关闭 socket、退出组播组；刷出缓冲；写最终位点', '停止拉流、关闭文件；补齐最后一个切片；生成清单', '落场次汇总，状态置“已结束”']
  ];
  const body = rows.map(([a, b, c, d]) => [
    { text: a, options: { color: ACCENT, bold: true, align: 'center', fontSize: 11 } },
    { text: b, options: { color: INK } },
    { text: c, options: { color: INK } },
    { text: d, options: { color: MUTED } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.5, w: CONTENT_W,
    colW: [1.1, 5.0, 4.4, 1.6],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 8.8, valign: 'middle',
    rowH: 0.82, autoPage: false, margin: 0.05
  });

  box(s, M, 6.42, CONTENT_W, 0.5, { fill: 'FEF2F2', line: 'FECACA' });
  s.addText('最大差异：UDP 暂停后数据仍在网络上飞，只能靠接收缓冲兜底；建议暂停超过 60 秒自动转“降级”——继续收包、只停入库。', {
    x: M + 0.22, y: 6.54, w: CONTENT_W - 0.44, h: 0.28,
    fontSize: 9, fontFace: BODY_FONT, color: RED, margin: 0
  });

  footer(s, 0, false);
}

/* ============ 事件标记 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'EVENT MARK', '事件标记：把“这一刻”钉在时间轴上');

  s.addText('怎么打标记', { x: M, y: 1.55, w: 5, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  const steps = [
    ['触发', '鼠标点击面板按钮，或按快捷键（如 F9），不打断采集'],
    ['记双时标', '记录客户端时刻与服务端时刻，误差用于校准'],
    ['绑定位点', '快照各通道当前 seq / ts，标记可定位到帧'],
    ['入事件表', '写库并进入统一时间轴，供回放与复盘']
  ];
  steps.forEach(([t, d], i) => {
    const y = 1.95 + i * 0.78;
    box(s, M, y, 5.95, 0.68, { fill: SOFT, line: LINE });
    s.addText(String(i + 1), { x: M + 0.16, y: y + 0.18, w: 0.35, h: 0.28, fontSize: 10, fontFace: MONO, color: ACCENT, margin: 0 });
    s.addText(t, { x: M + 0.55, y: y + 0.16, w: 1.2, h: 0.3, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: M + 1.75, y: y + 0.14, w: 4.0, h: 0.44, fontSize: 8.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('event_id · session_id · type · operator · client_ts · server_ts · channel_seq', {
    x: M, y: 5.2, w: 5.95, h: 0.3,
    fontSize: 8.2, fontFace: MONO, color: MUTED, margin: 0
  });
  s.addText('一次按键 = 一条记录 + 一组位点快照，后续按标记回放即可复现当时场景', {
    x: M, y: 5.52, w: 5.95, h: 0.5,
    fontSize: 9, fontFace: BODY_FONT, color: ACCENT, margin: 0
  });

  // 状态机
  s.addText('采集会话状态机', { x: 6.95, y: 1.55, w: 5, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  const states = [
    ['未开始', MUTED], ['采集中', GREEN], ['已暂停', AMBER], ['已结束', INK]
  ];
  states.forEach(([t, color], i) => {
    const x = 6.95 + i * 1.42;
    box(s, x, 2.0, 1.26, 0.62, { fill: i === 1 ? 'F0FDF4' : SOFT, line: color });
    s.addText(t, { x, y: 2.16, w: 1.26, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color, align: 'center', margin: 0 });
    if (i < 3) arrowRight(s, x + 1.27, 2.22, 0.13, 0.16);
  });

  box(s, 6.95, 2.95, 5.75, 1.15, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('异常 → 续采中 → 采集中：中断判定后进入续采，补传完成才回到采集中；从异常自动重连直接续采是不允许的。', {
    x: 7.15, y: 3.08, w: 5.35, h: 0.9,
    fontSize: 8.8, fontFace: BODY_FONT, color: AMBER, margin: 0
  });

  s.addText('三条约束', { x: 6.95, y: 4.28, w: 4, h: 0.28, fontSize: 11, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  [
    '只有“采集中 / 续采中”写位点，暂停与已结束冻结位点',
    '从异常恢复必须人工确认，防止带着数据缺口继续',
    '已结束是终态，续采需新建场次并关联原场次'
  ].forEach((t, i) => {
    s.addShape(pptx.ShapeType.rect, { x: 6.97, y: 4.66 + i * 0.55, w: 0.05, h: 0.18, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: 7.14, y: 4.62 + i * 0.55, w: 5.5, h: 0.5, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, 0, false);
}

/* ============ 9 通道元数据与模板 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'METADATA', '通道元数据与解析模板');

  // 左：模板字段表
  const head = [
    { text: '模板字段', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '示例值', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '作用', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['通道名称', 'ENG_RPM', '与测点表一一对应'],
    ['数据类型', 'uint16', '决定拼值方式'],
    ['起始位 / 位宽', '32 / 16', '在帧内的位置'],
    ['字节序', '大端', '多字节拼接顺序'],
    ['线性系数 / 偏移', '0.25 / 0', '工程量换算'],
    ['量程', '0 ~ 16000', '越界标记为异常'],
    ['物理单位', 'rpm', '下游无需二次换算'],
    ['采样率', '50 Hz', '时标连续性校验基准']
  ];
  const body = rows.map(([a, b, c]) => [
    { text: a, options: { color: INK, bold: true } },
    { text: b, options: { color: ACCENT, fontFace: MONO } },
    { text: c, options: { color: INK2 } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.62, w: 7.15,
    colW: [2.1, 1.75, 3.3],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 10, valign: 'middle',
    rowH: 0.47, autoPage: false, margin: 0.08
  });

  // 右：模板与通道关系
  box(s, 8.1, 1.62, 4.6, 2.05, { fill: SOFT, line: LINE });
  s.addText('一个帧模板', { x: 8.3, y: 1.74, w: 4.2, h: 0.28, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  s.addText('对应 N 个通道', { x: 8.3, y: 2.04, w: 4.2, h: 0.5, fontSize: 17, fontFace: TITLE_FONT, bold: true, color: ACCENT, margin: 0 });
  s.addText('模板只管“怎么解”，通道只管“解出来是什么”。两者分离后，换设备只换模板，不动解析程序。', {
    x: 8.3, y: 2.62, w: 4.2, h: 0.85, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0
  });

  box(s, 8.1, 3.85, 4.6, 1.55, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('通道台账三件事', { x: 8.3, y: 3.97, w: 4.2, h: 0.28, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  ['定义：名称 / 类型 / 量程 / 单位 / 采样率', '归属：设备编号 → 飞行员 → 场次', '约束：同名不同义禁止注册'].forEach((t, i) => {
    s.addText(t, { x: 8.32, y: 4.32 + i * 0.33, w: 4.15, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, color: '115E59', margin: 0 });
  });

  s.addText('示例：同一帧内的两个通道', { x: M, y: 6.02, w: 5, h: 0.28, fontSize: 11, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  s.addText('ENG_RPM  位 32 / 宽 16 / 大端 / ×0.25 / rpm        PITCH  位 48 / 宽 16 / 大端 / ×0.01 / deg', {
    x: M, y: 6.34, w: CONTENT_W, h: 0.3,
    fontSize: 9.5, fontFace: MONO, color: MUTED, margin: 0
  });

  footer(s, 9, false);
}

/* ============ 10 线程模型与背压 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CONCURRENCY', '线程模型与背压：忙而不乱');

  const flow = [
    ['收包线程', '每个端口/组播组\n1 个接收线程'],
    ['有界队列', '容量固定\n满则丢弃并计数'],
    ['解析线程池', '按 CPU 核数\n并行解帧'],
    ['批量发送', '窗口 20ms\n不足即发'],
    ['分发/落库', '按通道路由\n异步写入']
  ];
  const bw = 1.95, gap = 0.2;
  flow.forEach(([name, desc], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.85, bw, 1.45, { fill: i === 1 ? 'FEF3C7' : SOFT, line: i === 1 ? 'FDE68A' : LINE });
    s.addText(name, { x: x + 0.12, y: 1.98, w: bw - 0.24, h: 0.3, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: INK, align: 'center', margin: 0 });
    s.addText(desc, { x: x + 0.12, y: 2.35, w: bw - 0.24, h: 0.8, fontSize: 9, fontFace: BODY_FONT, color: MUTED, align: 'center', margin: 0 });
    if (i < 4) arrowRight(s, x + bw + 0.02, 2.48, 0.16, 0.2);
  });

  s.addText('为什么这样设计', { x: M, y: 3.55, w: 5, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  const reasons = [
    ['不阻塞收包', '收包线程只做读与入队，绝不做解析和落库；解析忙不会导致内核缓冲区溢出'],
    ['不无限堆积', '队列有界，满时丢弃最旧并计入丢包指标，宁可丢也不拖垮整机'],
    ['不频繁提交', '20ms 批量窗口，避免每条一个事务；窗口到点即发，不为凑批而等待'],
    ['可水平扩展', '每个数据源独立线程组，互不影响；整机吞吐随适配器数量近似线性增长']
  ];
  reasons.forEach(([t, d], i) => {
    const y = 3.95 + i * 0.62;
    s.addShape(pptx.ShapeType.rect, { x: M, y: y + 0.06, w: 0.05, h: 0.2, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.16, y: y - 0.02, w: 2.2, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: M + 2.3, y: y - 0.02, w: 9.6, h: 0.32, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  // 容量估算
  box(s, M, 6.33, CONTENT_W, 0.5, { fill: INK, line: INK });
  s.addText('容量估算：通道数 × 采样率 × 帧长 = 带宽；按峰值 1.5 倍预留队列与磁盘写入能力', {
    x: M + 0.25, y: 6.45, w: CONTENT_W - 0.5, h: 0.3,
    fontSize: 10.5, fontFace: BODY_FONT, color: PAPER, margin: 0
  });

  footer(s, 10, false);
}

/* ============ 11 异常处理 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'RESILIENCE', '四类异常怎么判、怎么处置');

  const head = [
    { text: '异常', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '检测方法', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '处置', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '影响', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['丢包', '帧计数跳变 / 心跳超时 3 周期', '记丢帧区间，触发告警，恢复后补传', '数据有缺口', RED, RED_BG],
    ['乱序', '序号小于已处理位点', '滑动窗口重排；超窗口则按丢帧处理', '可自愈', AMBER, AMBER_BG],
    ['重复', '序号已存在（重放/补传）', '按唯一约束丢弃，只计数不落库', '可自愈', GREEN, GREEN_BG],
    ['校验失败', '帧长不符 / CRC 错 / 同步字错位', '丢弃当前帧，向后搜索下一个同步字', '单帧丢失', AMBER, AMBER_BG],
    ['时标跳变', '相邻帧时标差 > 3 倍采样周期', '标记异常帧，不参与对齐，单独统计', '影响对齐', AMBER, AMBER_BG]
  ];
  const body = rows.map(([a, b, c, d, fg, bg]) => [
    { text: a, options: { color: fg, fill: { color: bg }, bold: true, align: 'center' } },
    { text: b, options: { color: INK2 } },
    { text: c, options: { color: INK } },
    { text: d, options: { color: MUTED } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.62, w: CONTENT_W,
    colW: [1.35, 4.0, 4.9, 1.85],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 10, valign: 'middle',
    rowH: 0.62, autoPage: false, margin: 0.08
  });

  s.addText('告警分级', { x: M, y: 4.85, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });

  const levels = [
    ['提示', '单帧异常、偶发乱序', '界面记录，不打断采集', GREEN, GREEN_BG],
    ['告警', '连续丢帧、通道速率下降', '声光提示，通知值班人员', AMBER, AMBER_BG],
    ['严重', '心跳中断、整链路无数据', '自动挂起该通道，进入续采流程', RED, RED_BG]
  ];
  levels.forEach(([name, cond, act, fg, bg], i) => {
    const x = M + i * 4.05;
    box(s, x, 5.22, 3.85, 1.35, { fill: bg, line: bg });
    s.addText(name, { x: x + 0.2, y: 5.34, w: 1.2, h: 0.3, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: fg, margin: 0 });
    s.addText(cond, { x: x + 1.35, y: 5.36, w: 2.35, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addText(act, { x: x + 0.2, y: 5.75, w: 3.5, h: 0.55, fontSize: 9.5, fontFace: BODY_FONT, color: INK, margin: 0 });
  });

  footer(s, 11, false);
}

/* ============ 12 断点续采 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'RESUME', '断点续采：中断了怎么补齐');

  const steps = [
    ['中断', '心跳 3 周期\n无数据判定'],
    ['缓冲', '本地环形缓冲\n容量 + 时长双限'],
    ['恢复', '读取位点\n(last_seq, last_ts)'],
    ['补传', '缓冲数据\n按原时标回放'],
    ['去重', '唯一约束\n重复直接丢弃'],
    ['结论', '补回条数\n缺失区间']
  ];
  const bw = 1.85, gap = 0.15;
  steps.forEach(([name, desc], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.8, bw, 1.4, { fill: i === 5 ? INK : SOFT, line: i === 5 ? INK : LINE });
    s.addText(name, { x: x + 0.1, y: 1.92, w: bw - 0.2, h: 0.3, fontSize: 12.5, fontFace: TITLE_FONT, bold: true, color: i === 5 ? PAPER : INK, align: 'center', margin: 0 });
    s.addText(desc, { x: x + 0.1, y: 2.28, w: bw - 0.2, h: 0.8, fontSize: 9, fontFace: BODY_FONT, color: i === 5 ? 'D1D5DB' : MUTED, align: 'center', margin: 0 });
    if (i < 5) arrowRight(s, x + bw + 0.01, 2.4, 0.13, 0.18);
  });

  // 位点表
  s.addText('位点怎么存', { x: M, y: 3.42, w: 5, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const posHead = [
    { text: '源标识', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '分片键', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '位点值', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const posRows = [
    ['设备/数据源 ID', '通道标识 + 报文序号（UDP）', 'last_seq / last_ts'],
    ['表名', '主键区间或时间区间（数据库）', 'max(pk) / max(ts)'],
    ['文件路径', '文件（离线）', 'offset / mtime']
  ].map(r => r.map((v, i) => ({ text: v, options: { color: i === 0 ? INK : INK2, fontFace: i === 2 ? MONO : BODY_FONT } })));
  s.addTable([posHead, ...posRows], {
    x: M, y: 3.8, w: 7.2,
    colW: [2.1, 3.3, 1.8],
    border: { pt: 0.5, color: LINE },
    fontFace: BODY_FONT, fontSize: 9.5, valign: 'middle',
    rowH: 0.5, autoPage: false, margin: 0.06
  });

  // 右侧要点
  box(s, 8.05, 3.42, 4.65, 2.35, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('三条约束', { x: 8.25, y: 3.54, w: 4.3, h: 0.28, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  [
    '只有“运行中/降级”写位点，异常态冻结位点',
    '位点先确认后推进，宁重不丢，重放由幂等吸收',
    'UDP 不可回溯，中断期数据只能靠本地缓冲兜底'
  ].forEach((t, i) => {
    s.addText(t, { x: 8.27, y: 3.9 + i * 0.6, w: 4.25, h: 0.55, fontSize: 9.5, fontFace: BODY_FONT, color: '115E59', margin: 0 });
  });

  box(s, M, 6.05, CONTENT_W, 0.72, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('验收口径：补回率 ≥ 99%、重复率 = 0（去重后）、缺失区间可列清单，三者同时满足才算续采成功。', {
    x: M + 0.25, y: 6.23, w: CONTENT_W - 0.5, h: 0.35,
    fontSize: 10.5, fontFace: BODY_FONT, color: AMBER, margin: 0
  });

  footer(s, 12, false);
}

/* ============ 13 监控指标 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'OBSERVABILITY', '采集中要盯住哪些指标');

  const cols = [
    {
      title: '链路层', color: ACCENT,
      items: ['连接状态（在线/断开）', '接收速率 帧/秒', '丢包率 %', '乱序数', '传输时延 ms']
    },
    {
      title: '节点层', color: '2F5597',
      items: ['CPU 占用 %', '内存占用 %', '磁盘写入 MB/s', '队列深度（积压）', '线程池活跃数']
    },
    {
      title: '数据层', color: GREEN,
      items: ['各通道速率', '时标连续性', '空值率', '越界值数量', '校验失败率']
    }
  ];

  cols.forEach((c, i) => {
    const x = M + i * 4.05;
    box(s, x, 1.62, 3.85, 2.95, { fill: SOFT, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y: 1.62, w: 3.85, h: 0.07, fill: { color: c.color }, line: { color: c.color } });
    s.addText(c.title, { x: x + 0.22, y: 1.8, w: 3.4, h: 0.35, fontSize: 15, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    c.items.forEach((t, k) => {
      const y = 2.25 + k * 0.44;
      s.addShape(pptx.ShapeType.rect, { x: x + 0.24, y: y + 0.08, w: 0.05, h: 0.14, fill: { color: c.color }, line: { color: c.color } });
      s.addText(t, { x: x + 0.4, y, w: 3.2, h: 0.28, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
    });
  });

  s.addText('计算方式', { x: M, y: 4.72, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const calc = [
    ['秒级采样', '每秒聚合一次，避免瞬时抖动误判'],
    ['滑动窗口', '均值与波动基于 1 分钟窗口计算'],
    ['阈值分级', '黄色预警 / 红色告警，阈值可配置'],
    ['旁路统计', '指标采集不占用主接收链路']
  ];
  calc.forEach(([t, d], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 5.1 + row * 0.55;
    s.addText(t, { x, y, w: 1.6, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: x + 1.55, y, w: 4.4, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 6.35, CONTENT_W, 0.5, { fill: INK, line: INK });
  s.addText('实时曲线：WebSocket 每 500ms 推送一次变化量，前端只重绘增量点', {
    x: M + 0.25, y: 6.47, w: CONTENT_W - 0.5, h: 0.28,
    fontSize: 10.5, fontFace: BODY_FONT, color: PAPER, margin: 0
  });

  footer(s, 13, false);
}

/* ============ 14 落地路径 ============ */
{
  const s = base(pptx.addSlide(), true);

  s.addText('DELIVERY', {
    x: M, y: 1.05, w: 6, h: 0.28,
    fontSize: 11, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0
  });
  s.addText('先在一条链路上跑通，再横向扩通道', {
    x: M, y: 1.42, w: 10.5, h: 0.6,
    fontSize: 30, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 1.5, margin: 0
  });

  const phases = [
    ['P0', '一条链路', ['1 类生理信号 + 1 类遥测', '单播与组播各验一遍', '打通解析→落库→指标'], RED],
    ['P1', '可靠性', ['位点表 + 环形缓冲', '断源演练：补回率', '三级告警联调'], AMBER],
    ['P2', '规模化', ['多设备/多飞行员', '通道模板批量导入', '双实例与租约'], ACCENT]
  ];
  phases.forEach(([p, name, items, color], i) => {
    const x = M + i * 4.05;
    box(s, x, 2.55, 3.85, 2.35, { fill: '273244', line: '374151' });
    s.addText(p, { x: x + 0.22, y: 2.68, w: 1.0, h: 0.35, fontSize: 13, fontFace: MONO, bold: true, color, margin: 0 });
    s.addText(name, { x: x + 0.95, y: 2.68, w: 2.7, h: 0.35, fontSize: 14, fontFace: TITLE_FONT, bold: true, color: PAPER, margin: 0 });
    items.forEach((t, k) => {
      s.addShape(pptx.ShapeType.ellipse, { x: x + 0.26, y: 3.28 + k * 0.44 + 0.06, w: 0.07, h: 0.07, fill: { color }, line: { color } });
      s.addText(t, { x: x + 0.44, y: 3.2 + k * 0.44, w: 3.2, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: 'D1D5DB', margin: 0 });
    });
  });

  s.addText('验收指标', { x: M, y: 5.25, w: 4, h: 0.3, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: '9CA3AF', margin: 0 });

  const kpis = [
    ['< 1s', '端到端时延'],
    ['0 重复', '落库去重后'],
    ['≥ 99%', '中断补回率'],
    ['可列出', '缺失区间清单']
  ];
  kpis.forEach(([v, label], i) => {
    const x = M + i * 3.05;
    s.addText(v, { x, y: 5.62, w: 2.7, h: 0.5, fontSize: 22, fontFace: TITLE_FONT, bold: true, color: '67E8F9', margin: 0 });
    s.addText(label, { x, y: 6.12, w: 2.7, h: 0.28, fontSize: 10, fontFace: BODY_FONT, color: '9CA3AF', margin: 0 });
  });

  s.addText('HKBDST2026 · UDP 实时数据采集方案', {
    x: M, y: SLIDE_H - 0.55, w: 7, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: '6B7280', margin: 0
  });
  s.addText(String(pageNo + 1), {
    x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.55, w: 0.6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: '6B7280', align: 'right', margin: 0
  });
}

const out = '/Users/wangwei/IdeaProjects/HKBDST2026/UDP数据采集方案.pptx';
pptx.writeFile({ fileName: out }).then(() => console.log('OK', out));
