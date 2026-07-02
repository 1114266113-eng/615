<template>
  <div class="knowledge-graph-container">
    <KnowledgeGraph :getColor="getColor" :nodeLabel="getNodeLabel" :labelList="labelList"
      :prop="{ targetKey: 'startNodeElementId', sourceKey: 'endNodeElementId' }"
      :nodeText="(node) => node.properties.name" :linkText="getLinkText" nodeKey="elementId" :formatData="formatData"
      :linkLabel="getLinkLabel" :dataUrl="dataUrl" :target_connect_id="target_connect_id" :rescatalog_id="rescatalog_id">
    </KnowledgeGraph>
  </div>
</template>
<script setup>
import KnowledgeGraph from "@/components/3d/knowledge-graph/graph/KnowledgeGraph.vue";
import { ref } from "vue";
const dataUrl = ref('/sunsheen_system/service/data/GeneralDataBrowsing.json')
const formatData = ref(null)

const props = defineProps({
  rescatalog_id: {
    type: String,
    default: ''
  },
  target_connect_id: {
    type: String,
    default: ''
  },
  labelList: {
    type: Array,
    default: () => []
  }
})

const colorMap = {
  toc: "#009cff",
  core: "#4ecdc4",
  interface: "#ff8500",
  other: "#67c23a",

}

const getColor = (node) => {
  if (node.properties.type == "toc") {
    return colorMap["toc"];
  }
  else if (node.properties.is_core == true) {
    return colorMap["core"];
  }
  if (node.properties.type == "FileDatabase") {
    return colorMap["other"];
  }
  if (node.properties.type == "file") {
    return colorMap["toc"];
  }
  if (node.properties.type == "database") {
    return colorMap["core"];
  }
  if (node.properties.type == "interface") {
    return colorMap["interface"];
  }
  else {
    return colorMap["other"];
  }
}

const getLinkLabel = (link) => {

  return `<div style="display:flex">
      ${link.properties.relation_type ? `<div>${link.properties.relation_type}</div>` : ''}
     
      </div>`
}

const getLinkText = (link) => {
  return link.properties.relation_type ? link.properties.relation_type : ""
}

const getNodeLabel = (node) => {
  return `<div style='min-width: 200px;'>
    <div style='font-size: 14px;'>${node.properties.name}</div>
    <div style='font-size: 12px;'>类型：${node.properties.type}</div>
    <div style='font-size: 12px;'>${node.properties.is_core ? "核心实体" : "非核心实体"
    }</div>
    `;
};
</script>

<style scoped>
.knowledge-graph-container {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.dataset-selector {
  padding: 10px;
  background: #f5f7fa;
  border-bottom: 1px solid #e6e8eb;
  display: flex;
  align-items: center;
}
</style>