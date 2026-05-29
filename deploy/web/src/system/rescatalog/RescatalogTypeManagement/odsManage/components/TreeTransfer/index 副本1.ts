import {
  getMetaDataType,
  selectMetaDataByMetaDataTpyeId,
} from "@/api/rescatalog/datacatalogs";
import { TreeNode, MateData } from "./types";
const treeData = ref<TreeNode[]>([]);
const listData = ref<MateData[]>([]);
const typeSelectKey = ref<string>("");
const leftPage = ref<number>(1);
const rightPage = ref<number>(1);
// const leftTotal = ref(0);
const leftChecked = ref<MateData[]>([]);
const selectedValues = ref<MateData[]>([]);

// 右侧选中项
const rightChecked = ref<MateData[]>([]);

const loadTreeData = () => {
  getMetaDataType("").then((res) => {
    treeData.value = formatTreeData(res);
  });
};

const formatTreeData = (data: any): TreeNode[] => {
  return data.map((item: any) => ({
    ...item,
    text: item.data.name,
    children: item.children ? formatTreeData(item.children) : null,
  }));
};

const handleTreeNodeClick = ({ data }: { data: TreeNode }) => {
  typeSelectKey.value = data.id;
  selectMetaDataByMetaDataTpyeId({ id: typeSelectKey.value }).then(
    (res: any) => {
      listData.value = res.data || [];
      // leftTotal.value = listData.value.length;
      
    },
  );
};

const pageSize = 10;


const leftTotal  = computed(() => {
  let data = listData.value.filter(item=>{
    let idx = selectedValues.value.findIndex(sel=>sel.metadata_id==item.metadata_id)
    return idx==-1
  })
  
  return data.length
});
const leftListData = computed(() => {
  let data = listData.value.filter(item=>{
    let idx = selectedValues.value.findIndex(sel=>sel.metadata_id==item.metadata_id)
    return idx==-1
  })
  const start = (Number(leftPage.value) - 1) * pageSize;
  const end = start + pageSize;
  return data.slice(start, end);
});

const rightListData = computed(() => {
  
  const start = (Number(rightPage.value) - 1) * pageSize;
  const end = start + pageSize;
  return selectedValues.value.slice(start, end);
});
export {
  selectedValues,
  loadTreeData,
  treeData,
  handleTreeNodeClick,
  typeSelectKey,
  listData,
  leftPage,
  leftListData,
  leftChecked,
  leftTotal,
  rightChecked,
  rightListData,
  rightPage
};
