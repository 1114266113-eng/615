<script lang="ts" setup>
  import { computed, nextTick, onMounted, ref, watch } from 'vue'
  import { ElMessage } from 'element-plus'
  import hljs from 'highlight.js'
  import {
    Close,
    Document,
    InfoFilled,
    Lock,
    MagicStick,
    Promotion,
    RefreshLeft,
    VideoPlay
  } from '@element-plus/icons-vue'
  import ResultSetsPanel from './ResultSetsPanel.vue'
  import { normalizeResultSets, type ResultSetView } from './resultSets'

  /* ============================ 类型与语言定义 ============================ */
  /** 节点类型允许的脚本语言键 */
  type ScriptLanguageKey = 'sql' | 'python' | 'shell' | 'json' | 'text'

  /** 语言配置：高亮语法、状态栏文案、文件后缀与增强插件提示 */
  interface ScriptLanguage {
    /** highlight.js 语言名 */
    hljs: string
    /** 状态栏展示的语言名 */
    label: string
    /** 文件名后缀 */
    ext: string
    /** 该语言可用的增强插件提示（编辑器底部提示条） */
    plugin: string
    /** 是否支持结构化格式化 */
    formattable: boolean
  }

  const LANGUAGES: Record<ScriptLanguageKey, ScriptLanguage> = {
    sql: {
      hljs: 'sql',
      label: 'SQL',
      ext: 'sql',
      plugin: '已启用内置 SQL 高亮；如需语法补全、校验与更完整的格式化，可安装 monaco-editor 插件',
      formattable: true
    },
    python: {
      hljs: 'python',
      label: 'Python',
      ext: 'py',
      plugin: '已启用内置 Python 高亮；如需自动补全与类型检查，可安装 monaco-editor 插件',
      formattable: false
    },
    shell: {
      hljs: 'bash',
      label: 'Shell',
      ext: 'sh',
      plugin: '已启用内置 Shell 高亮；如需 ShellCheck 语法校验，可安装 shellcheck 插件',
      formattable: false
    },
    json: {
      hljs: 'json',
      label: 'JSON',
      ext: 'json',
      plugin: '已启用内置 JSON 高亮与格式化；如需 Schema 校验与补全，可安装 monaco-editor 插件',
      formattable: true
    },
    text: {
      hljs: 'plaintext',
      label: '文本',
      ext: 'txt',
      plugin:
        '当前节点类型暂无内置高亮，安装对应语言的语法插件（如 monaco-editor）后可获得完整编辑体验',
      formattable: false
    }
  }

  /** 节点类型 → 脚本语言：不同类型节点打开不同语言的编辑框 */
  const NODE_TYPE_LANGUAGE: Record<string, ScriptLanguageKey> = {
    hive: 'sql',
    sparksql: 'sql',
    hiveddl: 'sql',
    pyspark: 'python',
    python: 'python',
    shell: 'shell',
    sync: 'json',
    unstructured: 'json'
  }

  /* ============================ 组件属性 ============================ */
  const content = defineModel<string>()

  /**
   * 当前节点选择的「执行库」（`bdst_dev_task.target_connect_id`）。
   * 由父组件用 `:database` + `@update:database` 受控绑定：改库与改脚本都按页签缓存，
   * 保存脚本时一起提交（hiveddl 必须先选库，后端同样强制）。
   * 库里没配执行库时，父组件默认选中数据连接列表的第一条（本组件只负责展示与选择）。
   */
  const database = defineModel<string>('database', { default: '' })

  const props = withDefaults(
    defineProps<{
      /** 节点名称（用于文件名与脚本头部注释） */
      name: string
      /** 节点类型（决定脚本语言） */
      nodeType?: string
      /** 执行库候选项（value 取 connect_id，DbConnect.selectConnect 带出） */
      databaseOptions?: { label: string; value: string }[]
      /** HiveDDL 固定绑定的执行库连接 ID（来自系统配置） */
      hiveddlConnectId?: string
      /** HiveDDL 固定绑定的执行库连接显示名（来自系统配置） */
      hiveddlConnectName?: string
      /** 责任人（脚本头部注释） */
      owner?: string
      /** 调度周期说明（脚本头部注释） */
      schedule?: string
      /** 所属流程是否正在运行（DevFlowRun 提交 + #14 轮询期间为 true） */
      running?: boolean
      /** 本节点的运行结果（父组件轮询 FlowMonitor.selectNodeRunByFlowRun 或试跑得到） */
      runResult?: {
        status?: string
        logs?: string[]
        resultData?: any
        resultSets?: ResultSetView[]
      } | null
    }>(),
    {
      nodeType: '',
      databaseOptions: () => [],
      hiveddlConnectId: '',
      hiveddlConnectName: '',
      owner: '张伟',
      schedule: '每天 02:00 执行',
      running: false,
      runResult: null
    }
  )

  const emit = defineEmits<{
    /** 提交脚本（父组件负责提示 / 落库） */
    submit: [value: string]
    /** 运行：由父组件执行当前节点脚本（单节点试跑，不影响同流程其它节点） */
    run: []
  }>()

  /* ============================ 脚本内容 ============================ */
  const language = computed<ScriptLanguage>(
    () => LANGUAGES[NODE_TYPE_LANGUAGE[props.nodeType] ?? 'text']
  )

  /** SQL 类节点中支持下拉选择执行库的类型（hive / hiveddl 的执行库由系统配置固定，不在此列） */
  const SQL_SELECTABLE_NODE_TYPES = ['sparksql']

  /** 是否展示执行库下拉选择：普通 SQL 节点（hive / sparksql） */
  const showDatabase = computed(() => SQL_SELECTABLE_NODE_TYPES.includes(String(props.nodeType ?? '')))

  /** 是否为执行库由系统配置固定的节点（Hive / HiveDDL 共用配置文件里的 HiveDDL 执行库） */
  const isHiveDdlNode = computed(() => props.nodeType === 'hiveddl' || props.nodeType === 'hive')

  /** 是否具有 HiveDDL 执行库权限（在已授权执行库列表数据中找到了配置文件对应的执行库） */
  const hasHiveDdlPermission = computed(() => {
    if (!isHiveDdlNode.value) return true
    const targetId = String(props.hiveddlConnectId || database.value || '').trim()
    if (!targetId) return false
    return (props.databaseOptions ?? []).some(
      (item) => String(item.value).trim() === targetId
    )
  })

  /** HiveDDL 固定执行库展示名：优先用配置带出的名称，其次从 options 匹配，最后回退 connectId */
  const fixedHiveDdlLabel = computed(() => {
    if (props.hiveddlConnectName) return props.hiveddlConnectName
    const id = props.hiveddlConnectId || database.value
    if (!id) return 'Hive数仓(系统配置)'
    const matched = props.databaseOptions?.find((item) => item.value === id)
    return matched ? matched.label : id
  })

  const hiveDdlTooltip = computed(() => {
    if (!hasHiveDdlPermission.value) {
      const dbName = fixedHiveDdlLabel.value || props.hiveddlConnectId || '该执行库'
      return `当前用户没有执行库「${dbName}」的权限，无法保存`
    }
    return 'Hive / HiveDDL 节点执行库已在系统配置文件中固定指定，无需手动选择'
  })

  /** 是否为 PySpark 类节点（多选关联数据连接） */
  const isPysparkNode = computed(() => props.nodeType === 'pyspark')

  /** PySpark 节点多选数据连接的计算属性（逗号分隔与数组互转） */
  const selectedDatabases = computed<string[]>({
    get: () => {
      const raw = String(database.value ?? '').trim()
      return raw ? raw.split(',').map((s) => s.trim()).filter(Boolean) : []
    },
    set: (val: string[]) => {
      database.value = (val || []).join(',')
    }
  })

  /**
   * 执行库是否必选：普通 SQL 节点留空按「系统主库」执行；hiveddl 固定取系统配置无需前端选择
   */
  const databaseRequired = computed(() => false)

  /** 底部提示：hiveddl 说明「只能写 SQL」与「固定执行库」约束；pyspark 说明数据连接注入规则 */
  const editorHint = computed(() => {
    if (props.nodeType === 'hiveddl') {
      return 'HiveDDL 节点只允许写 SQL 语句（建表 / 改表 / 删表等），执行库已由系统配置文件固定指定；执行时按「;」拆成多条语句逐条发往该库'
    }
    if (props.nodeType === 'hive') {
      return 'Hive 节点执行库已由系统配置文件固定指定（与 HiveDDL 建表节点使用同一个库）；执行时按「;」拆成多条语句逐条发往该库'
    }
    if (props.nodeType === 'pyspark') {
      return 'PySpark 节点可在上方多选关联数据连接，平台运行时代入环境变量 DEV_CONNECTIONS（JSON格式，含各连接 url/user/password/driver）'
    }
    return language.value.plugin
  })
  const code = computed({
    get: () => content.value ?? '',
    set: (value: string) => {
      content.value = value
    }
  })

  /* ==================== 编辑历史：「回滚」= 撤销一步（等同 Ctrl+Z） ==================== */
  /**
   * 本地编辑历史。点「回滚」从历史里回退一格，效果与在编辑器里按 Ctrl+Z 相同。
   *
   * <p>合并口径与浏览器原生撤销栈一致：连续敲键（逐字符输入 / 退格）在
   * {@link HISTORY_MERGE_MS} 窗口内算一步，整块改动（粘贴、换行、Tab 缩进、格式化）
   * 各自单独成一步；所以点一次「回滚」≈ 按一次 Ctrl+Z。
   *
   * <p>起点是「打开节点页签时的那份内容」，最多回退 {@link HISTORY_LIMIT} 步。
   * 页签在父组件里带 `:key`，切走再切回会重建组件、历史从当前缓存内容重新开始记录。
   */
  const HISTORY_LIMIT = 200
  /** 连续输入合并成一步的时间窗口（毫秒） */
  const HISTORY_MERGE_MS = 600
  /** 可合并进上一步的输入类型（InputEvent.inputType）：逐字符输入、退格删除 */
  const MERGEABLE_INPUT_TYPES = ['insertText', 'deleteContentBackward']

  /** 历史栈，第 0 格 = 打开节点页签时的脚本内容 */
  const editHistory = ref<string[]>([content.value ?? ''])
  /** 当前内容在 editHistory 里的下标（数值即「已撤销的步数」） */
  const editHistoryIndex = ref(0)
  /** 上一次记录的时间：用于判断连续输入能否并成一步 */
  let lastRecordAt = 0
  /** 上一步是否可与后续输入合并（整块改动之后，下一段输入另起一步） */
  let lastStepMergeable = false

  /**
   * 把内容追加成新的一步（内容未变化不记录；追加时丢弃已撤销的重做分支）。
   *
   * @param value 编辑后的新内容。必须由调用方传入：父组件以
   *   {@code :model-value + @update:model-value} 受控绑定，子组件 set 之后要等父组件
   *   把新值回传才会更新内部值，此刻直接读 {@link code} 拿到的还是旧值，会被误判成
   *   「内容未变化」而漏记一步。
   */
  const pushHistory = (value: string) => {
    if (editHistory.value[editHistoryIndex.value] === value) return
    editHistory.value.splice(editHistoryIndex.value + 1)
    editHistory.value.push(value)
    if (editHistory.value.length > HISTORY_LIMIT) editHistory.value.shift()
    editHistoryIndex.value = editHistory.value.length - 1
  }

  /**
   * 记录一次编辑。
   *
   * @param inputType 取自 {@link InputEvent}；整块改动（插入缩进、格式化）传空串，使其单独成一步
   * @param value 编辑后的新内容，由调用方传入（原因见 {@link pushHistory}）
   */
  const recordEdit = (inputType: string, value: string) => {
    const now = Date.now()
    const mergeable =
      editHistoryIndex.value > 0 &&
      lastStepMergeable &&
      MERGEABLE_INPUT_TYPES.includes(inputType) &&
      now - lastRecordAt <= HISTORY_MERGE_MS
    lastRecordAt = now
    lastStepMergeable = MERGEABLE_INPUT_TYPES.includes(inputType)
    if (mergeable) {
      // 合并进当前这一步：只覆盖内容、不新增历史
      editHistory.value.splice(editHistoryIndex.value, 1, value)
      return
    }
    pushHistory(value)
  }

  /** 把历史里的当前一格写回编辑器（撤销 / 重做共用），并尽量保住光标位置 */
  const applyHistory = () => {
    const el = inputRef.value
    const target = editHistory.value[editHistoryIndex.value] ?? ''
    const caret = Math.min(el?.selectionStart ?? target.length, target.length)
    code.value = target
    // 撤销 / 重做后的输入另起一步，不再与上一次输入合并
    lastStepMergeable = false
    nextTick(() => {
      el?.setSelectionRange(caret, caret)
      updateCaret()
      syncScroll()
    })
  }

  /**
   * 撤销一步（与编辑器里的 Ctrl+Z 等价）。
   *
   * @returns 是否真的回退了一格（已在历史起点时为 false）
   */
  const undo = () => {
    if (editHistoryIndex.value <= 0) return false
    editHistoryIndex.value -= 1
    applyHistory()
    return true
  }

  /** 重做一步：撤销后又前进一格（Ctrl+Shift+Z / Ctrl+Y），与撤销共用同一套历史 */
  const redo = () => {
    if (editHistoryIndex.value >= editHistory.value.length - 1) return false
    editHistoryIndex.value += 1
    applyHistory()
    return true
  }

  /**
   * 内容被外部改写时，把这份新内容当作新的历史起点。
   *
   * <p>父组件是「先开页签、后异步拉脚本」（{@code activateTab} 先入栈再 {@code loadNodeTask}），
   * 编辑器挂载时内容往往还是空的；不重建起点的话，第一次「回滚」会把脚本清成空白。
   * 自己记账的改动（输入 / 撤销 / 格式化）在 recordEdit / applyHistory 里已同步写入历史，
   * 这里比对到相同内容就跳过。
   */
  watch(content, (value) => {
    const next = value ?? ''
    if (next === (editHistory.value[editHistoryIndex.value] ?? '')) return
    editHistory.value = [next]
    editHistoryIndex.value = 0
    lastStepMergeable = false
  })

  /* ============================ 编辑器：高亮与光标 ============================ */
  const inputRef = ref<HTMLTextAreaElement>()
  const preRef = ref<HTMLPreElement>()
  const gutterRef = ref<HTMLDivElement>()

  const escapeHtml = (value: string) =>
    value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

  /** 语法高亮：highlight.js 会转义 HTML，失败时退化为纯文本 */
  const highlighted = computed(() => {
    const source = code.value
    try {
      return (
        hljs.highlight(source, {
          language: language.value.hljs,
          ignoreIllegals: true
        }).value + '\n'
      )
    } catch {
      return escapeHtml(source) + '\n'
    }
  })

  const lineCount = computed(() => code.value.split('\n').length)
  const caretLine = ref(1)
  const caretColumn = ref(1)

  /** 行 / 列：由 textarea 的光标位置换算 */
  const updateCaret = () => {
    const el = inputRef.value
    if (!el) return
    const index = el.selectionStart ?? 0
    const lineStart = el.value.lastIndexOf('\n', index - 1) + 1
    caretLine.value = el.value.slice(0, lineStart).split('\n').length
    caretColumn.value = index - lineStart + 1
  }

  /** 高亮层与行号列跟随 textarea 滚动 */
  const syncScroll = () => {
    const el = inputRef.value
    if (!el) return
    if (preRef.value) {
      preRef.value.style.transform = `translate(${-el.scrollLeft}px, ${-el.scrollTop}px)`
    }
    if (gutterRef.value) {
      gutterRef.value.style.transform = `translateY(${-el.scrollTop}px)`
    }
  }

  const insertText = (text: string) => {
    const el = inputRef.value
    if (!el) return
    const start = el.selectionStart ?? 0
    const end = el.selectionEnd ?? 0
    el.setRangeText(text, start, end, 'end')
    code.value = el.value
    recordEdit('', el.value)
    updateCaret()
    nextTick(syncScroll)
  }

  const handleInput = (event: Event) => {
    const value = (event.target as HTMLTextAreaElement).value
    code.value = value
    recordEdit((event as InputEvent).inputType ?? '', value)
    updateCaret()
  }

  /** 编辑快捷键：Tab 缩进、回车保持缩进、Ctrl+S 提交 */
  const handleKeydown = (event: KeyboardEvent) => {
    const ctrl = event.ctrlKey || event.metaKey
    const key = event.key.toLowerCase()
    if (ctrl && key === 'z') {
      // 撤销 / 重做统一走本地历史：否则原生撤销栈与「回滚」按钮各记一套，两边会错乱
      event.preventDefault()
      if (event.shiftKey) redo()
      else undo()
      return
    }
    if (ctrl && key === 'y') {
      event.preventDefault()
      redo()
      return
    }
    if (ctrl && key === 's') {
      event.preventDefault()
      handleSubmit()
      return
    }
    if (event.key === 'Tab') {
      event.preventDefault()
      insertText('  ')
      return
    }
    if (event.key === 'Enter') {
      const el = inputRef.value
      if (!el) return
      const index = el.selectionStart ?? 0
      const lineStart = el.value.lastIndexOf('\n', index - 1) + 1
      const line = el.value.slice(lineStart, index)
      const indent = (line.match(/^[ \t]*/) ?? [''])[0]
      // 行尾是左括号 / 冒号时多缩进一级
      const extra = /[{:([(]\s*$/.test(line) ? '  ' : ''
      event.preventDefault()
      insertText(`\n${indent}${extra}`)
    }
  }

  /* ============================ 格式化 ============================ */
  /** SQL 主子句：格式化时按这些关键字换行 */
  const SQL_CLAUSES = [
    'INSERT OVERWRITE TABLE',
    'INSERT INTO TABLE',
    'INSERT INTO',
    'SELECT',
    'FROM',
    'WHERE',
    'GROUP BY',
    'ORDER BY',
    'HAVING',
    'LIMIT',
    'UNION ALL',
    'LEFT JOIN',
    'RIGHT JOIN',
    'INNER JOIN',
    'FULL JOIN',
    'JOIN',
    'ON',
    'VALUES'
  ]

  /**
   * 用占位符屏蔽字符串与注释，避免格式化误伤字面量中的关键字。
   * @returns 与原文等长的掩码字符串，仅保留未加引号 / 非注释的字符
   */
  const maskSqlLiterals = (source: string) => {
    const chars = source.split('')
    let i = 0
    while (i < chars.length) {
      const char = chars[i]
      const next = chars[i + 1]
      if (char === '-' && next === '-') {
        while (i < chars.length && chars[i] !== '\n') chars[i++] = '\u0000'
        continue
      }
      if (char === '/' && next === '*') {
        chars[i++] = '\u0000'
        chars[i++] = '\u0000'
        while (i < chars.length && !(chars[i] === '*' && chars[i + 1] === '/')) {
          chars[i++] = '\u0000'
        }
        continue
      }
      if (char === "'" || char === '"' || char === '`') {
        const quote = char
        chars[i++] = '\u0000'
        while (i < chars.length && chars[i] !== quote) chars[i++] = '\u0000'
        if (i < chars.length) chars[i++] = '\u0000'
        continue
      }
      i += 1
    }
    return chars.join('')
  }

  /** 子句关键字在掩码串中的匹配位置（大小写不敏感、词边界对齐） */
  const matchClause = (masked: string, word: string, from: number) => {
    const target = word.toUpperCase()
    const probe = masked.toUpperCase()
    let index = probe.indexOf(target, from)
    while (index >= 0) {
      const before = index === 0 ? ' ' : probe[index - 1]
      const after = probe[index + target.length] ?? ' '
      if (!/[\w$]/.test(before) && !/[\w$]/.test(after)) {
        return index
      }
      index = probe.indexOf(target, index + 1)
    }
    return -1
  }

  /**
   * SQL 格式化：关键字大写、按主子句换行、SELECT 列表与子句内容缩进。
   * 说明：只处理字符串 / 注释之外的文本，是演示级的轻量格式化。
   */
  const formatSql = (source: string) => {
    const masked = maskSqlLiterals(source)
    const breaks = new Set<number>()
    let cursor = 0
    while (cursor < masked.length) {
      let found = -1
      let foundLength = 0
      SQL_CLAUSES.forEach((clause) => {
        const index = matchClause(masked, clause, cursor)
        if (index >= 0 && (found < 0 || index < found)) {
          found = index
          foundLength = clause.length
        }
      })
      if (found < 0) break
      breaks.add(found)
      cursor = found + foundLength
    }

    const chars = source.split('')
    ;[...breaks]
      .sort((a, b) => b - a)
      .forEach((index) => {
        // 关键字前换成换行：先吃掉已有空白，避免出现多余空行
        let start = index
        while (start > 0 && /\s/.test(chars[start - 1])) start -= 1
        chars.splice(start, index - start, '\n')
      })

    const keywords = SQL_CLAUSES.flatMap((clause) => clause.split(' '))
    return chars
      .join('')
      .split('\n')
      .map((line) => line.replace(/[ \t]+$/, ''))
      .filter((line, index, lines) => line.trim() || lines[index - 1]?.trim())
      .map((line) => {
        const trimmed = line.trim()
        if (!trimmed) return ''
        // 仅大写字符串 / 注释之外的关键字：掩码串与原文一致的片段才参与替换
        const maskedLine = maskSqlLiterals(trimmed)
        const formatted = trimmed.replace(
          /[A-Za-z_][A-Za-z_0-9]*/g,
          (word: string, offset: number) =>
            maskedLine.slice(offset, offset + word.length) === word &&
            keywords.includes(word.toUpperCase())
              ? word.toUpperCase()
              : word
        )
        // 纯标点（如末尾的 ; ）不缩进；SELECT / INSERT 等子句顶格，其余内容缩进 4 空格
        if (/^[;),]+$/.test(formatted)) return formatted
        const isClause = SQL_CLAUSES.some((clause) => formatted.toUpperCase().startsWith(clause))
        return isClause ? formatted : `    ${formatted}`
      })
      .join('\n')
  }

  /** Python / Shell / 文本：清掉行尾空格与多余空行 */
  const formatPlain = (source: string) =>
    `${source
      .replace(/\r\n/g, '\n')
      .split('\n')
      .map((line) => line.replace(/[ \t]+$/, ''))
      .join('\n')
      .replace(/\n{3,}/g, '\n\n')
      .replace(/\n+$/, '')}\n`

  const formatJson = (source: string) => {
    try {
      return `${JSON.stringify(JSON.parse(source), null, 2)}\n`
    } catch (error) {
      ElMessage.error(`JSON 解析失败：${error instanceof Error ? error.message : '格式有误'}`)
      return ''
    }
  }

  const handleFormat = () => {
    let next = ''
    if (language.value.hljs === 'sql') {
      next = formatSql(code.value)
      ElMessage.success('已格式化：子句换行、关键字大写、缩进对齐')
    } else if (language.value.hljs === 'json') {
      next = formatJson(code.value)
      if (!next) return
      ElMessage.success('已格式化：JSON 缩进 2 空格')
    } else {
      next = formatPlain(code.value)
      ElMessage.success('已格式化：清理行尾空格与多余空行')
    }
    code.value = next
    recordEdit('', next)
    nextTick(syncScroll)
  }

  /** 回滚：撤销一步（等同于在编辑器里按 Ctrl+Z） */
  const handleRollback = () => {
    if (!undo()) {
      ElMessage.info('已回到本次打开时的脚本内容，没有可撤销的编辑')
      return
    }
    ElMessage.success('已撤销上一步')
  }

  /* ============================ 运行与结果 ============================ */
  const showBottomPanel = ref(true)
  const activeBottomTab = ref<'log' | 'result'>('log')

  /** 运行日志：直接展示后端节点运行的 log_text（轮询结果由父组件传入） */
  const logs = computed(() => props.runResult?.logs ?? [])

  /** 原始运行结果数据 */
  const rawResult = computed(() => props.runResult?.resultData)

  /** 结果集列表 */
  const scriptResultSets = computed<ResultSetView[]>(() => {
    if (props.runResult?.resultSets && props.runResult.resultSets.length > 0) {
      return props.runResult.resultSets
    }
    if (props.runResult?.resultData !== undefined) {
      return normalizeResultSets(props.runResult.resultData)
    }
    return []
  })

  /** 一级「运行结果」Tab 的角标：结果集数 > 1 时显示个数，否则维持行数（无结果时隐藏） */
  const resultBadge = computed(() => {
    const sets = scriptResultSets.value
    if (sets.length > 1) {
      return String(sets.length)
    }
    if (sets.length === 1) {
      return String(sets[0].rowCount ?? sets[0].rows?.length ?? 0)
    }
    return null
  })

  /** 判断是否包含结果集数据 */
  const isTableData = computed(() => scriptResultSets.value.length > 0)

  watch(
    () => props.running,
    (val, oldVal) => {
      if (val) {
        showBottomPanel.value = true
        activeBottomTab.value = 'log'
      } else if (oldVal && !val) {
        if (scriptResultSets.value.length > 0 || isTableData.value) {
          activeBottomTab.value = 'result'
        }
      }
    }
  )

  watch(
    () => props.runResult,
    (val) => {
      if (val?.logs?.length || val?.resultData !== undefined || val?.resultSets?.length) {
        showBottomPanel.value = true
        if ((scriptResultSets.value.length > 0 || isTableData.value) && !props.running) {
          activeBottomTab.value = 'result'
        }
      }
    },
    { deep: true }
  )

  /**
   * 执行库校验：
   * HiveDDL 节点使用系统配置文件固定指定的执行库，如果没有在执行库列表数据中找到对应的库，
   * 保存时就提示用户没有这个库的权限，无法保存。
   * 普通 SQL 节点选填（留空按系统主库）。
   * @returns 是否通过
   */
  const ensureDatabase = () => {
    if (isHiveDdlNode.value) {
      if (!hasHiveDdlPermission.value) {
        const dbName = fixedHiveDdlLabel.value || props.hiveddlConnectId || '该执行库'
        ElMessage.warning(`您没有执行库「${dbName}」的权限，无法保存`)
        return false
      }
    }
    return true
  }

  /** 运行：转交父组件（只执行当前节点，整条流程运行走画布工具栏「运行流程」） */
  const handleRun = () => {
    if (props.running) return
    if (!ensureDatabase()) return
    emit('run')
  }

  const handleSubmit = () => {
    if (!ensureDatabase()) return
    emit('submit', code.value)
  }

  onMounted(() => {
    // 首次渲染时把光标复位到第一行第一列
    inputRef.value?.setSelectionRange(0, 0)
    updateCaret()
    syncScroll()
  })
</script>

<template>
  <div class="se-root">
    <!-- 文件栏：文件名 + 回滚 / 格式化 / 运行 / 提交 -->
    <div class="se-filebar">
      <span class="se-file">
        <ss:HIcon color="#409eff" :size="15"><Document /></ss:HIcon>
        <span class="se-file-name">{{ name }}.{{ language.ext }}</span>
      </span>
      <div class="se-filebar-right">
        <!-- 执行库：Hive / HiveDDL 节点使用系统固定配置库（不可修改，只读展示） -->
        <template v-if="isHiveDdlNode">
          <span class="se-db-label">执行库</span>
          <el-tooltip
            :content="hiveDdlTooltip"
            placement="bottom"
            :show-after="300"
          >
            <div class="se-db-fixed" :class="{ 'is-no-permission': !hasHiveDdlPermission }">
              <el-icon class="se-db-fixed-icon"><Lock /></el-icon>
              <span class="se-db-fixed-name">{{ fixedHiveDdlLabel }}</span>
              <span v-if="hasHiveDdlPermission" class="se-db-fixed-tag">系统预设</span>
              <span v-else class="se-db-fixed-tag se-db-fixed-tag-danger">无权限</span>
            </div>
          </el-tooltip>
        </template>
        <!-- 普通 SQL 节点 (sparksql)：在这里选目标库；留空按系统主库执行 -->
        <template v-else-if="showDatabase">
          <span class="se-db-label">
            执行库
            <em v-if="databaseRequired">*</em>
          </span>
          <el-select
            :model-value="database"
            class="se-db-select"
            :class="{ 'is-required': databaseRequired && !database }"
            placeholder="请选择执行库"
            size="small"
            clearable
            filterable
            @update:model-value="(value: string) => (database = value)"
          >
            <el-option
              v-for="item in props.databaseOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </template>
        <!-- 数据连接：PySpark 节点在这里多选关联数据源（通过 DEV_CONNECTIONS 注入） -->
        <template v-else-if="isPysparkNode">
          <span class="se-db-label">数据连接</span>
          <el-select
            :model-value="selectedDatabases"
            class="se-db-select se-db-select-multiple"
            placeholder="请选择数据连接（可多选）"
            size="small"
            multiple
            collapse-tags
            collapse-tags-tooltip
            clearable
            filterable
            @update:model-value="(val: string[]) => (selectedDatabases = val)"
          >
            <el-option
              v-for="item in props.databaseOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </template>
        <ss:HButton
          size="small"
          title="撤销一步（等同 Ctrl+Z）"
          :disabled="editHistoryIndex <= 0"
          @click="handleRollback"
        >
          <ss:HIcon><RefreshLeft /></ss:HIcon>
          回滚
        </ss:HButton>
        <ss:HButton size="small" @click="handleFormat">
          <ss:HIcon><MagicStick /></ss:HIcon>
          格式化
        </ss:HButton>
        <ss:HButton size="small" :loading="running" @click="handleRun">
          <ss:HIcon><VideoPlay /></ss:HIcon>
          运行
        </ss:HButton>
        <ss:HButton size="small" type="primary" @click="handleSubmit">
          <ss:HIcon><Promotion /></ss:HIcon>
          保存
        </ss:HButton>
      </div>
    </div>

    <!-- 代码区：行号 + 高亮层 + 输入层 -->
    <div class="se-code">
      <div class="se-gutter">
        <div ref="gutterRef" class="se-gutter-inner">
          <div
            v-for="line in lineCount"
            :key="line"
            class="se-line-no"
            :class="{ 'is-active': line === caretLine }"
          >
            {{ line }}
          </div>
        </div>
      </div>
      <div class="se-editor">
        <pre ref="preRef" class="se-highlight" aria-hidden="true"><code
          class="hljs"
          v-html="highlighted"
        ></code></pre>
        <textarea
          ref="inputRef"
          class="se-input"
          wrap="off"
          spellcheck="false"
          :value="code"
          @input="handleInput"
          @scroll="syncScroll"
          @click="updateCaret"
          @keyup="updateCaret"
          @keydown="handleKeydown"
        ></textarea>
      </div>
    </div>

    <!-- 运行日志与运行结果面板：双 Tab 切换，支持表格展示与 Excel 导出 -->
    <div
      v-if="showBottomPanel && (running || logs.length || rawResult !== undefined)"
      class="se-bottom-panel"
    >
      <div class="se-bottom-tabs">
        <div class="se-bottom-tabs-left">
          <div
            class="se-bottom-tab"
            :class="{ 'is-active': activeBottomTab === 'log' }"
            @click="activeBottomTab = 'log'"
          >
            运行日志
          </div>
          <div
            class="se-bottom-tab"
            :class="{ 'is-active': activeBottomTab === 'result' }"
            @click="activeBottomTab = 'result'"
          >
            运行结果
            <span v-if="resultBadge !== null" class="se-badge">{{ resultBadge }}</span>
          </div>
        </div>
        <div class="se-bottom-tabs-right">
          <ss:HButton size="small" link title="关闭面板" @click="showBottomPanel = false">
            <ss:HIcon :size="14"><Close /></ss:HIcon>
          </ss:HButton>
        </div>
      </div>
      <div class="se-bottom-content">
        <!-- Tab 1: 运行日志 -->
        <div v-show="activeBottomTab === 'log'" class="se-log">
          <div v-if="!logs.length" class="se-log-line"> [INFO] 已提交运行，等待节点执行… </div>
          <div v-for="(line, index) in logs" :key="index" class="se-log-line">
            {{ line }}
          </div>
        </div>
        <!-- Tab 2: 运行结果 -->
        <div v-show="activeBottomTab === 'result'" class="se-result-pane">
          <ResultSetsPanel
            :sets="scriptResultSets"
            :node-name="props.name"
            :node-id="props.id"
            :raw-result="rawResult"
            theme="dark"
          />
        </div>
      </div>
    </div>

    <!-- 编辑器插件 / 类型约束提示 -->
    <div class="se-plugin">
      <ss:HIcon :size="13"><InfoFilled /></ss:HIcon>
      <span>{{ editorHint }}</span>
    </div>

    <!-- 状态栏 -->
    <div class="se-statusbar">
      <span>行 {{ caretLine }}, 列 {{ caretColumn }}</span>
      <span class="se-divider">|</span>
      <span>{{ language.label }}</span>
      <span class="se-divider">|</span>
      <span>UTF-8</span>
      <span class="se-resource">资源组: default_resource_group</span>
    </div>
  </div>
</template>

<style scoped>
  .se-root {
    display: flex;
    flex-direction: column;
    height: 100%;
    overflow: hidden;
    background-color: #fff;
  }

  /* 文件栏 */
  .se-filebar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 8px 12px;
    border-bottom: 1px solid var(--default-border);
  }

  .se-file {
    display: inline-flex;
    align-items: center;
    gap: 6px;
  }

  .se-file-name {
    font-size: 13px;
    font-weight: 500;
    color: var(--art-gray-900);
  }

  .se-filebar-right {
    display: flex;
    align-items: center;
    /* gap: 8px; */
  }

  /* 执行库：SQL 节点（hive / sparksql / hiveddl）的选择器 */
  .se-db-label {
    font-size: 12px;
    color: var(--art-gray-900);
    white-space: nowrap;
  }

  .se-db-label em {
    font-style: normal;
    color: var(--el-color-danger);
  }

  .se-db-select {
    width: 200px;
    margin-right: 50px;
  }

  .se-db-select.se-db-select-multiple {
    width: 260px;
  }

  /* hiveddl 未选库时描边提醒（保存 / 运行会被拦下） */
  .se-db-select.is-required :deep(.el-select__wrapper) {
    box-shadow: 0 0 0 1px var(--el-color-danger) inset;
  }

  /* HiveDDL 固定执行库徽标（只读展示） */
  .se-db-fixed {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 24px;
    padding: 0 8px;
    margin-right: 50px;
    font-size: 12px;
    color: var(--art-gray-800, #333);
    background: #f4f6f8;
    border: 1px solid #dcdfe6;
    border-radius: 4px;
    cursor: default;
    user-select: none;
    box-sizing: border-box;
  }

  .se-db-fixed.is-no-permission {
    border-color: #fde2e2;
    background: #fef0f0;
  }

  .se-db-fixed-icon {
    font-size: 12px;
    color: #909399;
  }

  .se-db-fixed-name {
    max-width: 140px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-weight: 500;
  }

  .se-db-fixed-tag {
    font-size: 10px;
    line-height: 14px;
    padding: 0 4px;
    border-radius: 3px;
    background: #e1f3d8;
    color: #67c23a;
    border: 1px solid #b3e19d;
  }

  .se-db-fixed-tag.se-db-fixed-tag-danger {
    background: #fef0f0;
    color: #f56c6c;
    border-color: #fde2e2;
  }

  /* 代码区 */
  .se-code {
    display: flex;
    flex: 1;
    min-height: 0;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 13px;
    line-height: 22px;
    color: #a6accd;
    background-color: #1e1e1e;
  }

  .se-gutter {
    flex: 0 0 56px;
    padding: 12px 8px 12px 0;
    overflow: hidden;
    color: #5c6370;
    text-align: right;
    background-color: #1e1e1e;
    border-right: 1px solid #2c313a;
    user-select: none;
  }

  .se-gutter-inner {
    will-change: transform;
  }

  .se-line-no {
    height: 22px;
  }

  .se-line-no.is-active {
    color: #d7dae0;
  }

  .se-editor {
    position: relative;
    flex: 1;
    min-width: 0;
    overflow: hidden;
  }

  .se-highlight,
  .se-input {
    position: absolute;
    top: 0;
    left: 0;
    box-sizing: border-box;
    width: 100%;
    height: 100%;
    padding: 12px 16px;
    margin: 0;
    font-family: inherit;
    font-size: inherit;
    line-height: inherit;
    white-space: pre;
    tab-size: 4;
    border: 0;
  }

  .se-highlight {
    /* 裁剪只能交给外层 .se-editor：pre 会随 textarea 滚动被 transform 平移，
     overflow: hidden 的裁剪窗口也会跟着平移，首屏（约 20 行）之外的代码
     会被永久裁掉，怎么滚动都显示不出来 */
    overflow: visible;
    pointer-events: none;
    will-change: transform;
  }

  .se-highlight code {
    display: block;
    padding: 0;
    font-family: inherit;
  }

  /* 输入层与高亮层完全重叠，文字透明只保留光标 */
  .se-input {
    overflow: auto;
    color: transparent;
    resize: none;
    background-color: transparent;
    caret-color: #d7dae0;
    outline: none;
  }

  .se-input::selection {
    background-color: rgb(64 158 255 / 35%);
  }

  /* 运行面板（日志 / 结果 双 Tab） */
  .se-bottom-panel {
    display: flex;
    flex-direction: column;
    height: 250px;
    background-color: #22262e;
    border-top: 1px solid #2c313a;
  }

  .se-bottom-tabs {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 34px;
    padding: 0 12px;
    background-color: #1a1d24;
    border-bottom: 1px solid #2c313a;
    user-select: none;
  }

  .se-bottom-tabs-left {
    display: flex;
    align-items: center;
    gap: 16px;
    height: 100%;
  }

  .se-bottom-tab {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 100%;
    font-size: 12px;
    color: #8b949e;
    cursor: pointer;
    border-bottom: 2px solid transparent;
    transition: all 0.2s;
  }

  .se-bottom-tab:hover {
    color: #c9d1d9;
  }

  .se-bottom-tab.is-active {
    font-weight: 500;
    color: #58a6ff;
    border-bottom-color: #58a6ff;
  }

  .se-badge {
    display: inline-block;
    padding: 1px 6px;
    font-size: 11px;
    line-height: 14px;
    color: #58a6ff;
    background-color: rgb(56 139 253 / 15%);
    border-radius: 10px;
  }

  .se-bottom-tabs-right {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .se-bottom-content {
    flex: 1;
    min-height: 0;
    overflow: hidden;
  }

  .se-log {
    height: 100%;
    padding: 8px 16px;
    overflow-y: auto;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 12px;
    line-height: 1.9;
    color: #a6accd;
    background-color: #22262e;
  }

  .se-log-line {
    white-space: pre-wrap;
    word-break: break-all;
  }

  .se-result-pane {
    display: flex;
    flex-direction: column;
    height: 100%;
    background-color: #22262e;
  }

  .se-table-wrap {
    flex: 1;
    min-height: 0;
    overflow: auto;
    background-color: #22262e;
  }

  /* 深色表格适配：与脚本编辑器及运行日志背景保持一致 */
  .se-table-wrap :deep(.el-table) {
    --el-table-border-color: #2c313a;
    --el-table-header-bg-color: #1a1d24;
    --el-table-header-text-color: #c9d1d9;
    --el-table-row-hover-bg-color: #2c313c;
    --el-table-tr-bg-color: #22262e;
    --el-table-text-color: #abb2bf;
    --el-table-bg-color: #22262e;
    background-color: #22262e;
    color: #abb2bf;
  }

  .se-table-wrap :deep(.el-table th.el-table__cell) {
    background-color: #1a1d24;
    color: #c9d1d9;
    border-bottom: 1px solid #2c313a;
    border-right: 1px solid #2c313a;
  }

  .se-table-wrap :deep(.el-table td.el-table__cell) {
    background-color: #22262e;
    color: #abb2bf;
    border-bottom: 1px solid #2c313a;
    border-right: 1px solid #2c313a;
  }

  .se-table-wrap
    :deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
    background-color: #1e2228;
  }

  .se-table-wrap :deep(.el-table__inner-wrapper::before) {
    background-color: #2c313a;
  }

  .se-table-wrap :deep(.el-table__border-left-patch) {
    background-color: #2c313a;
  }

  .se-table-wrap :deep(.el-table--border .el-table__inner-wrapper::after) {
    background-color: #2c313a;
  }

  .se-table-wrap :deep(.el-table__empty-block) {
    background-color: #22262e;
  }

  .se-table-wrap :deep(.el-table__empty-text) {
    color: #8b949e;
  }

  .se-result-raw {
    height: 100%;
    padding: 10px 16px;
    margin: 0;
    overflow: auto;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 12px;
    line-height: 1.6;
    color: #abb2bf;
    background-color: #1a1d24;
    border: 1px solid #2c313a;
    border-radius: 4px;
  }

  .se-result-empty {
    display: flex;
    align-items: center;
    justify-content: center;
    height: 100%;
    font-size: 13px;
    color: #8b949e;
    background-color: #22262e;
  }

  /* 插件提示与状态栏 */
  .se-plugin {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 6px 12px;
    font-size: 12px;
    color: #909399;
    background-color: #f5f7fa;
    border-top: 1px solid var(--default-border);
  }

  .se-statusbar {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 5px 12px;
    font-size: 12px;
    color: #606266;
    background-color: #f5f7fa;
    border-top: 1px solid var(--default-border);
  }

  .se-divider {
    color: #dcdfe6;
  }

  .se-resource {
    margin-left: auto;
    color: #909399;
  }

  /* 深色代码区的语法配色（与项目 one-dark-pro 主题保持一致） */
  :deep(.hljs) {
    color: #a6accd;
  }

  :deep(.hljs-comment),
  :deep(.hljs-quote) {
    color: #6f747d;
  }

  :deep(.hljs-keyword),
  :deep(.hljs-doctag),
  :deep(.hljs-formula) {
    color: #c792ea;
  }

  :deep(.hljs-string),
  :deep(.hljs-regexp),
  :deep(.hljs-meta-string) {
    color: #aed07e;
  }

  :deep(.hljs-number),
  :deep(.hljs-attr),
  :deep(.hljs-variable),
  :deep(.hljs-template-variable) {
    color: #de7e61;
  }

  :deep(.hljs-title),
  :deep(.hljs-built_in),
  :deep(.hljs-class) {
    color: #82aaff;
  }

  :deep(.hljs-type),
  :deep(.hljs-name),
  :deep(.hljs-selector-tag),
  :deep(.hljs-deletion),
  :deep(.hljs-subst) {
    color: #f07178;
  }

  :deep(.hljs-literal) {
    color: #56b6c2;
  }

  :deep(.hljs-symbol),
  :deep(.hljs-bullet),
  :deep(.hljs-link),
  :deep(.hljs-meta),
  :deep(.hljs-selector-id) {
    color: #61aeee;
  }

  :deep(.hljs-section),
  :deep(.hljs-attribute),
  :deep(.hljs-selector-class) {
    color: #aed07e;
  }

  :deep(.hljs-strong) {
    font-weight: 700;
  }
</style>
