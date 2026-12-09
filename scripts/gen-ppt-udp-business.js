/**
 * 座舱数据采集业务对接与实现 · PPT
 */
const pptxgen = require('pptxgenjs');

const pptx = new pptxgen();
pptx.layout = 'LAYOUT_WIDE';
pptx.author = 'HKBDST2026';
pptx.title = '座舱数据采集业务对接与实现';

const SLIDE_W = 13.333, SLIDE_H = 7.5;
const M = 0.62;
const CONTENT_W = SLIDE_W - M * 2;

const INK = '1F2937', INK2 = '374151', MUTED = '6B7280';
const SOFT = 'F3F4F6', LINE = 'D1D5DB', ACCENT = '0E7490', PAPER = 'FFFFFF';
const GREEN = '15803D', GREEN_BG = 'DCFCE7';
const AMBER = 'B45309', AMBER_BG = 'FEF3C7';
const RED = 'B91C1C', RED_BG = 'FEE2E2';

const TITLE_FONT = 'Songti SC';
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
  s.addText('座舱数据采集 · 业务对接与实现', { x: M, y: SLIDE_H - 0.5, w: 7.5, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', margin: 0 });
  s.addText(String(pageNo).padStart(2, '0'), { x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.5, w: 0.6, h: 0.25,
    fontSize: 9, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', align: 'right', margin: 0 });
}
function box(s, x, y, w, h, o = {}) {
  s.addShape(pptx.ShapeType.roundRect, { x, y, w, h, fill: { color: o.fill || SOFT },
    line: { color: o.line || LINE }, rectRadius: o.radius === undefined ? 0.06 : o.radius });
}
function arrow(s, x, y, w = 0.16, h = 0.14, dir = 'right') {
  const t = dir === 'right' ? pptx.ShapeType.rightArrow : pptx.ShapeType.downArrow;
  s.addShape(t, { x, y, w, h, fill: { color: '9CA3AF' }, line: { color: '9CA3AF' } });
}

/* 1 封面 */
{
  const s = base(pptx.addSlide(), true);
  for (let r = 0; r < 4; r++) for (let c = 0; c < 9; c++) {
    s.addShape(pptx.ShapeType.rect, { x: 9.0 + c * 0.36, y: 1.9 + r * 0.42, w: 0.2, h: 0.12,
      fill: { color: ACCENT, transparency: Math.max(20, 70 - c * 6) }, line: { color: ACCENT, transparency: 100 } });
  }
  s.addText('业务对接 · 实现说明', { x: M, y: 1.9, w: 8, h: 0.3, fontSize: 12, fontFace: BODY_FONT,
    color: ACCENT, bold: true, charSpacing: 2, margin: 0 });
  s.addText('座舱数据采集', { x: M, y: 2.3, w: 9.4, h: 0.8, fontSize: 44, fontFace: TITLE_FONT,
    bold: true, color: PAPER, charSpacing: 2, margin: 0 });
  s.addText('业务对接与实现说明', { x: M, y: 3.1, w: 9.4, h: 0.6, fontSize: 30, fontFace: TITLE_FONT,
    bold: true, color: 'D1D5DB', charSpacing: 1.5, margin: 0 });
  s.addText('依据技术方案 7.2.3 座舱数据采集、技术协议书', { x: M, y: 3.85, w: 9, h: 0.35,
    fontSize: 13, fontFace: BODY_FONT, color: '9CA3AF', margin: 0 });

  const qs = ['UDP 怎么对接', '结构化怎么取', '非结构化怎么接', '开始/暂停/继续/结束怎么控'];
  qs.forEach((t, i) => {
    s.addText(t, { x: M, y: 4.65 + i * 0.42, w: 8, h: 0.3, fontSize: 12, fontFace: BODY_FONT, color: 'E5E7EB', margin: 0 });
  });
  s.addText('— 四个问题，一条链路', { x: M, y: 6.5, w: 8, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: '6B7280', margin: 0 });
}

/* 2 一页看懂 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'OVERVIEW', '一页看懂：四个问题，一条链路');

  const cards = [
    ['01', 'UDP 怎么对接', '接口登记 → 通道映射 → 模板配置 → 网络开通 → 联调验证', ACCENT],
    ['02', '结构化怎么取', '接入 → 定界 → 解帧 → 换算 → 落库，带 μs 时标与序号', GREEN],
    ['03', '非结构化怎么接', '音视频切片与特征、文档抽取与 OCR，按场次对齐', '2F5597'],
    ['04', '怎么控', '开始 / 暂停 / 继续 / 结束，同时管住两类数据', AMBER]
  ];
  cards.forEach(([no, t, d, color], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 1.7 + row * 2.05;
    box(s, x, y, 5.9, 1.8, { fill: SOFT, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y, w: 0.07, h: 1.8, fill: { color }, line: { color } });
    s.addText(no, { x: x + 0.26, y: y + 0.18, w: 0.5, h: 0.28, fontSize: 10, fontFace: MONO, color, margin: 0 });
    s.addText(t, { x: x + 0.78, y: y + 0.14, w: 4.8, h: 0.36, fontSize: 16, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: x + 0.26, y: y + 0.68, w: 5.3, h: 0.85, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('改造边界：新增 UDP 网关与三张元数据表；现有采集任务、资料集、权限不动', {
    x: M, y: 6.35, w: CONTENT_W, h: 0.3, fontSize: 10.5, fontFace: BODY_FONT, color: ACCENT, margin: 0
  });

  footer(s, false);
}

/* 3 现状与边界 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CURRENT STATE', '现状：五条通道，都是“拉”出来的');

  const chans = ['关系库结构化采集', '文件采集（FastDFS/MinIO/HTTP/FTP）', '人工导入（Excel / CSV）', '外部 API 推送', '离线开发同步'];
  chans.forEach((t, i) => {
    const y = 1.6 + i * 0.62;
    box(s, M, y, 5.7, 0.52, { fill: SOFT, line: LINE });
    s.addText(t, { x: M + 0.2, y: y + 0.12, w: 5.3, h: 0.3, fontSize: 10.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  const gaps = [
    ['协议', '无 socket 监听'],
    ['处理', '按表整批，无帧模板'],
    ['时间', '秒级时标，无 μs 链路'],
    ['可靠', '无报文级位点'],
    ['控制', '任务级，无会话状态机']
  ];
  s.addText('五维差距', { x: 6.85, y: 1.5, w: 4, h: 0.3, fontSize: 11.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  gaps.forEach(([k, v], i) => {
    const y = 1.9 + i * 0.6;
    s.addText(k, { x: 6.85, y, w: 0.8, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: RED, margin: 0 });
    s.addText(v, { x: 7.7, y, w: 4.9, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 5.35, CONTENT_W, 1.35, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('改造边界', { x: M + 0.24, y: 5.46, w: 3, h: 0.28, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  s.addText('新增：UDP 接入网关（独立进程 / 端口）+ 通道表、场次表、位点表', {
    x: M + 0.24, y: 5.78, w: CONTENT_W - 0.48, h: 0.26, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  s.addText('扩展：采集任务页增加开始 / 暂停 / 继续 / 结束与事件标记    复用：资料集、对象存储、进度推送、权限', {
    x: M + 0.24, y: 6.06, w: CONTENT_W - 0.48, h: 0.26, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });

  footer(s, false);
}

/* 4 对接五步 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'ONBOARDING', 'UDP 怎么对接：五步，每步有产出物');

  const rows = [
    ['01', '接口登记', '协议、IP、端口、组播组、接收网卡、标称频率', '接口登记表', ACCENT],
    ['02', '通道映射', '按 ICD 录入通道名、位域、类型、系数、量程、单位、采样率', '通道台账', ACCENT],
    ['03', '模板配置', '同步字、帧长、帧计数、时标位置、校验方式、参数区', '帧模板', GREEN],
    ['04', '网络开通', 'IGMP、防火墙放行、网卡绑定、NTP/PTP', '开通确认单', AMBER],
    ['05', '联调验证', '模拟源 30 分钟 + 真实设备比对 + 断源演练 + 标记回溯', '联调报告', RED]
  ];
  rows.forEach(([no, name, desc, out, color], i) => {
    const y = 1.56 + i * 1.0;
    box(s, M, y, CONTENT_W, 0.9, { fill: SOFT, line: LINE });
    s.addText(no, { x: M + 0.18, y: y + 0.24, w: 0.5, h: 0.3, fontSize: 11, fontFace: MONO, color, bold: true, margin: 0 });
    s.addText(name, { x: M + 0.72, y: y + 0.22, w: 1.5, h: 0.32, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(desc, { x: M + 2.3, y: y + 0.2, w: 6.7, h: 0.55, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addShape(pptx.ShapeType.roundRect, { x: M + 9.3, y: y + 0.28, w: 2.45, h: 0.34,
      fill: { color: PAPER }, line: { color: LINE }, rectRadius: 0.05 });
    s.addText(out, { x: M + 9.3, y: y + 0.34, w: 2.45, h: 0.24, fontSize: 9, fontFace: BODY_FONT, color, bold: true, align: 'center', margin: 0 });
  });

  box(s, M, 6.54, CONTENT_W, 0.42, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('合格判定：连续 30 分钟无丢帧、读数与设备一致、事件标记可在回放中定位到帧', {
    x: M + 0.22, y: 6.63, w: CONTENT_W - 0.44, h: 0.26, fontSize: 9.2, fontFace: BODY_FONT, color: '115E59', margin: 0 });

  footer(s, false);
}

/* 5 三张表 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'METADATA', '对接要填的三张表');

  const cols = [
    ['接口级', '怎么连', ['接口名称 / 协议类型', '源地址 / 接收端口', '组播组地址 / 接收网卡', '标称频率 / 数据方向', '对接负责人'], ACCENT],
    ['通道级', '数据是什么', ['通道编码 / 名称', '所属设备 / 数据类型', '起始位 / 位宽 / 字节序', '系数 / 偏移 / 量程', '物理单位 / 采样率'], GREEN],
    ['模板级', '怎么解', ['模板名 / 版本', '同步字（0xEB90）', '帧长 / 帧计数位置', '时标位置与单位', '校验方式 / 参数区'], '2F5597']
  ];
  cols.forEach(([tag, sub, items, color], i) => {
    const x = M + i * 4.05;
    box(s, x, 1.6, 3.85, 4.4, { fill: SOFT, line: LINE });
    s.addShape(pptx.ShapeType.rect, { x, y: 1.6, w: 3.85, h: 0.07, fill: { color }, line: { color } });
    s.addText(tag, { x: x + 0.22, y: 1.78, w: 2.4, h: 0.34, fontSize: 15, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(sub, { x: x + 0.22, y: 2.12, w: 3.4, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, color, margin: 0 });
    items.forEach((t, k) => {
      s.addShape(pptx.ShapeType.ellipse, { x: x + 0.24, y: 2.62 + k * 0.55 + 0.07, w: 0.07, h: 0.07, fill: { color }, line: { color } });
      s.addText(t, { x: x + 0.42, y: 2.54 + k * 0.55, w: 3.2, h: 0.34, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
    });
  });

  s.addText('命名约束：通道编码全局唯一，禁止同名不同义；同一通道只允许一个实例落库', {
    x: M, y: 6.2, w: CONTENT_W, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: AMBER, margin: 0
  });

  footer(s, false);
}

/* 6 网络与联调 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'NETWORK & TEST', '网络开通与联调：最容易卡住的两步');

  s.addText('上线前必须逐项确认', { x: M, y: 1.55, w: 5.6, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const net = [
    '采集网与办公网隔离，独立 VLAN',
    '交换机开启 IGMP Snooping',
    '跨网段配置组播路由（PIM）',
    '防火墙放行 UDP 端口与 IGMP',
    '采集机显式绑定接收网卡',
    '设备与采集节点 NTP / PTP 同步',
    '按峰值 1.5 倍预留缓冲与磁盘'
  ];
  net.forEach((t, i) => {
    const y = 1.95 + i * 0.46;
    s.addShape(pptx.ShapeType.rect, { x: M, y: y + 0.08, w: 0.05, h: 0.16, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.18, y, w: 5.3, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('联调五步', { x: 6.85, y: 1.55, w: 5, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const test = ['模拟源连发 30 分钟', '真实设备抽 3 通道比读数', '人为断源 10 秒验续采', '打标记验回放定位', '出联调报告'];
  test.forEach((t, i) => {
    const y = 1.95 + i * 0.6;
    box(s, 6.85, y, 5.75, 0.5, { fill: SOFT, line: LINE });
    s.addText(String(i + 1), { x: 7.0, y: y + 0.12, w: 0.3, h: 0.26, fontSize: 9.5, fontFace: MONO, color: ACCENT, margin: 0 });
    s.addText(t, { x: 7.35, y: y + 0.12, w: 5.0, h: 0.28, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 5.55, CONTENT_W, 1.15, { fill: 'FEF2F2', line: 'FECACA' });
  s.addText('最常见三个坑', { x: M + 0.24, y: 5.66, w: 3, h: 0.28, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: RED, margin: 0 });
  s.addText('交换机未开 IGMP 导致组播收不到 ｜ 设备与服务器时钟不同步导致时标对不上 ｜ 端口被其他服务占用导致绑定失败', {
    x: M + 0.24, y: 6.0, w: CONTENT_W - 0.48, h: 0.5, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });

  footer(s, false);
}

/* 7 结构化五步 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'STRUCTURED', '怎么获取结构化数据：五步链路');

  const steps = [
    ['接入', '单播 bind / 组播 join\n独立收包线程'],
    ['定界', '搜同步字 + 读帧长\n长度与 CRC 校验'],
    ['解帧', '位域、字节序\n符号扩展'],
    ['换算', '系数 + 偏移\n越界置质量位'],
    ['落库', 'μs 时标 + 序号\n写时序表/资料集']
  ];
  const bw = 2.18, gap = 0.28;
  steps.forEach(([n, d], i) => {
    const x = M + i * (bw + gap);
    box(s, x, 1.78, bw, 1.5, { fill: i === 4 ? INK : SOFT, line: i === 4 ? INK : LINE });
    s.addText(String(i + 1), { x: x + 0.14, y: 1.88, w: 0.35, h: 0.26, fontSize: 9, fontFace: MONO, color: i === 4 ? '67E8F9' : ACCENT, margin: 0 });
    s.addText(n, { x: x + 0.14, y: 2.14, w: bw - 0.28, h: 0.32, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: i === 4 ? PAPER : INK, margin: 0 });
    s.addText(d, { x: x + 0.14, y: 2.52, w: bw - 0.28, h: 0.66, fontSize: 8.8, fontFace: BODY_FONT, color: i === 4 ? 'D1D5DB' : MUTED, margin: 0 });
    if (i < 4) arrow(s, x + bw + 0.03, 2.42, 0.22, 0.18);
  });

  s.addText('定界的三个规则', { x: M, y: 3.55, w: 5, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const rules = [
    ['同步字命中', '在缓冲区搜索 0xEB90，作为候选帧起点'],
    ['长度一致', '帧长字段与实收长度一致，防同步字巧合'],
    ['失败后跳 1 字节', '丢弃 1 字节继续搜索，避免整段错位']
  ];
  rules.forEach(([t, d], i) => {
    const y = 3.95 + i * 0.62;
    s.addShape(pptx.ShapeType.rect, { x: M, y: y + 0.06, w: 0.05, h: 0.18, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.18, y: y - 0.02, w: 2.2, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: M + 2.45, y: y - 0.02, w: 9.4, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 5.95, CONTENT_W, 0.72, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('原则：解析出错只跳过当前帧，不中断整条链路；结束后输出质量报告（总帧数、成功数、失败分布）', {
    x: M + 0.24, y: 6.15, w: CONTENT_W - 0.48, h: 0.35, fontSize: 9.5, fontFace: BODY_FONT, color: AMBER, margin: 0 });

  footer(s, false);
}

/* 8 报文示例 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'EXAMPLE', '一条报文怎么变成一行记录');

  box(s, M, 1.55, CONTENT_W, 1.1, { fill: '0B1220', line: '0B1220' });
  s.addText('原始报文（UDP 数据报，十六进制）', { x: M + 0.22, y: 1.62, w: 6, h: 0.24, fontSize: 8.5, fontFace: BODY_FONT, color: '9CA3AF', margin: 0 });
  s.addText('EB 90  00 34  00 00 30 39  00 00 01 91 3C 5D 8E 44  1F 40  00 FA  00 48', {
    x: M + 0.22, y: 1.9, w: CONTENT_W - 0.44, h: 0.3, fontSize: 13, fontFace: MONO, color: '67E8F9', margin: 0 });
  s.addText('同步字   帧长   帧计数              采样时标(μs)                 参数1  参数2  参数3', {
    x: M + 0.22, y: 2.24, w: CONTENT_W - 0.44, h: 0.24, fontSize: 8, fontFace: BODY_FONT, color: '6B7280', margin: 0 });

  const facts = [
    ['定界', '帧长 0x0034 = 52 字节，与实收一致'],
    ['校验', 'CRC 通过，帧计数 12345 连续'],
    ['时标', '0x000001913C5D8E44 = 1723456789060 μs'],
    ['换算', '按通道台账系数与偏移计算']
  ];
  facts.forEach(([t, d], i) => {
    const x = M + i * 3.05;
    box(s, x, 2.9, 2.85, 1.0, { fill: SOFT, line: LINE });
    s.addText(t, { x: x + 0.16, y: 3.0, w: 2.5, h: 0.28, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: x + 0.16, y: 3.32, w: 2.55, h: 0.5, fontSize: 8.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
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
    x: M, y: 4.15, w: CONTENT_W, colW: [2.5, 3.1, 3.1, 1.9, 1.5],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 10, valign: 'middle',
    rowH: 0.5, autoPage: false, margin: 0.08
  });

  box(s, M, 6.35, CONTENT_W, 0.55, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('落库：session_id=S20260812-03 ｜ channel_id=ENG_RPM ｜ ts=1723456789060 ｜ value=2000.0 ｜ quality=1', {
    x: M + 0.22, y: 6.5, w: CONTENT_W - 0.44, h: 0.28, fontSize: 9.5, fontFace: MONO, color: '115E59', margin: 0 });

  footer(s, false);
}

/* 9 三种模式 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'MODES', '全量、增量、实时：一套引擎三种模式');

  const head = [
    { text: '模式', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '适用对象', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '实现方式', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '位点推进', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const body = [
    ['全量', '离线历史、首次接入', '按主键或时间区间分片并发读取', '分片完成后记录'],
    ['增量', '数据库、周期性文件', '高水位游标 / 时间戳 / 分页游标', '每批成功后推进'],
    ['实时', 'UDP 遥测、生理、RTSP', '常驻订阅，到达即处理', '每帧确认后推进']
  ].map(r => r.map((v, i) => ({ text: v, options: { color: i === 0 ? ACCENT : INK2, bold: i === 0 } })));
  s.addTable([head, ...body], {
    x: M, y: 1.6, w: CONTENT_W, colW: [1.4, 3.2, 5.0, 2.5],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 10.5, valign: 'middle',
    rowH: 0.7, autoPage: false, margin: 0.08
  });

  const notes = [
    ['共同点', '三种模式共用同一套数据源驱动与调度组件，切换只改方案配置'],
    ['差异点', '触发方式、取数对象、节拍不同；实时不轮询，增量按周期，全量安排低峰'],
    ['一致性', '位点统一记录，中断后自最后一条成功数据之后续采，写端唯一约束去重']
  ];
  notes.forEach(([t, d], i) => {
    const y = 4.35 + i * 0.7;
    s.addShape(pptx.ShapeType.rect, { x: M, y: y + 0.06, w: 0.05, h: 0.18, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.18, y: y - 0.02, w: 1.3, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: M + 1.55, y: y - 0.02, w: 10.3, h: 0.3, fontSize: 9.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, false);
}

/* 10 非结构化 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'UNSTRUCTURED', '怎么接入非结构化文件');

  box(s, M, 1.55, 5.95, 4.0, { fill: SOFT, line: LINE });
  s.addText('音视频', { x: M + 0.22, y: 1.66, w: 3, h: 0.34, fontSize: 15, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  s.addText('RTSP 拉流 / MP4 · AVI 文件', { x: M + 0.22, y: 2.0, w: 4.6, h: 0.26, fontSize: 9, fontFace: MONO, color: ACCENT, margin: 0 });
  ['FFmpeg 解码，按关键帧对齐切 30s 片', '音频端点检测，滤除静默与噪声', '提取 MFCC、音高、能量包络', '切片写对象存储，特征写特征表', '切片起止时刻对齐 μs 时间基准'].forEach((t, i) => {
    s.addShape(pptx.ShapeType.ellipse, { x: M + 0.24, y: 2.42 + i * 0.5 + 0.07, w: 0.07, h: 0.07, fill: { color: ACCENT }, line: { color: ACCENT } });
    s.addText(t, { x: M + 0.42, y: 2.34 + i * 0.5, w: 5.3, h: 0.34, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, 6.78, 1.55, 5.95, 4.0, { fill: SOFT, line: LINE });
  s.addText('文档', { x: 7.0, y: 1.66, w: 3, h: 0.34, fontSize: 15, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
  s.addText('PDF · DOCX · 纸质扫描件', { x: 7.0, y: 2.0, w: 4.6, h: 0.26, fontSize: 9, fontFace: MONO, color: ACCENT, margin: 0 });
  ['文本抽取，保留章节层级', '表格识别，还原行列关系', '扫描件走 OCR，输出文字与坐标', '按段落分块并向量化', '低置信度标记为待复核'].forEach((t, i) => {
    s.addShape(pptx.ShapeType.ellipse, { x: 7.02, y: 2.42 + i * 0.5 + 0.07, w: 0.07, h: 0.07, fill: { color: GREEN }, line: { color: GREEN } });
    s.addText(t, { x: 7.2, y: 2.34 + i * 0.5, w: 5.3, h: 0.34, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, M, 5.75, CONTENT_W, 0.9, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('关联方式：两类数据都带 session_id；结构化带 μs 时标，切片带起止时刻——以场次为入口即可同时取到曲线、波形与对应时段音视频。', {
    x: M + 0.24, y: 5.92, w: CONTENT_W - 0.48, h: 0.55, fontSize: 9.5, fontFace: BODY_FONT, color: '115E59', margin: 0 });

  footer(s, false);
}

/* 11 状态机 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'SESSION', '采集会话状态机：五个状态，三条约束');

  const states = [['未开始', MUTED, '已建场次、方案已下发'], ['采集中', GREEN, '开始动作成功'], ['已暂停', AMBER, '暂停动作成功'], ['已结束', INK, '结束动作成功（终态）']];
  states.forEach(([t, color, d], i) => {
    const x = M + i * 3.05;
    box(s, x, 1.85, 2.75, 1.25, { fill: SOFT, line: color });
    s.addText(t, { x, y: 1.98, w: 2.75, h: 0.34, fontSize: 14, fontFace: TITLE_FONT, bold: true, color, align: 'center', margin: 0 });
    s.addText(d, { x: x + 0.1, y: 2.4, w: 2.55, h: 0.55, fontSize: 8.5, fontFace: BODY_FONT, color: MUTED, align: 'center', margin: 0 });
    if (i < 3) arrow(s, x + 2.77, 2.32, 0.24, 0.2);
  });
  s.addText('⇄ 采集中与已暂停之间可反复切换', { x: M, y: 3.22, w: 6, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, color: AMBER, margin: 0 });

  box(s, M, 3.62, CONTENT_W, 0.95, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('异常分支：采集中 → 续采中 → 采集中。中断判定后进入补传，补传完成才回到采集中；不允许自动重连后直接续采。', {
    x: M + 0.24, y: 3.76, w: CONTENT_W - 0.48, h: 0.65, fontSize: 9.5, fontFace: BODY_FONT, color: AMBER, margin: 0 });

  s.addText('三条约束', { x: M, y: 4.8, w: 3, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  [
    ['写位点', '只有“采集中 / 续采中”写位点，暂停与已结束冻结位点'],
    ['人工确认', '从异常恢复必须人工确认，防止带着数据缺口继续'],
    ['终态不可逆', '已结束是终态，续采需新建场次并关联原场次']
  ].forEach(([t, d], i) => {
    const y = 5.2 + i * 0.52;
    s.addText(t, { x: M, y, w: 1.4, h: 0.28, fontSize: 10, fontFace: BODY_FONT, bold: true, color: RED, margin: 0 });
    s.addText(d, { x: M + 1.5, y, w: 10.4, h: 0.3, fontSize: 9.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, false);
}

/* 12 控制矩阵 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'CONTROL', '开始 / 暂停 / 继续 / 结束：两类数据怎么管');

  const head = [
    { text: '动作', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '结构化（UDP 报文）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '非结构化（文件 / RTSP）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '两类都必须做', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['开始', '绑定端口 / 加入组播组；启动收包与解析；初始化位点', '启动扫描或拉流；打开首个文件 / 首帧；建切片任务', '写场次、方案版本、开始时刻'],
    ['暂停', '停解析入库，冻结接收缓冲；位点不动（内核仍在收）', '挂起读取与解码；已传分片保留', '状态置已暂停，停止计时'],
    ['继续', '恢复解析，先消化缓冲再切实时，位点校验后推进', '按 offset / 切片序号续读，跳过已完成', '先比对位点再继续'],
    ['结束', '关 socket、退组、刷缓冲、写最终位点', '停流、关文件、补齐末片、生成清单', '落场次汇总，置已结束']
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
  s.addText('最大差异：UDP 暂停后数据仍在网络上飞，只能靠接收缓冲兜底；建议暂停超过 60 秒自动转“降级”——继续收包、只停入库。', {
    x: M + 0.22, y: 6.54, w: CONTENT_W - 0.44, h: 0.28, fontSize: 9, fontFace: BODY_FONT, color: RED, margin: 0 });

  footer(s, false);
}

/* 13 事件标记 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'EVENT MARK', '事件标记：把“这一刻”钉在时间轴上');

  const steps = [
    ['触发', '鼠标点击面板按钮或按快捷键（F9），不打断采集'],
    ['双时标', '记录客户端时刻与服务端时刻，偏差用于校准'],
    ['绑定位点', '快照各通道当前 seq / ts，标记可定位到帧'],
    ['入事件表', '写库并进入统一时间轴，供回放与复盘']
  ];
  steps.forEach(([t, d], i) => {
    const y = 1.7 + i * 1.05;
    box(s, M, y, 6.0, 0.92, { fill: SOFT, line: LINE });
    s.addText(String(i + 1), { x: M + 0.18, y: y + 0.26, w: 0.35, h: 0.3, fontSize: 10, fontFace: MONO, color: ACCENT, margin: 0 });
    s.addText(t, { x: M + 0.58, y: y + 0.18, w: 1.5, h: 0.32, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: M + 0.58, y: y + 0.52, w: 5.2, h: 0.34, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  box(s, 6.9, 1.7, 5.82, 2.4, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('标记记录字段', { x: 7.1, y: 1.82, w: 5.4, h: 0.3, fontSize: 12, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  ['event_id：标记唯一标识', 'session_id：所属场次', 'type：事件类型（起飞/告警/科目切换）', 'operator：操作人', 'client_ts / server_ts：双时刻（μs）', 'channel_seq：各通道位点快照'].forEach((t, i) => {
    s.addText(t, { x: 7.12, y: 2.18 + i * 0.31, w: 5.4, h: 0.26, fontSize: 9, fontFace: MONO, color: '115E59', margin: 0 });
  });

  box(s, 6.9, 4.3, 5.82, 1.4, { fill: 'FFFBEB', line: 'FDE68A' });
  s.addText('规则：写入后不可修改，只能追加', { x: 7.1, y: 4.42, w: 5.4, h: 0.28, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: AMBER, margin: 0 });
  s.addText('如需更正，补录一条“更正”类型标记并关联原标记，全程留审计；标记可被检索与回放，用于问题定位。', {
    x: 7.1, y: 4.76, w: 5.35, h: 0.8, fontSize: 9, fontFace: BODY_FONT, color: INK2, margin: 0 });

  s.addText('一次按键 = 一条记录 + 一组位点快照，按标记回放即可复现当时场景', {
    x: M, y: 6.1, w: CONTENT_W, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: ACCENT, margin: 0 });

  footer(s, false);
}

/* 14 异常与续采 */
{
  const s = base(pptx.addSlide(), false);
  header(s, 'RESILIENCE', '异常、告警与断点续采');

  s.addText('异常检测', { x: M, y: 1.55, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const det = [
    ['心跳判据', '连续 3 个周期无心跳判中断'],
    ['数据面判据', '连续无新帧、时标跳变、序号跳变、丢包超阈'],
    ['校验判据', '帧长不符、CRC 失败、同步字错位']
  ];
  det.forEach(([t, d], i) => {
    const y = 1.95 + i * 0.62;
    s.addText(t, { x: M, y, w: 1.6, h: 0.28, fontSize: 10, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: M + 1.7, y, w: 4.4, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('三级告警', { x: 6.85, y: 1.55, w: 4, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  [['提示', '单帧异常、偶发乱序', GREEN, GREEN_BG], ['告警', '连续丢帧、速率下降', AMBER, AMBER_BG], ['严重', '心跳中断、整链路无数据', RED, RED_BG]].forEach(([t, d, fg, bg], i) => {
    const y = 1.95 + i * 0.62;
    s.addShape(pptx.ShapeType.roundRect, { x: 6.85, y, w: 0.75, h: 0.42, fill: { color: bg }, line: { color: bg }, rectRadius: 0.05 });
    s.addText(t, { x: 6.85, y: y + 0.08, w: 0.75, h: 0.26, fontSize: 9, fontFace: BODY_FONT, bold: true, color: fg, align: 'center', margin: 0 });
    s.addText(d, { x: 7.75, y: y + 0.08, w: 4.9, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  s.addText('断点续采六步', { x: M, y: 3.95, w: 5, h: 0.3, fontSize: 12, fontFace: BODY_FONT, bold: true, color: INK, margin: 0 });
  const flow = ['中断', '环形缓冲', '读位点', '补传', '去重', '完整性结论'];
  flow.forEach((t, i) => {
    const w = 1.9, gap = 0.15, x = M + i * (w + gap);
    box(s, x, 4.35, w, 0.7, { fill: i === 5 ? INK : SOFT, line: i === 5 ? INK : LINE });
    s.addText(t, { x, y: 4.53, w, h: 0.32, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: i === 5 ? PAPER : INK, align: 'center', margin: 0 });
    if (i < 5) arrow(s, x + w + 0.02, 4.64, 0.11, 0.14);
  });

  box(s, M, 5.35, CONTENT_W, 0.95, { fill: 'FEF2F2', line: 'FECACA' });
  s.addText('UDP 不可回溯：中断时间超过环形缓冲覆盖时长时必然存在缺口，必须如实输出缺失区间，不允许以“补回成功”掩盖。', {
    x: M + 0.24, y: 5.52, w: CONTENT_W - 0.48, h: 0.6, fontSize: 9.5, fontFace: BODY_FONT, color: RED, margin: 0 });

  s.addText('监控三层指标：链路（速率/丢包/乱序/时延）｜节点（CPU/内存/磁盘/队列）｜数据（通道速率/时标连续性/空值/越界）', {
    x: M, y: 6.5, w: CONTENT_W, h: 0.3, fontSize: 9, fontFace: BODY_FONT, color: MUTED, margin: 0 });

  footer(s, false);
}

/* 15 验收 */
{
  const s = base(pptx.addSlide(), true);
  s.addText('ACCEPTANCE', { x: M, y: 1.05, w: 6, h: 0.28, fontSize: 11, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0 });
  s.addText('做到什么程度算交付', { x: M, y: 1.42, w: 10.5, h: 0.6, fontSize: 28, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 1.5, margin: 0 });

  const kpis = [['＜ 1s', '端到端时延'], ['≥ 99%', '中断补回率'], ['0', '去重后重复'], ['≤ 3 层', '采集菜单深度'], ['≥ 20 人', '并发访问']];
  kpis.forEach(([v, l], i) => {
    const x = M + i * 2.45;
    s.addText(v, { x, y: 2.45, w: 2.2, h: 0.5, fontSize: 22, fontFace: TITLE_FONT, bold: true, color: '67E8F9', margin: 0 });
    s.addText(l, { x, y: 2.95, w: 2.2, h: 0.28, fontSize: 9.5, fontFace: BODY_FONT, color: '9CA3AF', margin: 0 });
  });

  const items = [
    ['功能', '技术方案 7.2.3 各条款逐条演示通过；通道台账、场次、标记可查'],
    ['性能', '时延、补回率、重复率、并发四项达标，测试记录可复算'],
    ['可靠性', '断源演练中缺失区间可列清单，不允许“无法解释的缺口”'],
    ['文档', '接口登记表、通道台账、联调报告、场次报告、性能测试报告齐备']
  ];
  items.forEach(([t, d], i) => {
    const y = 3.7 + i * 0.7;
    s.addText(t, { x: M, y, w: 1.2, h: 0.28, fontSize: 10.5, fontFace: BODY_FONT, bold: true, color: ACCENT, margin: 0 });
    s.addText(d, { x: M + 1.3, y, w: 10.8, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: 'E5E7EB', margin: 0 });
  });

  s.addShape(pptx.ShapeType.rect, { x: M, y: 6.35, w: 0.06, h: 0.45, fill: { color: ACCENT }, line: { color: ACCENT } });
  s.addText('先打通一条链路，再谈通道规模。', { x: M + 0.25, y: 6.4, w: 9, h: 0.35, fontSize: 13, fontFace: TITLE_FONT, bold: true, color: PAPER, margin: 0 });

  s.addText('座舱数据采集 · 业务对接与实现', { x: M, y: SLIDE_H - 0.55, w: 7, h: 0.25, fontSize: 9, fontFace: BODY_FONT, color: '6B7280', margin: 0 });
  s.addText(String(pageNo + 1), { x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.55, w: 0.6, h: 0.25, fontSize: 9, fontFace: BODY_FONT, color: '6B7280', align: 'right', margin: 0 });
}

const out = '/Users/wangwei/IdeaProjects/HKBDST2026/座舱数据采集业务对接与实现.pptx';
pptx.writeFile({ fileName: out }).then(() => console.log('OK', out));
