/**
 * 画布 SQL 导入解析：把 CREATE TABLE / PRIMARY KEY / COMMENT ON 语句解析为画布表结构。
 * 仅解析结构，不执行 SQL；不支持索引、外键、检查约束等画布未建模的内容。
 */

export interface SqlImportedColumn {
  name: string
  nameCn: string
  type: string
  length: string
  scale: string
  isPk: boolean
  notNull: boolean
  comment: string
}

export interface SqlImportedTable {
  code: string
  name: string
  comment: string
  columns: SqlImportedColumn[]
}

export interface SqlImportedRelation {
  /** 被引用表（一方） */
  fromTable: string
  fromField: string
  /** 外键表（多方） */
  toTable: string
  toField: string
}

const stripIdentifier = (raw: string) => {
  let value = (raw || '').trim()
  const pairs: { [key: string]: string } = { '"': '"', '`': '`', '[': ']' }
  const first = value.charAt(0)
  if (pairs[first] && value.endsWith(pairs[first])) {
    value = value.slice(1, -1)
  }
  return value.trim()
}

/** 按分号拆分语句，忽略字符串/注释中的分号 */
const splitStatements = (sql: string): string[] => {
  const result: string[] = []
  let current = ''
  let quote: string | null = null
  for (let i = 0; i < sql.length; i++) {
    const ch = sql[i]
    if (quote) {
      current += ch
      if (ch === '\\' && quote === "'") {
        current += sql[i + 1] || ''
        i++
      } else if (ch === quote) {
        if (sql[i + 1] === quote) {
          current += sql[i + 1]
          i++
        } else {
          quote = null
        }
      }
      continue
    }
    if (ch === "'" || ch === '"' || ch === '`') {
      quote = ch
      current += ch
      continue
    }
    if (ch === '-' && sql[i + 1] === '-') {
      while (i < sql.length && sql[i] !== '\n') i++
      current += '\n'
      continue
    }
    if (ch === '/' && sql[i + 1] === '*') {
      i += 2
      while (i < sql.length && !(sql[i] === '*' && sql[i + 1] === '/')) i++
      i++
      current += ' '
      continue
    }
    if (ch === ';') {
      if (current.trim()) result.push(current.trim())
      current = ''
      continue
    }
    // 兼容达梦/Oracle 脚本用单独一行的 / 或 GO 作为语句结束符
    if (ch === '\n') {
      const lineStart = current.lastIndexOf('\n') + 1
      const lineText = current.slice(lineStart).trim()
      if (lineText === '/' || lineText.toUpperCase() === 'GO') {
        current = current.slice(0, lineStart)
        if (current.trim()) result.push(current.trim())
        current = ''
      } else {
        current += '\n'
      }
      continue
    }
    current += ch
  }
  const lastLineStart = current.lastIndexOf('\n') + 1
  const lastLine = current.slice(lastLineStart).trim()
  if (lastLine === '/' || lastLine.toUpperCase() === 'GO') {
    current = current.slice(0, lastLineStart)
  }
  if (current.trim()) result.push(current.trim())
  return result
}

/** 按顶层逗号拆分（忽略括号/字符串内逗号） */
const splitTopLevel = (body: string): string[] => {
  const parts: string[] = []
  let current = ''
  let depth = 0
  let quote: string | null = null
  for (let i = 0; i < body.length; i++) {
    const ch = body[i]
    if (quote) {
      current += ch
      if (ch === '\\' && quote === "'") {
        current += body[i + 1] || ''
        i++
      } else if (ch === quote) {
        if (body[i + 1] === quote) {
          current += body[i + 1]
          i++
        } else {
          quote = null
        }
      }
      continue
    }
    if (ch === "'" || ch === '"' || ch === '`') {
      quote = ch
      current += ch
      continue
    }
    if (ch === '(') {
      depth++
      current += ch
      continue
    }
    if (ch === ')') {
      depth--
      current += ch
      continue
    }
    if (ch === ',' && depth === 0) {
      parts.push(current.trim())
      current = ''
      continue
    }
    current += ch
  }
  if (current.trim()) parts.push(current.trim())
  return parts
}

/** 从 start（指向左括号）开始找到配对的右括号下标 */
const findClosingParen = (text: string, start: number): number => {
  let depth = 0
  let quote: string | null = null
  for (let i = start; i < text.length; i++) {
    const ch = text[i]
    if (quote) {
      if (ch === '\\' && quote === "'") {
        i++
      } else if (ch === quote) {
        if (text[i + 1] === quote) i++
        else quote = null
      }
      continue
    }
    if (ch === "'" || ch === '"' || ch === '`') {
      quote = ch
      continue
    }
    if (ch === '(') depth++
    if (ch === ')') {
      depth--
      if (depth === 0) return i
    }
  }
  return -1
}

