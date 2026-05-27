<script lang="ts" setup>
//import * as oper from ''
import data from "./test.json";
onMounted(() => {
  console.log(data);
  let arr:any[]=[]
  formatData(arr,data,null)
  console.log(arr)
});
const formatData = (arr: any[], data: any[], blongto: string | null) => {
  data.forEach((item) => {
    if (item.children && item.children.length > 0) {
      formatData(arr, item.children, item.id);
    }
    arr.push({
      id: item.id,
      component_path: "/inedx/index",
      resource_code: item.id,
      belongto: blongto,
      resource_name: item.id,
      resource_type: "0",
      sequence: 3,
      iconcls: "Reading",
      is_hide: 0,
      is_link: 0,
      text: item.text,
      grade: 2,
    });
  });
};
</script>
<template>index</template>
