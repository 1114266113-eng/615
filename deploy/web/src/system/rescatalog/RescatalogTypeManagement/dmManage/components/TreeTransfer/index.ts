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
const leftPage = ref<number>(1);
const rightPage = ref<number>(1);
const filterWord = ref<string>("");
const filterRightWord = ref<string>("");
const leftChecked = ref<MateData[]>([]);
const selectedValues = ref<MateData[]>([]);

// 右侧选中项
const rightChecked = ref<MateData[]>([]);

const formatTreeData = (data: any): TreeNode[] => {
  return data.map((item: any) => ({
    ...item,
    text: item.data.name,
    children: item.children ? formatTreeData(item.children) : null,
  }));
};

/**
 * GridData 接口返回 { data: { metaData, count, data: [...] } }，
 * 且达梦列名为大写；这里统一取出数组并把字段名转小写。
 */
const normalizeMetadataRows = (res: any): MateData[] => {
  const payload = res?.data ?? res;
  const rows = Array.isArray(payload)
    ? payload
    : Array.isArray(payload?.data)
      ? payload.data
      : [];
  return rows.map((item: any) => {
    const normalized: any = {};
    Object.keys(item || {}).forEach((key) => {
      normalized[key.toLowerCase()] = item[key];
    });
    return normalized;
  });
};

const loadMateData = (id: string) => {
  selectNoMetaDataByRescatalogId({ rescatalog_id: id }).then((res: any) => {
    listData.value = normalizeMetadataRows(res);
  });
};

const loadSelectMateData = (id: string) => {
  if (!id) {
    selectedValues.value = [];
  } else {
    selectMetaDataByRescatalogId({ rescatalog_id: id }).then((res: any) => {
      selectedValues.value = normalizeMetadataRows(res);
    });
  }
};
const pageSize = 10;

const leftTotal = computed(() => {
  let data = listData.value.filter((item) => {
    let idx = selectedValues.value.findIndex(
      (sel) => sel.metadata_id == item.metadata_id,
    );
    return idx == -1;
  });

  return data.length;
});
const leftListData = computed(() => {
  let data = listData.value.filter((item) => {
    let idx = selectedValues.value.findIndex(
      (sel) => sel.metadata_id == item.metadata_id
    );
    return idx == -1 && item.metadata_code.indexOf(filterWord.value) != -1;
  });
  const start = (Number(leftPage.value) - 1) * pageSize;
  const end = start + pageSize;
  return data.slice(start, end);
});

const rightListData = computed(() => {
  const start = (Number(rightPage.value) - 1) * pageSize;
  const end = start + pageSize;
  return selectedValues.value
    .filter((item) => item.metadata_code.indexOf(filterRightWord.value) != -1)
    .slice(start, end);
});

/* ========== Excel 导入 ========== */

/**
 * 根据 Excel 列所有行的值推断达梦/通用 SQL 类型
 * 返回形如 VARCHAR(200) / NUMBER / DATE / TIMESTAMP
 */
const inferColumnType = (columnValues: any[]): { type: string; length: number } => {
  // 过滤 null / undefined / 空字符串
  const nonEmpty = columnValues.filter(
    (v) => v !== null && v !== undefined && v !== ""
  );
  if (nonEmpty.length === 0) {
    return { type: "VARCHAR", length: 200 };
  }

  let hasDate = false;
  let hasNumber = true;
  let maxStringLen = 0;

  for (const v of nonEmpty) {
    if (v instanceof Date) {
      hasDate = true;
    } else if (typeof v === "number") {
      // number 类型，继续
    } else if (typeof v === "string") {
      const s = v.trim();
      maxStringLen = Math.max(maxStringLen, s.length);
      // 尝试解析日期
      const asDate = new Date(s);
      if (!isNaN(asDate.getTime()) && (s.includes("-") || s.includes("/") || s.includes(":"))) {
        hasDate = true;
      }
      // 尝试解析数字
      if (isNaN(Number(s))) {
        hasNumber = false;
      }
    } else {
      hasNumber = false;
    }
  }

  if (hasDate) {
    return { type: "TIMESTAMP", length: 0 };
  }
  if (hasNumber) {
    return { type: "NUMBER", length: 18 };
  }
  // VARCHAR：取最大长度，至少 50，上限 2000
  const len = Math.max(50, Math.min(2000, Math.ceil(maxStringLen * 1.5)));
  return { type: "VARCHAR", length: len };
};

/**
 * 解析 Excel 文件，返回表头字段数组
 * @returns MateData[] 每个字段作为一条 MateData，fromExcel=true
 */
const parseExcelHeaders = (
  file: File
): Promise<{ fields: MateData[]; tableName: string; datasetName: string }> => {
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
        // 只读取一行（表头）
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

        // 第 1 行：字段名（metadata_code）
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
              metadata_code: existing.metadata_code,
              metadata_name: existing.metadata_name || comment,
              fromExcel: true,
            } as MateData;
          }

          const tempId = "excel_new_" + Date.now() + "_" + Math.floor(Math.random() * 10000);
          return {
            metadata_id: tempId,
            metadata_code: header,
            metadata_name: comment || header,
            fromExcel: true,
            excelDataType: type,
            excelDataLength: length,
          } as MateData;
        });

        resolve({ fields: result, tableName, datasetName });
      } catch (error) {
        reject(error);
      }
    };
    reader.onerror = (error) => reject(error);
    reader.readAsArrayBuffer(file);
  });
};

/**
 * 将 Excel 导入的字段合并到右侧已选列表
 * - 已存在的 metadata_id 跳过
 * - metadata_code 重复的（忽略大小写）也跳过
 */
const mergeExcelFieldsToRight = (excelFields: MateData[]) => {
  const existingIds = new Set(
    selectedValues.value.map((m) => m.metadata_id)
  );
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

    // 如果这个字段是从左侧 listData 里匹配到的已有元数据（非 excel_new_ 前缀），
    // 且左侧还没勾选它，就自动勾选 → 用户视觉上能看到左边对应项打勾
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

/** 入口：从文件 input 触发 */
const handleExcelFile = async (file: File | undefined) => {
  if (!file) return null;
  try {
    if (!/\.(xlsx|xls)$/i.test(file.name)) {
      ElMessage.warning("请选择 .xlsx 或 .xls 格式的 Excel 文件");
      return null;
    }
    const parsed = await parseExcelHeaders(file);
    const { added, skipped } = mergeExcelFieldsToRight(parsed.fields);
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
    return parsed;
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
  leftPage,
  leftListData,
  leftChecked,
  leftTotal,
  rightChecked,
  rightListData,
  rightPage,
  loadSelectMateData,
  filterWord,
  filterRightWord,
  handleExcelFile,
};
