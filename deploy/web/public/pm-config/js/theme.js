/*!
 * theme.js —— 主题运行时（浅色 / 深色 / 跟随系统）
 * ---------------------------------------------------------------------------
 * 约定：
 *   - localStorage 键：pm_theme（light | dark | system），默认 system；
 *   - 解析结果写到 <html data-theme="light|dark">，并同步 <body class="dark-theme">，
 *     后者用于兼容项目内已存在的 body.dark-theme 深色规则；
 *   - 同源 iframe：本文件自身在每个页面独立解析（localStorage 同源共享，天然一致，
 *     无闪烁），主框架另外在子文档 load 时主动同步 data-theme / dark-theme 并注入
 *     theme.css + theme.js（覆盖未接入本文件的页面）。
 *   - 对外 API：window.PMTheme = { get(), resolved(), set(mode), apply(), syncFrames() }
 * 载入位置：紧跟各页面 <body> 开标签之后（同步执行，保证首次绘制前完成设置）。
 * ---------------------------------------------------------------------------
 */
(function (global) {
  'use strict';

  if (global.PMTheme) { return; }

  var KEY = 'pm_theme';
  var HK_KEY = 'hicfe:theme'; /* Vue 版流程编辑器（pmui/editor）自带的主题持久化键 */
  var MODES = ['light', 'dark', 'system'];

  var doc = document;
  var root = doc.documentElement;

  /* 本文件自身地址，用于在不同 base href / 部署路径下都能定位 theme.css */
  var SELF_SRC = (function () {
    try { var c = doc.currentScript; return (c && c.src) || null; } catch (e) { return null; }
  })();

  function assetUrl(rel) {
    if (SELF_SRC) {
      var base = SELF_SRC.replace(/[?#].*$/, '').replace(/js\/theme\.js$/, '');
      if (base && base !== SELF_SRC) { return base + rel; }
    }
    try { return new URL(rel, doc.baseURI).href; } catch (e) { return rel; }
  }

  var mql = null;
  try { mql = global.matchMedia ? global.matchMedia('(prefers-color-scheme: dark)') : null; } catch (e) { mql = null; }

  function validMode(v) { return MODES.indexOf(v) >= 0; }
  function systemTheme() { return (mql && mql.matches) ? 'dark' : 'light'; }
  function resolveTheme(mode) { return mode === 'system' ? systemTheme() : mode; }

  function loadMode() {
    try {
      var v = global.localStorage ? global.localStorage.getItem(KEY) : null;
      if (validMode(v)) { return v; }
      /* 兼容：用户此前只在 Vue 流程编辑器内切换过主题（该应用使用 hicfe:theme） */
      var hk = global.localStorage ? global.localStorage.getItem(HK_KEY) : null;
      return validMode(hk) ? hk : 'system';
    } catch (e) { return 'system'; }
  }
  function save(key, value) {
    try { if (global.localStorage) { global.localStorage.setItem(key, value); } } catch (e) {}
  }

  var state = { mode: loadMode() };
  state.theme = resolveTheme(state.mode);

  /* ---------------- 子文档（iframe）同步 ---------------- */
  function hasThemeCss(d) {
    try { return !!d.querySelector('link[href*="theme.css"]'); } catch (e) { return true; }
  }
  function injectAssets(d) {
    try {
      var head = d.head || d.getElementsByTagName('head')[0];
      if (!head) { return; }
      if (!hasThemeCss(d)) {
        var link = d.createElement('link');
        link.rel = 'stylesheet';
        link.href = assetUrl('css/theme.css');
        link.setAttribute('data-pm-theme', '1');
        head.appendChild(link);
      }
      var win = null;
      try { win = d.defaultView; } catch (e) { win = null; }
      if (!(win && win.PMTheme)) {
        var sc = d.createElement('script');
        sc.src = assetUrl('js/theme.js');
        sc.setAttribute('data-pm-theme', '1');
        head.appendChild(sc);
      }
    } catch (e) {}
  }
  function isBlank(d) {
    try { return !d.URL || d.URL === 'about:blank' || d.URL === 'about:srcdoc'; } catch (e) { return true; }
  }
  function applyBodyClass(d) {
    try {
      var b = d.body;
      if (!b) { return false; }
      if (state.theme === 'dark') { b.classList.add('dark-theme'); } else { b.classList.remove('dark-theme'); }
      return true;
    } catch (e) { return false; }
  }
  /* 同源子/本文档里“自带主题系统”的应用（Vue 流程编辑器）：
     其暗色由元素级 .hk-flow-editor[data-theme=dark] 整套令牌驱动，
     所以除 documentElement 外还要同步这些元素自身的 data-theme。 */
  function syncElementThemes(d) {
    try {
      var list = d.querySelectorAll('[data-theme]');
      for (var i = 0; i < list.length; i++) {
        var el = list[i];
        if (el === d.documentElement) { continue; }
        var cls = (el.getAttribute && el.getAttribute('class')) || '';
        if (cls.indexOf('hk-') >= 0) {
          el.setAttribute('data-theme', state.theme);
        }
      }
    } catch (e) {}
  }
  /* 往子文档投递一个合成的 storage 事件，触发其自带的 hicfe:theme 监听逻辑
     （流程编辑器用 globalThis.addEventListener("storage", ...) 跟随主题）。 */
  function pulseStorage(d) {
    try {
      var win = d.defaultView;
      if (!win || !win.dispatchEvent) { return; }
      var ev = null;
      if (typeof win.StorageEvent === 'function') {
        ev = new win.StorageEvent('storage', { key: HK_KEY, newValue: state.mode, url: d.URL || '' });
      } else if (win.Event) {
        ev = new win.Event('storage');
        ev.key = HK_KEY;
        ev.newValue = state.mode;
      }
      if (ev) { win.dispatchEvent(ev); }
    } catch (e) {}
  }
  function syncDoc(d, inject) {
    try {
      if (!d || !d.documentElement) { return false; }
      d.documentElement.setAttribute('data-theme', state.theme);
      d.documentElement.setAttribute('data-theme-mode', state.mode);
    } catch (e) { return false; }
    applyBodyClass(d);
    syncElementThemes(d);
    pulseStorage(d);
    if (inject !== false) { injectAssets(d); }
    return true;
  }
  function syncFrames() {
    var frames = doc.getElementsByTagName('iframe');
    for (var i = 0; i < frames.length; i++) {
      var d = null;
      try { d = frames[i].contentDocument || (frames[i].contentWindow && frames[i].contentWindow.document); } catch (e) { d = null; }
      if (d && !isBlank(d)) { syncDoc(d, true); }
    }
  }

  /* ---------------- 应用 / 事件 ---------------- */
  function apply() {
    root.setAttribute('data-theme', state.theme);
    root.setAttribute('data-theme-mode', state.mode);
    applyBodyClass(doc);
    syncElementThemes(doc);
    syncFrames();
  }
  function emit() {
    try {
      var detail = { mode: state.mode, theme: state.theme };
      var ev;
      if (typeof global.CustomEvent === 'function') {
        ev = new global.CustomEvent('pmthemechange', { detail: detail });
      } else {
        ev = doc.createEvent('CustomEvent');
        ev.initCustomEvent('pmthemechange', false, false, detail);
      }
      doc.dispatchEvent(ev);
    } catch (e) {}
  }
  function set(mode) {
    if (!validMode(mode)) { return state.mode; }
    state.mode = mode;
    state.theme = resolveTheme(mode);
    save(KEY, mode);
    save(HK_KEY, mode);
    apply();
    emit();
    return state.mode;
  }
  function onSystemChange() {
    if (state.mode !== 'system') { return; }
    var next = systemTheme();
    if (next === state.theme) { return; }
    state.theme = next;
    apply();
    emit();
  }

  /* 系统外观实时跟随 */
  try {
    if (mql) {
      if (mql.addEventListener) { mql.addEventListener('change', onSystemChange); }
      else if (mql.addListener) { mql.addListener(onSystemChange); }
    }
  } catch (e) {}

  /* 同源其它文档（含 iframe 内容页）切换主题时同步 */
  global.addEventListener('storage', function (e) {
    if (!e || !e.key) { return; }
    if (e.key === KEY) {
      var mode = validMode(e.newValue) ? e.newValue : 'system';
      if (mode !== state.mode) { set(mode); }
    } else if (e.key === HK_KEY && validMode(e.newValue) && e.newValue !== state.mode) {
      /* 流程编辑器内部切换主题时，主框架跟随 */
      set(e.newValue);
    }
  });

  /* iframe 载入完成（capture，覆盖动态创建的 iframe）后同步 */
  doc.addEventListener('load', function (e) {
    var t = e.target;
    if (!t || t.tagName !== 'IFRAME') { return; }
    var d = null;
    try { d = t.contentDocument; } catch (err) { d = null; }
    if (d && !isBlank(d)) { syncDoc(d, true); }
  }, true);

  /* 启动：以 pm_theme 为唯一真源，并镜像给 Vue 流程编辑器（hicfe:theme） */
  save(HK_KEY, state.mode);
  apply();
  if (!doc.body) {
    /* 若本文件被放在 <head>：body 出现后立刻补上 dark-theme 类 */
    doc.addEventListener('DOMContentLoaded', function () { applyBodyClass(doc); syncFrames(); });
    try {
      var mo = new MutationObserver(function () {
        if (applyBodyClass(doc)) { mo.disconnect(); }
      });
      mo.observe(root, { childList: true });
    } catch (e) {}
  }
  global.addEventListener('load', function () {
    applyBodyClass(doc);
    syncElementThemes(doc);
    syncFrames();
  });

  global.PMTheme = {
    KEY: KEY,
    MODES: MODES,
    get: function () { return state.mode; },
    resolved: function () { return state.theme; },
    set: function (mode) { return set(mode); },
    apply: apply,
    syncFrames: syncFrames
  };
})(window);