const unescapeSqlString = (value: string) => value.replace(/''/g, "'").replace(/\\'/g, "'")

const normalizeType = (rawType: string, args: string[]): { type: string; length: string; scale: string } => {
  const type = rawType.toLowerCase().replace(/\s+/g, ' ').trim()
  const number = (value: string | undefined, fallback: string) =>
    value && /^\d+$/.test(value.trim()) ? value.trim() : fallback
  if (type.includes('varchar') || type.includes('character varying') || type === 'varchar2') {
    return { type: 'varchar', length: number(args[0], '255'), scale: '' }
  }
  if (type === 'char' || type === 'character' || type === 'nchar') {
    return { type: 'char', length: number(args[0], '1'), scale: '' }
  }
  if (type === 'int' || type === 'integer' || type === 'mediumint' || type === 'serial') {
    return { type: 'int', length: '', scale: '' }
  }
  if (type === 'tinyint' || type === 'smallint') {
    return { type: 'smallint', length: '', scale: '' }
  }
  if (type === 'bigint') {
    return { type: 'bigint', length: '', scale: '' }
  }
  if (type === 'decimal' || type === 'numeric' || type === 'number' || type === 'dec') {
    return { type: 'decimal', length: number(args[0], '18'), scale: number(args[1], '0') }
  }
  if (type === 'date') {
    return { type: 'date', length: '', scale: '' }
  }
  if (type.includes('timestamp') || type === 'datetime' || type === 'time') {
    return { type: 'datetime', length: '', scale: '' }
  }
  if (type.includes('text') || type === 'clob' || type === 'blob') {
    return { type: 'text', length: '', scale: '' }
  }
  if (type === 'boolean' || type === 'bool' || type === 'bit') {
    return { type: 'boolean', length: '', scale: '' }
  }
  if (type === 'double' || type.includes('double precision')) {
    return { type: 'double', length: '', scale: '' }
  }
  if (type === 'real' || type === 'float' || type === 'float4' || type === 'float8') {
    return { type: 'float', length: '', scale: '' }
  }
  return { type: 'varchar', length: '255', scale: '' }
}

const parseColumn = (definition: string): SqlImportedColumn | null => {
  const nameMatch = definition.match(
    /^("(?:[^"]|"")+"|`(?:[^`]|``)+`|\[[^\]]+\]|[A-Za-z_][\w$#]*)\s+([\s\S]+)$/
  )
  if (!nameMatch) return null
  const name = stripIdentifier(nameMatch[1].replace(/""/g, '"'))
  const rest = nameMatch[2].trim()
  const multiWordType = rest.match(
    /^(character varying|double precision|timestamp without time zone|timestamp with time zone|time without time zone|time with time zone)\s*(?:\(([^)]*)\))?/i
  )
  let rawType = ''
  let argsText = ''
  if (multiWordType) {
    rawType = multiWordType[1].trim()
    argsText = multiWordType[2] || ''
  } else {
    const typeMatch = rest.match(/^([A-Za-z_][A-Za-z0-9_ ]*?)\s*(?:\(([^)]*)\))?(?=\s|$)/)
    if (!typeMatch) return null
    rawType = typeMatch[1].trim()
    argsText = typeMatch[2] || ''
  }
  const args = argsText
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
  const meta = normalizeType(rawType, args)
  const commentMatch = rest.match(/COMMENT\s+'((?:''|[^'])*)'/i)
  const comment = commentMatch ? unescapeSqlString(commentMatch[1]) : ''
  return {
    name,
    nameCn: comment,
    type: meta.type,
    length: meta.length,
    scale: meta.scale,
    isPk: /\bPRIMARY\s+KEY\b/i.test(rest),
    notNull: /\bNOT\s+NULL\b/i.test(rest) || /\bPRIMARY\s+KEY\b/i.test(rest),
    comment
  }
}

/**
 * 解析 SQL 建表语句。
 * @returns tables：解析出的表；relations：外键推导出的字段关系；warnings：无法识别的语句提示
 */
