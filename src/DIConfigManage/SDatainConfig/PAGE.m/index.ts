import { getRescatalogType } from "@/api/rescatalog/rescatalogType";
import { selectRescataLogNew ,dbconfigDelete,runApi} from "@/api/DIConfig/sdatainConfig";
import { treeData, RescatalogInfo ,DataExtractConfigMapping} from "./type";
import {ElMessageBox} from 'element-plus'
const selectRescatalog = ref<RescatalogInfo | null>(null);
const treeData = ref<treeData[]>([
  { id: "A", text: "ODS资源目录", children: [] },
  { id: "2", text: "实验室资源目录", children: [] },
]);
const visible = ref(false);
const paging = ref<any>({});
const configPaging = ref<any>({});
const handleAdd = () => {
  visible.value = true;
  if(selectRescatalog.value){
    modalRef.value.setData({rescatalog_id:selectRescatalog.value.rescatalog_id})
  }
  modalRef.value.setEdit(false)
};
const modalRef = ref<any>({})
const loadData = async () => {
  // getRescataLogNew();
  const res: any = await getRescatalogType("");
  let ods = treeData.value.find((item) => item.id == "A");
  if (res) {
    ods && (ods.children = res);
  } else {
    ods && (ods.children = []);
  }
};

const handleTableRowClick = (row: RescatalogInfo) => {
  selectRescatalog.value = row;
  configPaging.value?.reload(
    "/sunsheen_system/service/data/GridData.json?dataId=StructuredGather.selectDbConfigAndFillMapping",
    { rescatalog_id: row.rescatalog_id },
  );
};
const handleNodeClick = ({ data }: { data: treeData }) => {
  paging.value?.reload(null, { id: data.id });
};

const rescataLogList = ref([]);
const getRescataLogNew = () => {
  selectRescataLogNew().then((res: any) => {
    let ods = treeData.value.find((item) => item.id == "A");
    if (res) {
      let children = res.map((item: any) => {
        return {
          text: item.rescatalog_name,
          id: item.rescatalog_id,
          data:{
            text: item.rescatalog_name,
          id: item.rescatalog_id,
          }
        };
      });
      ods && (ods.children = children);
    } else {
      ods && (ods.children = []);
    }
  });
};
const modalClose = () =>{
  configPaging.value.reload()
}

const rowDelete = (row:DataExtractConfigMapping) =>{
  ElMessageBox.confirm("确认删除吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    dbconfigDelete({ in_db_config_id: row.in_db_config_id }).then((res) => {
      ElMessage.success("删除成功");
      configPaging.value.reload()
    });
  });

}

const rowEdit = (row:DataExtractConfigMapping) =>{
  visible.value = true;
  modalRef.value.setData(row)
  modalRef.value.setEdit(true)
}

const publicRow = (row:DataExtractConfigMapping) =>{
  runApi(row.in_db_config_id).then(res=>{
    ElMessage.success('开始采集')
  })
}

const query = () =>{

}
export {
  publicRow,
  treeData,
  visible,
  configPaging,
  paging,
  handleAdd,
  loadData,
  handleNodeClick,
  handleTableRowClick,
  modalClose,
  rowDelete,
  rowEdit,
  modalRef,
  query
};
