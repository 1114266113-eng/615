/**
 * 座舱数据采集方案（最终版）——5 主题，每页带业务举例
 */
const pptxgen = require('pptxgenjs');

const pptx = new pptxgen();
pptx.layout = 'LAYOUT_WIDE';
pptx.author = 'HKBDST2026';
pptx.title = '座舱数据采集方案';

const SLIDE_W = 13.333, SLIDE_H = 7.5;
const M = 0.62;
const CONTENT_W = SLIDE_W - M * 2;

const INK = '1F2937', INK2 = '374151', MUTED = '6B7280';
const SOFT = 'F3F4F6', LINE = 'D1D5DB', ACCENT = '0E7490', PAPER = 'FFFFFF';
const GREEN = '15803D', GREEN_BG = 'DCFCE7';
const AMBER = 'B45309', AMBER_BG = 'FEF3C7';
const RED = 'B91C1C', RED_BG = 'FEE2E2';
const EXAMPLE_BG = 'ECFEFF', EXAMPLE_LINE = 'A5F3FC';

const TITLE_FONT = 'PingFang SC';
const BODY_FONT = 'PingFang SC';
const MONO = 'Menlo';

let pageNo = 1;

function base(s, dark) { s.background = { color: dark ? INK : PAPER }; return s; }
function header(s, kicker, title, dark) {
  s.addText(kicker, { x: M, y: 0.4, w: CONTENT_W, h: 0.26, fontSize: 11, fontFace: BODY_FONT,
    color: dark ? '9CA3AF' : ACCENT, bold: true, charSpacing: 1, margin: 0 });
  s.addText(title, { x: M, y: 0.68, w: CONTENT_W, h: 0.55, fontSize: 25, fontFace: TITLE_FONT,
    bold: true, color: dark ? PAPER : INK, charSpacing: 1, margin: 0 });
}
function footer(s, dark) {
  pageNo += 1;
  s.addText('座舱数据采集方案', { x: M, y: SLIDE_H - 0.48, w: 6, h: 0.24,
    fontSize: 8.5, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', margin: 0 });
  s.addText(String(pageNo).padStart(2, '0'), { x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.48, w: 0.6, h: 0.24,
    fontSize: 8.5, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', align: 'right', margin: 0 });
}
function box(s, x, y, w, h, o = {}) {
  s.addShape(pptx.ShapeType.roundRect, { x, y, w, h, fill: { color: o.fill || SOFT },
    line: { color: o.line || LINE }, rectRadius: o.radius === undefined ? 0.06 : o.radius });
}
function arrow(s, x, y, w = 0.18, h = 0.14) {
  s.addShape(pptx.ShapeType.rightArrow, { x, y, w, h, fill: { color: '9CA3AF' }, line: { color: '9CA3AF' } });
}
function exampleBox(s, y, title, lines, h, gap) {
  box(s, M, y, CONTENT_W, h || 1.15, { fill: EXAMPLE_BG, line: EXAMPLE_LINE });
  s.addText(title, { x: M + 0.22, y: y + 0.12, w: 3, h: 0.24, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: '115E59', margin: 0 });
  lines.forEach((t, i) => {
    s.addText(t, { x: M + 0.22, y: y + 0.4 + i * (gap || 0.28), w: CONTENT_W - 0.44, h: 0.22, fontSize: 9.3, fontFace: BODY_FONT, color: '115E59', margin: 0 });
  });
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
  s.addNotes('开场话术：今天只讲五个问题——UDP 怎么对接、结构化怎么取、非结构化怎么接、采集怎么控、断了怎么办，每页配业务举例。\n备问（为什么采集延迟要求 1s）：技术方案 7.2.8 性能指标要求实时采集延迟小于 1s，方案按 650ms 分段设计留 35% 余量。');
}

/* ============ 2 UDP 怎么对接（一页详细 + 业务举例） ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '01 · UDP 对接', 'UDP 怎么对接：五步流程 + 关键参数 + 业务举例');

  // 左侧：五步
  const steps = [
    ['1 接口登记', '接入协议（UDP 单播 / 组播 / TCP）、IP、端口、组播组、网卡、标称频率', '接口登记表'],
    ['2 通道映射', '按 ICD 录通道名、位域、类型、系数、量程、单位、采样率', '通道台账'],
    ['3 模板配置', '同步字、帧长、帧计数、时标位置、校验方式、参数区', '帧模板'],
    ['4 网络开通', 'IGMP、防火墙放行、网卡绑定、NTP/PTP', '开通确认单'],
    ['5 联调验证', '模拟源 30 分钟、设备比对、断源演练、标记回溯', '联调报告']
  ];
  steps.forEach(([n, d, out], i) => {
    const y = 1.4 + i * 0.74;
    box(s, M, y, 5.9, 0.66, { fill: SOFT, line: LINE });
    s.addText(n, { x: M + 0.14, y: y + 0.05, w: 1.35, h: 0.28, fontSize: 10, fontFace: TITLE_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: M + 0.14, y: y + 0.34, w: 4.5, h: 0.26, fontSize: 8, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addText(out, { x: M + 4.62, y: y + 0.19, w: 1.2, h: 0.28, fontSize: 7.5, fontFace: BODY_FONT, color: MUTED, align: 'right', margin: 0 });
  });

  // 右侧：参数表
  box(s, 6.78, 1.4, 5.95, 3.62, { fill: PAPER, line: LINE });
  s.addText('关键参数（以飞控遥测为例）', { x: 6.98, y: 1.52, w: 5.4, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const params = [
    ['接入协议', 'UDP 组播'],
    ['源地址 / 端口', '192.168.20.31 / 51001'],
    ['组播组 / 网卡', '239.1.10.5 / eth1'],
    ['标称频率', '50 Hz'],
    ['同步字', '0xEB90'],
    ['帧长 / 帧计数', '偏移 2 / 偏移 4'],
    ['时标', '偏移 8，8 字节，μs'],
    ['校验', 'CRC16'],
    ['通道示例', 'ENG_RPM：起始位 32，位宽 16，×0.25，rpm']
  ];
  params.forEach(([k, v], i) => {
    const y = 1.86 + i * 0.34;
    s.addText(k, { x: 6.98, y, w: 1.55, h: 0.28, fontSize: 8.5, fontFace: BODY_FONT, color: MUTED, margin: 0 });
    s.addText(v, { x: 8.6, y, w: 3.95, h: 0.28, fontSize: 8.5, fontFace: i === 0 || i === 4 || i === 8 ? MONO : BODY_FONT, color: INK2, bold: i === 8, margin: 0 });
  });

  // 底部业务举例
  // 两个答疑条
  box(s, M, 5.18, CONTENT_W, 0.62, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('答疑① 为什么登记表还要选协议：登记表是通用表，座舱数据源不止 UDP——生理仪走 TCP/UDP、音视频走 RTSP、接口走 HTTP，协议类型按设备实际选择。', {
    x: M + 0.22, y: 5.24, w: CONTENT_W - 0.44, h: 0.24, fontSize: 8.3, fontFace: BODY_FONT, color: AMBER, margin: 0 });
  s.addText('答疑② 0xEB90 帧结构出处：技术方案 7.2.3.4 内置模板示例（同步字 2B、帧长 2B、帧计数 4B、时标 8B μs），实际对接按甲方/设备厂商 ICD 调整。', {
    x: M + 0.22, y: 5.5, w: CONTENT_W - 0.44, h: 0.24, fontSize: 8.3, fontFace: BODY_FONT, color: AMBER, margin: 0 });

  exampleBox(s, 5.86, '业务举例 · 接入飞控遥测总线', [
    '甲方提供 ICD 与组播地址 239.1.10.5:51001，采集机用 eth1 网卡加入组播组。',
    '登记接口参数，按 ICD 录 32 个通道台账，绑定模板 TELEMETRY_V1（同步字 0xEB90）。',
    'IGMP 已开、时钟已同步，模拟源连发 30 分钟零丢帧，读数与设备面板一致，联调通过上线。'
  ], 1.08, 0.23);

  footer(s, false);
  s.addNotes('答疑① 为什么登记表还要选协议：UDP 只是接入协议之一，登记表是通用表——座舱数据源还有生理仪（TCP/UDP）、音视频（RTSP）、接口（HTTP）；协议类型按设备实际选择，UDP 内部还要选单播/组播。\n答疑② 0xEB90 出处：技术方案 7.2.3.4 内置模板示例（同步字 2B、帧长 2B、帧计数 4B、时标 8B μs），实际按甲方/设备厂商 ICD 调整。\n答疑③ 五步是不是都是 UDP 必须参数：不是。只有接口登记是 UDP 通信必需参数；通道映射与模板配置是业务解析配置（UDP 只搬字节，不管内容）；网络开通是环境条件；联调验证是验收动作。\n答疑④ 为什么用 UDP 不用 TCP：遥测是高频连续流，TCP 重传引入抖动；组播一对多只有 UDP 支持；可靠性由序号、缓冲、位点在采集层补齐（技术方案 7.2.3.2：协议以 DDS/UDP 为主）。');
}

/* ============ 3 结构化数据获取 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '02 · 结构化数据', '怎么获取结构化数据：五步 + 一条报文的旅程');

  const steps = [
    ['接入', 'bind / 入组'],
    ['定界', '搜同步字 + 帧长'],
    ['解帧', '位域 / 字节序'],
    ['换算', '系数 + 偏移'],
    ['落库', 'μs 时标 + 序号']
  ];
  const bw = 2.28, gap = 0.2;
  steps.forEach(([n, d], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.42, bw, 0.98, { fill: i === 4 ? INK : SOFT, line: i === 4 ? INK : LINE });
    s.addText(String(i + 1), { x: x + 0.12, y: 1.5, w: 0.35, h: 0.24, fontSize: 9, fontFace: MONO, color: i === 4 ? '67E8F9' : ACCENT, margin: 0 });
    s.addText(n, { x: x + 0.12, y: 1.74, w: bw - 0.24, h: 0.3, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: i === 4 ? PAPER : INK, margin: 0 });
    s.addText(d, { x: x + 0.12, y: 2.08, w: bw - 0.24, h: 0.26, fontSize: 8.5, fontFace: BODY_FONT, color: i === 4 ? 'D1D5DB' : MUTED, margin: 0 });
    if (i < 4) arrow(s, x + bw + 0.035, 1.85, 0.13, 0.14);
  });

  box(s, M, 2.68, CONTENT_W, 0.92, { fill: '0B1220', line: '0B1220' });
  s.addText('EB 90  00 34  00 00 30 39  00 00 01 91 3C 5D 8E 44  1F 40  00 FA  00 48', {
    x: M + 0.24, y: 2.82, w: CONTENT_W - 0.48, h: 0.3, fontSize: 13, fontFace: MONO, color: '67E8F9', margin: 0 });
  s.addText('同步字   帧长   帧计数              采样时标(μs)                 参数1  参数2  参数3', {
    x: M + 0.24, y: 3.16, w: CONTENT_W - 0.48, h: 0.24, fontSize: 8, fontFace: BODY_FONT, color: '6B7280', margin: 0 });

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
    x: M, y: 3.85, w: CONTENT_W, colW: [2.5, 3.1, 3.1, 1.9, 1.5],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 9.5, valign: 'middle',
    rowH: 0.42, autoPage: false, margin: 0.07
  });

  s.addText('UDP 只搬字节：负载可以是二进制帧（本例），也可以是 JSON——格式由设备与应用约定；JSON 直接反序列化，二进制按帧模板解析。', {
    x: M, y: 5.3, w: CONTENT_W, h: 0.24, fontSize: 8.5, fontFace: BODY_FONT, color: MUTED, margin: 0 });

  exampleBox(s, 5.55, '业务举例 · 起飞阶段的遥测帧', [
    '帧计数 12345，时标 1723456789060 μs：定界通过、CRC 通过、序号连续，无丢帧。',
    '落库记录：session_id=S20260812-03，channel_id=ENG_RPM，value=2000.0，quality=1。',
    '操作员在监控页即看到转速 2000 rpm、俯仰 −87.5° 的实时曲线——与座舱仪表一致。'
  ]);

  footer(s, false);
  s.addNotes('答疑① EB 90 那串是不是 UDP 传输的数据、叫什么：是。UDP 传输单元叫数据报（Datagram），中文常称报文；一个数据报 = 8 字节 UDP 头（源/目的端口、长度、校验和）+ 负载，EB 90 那串是负载，帧格式由设备按 ICD 约定。\n答疑② UDP 能不能传 JSON：能。UDP 只搬字节，负载可以是 JSON/XML/protobuf/自定义二进制；JSON 直接反序列化，二进制按帧模板解析，方案两类都支持。\n答疑③ 丢帧怎么发现：按帧计数连续性判丢并计数；异常只跳过当前帧不中断链路，结束后输出质量报告（总帧数、成功数、失败分布）。');
}

/* ============ 4 非结构化接入（业务举例） ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '03 · 非结构化', '怎么接入非结构化文件');

  box(s, M, 1.42, 5.95, 3.5, { fill: SOFT, line: LINE });
  s.addText('座舱音视频', { x: M + 0.22, y: 1.54, w: 3.4, h: 0.32, fontSize: 13.5, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  s.addText('RTSP 拉流 / MP4 · AVI', { x: M + 0.22, y: 1.88, w: 4.6, h: 0.24, fontSize: 8.5, fontFace: MONO, color: ACCENT, margin: 0 });
  ['FFmpeg 解码，关键帧对齐切 30s 片', '音频端点检测，滤静默与噪声', '提取 MFCC、音高、能量包络', '切片入对象存储，特征入特征表', '切片起止时刻对齐 μs 基准'].forEach((t, i) => {
    s.addShape(pptx.ShapeType.ellipse, { x: M + 0.24, y: 2.26 + i * 0.46 + 0.07, w: 0.07, h: 0.07, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.42, y: 2.18 + i * 0.46, w: 5.3, h: 0.3, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, 6.78, 1.42, 5.95, 3.5, { fill: SOFT, line: LINE });
  s.addText('文档 / 手册', { x: 7.0, y: 1.54, w: 3.4, h: 0.32, fontSize: 13.5, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  s.addText('PDF · DOCX · 扫描件', { x: 7.0, y: 1.88, w: 4.6, h: 0.24, fontSize: 8.5, fontFace: MONO, color: ACCENT, margin: 0 });
  ['文本抽取，保留章节层级', '表格识别，还原行列关系', '扫描件 OCR，输出文字与坐标', '分块向量化，支持语义检索', '低置信度标记待复核'].forEach((t, i) => {
    s.addShape(pptx.ShapeType.ellipse, { x: 7.02, y: 2.26 + i * 0.46 + 0.07, w: 0.07, h: 0.07, fill: { color: GREEN }, line: { color: GREEN } });
    s.addText(t, { x: 7.2, y: 2.18 + i * 0.46, w: 5.3, h: 0.3, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  exampleBox(s, 5.15, '业务举例 · 一次训练飞行的非结构化数据', [
    '座舱摄像头全程录像：按 30 秒切片存入对象存储，音频同步做端点检测，只保留有语音的片段。',
    '飞行手册扫描件上传后 OCR，分块向量化——事后检索“发动机空中停车处置”可直接定位到手册章节与当次飞行对应视频片段。',
    '两类文件都挂 session_id 与起止时刻，与遥测曲线在同一时间轴，回放时同步联动。'
  ], 1.45);

  footer(s, false);
  s.addNotes('答疑① 音视频为什么不走 UDP：大文件与流媒体走 RTSP/文件通道，UDP 只承载结构化报文；文档走文件上传与扫描件 OCR。\n答疑② 两类数据怎么对齐：都带 session_id；结构化带 μs 时标，切片带起止时刻；时间基准按 PTP/GPS 授时统一（技术方案 7.2.9），回放时曲线、波形、视频同步联动。');
}

/* ============ 5 采集进度控制（业务举例） ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '04 · 进度控制', '采集进度控制：开始 / 暂停 / 继续 / 结束');

  const head = [
    { text: '动作', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '结构化（UDP 报文）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '非结构化（音视频 / 文档）', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['开始', '绑定端口 / 加入组播组；启动收包与解析；初始化位点', '启动拉流 / 扫目录；打开首文件；建切片任务'],
    ['暂停', '停解析与入库；冻结接收缓冲；位点不动（内核仍在收）', '挂起读取与解码；已传分片保留'],
    ['继续', '恢复解析；先消化缓冲再切实时；位点校验后推进', '按 offset / 切片序号续读；跳过已完成分片'],
    ['结束', '关 socket、退组播组；刷出缓冲；写最终位点', '停流、关文件；补齐最后切片；出清单']
  ];
  const body = rows.map(([a, b, cc]) => [
    { text: a, options: { color: ACCENT, bold: true, align: 'center', fontSize: 10.5 } },
    { text: b, options: { color: INK } },
    { text: cc, options: { color: INK } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.45, w: CONTENT_W, colW: [1.1, 5.4, 5.6],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 8.8, valign: 'middle',
    rowH: 0.74, autoPage: false, margin: 0.06
  });

  box(s, M, 5.35, CONTENT_W, 0.45, { fill: 'FEF2F2', line: 'FECACA' });
  s.addText('业务规则：UDP 暂停后数据仍在网络上飞，只能靠缓冲兜底；暂停超 60 秒自动转“降级”——继续收包、只停入库。', {
    x: M + 0.22, y: 5.44, w: CONTENT_W - 0.44, h: 0.26, fontSize: 8.8, fontFace: BODY_FONT, color: RED, margin: 0 });

  exampleBox(s, 5.95, '业务举例 · 科目间隙与紧急处置', [
    '科目间隙：地勤检修 2 分钟，操作员点“暂停”→ 曲线停止滚动、视频挂起；检修完点“继续”，数据无缝接上，无重复无缺口。',
    '紧急处置：飞行员报告不适，实验中止，操作员点“结束”→ 系统刷出缓冲、补齐末片、输出场次报告，本场数据完整归档。'
  ], 1.05);

  footer(s, false);
  s.addNotes('答疑① 暂停后设备还在发吗：还在发。UDP 暂停只是停解析入库，数据仍在内核接收缓冲；故暂停超 60 秒自动转降级（继续收包、只停入库），避免缓冲溢出静默丢数。\n答疑② 结束是不是终态：是。已结束后如需继续采集，必须新建场次并关联原场次，形成续场关系。');
}

/* ============ 6 事件标记（业务举例） ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '05 · 事件标记', '事件标记：怎么对采集中的数据打标记');

  const steps = [
    ['触发', '鼠标点按钮或按可配置快捷键（如 F9），不打断采集'],
    ['双时标', '记录客户端时刻与服务端时刻，偏差用于校准'],
    ['绑定位点', '快照各通道当前序号与时标，可定位到帧'],
    ['入事件表', '写库进入统一时间轴，供回放与复盘']
  ];
  steps.forEach(([t, d], i) => {
    const y = 1.5 + i * 0.8;
    box(s, M, y, 6.1, 0.74, { fill: SOFT, line: LINE });
    s.addText(String(i + 1), { x: M + 0.16, y: y + 0.2, w: 0.35, h: 0.3, fontSize: 9.5, fontFace: MONO, color: ACCENT, margin: 0 });
    s.addText(t, { x: M + 0.56, y: y + 0.12, w: 1.4, h: 0.32, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: M + 0.56, y: y + 0.44, w: 5.3, h: 0.28, fontSize: 8.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, 6.95, 1.5, 5.78, 2.85, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('标记记录字段', { x: 7.15, y: 1.62, w: 5.4, h: 0.28, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  ['event_id：标记唯一标识', 'session_id：所属场次', 'type：起飞 / 告警 / 科目切换', 'operator：操作人', 'client_ts / server_ts：双时刻', 'channel_seq：各通道位点快照'].forEach((t, i) => {
    s.addText(t, { x: 7.17, y: 1.98 + i * 0.36, w: 5.4, h: 0.3, fontSize: 8.8, fontFace: MONO, color: '115E59', margin: 0 });
  });

  exampleBox(s, 4.8, '业务举例 · 起飞瞬间打标记', [
    '09:03:12，飞机离地，操作员按 F9：系统记录 client_ts 与 server_ts，并快照 ENG_RPM、PITCH、心电等全部通道此刻的序号与时标。',
    '事后回放：在事件列表选中“起飞”，遥测曲线、生理波形与座舱视频同时切到 09:03:12 那一帧。',
    '标记写入后不可修改、只能追加，全程留审计。'
  ], 1.45);

  footer(s, false);
  s.addNotes('答疑① 为什么是 F9：示例键。F5/F6/F11/F12 是浏览器快捷键会冲突，F9 通常空闲；实际用哪个键需求阶段约定，鼠标点按钮完全等价。\n答疑② 标记的本质：时间戳（client_ts/server_ts 双时标）+ 各通道位点快照（channel_seq），回放可定位到帧；写入后不可修改、只能追加，全程留审计。');
}

/* ============ 7 异常预警与断点续采（业务举例） ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '05 · 异常与续采', '采集异常预警与断点续采');

  s.addText('异常检测', { x: M, y: 1.42, w: 4, h: 0.28, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const det = [
    ['心跳判据', '连续 3 个周期无心跳判中断'],
    ['数据面判据', '连续无新帧、时标跳变、序号跳变、丢包超阈'],
    ['校验判据', '帧长不符、CRC 失败、同步字错位']
  ];
  det.forEach(([t, d], i) => {
    const y = 1.78 + i * 0.5;
    s.addText(t, { x: M, y, w: 1.6, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: M + 1.7, y, w: 4.3, h: 0.3, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('三级告警', { x: 6.85, y: 1.42, w: 4, h: 0.28, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  [['提示', '单帧异常，界面记录', GREEN, GREEN_BG],
   ['告警', '连续丢帧，声光通知值班', AMBER, AMBER_BG],
   ['严重', '心跳中断，自动挂起通道', RED, RED_BG]].forEach(([t, d, fg, bg], i) => {
    const y = 1.78 + i * 0.56;
    s.addShape(pptx.ShapeType.roundRect, { x: 6.85, y, w: 0.72, h: 0.42, fill: { color: bg }, line: { color: bg }, rectRadius: 0.05 });
    s.addText(t, { x: 6.85, y: y + 0.08, w: 0.72, h: 0.26, fontSize: 9, fontFace: BODY_FONT, bold: true, color: fg, align: 'center', margin: 0 });
    s.addText(d, { x: 7.72, y: y + 0.08, w: 4.9, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('断点续采', { x: M, y: 3.6, w: 4, h: 0.28, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const flow = ['中断', '环形缓冲', '读位点', '补传', '去重', '完整性结论'];
  const bw = 1.82, gap = 0.2;
  flow.forEach((t, i) => {
    const x = M + i * (bw + gap);
    box(s, x, 3.96, bw, 0.68, { fill: i === 5 ? INK : SOFT, line: i === 5 ? INK : LINE });
    s.addText(t, { x, y: 4.14, w: bw, h: 0.32, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: i === 5 ? PAPER : INK, align: 'center', margin: 0 });
    if (i < 5) arrow(s, x + bw + 0.03, 4.24, 0.14, 0.13);
  });

  exampleBox(s, 4.85, '业务举例 · 组播中断 35 秒', [
    '采集第 42 分钟，交换机瞬断：系统连续 3 个心跳周期无数据，判“严重”，界面红灯并提示值班，该链路自动挂起。',
    '35 秒后链路恢复：读位点（最后成功帧 seq=152300），先从节点环形缓冲补传 1750 帧，再接入实时流，按唯一约束去重。',
    '完整性结论：补回 1750 帧，缺失 0 帧，重复 0 帧，时标连续——本场数据无缺口，继续采集。'
  ], 1.45);

  footer(s, false);
  s.addNotes('答疑① 断的时间长了补不回来怎么办：UDP 不可回溯，中断超过环形缓冲容量必有缺口，必须如实输出缺失区间，不允许以补回成功掩盖。\n答疑② 时钟怎么保证 μs 级：PTP/GPS 授时，链路建立时测偏差、运行期周期复测，按本地时标+偏移+漂移折算 UTC（技术方案 7.2.9）。\n答疑③ 三级告警怎么定：心跳判据连续 3 周期无心跳判中断；数据面判据（连续无新帧、时标跳变、序号跳变、丢包率超阈）；按影响分提示/告警/严重三级。');
}

/* ============ 8 结尾 ============ */
{
  const s = base(pptx.addSlide(), true);
  s.addText('SUMMARY', { x: M, y: 1.5, w: 6, h: 0.28, fontSize: 11, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0 });
  s.addText('对接可落地，数据可回溯，\n中断可续采。', {
    x: M, y: 1.9, w: 10.5, h: 1.5, fontSize: 34, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0 });

  const points = [
    ['01', 'UDP 对接：五步 + 三类参数，每一步有产出物'],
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
  s.addNotes('总结话术：对接可落地、数据可回溯、中断可续采；数据完整性底线——不丢、不重、可证明。\n被问落地节奏：先 P0 打通 UDP 一条链路（接入+帧解析+位点），再 P1 场次/通道元数据与控制动作，最后 P2 音视频文档解析与多实例规模化。');
}

const out = '/Users/wangwei/IdeaProjects/HKBDST2026/座舱数据采集业务方案.pptx';
pptx.writeFile({ fileName: out }).then(() => console.log('OK', out));
