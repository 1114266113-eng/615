import { selectConfigConnect } from "@/api/rescatalog/datacatalogs";
import {
  selectRescataLogNew,
  getTargetList,
  getTableColumns,
  insertDbConfigAndFieldMapping,
  UpdateDbConfigAndFiledMapping,
  selectDbConfigAndFillMapping,
  selectBusinessSystem,
} from "@/api/DIConfig/sdatainConfig";
import { getStorageOptions  } from "@/api/DIConfig/databaseManage";
const operVisible = ref<any>();
const tableFields = ref<any[]>([]);
let _fullDbOptions = []; // 完整的数据库类型选项
const dbOptions = ref<any[]>([]);
let operEmits = ref<any>();
const edit = ref(false);
const allFields = ref([]);
const formRef = ref<any>(null);
const tableRef = ref<any>();
const formData = reactive({
  connect_id: "",
  in_db_config_name: "",
  table_name: "",
  rescatalog_id: "",
  memo: "",
  incremental: "",
  incremental_field: "",
  in_db_config_id: "",
  business_system_code: "",
});

const selectedField = ref<any[]>([]);
const fieldOptions = ref([]);
const tableList = ref([]);
let _fullDataBaseList = []; // 完整的源库连接选项
const dataBaseList = ref([]);
const businessSystemList = ref([]);
const getDataBaseList = () => {
  selectConfigConnect().then((res: any) => {
    _fullDataBaseList = [...res]
    dataBaseList.value = res.map((item: any) => {
      return {
        label: item.connect_name,
        value: item.connect_id,
      };
    });
  });
};
const getBusinessSystemList = () => {
  selectBusinessSystem({
    start: 1,
    limit: 1000,
  }).then((res: any) => {
    businessSystemList.value = res.data.map((item: any) => {
      return {
        label: item.business_system_name,
        value: item.business_system_code,
      };
    });
  });
};
const rescataLogList = ref<any[]>([]);

const formRules = {
  business_system_code: [
    { required: true, message: '请选择业务系统', trigger: ['blur', 'change'] }
  ]
}

const getRescataLogNew = () => {
  selectRescataLogNew().then((res: any) => {
    rescataLogList.value = res.map((item: any) => {
      return {
        label: item.rescatalog_name,
        value: item.rescatalog_id,
        ...item
      };
    });
  });
};
const handleDbChange = (val: any) => {
  if(!val){
    return
  }
  getTargetList(val).then((res: any) => {
    if (res && res.length > 0) {
      tableList.value = res.map(
        (item: { table_comment: string; table_name: string }) => {
          return {
            label: item.table_comment || item.table_name,
            value: item.table_name,
          };
        },
      );
    }
  });
};

const handleAutoFill = () => {
  if (formData.connect_id && formData.rescatalog_id && formData.table_name) {
    getTableColumns(formData.connect_id, formData.table_name, formData.rescatalog_id).then(
      (res: any) => {
        tableFields.value = res.field_mappings;
        allFields.value = res.table_all_fields.map((item: any) => {
          return {
            ...item,
            label: `${item.source_field} 【${item.source_field_name}】【${item.source_field_type}】`,
            value: `source_field 【${item.source_field_name}】 【${item.source_field_type}】`,
          };
        });
        fieldOptions.value = res.table_all_fields.map((item: any) => {
          return {
            ...item,
            label: item.source_field,
            value: item.source_field,
          };
        });
        if (edit.value) {
          getAllField(formData.in_db_config_id);
        }
      },
    );
  }
};
const handleSave = async() => {
  const valid = await formRef.value.validate();
  if (!valid) {
    return
  }
  let rescataLog = rescataLogList.value.find((item: any) => item.value == formData.rescatalog_id)
  const data = {
    rescatalog_id: formData.rescatalog_id,
    in_db_config_name: formData.in_db_config_name,
    source_connect_id: formData.connect_id,
    source_table_name: formData.table_name,
    incremental: formData.incremental,
    incremental_field: formData.incremental_field,
    memo: formData.memo,
    field_mappings: tableFields.value,
    target_connect_id:rescataLog.target_connect_id,
    table_code:rescataLog.table_code,
    business_system_code:formData.business_system_code,
  };
  if (edit.value) {
    UpdateDbConfigAndFiledMapping({in_db_config_id:formData.in_db_config_id,...data}).then((res) => {
      ElMessage.success("保存成功");
      operVisible.value.value = false;
      formRef.value.resetFields();
      tableFields.value = [];
      operEmits.value("close");
   
    });
  } else {
    insertDbConfigAndFieldMapping(data).then((res) => {
      ElMessage.success("保存成功");
      operVisible.value.value = false;
      formRef.value.resetFields();
      tableFields.value = [];
      operEmits.value("close");

    });
  }
};

const fieldSel = (val: any, row: any) => {
  const item = fieldOptions.value.find((item: any) => item.value == val);
  if (item) {
    Object.assign(row, item);
  }
};

const handleSelectionChange = (val: any) => {
  selectedField.value = val;
};

const getAllField = async (id: string) => {
  const res: any = await selectDbConfigAndFillMapping({ in_db_config_id: id });

  let rows: any[] = [];
  res.forEach((item: any) => {
    rows.push({
      source_field: item.source_field,
      source_field_name: item.source_field_name,
      source_field_type: item.source_field_type,
      source_field_length: item.source_field_length,
      target_field_length: item.target_field_length,
      target_field: item.target_field,
      target_field_name: item.target_field_name,
      target_field_type: item.target_field_type,
    });
  });
  setTimeout(() => {
    let selRows = tableFields.value.filter((item: any) => {
      let row = rows.find((row: any) => row.target_field == item.target_field);
      if(row){
        Object.assign(item,row)
      }
      return row
    });
    tableFields.value = rows
    // selectedField.value = selRows;
    // selRows.forEach((row) => {
    //   tableRef.value.tableRef!.toggleRowSelection(row, true, true);
    // });
  }, 100);
};

const deleteField = () =>{
  tableFields.value = tableFields.value.filter((item: any) => !selectedField.value.includes(item))
}

const getDbOptions = () => {
  getStorageOptions().then((res) => {
    if (res && Array.isArray(res)) {
      try {
        _fullDbOptions = [...res]
        dbOptions.value = res.map((item) => ({
          label: item.text,
          value: item.code,
        }));
      } catch (error) {
        console.log(error, 'lll')
      }
    }
  });
}

const handleChange = (val: any) => {
  const sItem = _fullDbOptions.find((item) => item.code == val);
  if (!sItem) {
    dataBaseList.value = _fullDataBaseList.map((item: any) => {
      return {
        label: item.connect_name,
        value: item.connect_id,
      };
    });
    return
  }
  const range = _fullDataBaseList.filter((item: any) => item.database_type === sItem.text);
  dataBaseList.value = range.map((item: any) => {
    return {
      label: item.connect_name,
      value: item.connect_id,
    };
  });
}

export {
  rescataLogList,
  getRescataLogNew,
  operVisible,
  fieldSel,
  fieldOptions,
  tableFields,
  handleAutoFill,
  getDataBaseList,
  dataBaseList,
  handleDbChange,
  tableList,
  formData,
  handleSave,
  operEmits,
  formRef,
  allFields,
  handleSelectionChange,
  edit,
  getAllField,
  tableRef,
  deleteField,
  businessSystemList,
  getBusinessSystemList,
  dbOptions,
  getDbOptions,
  handleChange,
  formRules,
};