export function parseSqlSchema(sql: string): {
  tables: SqlImportedTable[]
  relations: SqlImportedRelation[]
  warnings: string[]
} {
  const warnings: string[] = []
  const tableMap = new Map<string, SqlImportedTable>()
  const tableComments = new Map<string, string>()
  const columnComments = new Map<string, string>()
  const relationMap = new Map<string, SqlImportedRelation>()
  const statements = splitStatements(sql || '')

  const cleanTable = (rawName: string) => stripIdentifier(rawName.trim().split('.').pop() || '')

  const addRelation = (parentTable: string, parentField: string, childTable: string, childField: string) => {
    const fromTable = cleanTable(parentTable)
    const toTable = cleanTable(childTable)
    const fromField = stripIdentifier(parentField)
    const toField = stripIdentifier(childField)
    if (!fromTable || !toTable || !fromField || !toField) return
    const key = `${fromTable}.${fromField}->${toTable}.${toField}`.toLowerCase()
    if (!relationMap.has(key)) {
      relationMap.set(key, { fromTable, fromField, toTable, toField })
    }
  }

  const parseForeignKey = (text: string, childTable?: string) => {
    const match = text.match(
      /(?:CONSTRAINT\s+\S+\s+)?FOREIGN\s+KEY\s*\(([^)]+)\)\s*REFERENCES\s+([^\s(]+)\s*\(([^)]+)\)/i
    )
    if (!match || !childTable) return false
    const childColumns = splitTopLevel(match[1]).map((item) => stripIdentifier(item))
    const parentColumns = splitTopLevel(match[3]).map((item) => stripIdentifier(item))
    const count = Math.min(childColumns.length, parentColumns.length)
    for (let i = 0; i < count; i++) {
      addRelation(match[2], parentColumns[i], childTable, childColumns[i])
    }
    return true
  }

  statements.forEach((statement) => {
    // ALTER TABLE 形式的外键
    const alterMatch = statement.match(/^ALTER\s+TABLE\s+([^\s]+)\s+[\s\S]+$/i)
    if (alterMatch) {
      parseForeignKey(statement, cleanTable(alterMatch[1]))
      return
    }

    const tableCommentMatch = statement.match(
      /^COMMENT\s+ON\s+TABLE\s+([^\s]+)\s+IS\s+'((?:''|[^'])*)'/i
    )
    if (tableCommentMatch) {
      const name = stripIdentifier(tableCommentMatch[1].split('.').pop() || '')
      tableComments.set(name.toLowerCase(), unescapeSqlString(tableCommentMatch[2]))
      return
    }
    const columnCommentMatch = statement.match(
      /^COMMENT\s+ON\s+COLUMN\s+([^\s]+)\s+IS\s+'((?:''|[^'])*)'/i
    )
    if (columnCommentMatch) {
      const parts = columnCommentMatch[1].split('.')
      const column = stripIdentifier(parts.pop() || '')
      const table = stripIdentifier(parts.pop() || '')
      columnComments.set(`${table.toLowerCase()}.${column.toLowerCase()}`, unescapeSqlString(columnCommentMatch[2]))
      return
    }

    const createMatch = statement.match(
      /^CREATE\s+(?:TEMPORARY\s+)?TABLE\s+(?:IF\s+NOT\s+EXISTS\s+)?([^\s(]+)\s*\(/i
    )
    if (!createMatch) return
    const rawName = createMatch[1]
    const code = cleanTable(rawName)
    if (!code) {
      warnings.push(`无法识别的表名：${rawName}`)
      return
    }
    const openIndex = statement.indexOf('(', createMatch.index! + createMatch[0].length - 1)
    const closeIndex = findClosingParen(statement, openIndex)
    if (openIndex < 0 || closeIndex < 0) {
      warnings.push(`表 ${code} 的括号不完整，已跳过`)
      return
    }
    const body = statement.slice(openIndex + 1, closeIndex)
    const tail = statement.slice(closeIndex + 1)
    const inlineComment = tail.match(/COMMENT\s*=?\s*'((?:''|[^'])*)'/i)
    const pkColumns = new Set<string>()
    const columns: SqlImportedColumn[] = []

    splitTopLevel(body).forEach((item) => {
      const definition = item.trim()
      if (!definition) return
      if (/^(?:CONSTRAINT\s+\S+\s+)?PRIMARY\s+KEY\b/i.test(definition)) {
        const start = definition.indexOf('(')
        const end = definition.lastIndexOf(')')
        if (start >= 0 && end > start) {
          splitTopLevel(definition.slice(start + 1, end)).forEach((name) => {
            pkColumns.add(stripIdentifier(name).toLowerCase())
          })
        }
        return
      }
      // 表级外键：CONSTRAINT fk_x FOREIGN KEY (a) REFERENCES parent(a)
      if (parseForeignKey(definition, code)) return
      if (/^(UNIQUE|KEY|INDEX|CONSTRAINT|FOREIGN|CHECK|FULLTEXT|SPATIAL|EXCLUDE)\b/i.test(definition)) {
        return
      }
      const column = parseColumn(definition)
      if (column) {
        columns.push(column)
        // 行内外键：flight_no VARCHAR(64) REFERENCES flight_task(flight_no)
        const inlineReference = definition.match(/\bREFERENCES\s+([^\s(]+)\s*\(([^)]+)\)/i)
        if (inlineReference) {
          addRelation(
            inlineReference[1],
            splitTopLevel(inlineReference[2])[0] || '',
            code,
            column.name
          )
        }
      }
    })

    columns.forEach((column) => {
      if (pkColumns.has(column.name.toLowerCase())) {
        column.isPk = true
        column.notNull = true
      }
    })

    const comment = inlineComment ? unescapeSqlString(inlineComment[1]) : ''
    tableMap.set(code.toLowerCase(), {
      code,
      name: comment || code,
      comment,
      columns
    })
  })

  // COMMENT ON 语句可能在 CREATE 之后或之前，统一二次应用
  tableMap.forEach((table, key) => {
    const tableComment = tableComments.get(key)
    if (tableComment) {
      table.comment = tableComment
      table.name = tableComment
    }
    table.columns.forEach((column) => {
      const comment = columnComments.get(`${key}.${column.name.toLowerCase()}`)
      if (comment) {
        column.comment = comment
        column.nameCn = comment
      }
    })
  })

  const tables = Array.from(tableMap.values()).filter((table) => table.columns.length > 0)
  const relations = Array.from(relationMap.values())
  return { tables, relations, warnings }
}
