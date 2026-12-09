import { ref, computed } from "vue";
import * as XLSX from "xlsx";
import { ElMessage } from "element-plus";
import {
  selectNoMetaDataByRescatalogId,
  selectMetaDataByRescatalogId,
} from "@/api/rescatalog/rescatalogType";
import { TreeNode, MateData } from "./types";

const treeData = ref<TreeNode[]>([]);
const listData = ref<MateData[]>([]);
const typeSelectKey = ref<string>("");
const filterWord = ref<string>("");
const filterRightWord = ref<string>("");
const leftChecked = ref<MateData[]>([]);
const selectedValues = ref<MateData[]>([]);
const rightChecked = ref<MateData[]>([]);

const formatTreeData = (data: any): TreeNode[] => {
  return data.map((item: any) => ({
    ...item,
    text: item.data.name,
    children: item.children ? formatTreeData(item.children) : null,
  }));
};

/** 元数据接口直接返回数据库列名（大写），统一转换为页面使用的字段名 */
const normalizeMeta = (row: any) => ({
  ...row,
  metadata_id: row.metadata_id ?? row.METADATA_ID ?? row.id,
  metadata_code: row.metadata_code ?? row.METADATA_CODE ?? "",
  metadata_name: row.metadata_name ?? row.METADATA_NAME ?? "",
  metadata_name_en: row.metadata_name_en ?? row.METADATA_NAME_EN ?? "",
  data_type: row.data_type ?? row.DATA_TYPE ?? "",
  data_length: row.data_length ?? row.DATA_LENGTH ?? "",
  data_scale: row.data_scale ?? row.DATA_SCALE ?? "",
  metadata_seq: row.metadata_seq ?? row.METADATA_SEQ,
  metadata_memo: row.metadata_memo ?? row.METADATA_MEMO ?? "",
});

const rowsOf = (res: any): any[] => {
  const payload = res?.data ?? res;
  const list = Array.isArray(payload) ? payload : payload?.data;
  return (Array.isArray(list) ? list : []).map(normalizeMeta);
};

/** 加载可选元数据列表 */
const loadMateData = (id: string) => {
  selectNoMetaDataByRescatalogId({ rescatalog_id: id }).then((res: any) => {
    listData.value = rowsOf(res);
  });
};

/** 加载已选元数据列表 */
const loadSelectMateData = (id: string) => {
  if (!id) {
    selectedValues.value = [];
    return;
  }
  selectMetaDataByRescatalogId({ rescatalog_id: id }).then((res: any) => {
    selectedValues.value = rowsOf(res);
  });
};

/** 左侧列表（排除已选 + 搜索过滤） */
const leftListData = computed(() => {
  return listData.value.filter((item) => {
    const isSelected = selectedValues.value.some(
      (sel) => sel.metadata_id == item.metadata_id,
    );
    const matchFilter =
      !filterWord.value ||
      item.metadata_code.indexOf(filterWord.value) !== -1;
    return !isSelected && matchFilter;
  });
});

/** 左侧总数（排除已选） */
const leftTotal = computed(() => leftListData.value.length);

/** 右侧列表（搜索过滤） */
const rightListData = computed(() => {
  return selectedValues.value.filter(
    (item) =>
      !filterRightWord.value ||
      item.metadata_code.indexOf(filterRightWord.value) !== -1,
  );
});

/* ========== Excel 导入 ========== */

/**
 * 严格判断字符串是否日期（2025-10-14 / 2025/10/14 / 2025-10-14 10:00:00）。
 * 不能直接用 new Date(s)：V8 会把 "WIDE-2026-0001"、"HUD-60" 这类编码误判成合法日期，
 * 导致该列被推断成 TIMESTAMP，导入时字符串转时间戳报 Data convertion error。
 */
