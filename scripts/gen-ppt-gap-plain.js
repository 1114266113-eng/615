/**
 * 项目现状差距分析（大白话版）
 */
const pptxgen = require('pptxgenjs');

const pptx = new pptxgen();
pptx.layout = 'LAYOUT_WIDE';
pptx.author = 'HKBDST2026';
pptx.title = '项目现状差距分析';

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

let pageNo = 1;

function base(s, dark) { s.background = { color: dark ? INK : PAPER }; return s; }
function header(s, kicker, title, dark) {
  s.addText(kicker, { x: M, y: 0.42, w: CONTENT_W, h: 0.26, fontSize: 11, fontFace: BODY_FONT,
    color: dark ? '9CA3AF' : ACCENT, bold: true, charSpacing: 1, margin: 0 });
  s.addText(title, { x: M, y: 0.7, w: CONTENT_W, h: 0.55, fontSize: 25, fontFace: TITLE_FONT,
    bold: true, color: dark ? PAPER : INK, charSpacing: 1, margin: 0 });
}
function footer(s, dark) {
  pageNo += 1;
  s.addText('项目现状差距分析', { x: M, y: SLIDE_H - 0.48, w: 6, h: 0.24,
    fontSize: 8.5, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', margin: 0 });
  s.addText(String(pageNo).padStart(2, '0'), { x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.48, w: 0.6, h: 0.24,
    fontSize: 8.5, fontFace: BODY_FONT, color: dark ? '6B7280' : '9CA3AF', align: 'right', margin: 0 });
}
function box(s, x, y, w, h, o = {}) {
  s.addShape(pptx.ShapeType.roundRect, { x, y, w, h, fill: { color: o.fill || SOFT },
    line: { color: o.line || LINE }, rectRadius: o.radius === undefined ? 0.06 : o.radius });
}
function chip(s, x, y, w, text, fg, bg) {
  s.addShape(pptx.ShapeType.roundRect, { x, y, w, h: 0.34, fill: { color: bg }, line: { color: bg }, rectRadius: 0.07 });
  s.addText(text, { x, y, w, h: 0.34, fontSize: 10, fontFace: BODY_FONT, bold: true, color: fg, align: 'center', valign: 'middle', margin: 0 });
}

/* ============ 1 封面 ============ */
{
  const s = base(pptx.addSlide(), true);
  for (let r = 0; r < 4; r++) for (let c = 0; c < 9; c++) {
    s.addShape(pptx.ShapeType.rect, { x: 9.0 + c * 0.36, y: 1.9 + r * 0.42, w: 0.2, h: 0.12,
      fill: { color: ACCENT, transparency: Math.max(20, 70 - c * 6) }, line: { color: ACCENT, transparency: 100 } });
  }
  s.addText('对照技术方案和采集要求，逐条对账', {
    x: M, y: 1.95, w: 9, h: 0.3, fontSize: 13, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 1, margin: 0 });
  s.addText('这个项目离验收\n还差多少？', {
    x: M, y: 2.35, w: 10, h: 1.6, fontSize: 40, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0 });

  const stats = [['12 项', '功能要求'], ['0 项', '完全做到'], ['8 项', '做了一半'], ['4 项', '完全没做']];
  stats.forEach(([v, l], i) => {
    s.addText(v, { x: M + i * 2.45, y: 4.5, w: 2.2, h: 0.5, fontSize: 23, fontFace: TITLE_FONT, bold: true,
      color: i === 1 ? 'FCA5A5' : (i === 2 ? 'FCD34D' : PAPER), margin: 0 });
    s.addText(l, { x: M + i * 2.45, y: 5.02, w: 2.3, h: 0.28, fontSize: 10, fontFace: BODY_FONT, color: '9CA3AF', margin: 0 });
  });

  s.addText('另有 8 项性能指标：0 项达标', {
    x: M, y: 6.3, w: 9, h: 0.3, fontSize: 12, fontFace: BODY_FONT, color: 'FCA5A5', margin: 0 });
}

/* ============ 2 总账 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '总账', '一句话：能管数据，不能采实时数据');

  s.addText('说人话：现在这套系统，是把数据“搬进来、存起来、管起来”的仓库管理；'
    + '但验收要的是“设备一开，数据自己流进来”的实时采集。前者已经能用，后者基本没有。', {
    x: M, y: 1.6, w: CONTENT_W, h: 0.75, fontSize: 13, fontFace: BODY_FONT, color: INK, margin: 0 });

  const cards = [
    ['已经能用的', '5 条通道', '数据库搬数据、收文件、读 Excel、别人推数据进来、跨库倒数据', GREEN, GREEN_BG],
    ['做了一半的', '8 项功能', '有个样子，但离验收要求还差关键一块', AMBER, AMBER_BG],
    ['完全没做的', '4 项功能', '实时读取、音视频识别、文档扫描识别、断了接着采', RED, RED_BG],
    ['性能', '8 项指标', '1 项都没达标，最硬的一条：实时延迟 < 1 秒，现在没有实时链路，无从谈起', RED, RED_BG]
  ];
  cards.forEach(([t, num, d, fg, bg], i) => {
    const col = i % 2, row = Math.floor(i / 2);
    const x = M + col * 6.1, y = 2.7 + row * 1.95;
    box(s, x, y, 5.9, 1.72, { fill: bg, line: LINE });
    s.addText(t, { x: x + 0.22, y: y + 0.16, w: 3.4, h: 0.34, fontSize: 14.5, fontFace: TITLE_FONT, bold: true, color: fg, margin: 0 });
    s.addText(num, { x: x + 4.5, y: y + 0.18, w: 1.2, h: 0.3, fontSize: 11, fontFace: BODY_FONT, bold: true, color: fg, align: 'right', margin: 0 });
    s.addText(d, { x: x + 0.22, y: y + 0.58, w: 5.45, h: 1.0, fontSize: 10.5, fontFace: BODY_FONT, color: INK2, margin: 0 });
  });

  footer(s, false);
}

/* ============ 3 已经能用的 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '已经能用的', '五条通道，全是“主动去拿”，不是“自己流进来”');

  const head = [
    { text: '通道', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '大白话', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '验收用得上吗', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['搬数据库', '把别人数据库里的表，按任务定期搬到自家库里', '用得上：历史数据、配置数据'],
    ['收文件', '从 FTP、网盘类存储收文件，按修改时间挑新的', '用得上：离线音视频、文档包'],
    ['读 Excel / CSV', '上传表格，按列对应入库', '用得上：补录、小批量数据'],
    ['接别人推的数据', '外部系统调用接口把数据推进来', '用得上：第三方系统对接'],
    ['跨库倒数据', '用 SQL、同步任务把数据在库之间搬', '用得上：数据加工搬运']
  ];
  const body = rows.map(([a, b, c]) => [
    { text: a, options: { color: GREEN, bold: true } },
    { text: b, options: { color: INK } },
    { text: c, options: { color: MUTED } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.55, w: CONTENT_W, colW: [2.2, 6.4, 3.5],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 10.5, valign: 'middle',
    rowH: 0.62, autoPage: false, margin: 0.06
  });

  box(s, M, 5.6, CONTENT_W, 0.95, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('共同特点', { x: M + 0.24, y: 5.72, w: 2, h: 0.28, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  s.addText('都是“建个任务，到点去拿，整批入库”。最小单位是“一张表”或“一个文件”，没有“一帧”“一个通道”这种细粒度。', {
    x: M + 0.24, y: 6.06, w: CONTENT_W - 0.48, h: 0.4, fontSize: 10.5, fontFace: BODY_FONT, color: '115E59', margin: 0 });

  footer(s, false);
}

/* ============ 4 做了一半的 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '做了一半的 · 8 项', '有个样子，但离验收还差关键一块');

  const head = [
    { text: '#', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } },
    { text: '验收要求（大白话）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '现在能做到', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '还差什么', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['a', '能接飞机设备、生理仪、仿真、文档等各类数据', '能接数据库、文件、Excel', '飞机总线、生理仪等设备接口一个都没有'],
    ['c', 'CSV、Excel、JSON、二进制报文都能读懂', '只有 Excel / CSV 能读', 'JSON、ACMI、txt 没做；设备二进制报文读不懂'],
    ['f', '全量、增量、实时三种方式都能采', '全量和增量有了', '实时没有；消息队列、API 拉取没有'],
    ['g', '能建“场次”，一次实验一张卡，能复制历史卡', '有资料集、元数据管理', '没有“场次”这个概念，实验信息没地方填'],
    ['h', '通道台账：采样率、单位、量程都登记清楚', '只知道连哪台数据库', '通道的采样率、单位、量程字段没有'],
    ['i', '多个设备打包成一个采集方案，一键下发', '一次只能配一个任务', '没有方案编排，也没有冲突检查、冻结下发'],
    ['j', '开始、暂停、继续、结束四个按钮都能用', '只能手动触发、看进度条', '没有暂停/继续/结束，没有事件标记'],
    ['k', '指标能自定义、有阈值、能看实时曲线', '只能看任务成没成功', '没有指标配置、阈值告警、实时曲线']
  ];
  const body = rows.map(([no, a, b, c]) => [
    { text: no, options: { color: ACCENT, bold: true, align: 'center' } },
    { text: a, options: { color: INK, bold: true } },
    { text: b, options: { color: GREEN } },
    { text: c, options: { color: RED } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.5, w: CONTENT_W, colW: [0.5, 4.6, 3.4, 3.6],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 8.8, valign: 'middle',
    rowH: 0.56, autoPage: false, margin: 0.05
  });

  footer(s, false);
}

/* ============ 5 完全没做的 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '完全没做的 · 4 项', '这四项，代码里一行都没有');

  const cards = [
    ['b', '实时读取与分类', '飞机上的数据是“设备推过来”的，要一直开着端口听。现在系统只会“到点去拿”，听不懂“推”。',
      '设备一开机，数据接不进来', RED],
    ['d', '音视频识别', '视频现在只能存起来、点开看。机器不认识画面里发生了什么，也不会从语音里提特征。',
      '行为分析、训练复盘做不了', RED],
    ['e', '文档扫描识别', 'PDF 电子版能打开，但扫描件（纸质手册拍照、扫描）转不成文字，更没法检索。',
      '手册知识进不了系统', RED],
    ['l', '断了接着采', '采集断了就断了，只能重头再来。没有“记到哪了”，也没有“从断点接着来”。',
      '中断即丢数据，无法证明完整', RED]
  ];
  cards.forEach(([no, t, d, impact], i) => {
    const y = 1.55 + i * 1.32;
    box(s, M, y, CONTENT_W, 1.18, { fill: 'FEF2F2', line: 'FECACA' });
    s.addText(no, { x: M + 0.22, y: y + 0.14, w: 0.5, h: 0.4, fontSize: 19, fontFace: TITLE_FONT, bold: true, color: RED, margin: 0 });
    s.addText(t, { x: M + 0.8, y: y + 0.14, w: 2.6, h: 0.34, fontSize: 14, fontFace: TITLE_FONT, bold: true, color: INK, margin: 0 });
    s.addText(d, { x: M + 3.5, y: y + 0.16, w: 6.6, h: 0.85, fontSize: 9.8, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addText(impact, { x: M + 10.2, y: y + 0.3, w: 2.4, h: 0.55, fontSize: 9.5, fontFace: BODY_FONT, bold: true, color: RED, margin: 0 });
  });

  footer(s, false);
}

/* ============ 6 UDP 三个零 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '差得最多的地方', 'UDP 采集：三个“零”');

  const zeros = [
    ['0 行代码', '全项目搜 socket 收数据的代码，一行都没有。', '设备数据从网络上来，系统没有一个“门”能收'],
    ['0 套模板', '没有“把字节翻译成数字”的规则表。', '就算收到了字节，也读不懂 0xEB90 后面是什么意思'],
    ['0 个位点', '没有“采到哪一帧”的记录。', '断了不知道断在哪，更没法接着采']
  ];
  zeros.forEach(([t, d, r], i) => {
    const y = 1.6 + i * 1.35;
    box(s, M, y, CONTENT_W, 1.2, { fill: 'FFFBEB', line: 'FDE68A' });
    s.addText(t, { x: M + 0.24, y: y + 0.2, w: 1.8, h: 0.4, fontSize: 17, fontFace: TITLE_FONT, bold: true, color: AMBER, margin: 0 });
    s.addText(d, { x: M + 0.24, y: y + 0.62, w: 6.6, h: 0.4, fontSize: 10, fontFace: BODY_FONT, color: INK2, margin: 0 });
    s.addText(r, { x: M + 7.2, y: y + 0.32, w: 4.6, h: 0.55, fontSize: 10, fontFace: BODY_FONT, color: AMBER, bold: true, margin: 0 });
  });

  box(s, M, 5.75, CONTENT_W, 0.85, { fill: 'ECFEFF', line: 'A5F3FC' });
  s.addText('大白话', { x: M + 0.24, y: 5.87, w: 2, h: 0.28, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: '115E59', margin: 0 });
  s.addText('飞机数据就像自来水：验收要求“水龙头一开，水自己流进来”，现在系统只有“水桶”——别人舀进来才能存，自己不会接水管。', {
    x: M + 0.24, y: 6.2, w: CONTENT_W - 0.48, h: 0.35, fontSize: 10.5, fontFace: BODY_FONT, color: '115E59', margin: 0 });

  footer(s, false);
}

/* ============ 7 性能对账 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '性能对账', '8 项指标，1 项都没达标');

  const head = [
    { text: '指标', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '要求（大白话）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '现状', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '判定', options: { bold: true, color: PAPER, fill: { color: INK }, align: 'center' } }
  ];
  const rows = [
    ['实时延迟', '从设备出数到系统收到，不超过 1 秒', '没有实时链路，无从谈起', '未实现'],
    ['菜单深度', '点 3 下之内能找到功能', '实测要 4 层，多了一层', '不满足'],
    ['清洗规则', '至少 7 种“洗数据”的办法', '只有 1、2 种（查重复、查枚举）', '不满足'],
    ['转换规则', '至少 5 种“换格式”的办法', '一种都没有', '不满足'],
    ['并发人数', '20 个人同时用不卡', '没压测过，不知道', '待验证'],
    ['断电恢复', '断电后 15 分钟内能恢复', '没演练过', '部分具备'],
    ['故障频率', '1000 小时内坏不了一次', '单机部署，坏一台全停', '不满足'],
    ['自动备份', '备份数据能保留至少 3 小时窗口', '没有备份功能', '未实现']
  ];
  const body = rows.map(([a, b, c, d]) => {
    const bad = d === '未实现' || d === '不满足';
    const mid = d === '部分具备' || d === '待验证';
    return [
      { text: a, options: { color: INK, bold: true } },
      { text: b, options: { color: INK2 } },
      { text: c, options: { color: INK2 } },
      { text: d, options: { color: bad ? RED : (mid ? AMBER : GREEN), bold: true, align: 'center', fill: { color: bad ? RED_BG : (mid ? AMBER_BG : GREEN_BG) } } }
    ];
  });
  s.addTable([head, ...body], {
    x: M, y: 1.5, w: CONTENT_W, colW: [1.8, 5.6, 3.2, 1.5],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 9.2, valign: 'middle',
    rowH: 0.5, autoPage: false, margin: 0.05
  });

  s.addText('注意：最硬的两条（延迟、故障率）不是调参数能解决的，得先把实时链路建起来。', {
    x: M, y: 6.6, w: CONTENT_W, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: AMBER, margin: 0 });

  footer(s, false);
}

/* ============ 8 要补的功能清单 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '缺的功能清单', '按“先保验收、再补体验”排序');

  const groups = [
    ['P0 · 不补这些，验收直接不过', RED, RED_BG, [
      'UDP 收数程序：开个“门”，让设备数据流进来',
      '报文模板：把字节翻译成数字的规则表（含 0xEB90 示例）',
      '断点续采：记“采到哪了”，断了接着采、去重、报缺口',
      '实时链路打点：让“延迟 < 1 秒”有得测、有得证明'
    ]],
    ['P1 · 补上这些，功能条款才完整', AMBER, AMBER_BG, [
      '场次管理：一次实验一张卡，能复制历史场次',
      '通道台账：采样率、单位、量程登记齐全',
      '开始 / 暂停 / 继续 / 结束四个按钮 + 事件标记',
      '采集方案：多设备打包、冲突检查、一键下发'
    ]],
    ['P2 · 补上这些，体验和规模才够', ACCENT, 'ECFEFF', [
      '音视频解析：切片、端点检测、特征提取',
      '文档 OCR：扫描件转文字、分块检索',
      '指标与实时曲线：阈值告警、边采边看',
      '清洗 / 转换算子：补足 7 种清洗、5 种转换'
    ]]
  ];
  groups.forEach(([t, fg, bg, items], gi) => {
    const x = M + gi * 4.05;
    box(s, x, 1.6, 3.85, 4.55, { fill: bg, line: LINE });
    s.addText(t, { x: x + 0.2, y: 1.74, w: 3.45, h: 0.6, fontSize: 11, fontFace: TITLE_FONT, bold: true, color: fg, margin: 0 });
    items.forEach((item, i) => {
      s.addShape(pptx.ShapeType.ellipse, { x: x + 0.22, y: 2.55 + i * 0.82 + 0.07, w: 0.07, h: 0.07, fill: { color: fg }, line: { color: fg } });
      s.addText(item, { x: x + 0.4, y: 2.47 + i * 0.82, w: 3.3, h: 0.72, fontSize: 9.2, fontFace: BODY_FONT, color: INK2, margin: 0 });
    });
  });

  s.addText('另有两项“改配置就能办”：菜单从 4 层合并到 3 层；数据库连接池按 1.5 倍压力做压测出报告。', {
    x: M, y: 6.35, w: CONTENT_W, h: 0.3, fontSize: 10, fontFace: BODY_FONT, color: GREEN, margin: 0 });

  footer(s, false);
}

/* ============ 9 验收怎么判 ============ */
{
  const s = base(pptx.addSlide(), false);
  header(s, '验收怎么判', '一条一条对，全部能过才算过');

  const head = [
    { text: '验收项', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '怎么测（大白话）', options: { bold: true, color: PAPER, fill: { color: INK } } },
    { text: '过了的标准', options: { bold: true, color: PAPER, fill: { color: INK } } }
  ];
  const rows = [
    ['功能 12 项', '现场逐条演示，模拟设备 + 真实设备各演一遍', '12 项全过'],
    ['实时延迟', '设备出数和系统收到各记一个时间，看差值', '小于 1 秒'],
    ['菜单深度', '挨个功能点一遍，数点几下', '3 下以内'],
    ['清洗 / 转换', '拿脏数据、不同格式数据各试一遍', '清洗 7 种、转换 5 种'],
    ['并发', '20 台电脑同时用，看卡不卡', '不卡、不出错'],
    ['断电恢复', '直接拔电源，计时', '15 分钟内恢复'],
    ['断了接着采', '人为拔网线 10 秒，看补回来多少', '补回 ≥ 99%，重复 = 0'],
    ['备份', '查备份记录和保留时长', '能回退到 3 小时前']
  ];
  const body = rows.map(r => [
    { text: r[0], options: { color: INK, bold: true } },
    { text: r[1], options: { color: INK2 } },
    { text: r[2], options: { color: '115E59', bold: true } }
  ]);
  s.addTable([head, ...body], {
    x: M, y: 1.5, w: CONTENT_W, colW: [2.4, 6.4, 3.3],
    border: { pt: 0.5, color: LINE }, fontFace: BODY_FONT, fontSize: 9.5, valign: 'middle',
    rowH: 0.52, autoPage: false, margin: 0.06
  });

  s.addText('测试记录要留档：什么时间、什么条件、测出来多少、结论是什么，都能查。', {
    x: M, y: 6.6, w: CONTENT_W, h: 0.3, fontSize: 9.5, fontFace: BODY_FONT, color: MUTED, margin: 0 });

  footer(s, false);
}

/* ============ 10 结尾 ============ */
{
  const s = base(pptx.addSlide(), true);
  s.addText('SUMMARY', { x: M, y: 1.4, w: 6, h: 0.28, fontSize: 11, fontFace: BODY_FONT, color: ACCENT, bold: true, charSpacing: 2, margin: 0 });
  s.addText('三条实话', {
    x: M, y: 1.8, w: 8, h: 0.6, fontSize: 30, fontFace: TITLE_FONT, bold: true, color: PAPER, charSpacing: 2, margin: 0 });

  const pts = [
    ['实话一', '功能：4 项完全没做、8 项做了一半，没有一项能算“完全做到”。', RED],
    ['实话二', '性能：8 项指标 0 项达标；延迟和故障率这两条，得先有实时链路才有资格谈。', AMBER],
    ['实话三', '路径：先把 UDP 收数、报文模板、断点续采三件事干完（P0），验收才有底。', GREEN]
  ];
  pts.forEach(([t, d, color], i) => {
    const y = 2.75 + i * 0.85;
    box(s, M, y, CONTENT_W, 0.72, { fill: '273244', line: '374151' });
    s.addText(t, { x: M + 0.24, y: y + 0.2, w: 1.1, h: 0.3, fontSize: 11.5, fontFace: TITLE_FONT, bold: true, color, margin: 0 });
    s.addText(d, { x: M + 1.4, y: y + 0.16, w: 10.3, h: 0.45, fontSize: 11.5, fontFace: BODY_FONT, color: 'E5E7EB', margin: 0 });
  });

  s.addShape(pptx.ShapeType.rect, { x: M, y: 6.15, w: 0.06, h: 0.5, fill: { color: ACCENT }, line: { color: ACCENT } });
  s.addText('先把水管接上，再谈水够不够用。', {
    x: M + 0.25, y: 6.2, w: 10, h: 0.4, fontSize: 15, fontFace: TITLE_FONT, bold: true, color: PAPER, margin: 0 });

  s.addText('项目现状差距分析', { x: M, y: SLIDE_H - 0.55, w: 6, h: 0.25, fontSize: 9, fontFace: BODY_FONT, color: '6B7280', margin: 0 });
  s.addText(String(pageNo + 1), { x: SLIDE_W - M - 0.6, y: SLIDE_H - 0.55, w: 0.6, h: 0.25, fontSize: 9, fontFace: BODY_FONT, color: '6B7280', align: 'right', margin: 0 });
}

const out = '/Users/wangwei/IdeaProjects/HKBDST2026/项目现状差距分析.pptx';
pptx.writeFile({ fileName: out }).then(() => console.log('OK', out));
