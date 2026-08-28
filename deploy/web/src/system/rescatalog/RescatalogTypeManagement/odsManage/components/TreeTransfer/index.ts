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

/** 加载可选元数据列表 */
const loadMateData = (id: string) => {
  console.log('加载可选元数据列表', id);
  if (!id) {
    listData.value = [];
    return;
  }
  selectNoMetaDataByRescatalogId({ rescatalog_id: id }).then((res: any) => {
    console.log('加载可选元数据列表', res);
    listData.value = res?.data || [];
  });
};

/** 加载已选元数据列表 */
const loadSelectMateData = (id: string) => {
  if (!id) {
    selectedValues.value = [];
    return;
  }
  selectMetaDataByRescatalogId({ rescatalog_id: id }).then((res: any) => {
    selectedValues.value = res?.data || [];
  });
};

/** 左侧列表（排除已选 + 搜索过滤，不分页） */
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

/** 右侧列表（搜索过滤，不分页） */
const rightListData = computed(() => {
  return selectedValues.value.filter(
    (item) =>
      !filterRightWord.value ||
      item.metadata_code.indexOf(filterRightWord.value) !== -1,
  );
});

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
};
