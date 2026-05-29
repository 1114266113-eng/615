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
const filterWord = ref<string>('')
const filterRightWord = ref<string>('')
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

// const handleTreeNodeClick = ({ data }: { data: TreeNode }) => {
//   typeSelectKey.value = data.id;
//   selectMetaDataByMetaDataTpyeId({ id: typeSelectKey.value }).then(
//     (res: any) => {
//       listData.value = res.data || [];
//       // leftTotal.value = listData.value.length;

//     },
//   );
// };
const loadMateData = (id: string) => {
  selectNoMetaDataByRescatalogId({ rescatalog_id: id }).then((res: any) => {
    listData.value = res.data || [];
  });
};

const loadSelectMateData = (id: string) => {
  debugger;
  if (!id) {
    selectedValues.value = [];
  } else {
    selectMetaDataByRescatalogId({ rescatalog_id: id }).then((res: any) => {
      selectedValues.value = res.data || [];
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
    return idx == -1 &&item.metadata_code.indexOf(filterWord.value)!=-1;
  });
  const start = (Number(leftPage.value) - 1) * pageSize;
  const end = start + pageSize;
  return data.slice(start, end);
});

const rightListData = computed(() => {
  const start = (Number(rightPage.value) - 1) * pageSize;
  const end = start + pageSize;
  return selectedValues.value.filter(item=>item.metadata_code.indexOf(filterRightWord.value)!=-1).slice(start, end);
});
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
  filterRightWord
};