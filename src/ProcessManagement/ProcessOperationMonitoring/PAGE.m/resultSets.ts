export interface ResultSetColumn {
  prop: string
  label: string
}

export interface ResultSetView {
  key: string // s1 / s2，来自 index，轮询时保持稳定
  index: number
  label: string // 「结果 1」
  sql?: string
  columns: ResultSetColumn[]
  rows: Record<string, any>[]
  rowCount: number
  truncated: boolean
}

/**
 * 提取对象数组的所有 key 作为列名并保持首次出现顺序
 */
function extractColumnsFromRows(rows: Record<string, any>[]): ResultSetColumn[] {
  const keySet = new Set<string>()
  rows.forEach((row) => {
    if (row && typeof row === 'object') {
      Object.keys(row).forEach((k) => keySet.add(k))
    }
  })
  return Array.from(keySet).map((col) => ({
    prop: col,
    label: col
  }))
}

/**
 * 把后端返回的各种 payload（新版 result_sets、旧版 data 数组、草稿试跑返回）归一化为 ResultSetView[]
 */
export function normalizeResultSets(payload: any): ResultSetView[] {
  if (!payload) return []

  // 1. payload.result_sets 是数组 → 新后端形态
  if (Array.isArray(payload.result_sets)) {
    return payload.result_sets.map((item: any, idx: number) => {
      const index = typeof item?.index === 'number' ? item.index : idx + 1
      const rows = Array.isArray(item?.rows) ? item.rows : []
      let columns: ResultSetColumn[] = []
      if (Array.isArray(item?.columns) && item.columns.length > 0) {
        columns = item.columns.map((col: any) => {
          if (typeof col === 'string') {
            return { prop: col, label: col }
          }
          if (col && typeof col === 'object') {
            const prop = String(col.prop || col.name || col.label || '')
            const label = String(col.label || col.name || col.prop || '')
            return { prop, label }
          }
          return { prop: String(col), label: String(col) }
        })
      } else {
        columns = extractColumnsFromRows(rows)
      }

      const rowCount = typeof item?.row_count === 'number' ? item.row_count : rows.length
      const truncated =
        typeof item?.truncated === 'boolean' ? item.truncated : rowCount > rows.length

      return {
        key: `s${index}`,
        index,
        label: `结果 ${index}`,
        sql: typeof item?.sql === 'string' ? item.sql : '',
        columns,
        rows,
        rowCount,
        truncated
      }
    })
  }

  // 2. payload.data 是对象数组，或 payload 本身是对象数组 → 单个结果集（老数据、历史运行记录）
  const candidateRows = Array.isArray(payload?.data)
    ? payload.data
    : Array.isArray(payload)
      ? payload
      : null

  if (candidateRows) {
    const isObjectArray =
      candidateRows.length > 0 && typeof candidateRows[0] === 'object' && candidateRows[0] !== null

    if (isObjectArray) {
      return [
        {
          key: 's1',
          index: 1,
          label: '结果 1',
          sql: '',
          columns: extractColumnsFromRows(candidateRows),
          rows: candidateRows,
          rowCount: candidateRows.length,
          truncated: candidateRows.length >= 1000
        }
      ]
    }
  }

  // 3. 其它 → 返回空数组
  return []
}
