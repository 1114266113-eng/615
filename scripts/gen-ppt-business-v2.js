/**
 * 座舱数据采集方案（精简版）——5 个主题
 */
const pptxgen = require('pptxgenjs');

const pptx = new pptxgen();
pptx.layout = 'LAYOUT_WIDE';
pptx.author = 'HKBDST2026';
pptx.title = '座舱数据采集方案（精简版）';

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
  s.addText('座舱数据采集方案', { x: M, y: SLIDE_H - 0.5, w: 6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', margin: 0 });
  s.addText(String(pageNo).padStart(2, '0'), { x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.5, w: 0.6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', align: 'right', margin: 0 });
}
function box(s, x, y, w, h, o = {}) {
  s.addShape(pptx.ShapeType.roundRect, { x, y, w, h, fill: { color: o.fill || SOFT },
    line: { color: o.line || LINE }, rectRadius: o.radius === undefined ? 0.06 : o.radius });
}
function arrow(s, x, y, w = 0.2, h = 0.16) {
  s.addShape(pptx.ShapeType.rightArrow, { x, y, w, h, fill: { color: '9CA3AF' }, line: { color: '9CA3AF' } });
}

/* ============ 1 封面 ============ */
{
  const s = base(pptx.addSlide(), true);
  for (let r = 0; r < 4; r++) for (let c = 0; c < 9; c++) {
    s.addShape(pptx.ShapeType.rect, { x: 9.0 + c * 0.36, y: 1.9 + r * 0.42, w: 0.2, h: 0.12,
      fill: { color: ACCENT, transparency: Math.max(20, 70 - c * 6) }, line: { color: ACCENT, transparency: 100 } });
  }
  s.addText('座舱数据采集', {
    x: M, y: 2.2, w: 9.4, h: 0.8, fontSize: 44, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0 });
  s.addText('方案说明', {
    x: M, y: 3.0, w: 9.4, h: 0.6, fontSize: 28, fontFace: TITLE_FONT, bold: true, color: 'D1D5DB', charSpacing: 1.5, margin: 0 });

  const topics = ['UDP 怎么对接', '结构化数据怎么获取', '非结构化文件怎么接入', '采集进度控制', '事件标记与异常续采'];
  topics.forEach((t, i) => {
    const x = M + (i % 2) * 6.1, y = 4.1 + Math.floor(i / 2) * 0.62;
    s.addText(String(i + 1).padStart(2, '0'), { x, y, w: 0.5, h: 0.3, fontSize: 11, fontFace: MONO, color: ACCENT, bold: true, margin: 0 });
    s.addText(t, { x: x + 0.55, y, w: 5.2, h: 0.3, fontSize: 13, fontFace: BODY_FONT, color: 'E5E7EB', margin: 0 });
  });

  s.addText('依据技术方案 7.2.3 座舱数据采集 · 技术协议书', {
    x: M, y: 6.4, w: 9, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: '6B7280', margin: 0 });
}

/* ============ 2 UDP 怎么对接 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '01 · ONBOARDING', 'UDP 怎么对接：五步');

  const steps = [
    ['接口登记', '协议、IP、端口、组播组、网卡、标称频率'],
    ['通道映射', '按 ICD 录入通道名、位域、类型、系数、量程、单位、采样率'],
    ['模板配置', '同步字、帧长、帧计数、时标位置、校验方式'],
    ['网络开通', 'IGMP、防火墙、网卡绑定、NTP/PTP 同步'],
    ['联调验证', '模拟源 30 分钟 + 设备比对 + 断源演练']
  ];
  const bw = 2.3, gap = 0.18;
  steps.forEach(([n, d], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.75, bw, 2.15, { fill: i === 4 ? INK : SOFT, line: i === 4 ? INK : LINE });
    s.addText(String(i + 1), { x: x + 0.14, y: 1.86, w: 0.35, h: 0.26, fontSize: 9.5, fontFace: MONO, color: i === 4 ? '67E8F9' : ACCENT, margin: 0 });
    s.addText(n, { x: x + 0.14, y: 2.16, w: bw - 0.28, h: 0.34, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: i === 4 ? PAPER : INK, margin: 0 });
    s.addText(d, { x: x + 0.14, y: 2.6, w: bw - 0.28, h: 1.15, fontSize: 9, fontFace: BODY_FONT, color: i === 4 ? 'D1D5DB' : INK2, margin: 0 });
    if (i < 4) arrow(s, x + bw + 0.035, 2.7, 0.11, 0.14);
  });

  s.addText('每一步有产出物：接口登记表 → 通道台账 → 帧模板 → 开通确认单 → 联调报告', {
    x: M, y: 4.15, w: CONTENT_W, h: 0.3, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });

  box(s, M, 4.65, CONTENT_W, 1.25, { fill: 'FEF2F2', line: 'FECACA' });
  s.addText('对接合格判定', { x: M + 0.24, y: 4.77, w: 3, h: 0.28, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: RED, margin: 0 });
  s.addText('连续 30 分钟无丢帧；通道读数与设备面板一致；事件标记能在回放中定位到帧', {
    x: M + 0.24, y: 5.1, w: CONTENT_W - 0.48, h: 0.35, fontSize: 9.8, fontFace: BODY_FONT, color: INK2, margin: 0 });

  box(s, M, 6.05, CONTENT_W, 0.55, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('最易踩的坑：交换机未开 IGMP 组播收不到；时钟不同步 μs 时标对不上；端口被占用绑定失败', {
    x: M + 0.22, y: 6.18, w: CONTENT_W - 0.44, h: 0.28, fontSize: 9.2, fontFace: BODY_FONT, color: AMBER, margin: 0 });

  footer(s, false);
}

/* ============ 3 三类登记信息 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '01 · ONBOARDING', 'UDP 对接：三类登记信息');

  const cols = [
    ['接口级 · 怎么连', ['接口名称 / 协议类型', '源地址 / 接收端口', '组播组 / 接收网卡', '标称频率 / 数据方向'], ACCENT],
    ['通道级 · 是什么', ['通道编码 / 名称', '设备 / 数据类型', '起始位 / 位宽 / 字节序', '系数 / 偏移 / 量程 / 单位'], GREEN],
    ['模板级 · 怎么解', ['同步字（0xEB90）', '帧长 / 帧计数位置', '时标位置（μs）', '校验方式 / 参数区'], '2F5597']
  ];
  cols.forEach(([t, items, color], i) => {
    const x = M + i * 4.05;
    box(s, x, 1.65, 3.85, 3.6, { fill: SOFT, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y: 1.65, w: 3.85, h: 0.07, fill: { color }, line: { color } });
    s.addText(t, { x: x + 0.22, y: 1.85, w: 3.4, h: 0.34, fontSize: 14, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    items.forEach((item, k) => {
      s.addShape(pptx.ShapeType.ellipse, { x: x + 0.24, y: 2.5 + k * 0.55 + 0.07, w: 0.07, h: 0.07, fill: { color }, line: { color } });
      s.addText(item, { x: x + 0.42, y: 2.42 + k * 0.55, w: 3.2, h: 0.34, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
    });
  });

  box(s, M, 5.5, CONTENT_W, 0.95, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('命名约束', { x: M + 0.24, y: 5.62, w: 3, h: 0.28, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  s.addText('通道编码全局唯一，禁止同名不同义；同一通道只允许一个实例落库；换设备只换模板，不改解析程序。', {
    x: M + 0.24, y: 5.94, w: CONTENT_W - 0.48, h: 0.4, fontSize: 9.5, fontFace: BODY_FONT, color: '115E59', margin: 0 });

  footer(s, false);
}

/* ============ 4 结构化获取 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '02 · STRUCTURED', '怎么获取结构化数据：五步');

  const steps = [
    ['接入', '单播 bind\n组播 join 组'],
    ['定界', '搜同步字\n按帧长截帧'],
    ['解帧', '位域取值\n字节序 / 符号'],
    ['换算', '系数 + 偏移\n越界置质量位'],
    ['落库', 'μs 时标 + 序号\n写时序表']
  ];
  const bw = 2.28, gap = 0.2;
  steps.forEach(([n, d], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.75, bw, 1.55, { fill: i === 4 ? INK : SOFT, line: i === 4 ? INK : LINE });
    s.addText(String(i + 1), { x: x + 0.13, y: 1.85, w: 0.35, h: 0.26, fontSize: 9, fontFace: MONO, color: i === 4 ? '67E8F9' : ACCENT, margin: 0 });
    s.addText(n, { x: x + 0.13, y: 2.12, w: bw - 0.26, h: 0.32, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: i === 4 ? PAPER : INK, margin: 0 });
    s.addText(d, { x: x + 0.13, y: 2.5, w: bw - 0.26, h: 0.72, fontSize: 9, fontFace: BODY_FONT, color: i === 4 ? 'D1D5DB' : MUTED, margin: 0 });
    if (i < 4) arrow(s, x + bw + 0.035, 2.45, 0.13, 0.15);
  });

  s.addText('定界三规则', { x: M, y: 3.55, w: 3, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const rules = [
    ['同步字命中', '缓冲区搜索 0xEB90，作为候选帧起点'],
    ['长度一致', '帧长字段与实收一致，防同步字巧合'],
    ['失败跳 1 字节', '丢弃 1 字节继续搜索，避免整段错位']
  ];
  rules.forEach(([t, d], i) => {
    const y = 3.95 + i * 0.55;
    s.addText(t, { x: M, y, w: 1.7, h: 0.28, fontSize: 10, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: M + 1.8, y, w: 10.0, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 5.8, CONTENT_W, 0.8, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('原则：解析出错只跳过当前帧，不中断整条链路；结束后输出质量报告（总帧数、成功数、失败分布）', {
    x: M + 0.24, y: 6.02, w: CONTENT_W - 0.48, h: 0.4, fontSize: 9.5, fontFace: BODY_FONT, color: AMBER, margin: 0 });

  footer(s, false);
}

/* ============ 5 报文示例 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '02 · EXAMPLE', '一条报文 → 一行记录');

  box(s, M, 1.55, CONTENT_W, 1.05, { fill: '0B1220', line: '0B1220' });
  s.addText('EB 90  00 34  00 00 30 39  00 00 01 91 3C 5D 8E 44  1F 40  00 FA  00 48', {
    x: M + 0.24, y: 1.75, w: CONTENT_W - 0.48, h: 0.32, fontSize: 14, fontFace: MONO, color: '67E8F9', margin: 0 });
  s.addText('同步字   帧长   帧计数              采样时标(μs)                 参数1  参数2  参数3', {
    x: M + 0.24, y: 2.12, w: CONTENT_W - 0.48, h: 0.24, fontSize: 8, fontFace: BODY_FONT, color: '6B7280', margin: 0 });

  const facts = [
    ['定界', '帧长 0x0034 = 52 字节，与实收一致'],
    ['校验', 'CRC 通过，帧计数 12345 连续'],
    ['时标', '0x000001913C5D8E44 = 1723456789060 μs']
  ];
  facts.forEach(([t, d], i) => {
    const x = M + i * 4.05;
    box(s, x, 2.85, 3.85, 0.95, { fill: SOFT, line: LINE });
    s.addText(t, { x: x + 0.18, y: 2.97, w: 1.2, h: 0.28, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: x + 0.18, y: 3.3, w: 3.5, h: 0.4, fontSize: 8.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  const head = [
    { text: '通道', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '原始值', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '换算规则', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '结果', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '单位', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } }
  ];
  const body = [
    ['ENG_RPM', '0x1F40（8000）', '× 0.25', '2000.0', 'rpm'],
    ['PITCH', '0x00FA（250）', '× 0.01 − 90', '−87.5', 'deg'],
    ['HEART_RATE', '0x0048（72）', '× 1', '72', 'bpm']
  ].map(r => [
    { text: r[0], options: { color: INK, bold: true, fontFace: MONO } },
    { text: r[1], options: { color: INK2, fontFace: MONO } },
    { text: r[2], options: { color: ACCENT, fontFace: MONO } },
    { text: r[3], options: { color: INK, align: 'center', bold: true } },
    { text: r[4], options: { color: MUTED, align: 'center' } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 4.05, w: CONTENT_W, colW: [2.5, 3.1, 3.1, 1.9, 1.5],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 10, valign: 'middle',
    rowH: 0.5, autoPage: false, margin: 0.08
  });

  box(s, M, 6.15, CONTENT_W, 0.62, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('落库：session_id=S20260812-03 ｜ channel_id=ENG_RPM ｜ ts=1723456789060 ｜ value=2000.0 ｜ quality=1', {
    x: M + 0.22, y: 6.32, w: CONTENT_W - 0.44, h: 0.28, fontSize: 9.5, fontFace: MONO, color: '115E59', margin: 0 });

  footer(s, false);
}

/* ============ 6 非结构化接入 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '03 · UNSTRUCTURED', '怎么接入非结构化文件');

  box(s, M, 1.55, 5.95, 3.3, { fill: SOFT, line: LINE });
  s.addText('音视频', { x: M + 0.22, y: 1.68, w: 3, h: 0.34, fontSize: 15, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  s.addText('RTSP 拉流 / MP4 · AVI 文件', { x: M + 0.22, y: 2.02, w: 4.6, h: 0.26, fontSize: 9, fontFace: MONO, color: ACCENT, margin: 0 });
  ['FFmpeg 解码，按关键帧对齐切 30s 片', '音频端点检测，滤除静默与噪声', '提取 MFCC、音高、能量包络', '切片写对象存储，特征写特征表', '切片起止时刻对齐 μs 时间基准'].forEach((t, i) => {
    s.addShape(pptx.ShapeType.ellipse, { x: M + 0.24, y: 2.42 + i * 0.44 + 0.07, w: 0.07, h: 0.07, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.42, y: 2.34 + i * 0.44, w: 5.3, h: 0.3, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, 6.78, 1.55, 5.95, 3.3, { fill: SOFT, line: LINE });
  s.addText('文档', { x: 7.0, y: 1.68, w: 3, h: 0.34, fontSize: 15, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  s.addText('PDF · DOCX · 纸质扫描件', { x: 7.0, y: 2.02, w: 4.6, h: 0.26, fontSize: 9, fontFace: MONO, color: ACCENT, margin: 0 });
  ['文本抽取，保留章节层级', '表格识别，还原行列关系', '扫描件走 OCR，输出文字与坐标', '按段落分块并向量化', '低置信度标记为待复核'].forEach((t, i) => {
    s.addShape(pptx.ShapeType.ellipse, { x: 7.02, y: 2.42 + i * 0.44 + 0.07, w: 0.07, h: 0.07, fill: { color: GREEN }, line: { color: GREEN } });
    s.addText(t, { x: 7.2, y: 2.34 + i * 0.44, w: 5.3, h: 0.3, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 5.05, CONTENT_W, 1.2, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('与结构化数据怎么关联', { x: M + 0.24, y: 5.17, w: 5, h: 0.28, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  s.addText('都带 session_id；结构化带 μs 时标，切片带起止时刻。回放时拖动时间轴，遥测曲线、生理波形与座舱视频同步走。', {
    x: M + 0.24, y: 5.5, w: CONTENT_W - 0.48, h: 0.6, fontSize: 9.5, fontFace: BODY_FONT, color: '115E59', margin: 0 });

  footer(s, false);
}

/* ============ 7 采集进度控制 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '04 · CONTROL', '采集进度控制：四个按钮，两类数据一起管');

  const head = [
    { text: '动作', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '结构化（UDP 报文）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '非结构化（文件 / RTSP）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '两类共同动作', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['开始', '绑定端口 / 加入组播组；启动收包与解析；初始化位点', '启动拉流 / 扫目录；打开首文件 / 首帧；建切片任务', '写场次、方案版本、开始时刻'],
    ['暂停', '停解析与入库；冻结接收缓冲；位点不动（内核仍在收）', '挂起读取与解码；已传分片保留', '状态置已暂停，停止计时'],
    ['继续', '恢复解析；先消化缓冲再切实时；位点校验后推进', '按 offset / 切片序号续读；跳过已完成分片', '先比对位点再继续'],
    ['结束', '关 socket、退组播组；刷出缓冲；写最终位点', '停流、关文件；补齐最后切片；出清单', '落场次汇总，置已结束']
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
  s.addText('业务规则：UDP 暂停后数据仍在网络上飞，只能靠缓冲兜底；暂停超过 60 秒自动转“降级”——继续收包、只停入库。', {
    x: M + 0.22, y: 6.54, w: CONTENT_W - 0.44, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: RED, margin: 0 });

  footer(s, false);
}

/* ============ 8 事件标记 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '05 · EVENT MARK', '事件标记：业务时刻一键留痕');

  const scenes = ['起飞', '进入特技', '告警出现', '科目切换', '飞行员报告异常'];
  s.addText('业务场景', { x: M, y: 1.55, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  scenes.forEach((t, i) => {
    const x = M + i * 2.45;
    box(s, x, 1.95, 2.25, 0.6, { fill: SOFT, line: LINE });
    s.addText(t, { x, y: 2.1, w: 2.25, h: 0.3, fontSize: 10, fontFace: BODY_FONT, bold: true, color: INK, align: 'center', margin: 0 });
  });

  const steps = [
    ['触发', '鼠标点击按钮或按快捷键 F9，不打断采集'],
    ['双时标', '记录客户端时刻与服务端时刻，偏差用于校准'],
    ['绑定位点', '快照各通道当前序号与时标，可定位到帧'],
    ['入事件表', '写库进入统一时间轴，供回放与复盘']
  ];
  steps.forEach(([t, d], i) => {
    const y = 2.9 + i * 0.9;
    box(s, M, y, 5.9, 0.78, { fill: SOFT, line: LINE });
    s.addText(String(i + 1), { x: M + 0.16, y: y + 0.22, w: 0.35, h: 0.3, fontSize: 9.5, fontFace: MONO, color: ACCENT, margin: 0 });
    s.addText(t, { x: M + 0.56, y: y + 0.14, w: 1.4, h: 0.32, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: M + 0.56, y: y + 0.46, w: 5.1, h: 0.28, fontSize: 8.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, 6.85, 2.9, 5.87, 2.9, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('标记记录字段', { x: 7.05, y: 3.02, w: 5.4, h: 0.3, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  ['event_id：标记唯一标识', 'session_id：所属场次', 'type：起飞 / 告警 / 科目切换', 'operator：操作人', 'client_ts / server_ts：双时刻', 'channel_seq：各通道位点快照'].forEach((t, i) => {
    s.addText(t, { x: 7.07, y: 3.38 + i * 0.36, w: 5.4, h: 0.3, fontSize: 9, fontFace: MONO, color: '115E59', margin: 0 });
  });

  s.addText('回放时按标记定位：选中“起飞”，遥测曲线、生理波形与座舱视频同时切到那一刻。标记写入后不可修改，只能追加。', {
    x: M, y: 6.5, w: CONTENT_W, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color: ACCENT, margin: 0 });

  footer(s, false);
}

/* ============ 9 异常预警与断点续采 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '05 · RESILIENCE', '采集异常预警与断点续采');

  s.addText('异常检测', { x: M, y: 1.5, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const det = [
    ['心跳判据', '连续 3 个周期无心跳判中断'],
    ['数据面判据', '连续无新帧、时标跳变、序号跳变、丢包超阈'],
    ['校验判据', '帧长不符、CRC 失败、同步字错位']
  ];
  det.forEach(([t, d], i) => {
    const y = 1.9 + i * 0.55;
    s.addText(t, { x: M, y, w: 1.6, h: 0.28, fontSize: 10, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: M + 1.7, y, w: 4.4, h: 0.3, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('三级告警', { x: 6.85, y: 1.5, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  [['提示', '单帧异常', '界面记录', GREEN, GREEN_BG],
   ['告警', '连续丢帧', '声光通知值班', AMBER, AMBER_BG],
   ['严重', '心跳中断', '自动挂起通道', RED, RED_BG]].forEach(([t, c, a, fg, bg], i) => {
    const y = 1.9 + i * 0.62;
    s.addShape(pptx.ShapeType.roundRect, { x: 6.85, y, w: 0.72, h: 0.44, fill: { color: bg }, line: { color: bg }, rectRadius: 0.05 });
    s.addText(t, { x: 6.85, y: y + 0.1, w: 0.72, h: 0.26, fontSize: 9, fontFace: BODY_FONT, bold: true, color: fg, align: 'center', margin: 0 });
    s.addText(c, { x: 7.75, y: y + 0.1, w: 2.2, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addText(a, { x: 10.05, y: y + 0.1, w: 2.6, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: MUTED, margin: 0 });
  });

  s.addText('断点续采', { x: M, y: 3.9, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const flow = ['中断', '环形缓冲', '读位点', '补传', '去重', '完整性结论'];
  const bw = 1.82, gap = 0.2;
  flow.forEach((t, i) => {
    const x = M + i * (bw + gap);
    box(s, x, 4.3, bw, 0.75, { fill: i === 5 ? INK : SOFT, line: i === 5 ? INK : LINE });
    s.addText(t, { x, y: 4.5, w: bw, h: 0.34, fontSize: 10, fontFace: BODY_FONT, bold: true, color: i === 5 ? PAPER : INK, align: 'center', margin: 0 });
    if (i < 5) arrow(s, x + bw + 0.03, 4.6, 0.14, 0.14);
  });

  const rows = [
    ['位点', '三元组：源标识 + 分片键 + 位点值；UDP 用“通道 + 帧序号”'],
    ['缓冲', '采集节点本地环形缓冲，按容量与时长双限，先到先淘汰'],
    ['恢复', '先补传缓冲，再切实时；写入按唯一约束去重'],
    ['结论', '输出补回条数、缺失条数与缺失区间；UDP 不可回溯，缺口必须如实输出，不允许掩盖']
  ];
  rows.forEach(([t, d], i) => {
    const y = 5.45 + i * 0.42;
    s.addText(t, { x: M, y, w: 0.8, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: M + 0.9, y, w: 10.9, h: 0.3, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, false);
}

/* ============ 10 结尾 ============ */
{
  const s = base(pptx.addSlide(), true);
  s.addText('SUMMARY', { x: M, y: 1.5, w: 6, h: 0.28, fontSize: 11, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0 });
  s.addText('对接可落地，数据可回溯，\n中断可续采。', {
    x: M, y: 1.9, w: 10.5, h: 1.5, fontSize: 34, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0 });

  const points = [
    ['01', 'UDP 对接：五步 + 三类登记信息，每一步有产出物'],
    ['02', '结构化：五步链路，帧级解析带 μs 时标与序号'],
    ['03', '非结构化：切片 + OCR，与结构化同一条时间轴'],
    ['04', '控制与保障：四动作控制、事件标记、三级告警、位点续采']
  ];
  points.forEach(([no, t], i) => {
    const y = 3.9 + i * 0.6;
    s.addText(no, { x: M, y, w: 0.55, h: 0.3, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(t, { x: M + 0.6, y: y - 0.03, w: 11.2, h: 0.34, fontSize: 12.5, fontFace: BODY_FONT, color: 'E5E7EB', margin: 0 });
  });

  s.addText('数据完整性是底线：不丢、不重、可证明。', {
    x: M, y: 6.5, w: 10, h: 0.38, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: PAPER, margin: 0 });

  s.addText('座舱数据采集方案', { x: M, y: SLIDE_H - 0.55, w: 6, h: 0.25, fontSize: 9, fontFace: BODY_FONT, color: '6B7280', margin: 0 });
  s.addText(String(pageNo + 1), { x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.55, w: 0.6, h: 0.25, fontSize: 9, fontFace: BODY_FONT, color: '6B7280', align: 'right', margin: 0 });
}

const out = '/Users/wangwei/IdeaProjects/HKBDST2026/座舱数据采集业务方案.pptx';
pptx.writeFile({ fileName: out }).then(() => console.log('OK', out));