const DATE_STRING_RE = /^\d{4}[-/]\d{1,2}[-/]\d{1,2}([ T]\d{1,2}:\d{2}(:\d{2}(\.\d+)?)?)?$/;
const isRealDateString = (s: string): boolean => {
  if (!DATE_STRING_RE.test(s)) return false;
  const d = new Date(s.replace(/\//g, "-").replace(" ", "T"));
  return !isNaN(d.getTime());
};

const inferColumnType = (columnValues: any[]): { type: string; length: number } => {
  const nonEmpty = columnValues.filter(
    (v) => v !== null && v !== undefined && v !== ""
  );
  if (nonEmpty.length === 0) {
    return { type: "VARCHAR", length: 200 };
  }

  // 只有整列全部是合法日期才推断为 TIMESTAMP（混入脏数据的一律按 VARCHAR 存）
  let allDate = true;
  let hasNumber = true;
  let maxStringLen = 0;

  for (const v of nonEmpty) {
    if (v instanceof Date) {
      maxStringLen = Math.max(maxStringLen, 19);
    } else if (typeof v === "number") {
      allDate = false;
    } else if (typeof v === "string") {
      const s = v.trim();
      maxStringLen = Math.max(maxStringLen, s.length);
      if (!isRealDateString(s)) {
        allDate = false;
      }
      if (isNaN(Number(s))) {
        hasNumber = false;
      }
    } else {
      allDate = false;
      hasNumber = false;
    }
  }

  if (allDate) return { type: "TIMESTAMP", length: 0 };
  if (hasNumber) return { type: "NUMBER", length: 18 };
  const len = Math.max(50, Math.min(2000, Math.ceil(maxStringLen * 1.5)));
  return { type: "VARCHAR", length: len };
};

interface ParseExcelResult {
  headers: MateData[];
  /** 可用于物理表批量 INSERT 的原始数据行（每一行是 any[]，长度与 headers 对齐） */
  rows: any[][];
  /** 字段英文名列表（metadata_code，对应物理表列名） */
  codeList: string[];
  /** 表格名称（优先工作表名，工作名为 SheetN 时取文件名） */
  tableName: string;
  /** 资料集名称：优先取文件名中的中文，如 FLIGHT_CONTROL_DATA_飞控数据.xlsx → 飞控数据 */
  datasetName: string;
}

const parseExcelHeaders = (file: File): Promise<ParseExcelResult> => {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = (e) => {
      try {
        const data = e.target?.result;
        const workbook = XLSX.read(data, { type: "array" });
        const firstSheetName = workbook.SheetNames[0];
        // 表格名称：工作表名有含义时优先使用，否则退回文件名
        const fileBaseName = file.name.replace(/\.(xlsx|xls)$/i, "").trim();
        const sheetName = String(firstSheetName || "").trim();
        const tableName = !sheetName || /^sheet\d*$/i.test(sheetName) ? fileBaseName : sheetName;
        // 资料集名称：从文件名中截取中文（如 FLIGHT_CONTROL_DATA_飞控数据 → 飞控数据），无中文时退回表格名称
        const chineseName = (fileBaseName.match(/[\u4e00-\u9fa5]+/g) || []).join("").trim();
        const datasetName = chineseName || tableName;
        const worksheet = workbook.Sheets[firstSheetName];
        const sheetJson: any[] = XLSX.utils.sheet_to_json(worksheet, {
          header: 1,
          blankrows: false,
          defval: "",
          raw: true,
        });
        if (!sheetJson || sheetJson.length === 0) {
          reject(new Error("Excel 为空"));
          return;
        }

        const headers: string[] = sheetJson[0].map((h: any, i: number) =>
          String(h ?? `COL_${i + 1}`).trim()
        );
        // 第 2 行：如果全是字符串（无数字/日期）→ 当作中文注释行
        let comments: (string | null)[] = headers.map(() => null);
        let dataRowStartIdx = 1;
        if (sheetJson.length >= 2) {
          const row2 = sheetJson[1];
          const isCommentRow = row2.every((v: any) => {
            if (v === null || v === undefined || v === "") return true;
            if (typeof v === "number") return false;
            if (v instanceof Date) return false;
            const s = String(v).trim();
            if (!s) return true;
            if (!isNaN(Number(s))) return false;
            return typeof v === "string";
          });
          if (isCommentRow) {
            comments = row2.map((v: any) =>
              v === null || v === undefined ? null : String(v).trim() || null
            );
            dataRowStartIdx = 2;
          }
        }
        const dataRows = sheetJson.slice(dataRowStartIdx);

        const result: MateData[] = headers.map((header, colIdx) => {
          const columnValues = dataRows.map((row: any[]) => row[colIdx]);
          const { type, length } = inferColumnType(columnValues);
          const comment = comments[colIdx] || null;

          const existing = listData.value.find(
            (m) =>
              m.metadata_code?.toLowerCase() === header.toLowerCase() ||
              m.metadata_name?.toLowerCase() === header.toLowerCase()
          );

          if (existing) {
            return {
              ...existing,
              metadata_name: existing.metadata_name || comment,
              fromExcel: true,
            } as MateData;
          }

          const tempId = "excel_new_" + Date.now() + "_" + Math.floor(Math.random() * 10000);
          return {
            metadata_id: tempId,
            metadata_code: header,
            metadata_name: comment || header,
            data_type: type,
            fromExcel: true,
            excelDataType: type,
            excelDataLength: length,
          } as MateData;
        });

        resolve({ headers: result, rows: dataRows, codeList: headers, tableName, datasetName });
      } catch (error) {
        reject(error);
      }
    };
    reader.onerror = (error) => reject(error);
    reader.readAsArrayBuffer(file);
  });
};

const mergeExcelFieldsToRight = (excelFields: MateData[]) => {
  const existingIds = new Set(selectedValues.value.map((m) => m.metadata_id));
  const existingCodes = new Set(
    selectedValues.value.map((m) => (m.metadata_code || "").toLowerCase())
  );

  const added: MateData[] = [];
  const skipped: string[] = [];
  const leftCheckedIds = new Set(leftChecked.value.map((m) => m.metadata_id));

  for (const field of excelFields) {
    if (existingIds.has(field.metadata_id)) {
      skipped.push(field.metadata_code);
      continue;
    }
    if (existingCodes.has((field.metadata_code || "").toLowerCase())) {
      skipped.push(field.metadata_code);
      continue;
    }
    added.push(field);
    existingIds.add(field.metadata_id);
    existingCodes.add((field.metadata_code || "").toLowerCase());

    // 匹配到左侧已有元数据（非 excel_new_ 前缀）则自动左侧勾选
    if (
      !String(field.metadata_id).startsWith("excel_new_") &&
      !leftCheckedIds.has(field.metadata_id)
    ) {
      leftChecked.value.push(field);
      leftCheckedIds.add(field.metadata_id);
    }
  }

  if (added.length > 0) {
    selectedValues.value = [...selectedValues.value, ...added];
  }
  return { added, skipped };
};

const handleExcelFile = async (file: File | undefined): Promise<ParseExcelResult | null> => {
  if (!file) return null;
  try {
    if (!/\.(xlsx|xls)$/i.test(file.name)) {
      ElMessage.warning("请选择 .xlsx 或 .xls 格式的 Excel 文件");
      return null;
    }
    const { headers, rows, codeList, tableName, datasetName } = await parseExcelHeaders(file);
    const { added, skipped } = mergeExcelFieldsToRight(headers);
    if (added.length === 0) {
      ElMessage.info(
        skipped.length > 0
          ? `Excel 中的字段都已在已选列表中：${skipped.join("、")}`
          : "Excel 中未找到可用字段"
      );
    } else {
      const skipMsg =
        skipped.length > 0
          ? `；已存在 ${skipped.length} 个字段被跳过`
          : "";
      ElMessage.success(`已从 Excel 导入 ${added.length} 个字段${skipMsg}`);
    }
    return { headers, rows, codeList, tableName, datasetName };
  } catch (err: any) {
    ElMessage.error(`Excel 解析失败：${err?.message || err}`);
    return null;
  }
};

export {
  selectedValues,
  treeData,
  loadMateData,
  typeSelectKey,
  listData,
  leftListData,
  leftChecked,
  leftTotal,
  rightChecked,
  rightListData,
  loadSelectMateData,
  filterWord,
  filterRightWord,
  handleExcelFile,
};
