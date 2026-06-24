<template>
  <!-- <div id="inp"></div> -->
  <div class="knowledge-graph-container" @mousemove="handleMouseMove">
    <!-- 新增的横向工具栏 - 改为纯图标样式 -->
    <div class="toolbar">
      <el-tooltip content="布局" placement="bottom">
        <div class="toolbar-icon">
          <el-dropdown trigger="click" @command="handleLayoutDropdown">
            <div class="toolbar-icon">
              <el-icon><Menu /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="d3-force"
                  >二维维力导向布局</el-dropdown-item
                >
                <el-dropdown-item command="d3-force-3d"
                  >三维力导向布局</el-dropdown-item
                >
                <el-dropdown-item command="ball">三维球面布局</el-dropdown-item>
                <el-dropdown-item command="ring">环形</el-dropdown-item>
                 <el-dropdown-item command="rectangle">矩形分块</el-dropdown-item>
                  <el-dropdown-item command="brain">脑分块</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-tooltip>
      <el-tooltip content="节点列表" placement="bottom">
        <div class="toolbar-icon" @click="toggleNodeList">
          <el-icon><List /></el-icon>
        </div>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip
        :content="isFocused ? '取消聚焦' : '聚焦节点'"
        placement="bottom"
      >
        <div
          class="toolbar-icon"
          :class="{
            divDisabled: !selectedNode || !selectedNode[props.nodeKey],
          }"
        >
          <img
            src="../img/focus.svg"
            @click="toggleFocus"
            class="toolbar-svg"
          />
        </div>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip
        :content="useCamera().getIsCameraOrbiting() ? '停止旋转' : '自动旋转'"
        placement="bottom"
      >
        <div class="toolbar-icon" @click="toggleCameraOrbit">
          <img style="width: 16px; height: 16px" src="../img/rotation.svg" />
        </div>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip content="筛选节点" placement="bottom">
        <el-dropdown trigger="click" @command="handleFilterDropdown">
          <div class="toolbar-icon">
            <el-icon><Filter /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="filter">筛选</el-dropdown-item>
              <el-dropdown-item command="clearFilter"
                >取消筛选</el-dropdown-item
              >
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-tooltip>
      <el-tooltip content="设置" placement="bottom">
        <el-dropdown trigger="click" @command="handleSettingDropdown">
          <div class="toolbar-icon">
            <el-icon><Setting /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-if="!showLabelText" command="showLinkText"
                >显示连线标签</el-dropdown-item
              >
              <el-dropdown-item v-else command="hideLinkText"
                >隐藏连线标签</el-dropdown-item
              >
              <el-dropdown-item v-if="!showNodeText" command="showNodeText"
                >显示节点标签</el-dropdown-item
              >
              <el-dropdown-item v-else command="hideNodeText"
                >隐藏节点标签</el-dropdown-item
              >
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip content="上传文件" placement="bottom">
        <div class="toolbar-icon">
          <el-upload
            class="upload-icon"
            :on-success="handleSuccess"
            action="/neo4j/file/ExcelDataNeo4j.svt"
            :show-file-list="false"
            method="post"
            name="files"
            enctype="multipart/form-data"
          >
            <el-icon><Upload /></el-icon>
          </el-upload>
        </div>
        <div></div>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip content="截图/录像" placement="bottom">
        <ScreenshotTool :graph="graph" :composer="composer"/>
      </el-tooltip>
    </div>
    <div class="toolbar-label">
      <el-select v-model="selLabel" style="width: 100%" filterable>
        <el-option
          v-for="item in selLabelList"
          :key="item.label"
          :label="item.label"
          :value="item.label"
        />
      </el-select>
    </div>
    <!-- 节点列表组件 -->
    <NodeList
      
      :visible="showNodeList"
      :search-query="searchQuery"
      :selected-node-id="selectedNode?.id"
      @update:searchQuery="searchQuery = $event"
      @selectNode="selectNode"
      @addNode="() => (showNodeCreateDialog = true)"
      @deleteNode="handleDeleteNode"
      @close="showNodeList = false"
    />

    <div id="3d-graph"></div>

    <!-- 连线悬停时显示的节点信息 -->
    <div
      class="link-hover-info"
      v-if="showLinkNodes && linkSourceNode && linkTargetNode"
      :style="{
        left: mousePosition.x + 'px',
        top: mousePosition.y - 65 + 'px',
      }"
      @mouseenter="isHoveringInfo = true"
      @mouseleave="handleInfoMouseLeave"
    >
      <div class="link-info-content">
        <div
          class="node-info-item source-node"
          @click="focusOnNode(linkSourceNode)"
        >
          <span class="node-label">源节点:</span>
          <span class="node-name">{{ linkSourceNode.name }}</span>
        </div>
        <div class="link-arrow">→</div>
        <div
          class="node-info-item target-node"
          @click="focusOnNode(linkTargetNode)"
        >
          <span class="node-label">目标节点:</span>
          <span class="node-name">{{ linkTargetNode.name }}</span>
        </div>
      </div>
    </div>

    <!-- 使用新的节点配置面板组件 -->
    <NodeConfigPanel
      :node="selectedNode"
      :node-key="nodeKey"
      :nodes="useNodes().getNodes()"
      :links="allLinks"
      @close="handleClosePanel"
      @update:node="updateNode"
      @create-relation="handleCreateRelation"
      @delete-relation="handleDeleteRelation"
      @update-relation="handleUpdateRelation"
    />
  </div>

  <!-- 筛选弹窗 -->
  <el-dialog v-model="showFilterDialog" title="筛选节点" width="400px" center>
    <el-form label-position="top" :model="filterForm" label-width="80px">
      <el-form-item label="节点" required>
        <el-select
          v-model="filterForm.selectedValue"
          placeholder="请选择节点"
          clearable
          style="width: 100%"
          filterable
        >
          <el-option
            v-for="option in useNodes().getNodes()"
            :key="option.name"
            :label="option.name"
            :value="option.name"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="层级数" required>
        <el-input-number
          v-model="filterForm.count"
          :min="1"
          :max="10"
          style="width: 100%"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showFilterDialog = false">取消</el-button>
      <el-button type="primary" @click="handleFilterConfirm">确认</el-button>
    </template>
  </el-dialog>

  <!-- 节点创建弹窗 -->
  <el-dialog
    v-model="showNodeCreateDialog"
    title="创建新节点"
    width="400px"
    center
  >
    <el-form label-position="top" :model="nodeCreateForm" label-width="80px">
      <el-form-item label="节点名称" required>
        <el-input
          v-model="nodeCreateForm.name"
          placeholder="请输入节点名称"
          maxlength="50"
        ></el-input>
      </el-form-item>
      <el-form-item label="节点描述">
        <el-input
          v-model="nodeCreateForm.description"
          placeholder="请输入节点描述"
          type="textarea"
          :rows="3"
          maxlength="200"
        ></el-input>
      </el-form-item>
      <el-form-item label="节点类型" required>
        <el-select
          v-model="nodeCreateForm.type"
          placeholder="请选择节点类型"
          style="width: 100%"
        >
          <el-option
            v-for="option in nodeTypeOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          ></el-option>
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showNodeCreateDialog = false">取消</el-button>
      <el-button type="primary" @click="handleCreateNodeConfirm"
        >创建
      </el-button>
    </template>
  </el-dialog>
  <div style="font-size: 12px;position: absolute;bottom: 10px;right: 10px;color: #fff;">鼠标滚轮缩放，shift+鼠标拖动平移</div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch, toRaw, nextTick, onBeforeUnmount } from "vue";
import { useThemeStore } from "../stores/theme.ts";
import * as THREE from "three";
import ForceGraph3D from "3d-force-graph";
import {
  ElMessage,
  ElMessageBox,
  ElTooltip,
  ElDialog,
  ElForm,
  ElFormItem,
  ElInput,
  ElInputNumber,
  ElButton,
  ElSelect,
  ElOption,
  ElDropdown,
  ElDropdownMenu,
  ElDropdownItem,
  ElIcon,
} from "element-plus";
import SpriteText from "three-spritetext";
import * as d3 from "d3-force-3d";
import axios from "axios";
import {
  Menu,
  List,

  Filter,
  Setting,
  Upload,

} from "@element-plus/icons-vue";
import type { NodeItem, RelationItem ,MeshMap} from "./types.ts";

import NodeConfigPanel from "../components/NodeConfigPanel.vue"; // 导入新组件
import ScreenshotTool from "../components/ScreenshotTool.vue"; // 导入截图工具组件
import { EffectComposer } from "three/examples/jsm/postprocessing/EffectComposer.js";
import { RenderPass } from "three/examples/jsm/postprocessing/RenderPass.js";
import { UnrealBloomPass } from "three/examples/jsm/postprocessing/UnrealBloomPass.js";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";
import { cloneDeep } from "lodash";
import NodeList from "../components/NodeList.vue";
import { v4 as uuidv4 } from "uuid";
import { createLodMesh, pointCloud } from "./instance.js";
import { layoutChange } from "../utils/EditorControl.ts";
import { useCamera,useGraph,useNodes } from "./hook/index.ts";



const showLabelText = ref(true);
const showNodeText = ref(true);


const props = defineProps({
  getColor: {
    type: Function,
    default: () => "#ffffff",
  },
  linkLabel: {
    type: Function,
  },
  dataUrl: {
    type: String,
    default: "",
  },
  nodeKey: {
    type: String,
    default: "id",
  },
  nodeText: {
    type: Function || String,
    default: "id",
  },
  linkText: {
    type: Function || String,
    default: "id",
  },
  prop: {
    type: Object,
    default: () => ({
      sourceKey: "source",
      targetKey: "target",
    }),
  },
  nodeLabel: {
    type: Function,
  },
});

// ForceGraph3D类型定义
type ForceGraph3DInstance = any;


// 获取主题store
const themeStore = useThemeStore();



const composer = ref(null);
const selectedNode = ref<NodeItem | null>(null); // 当前选中的节点
const isFocused = ref(false); // 是否处于聚焦状态
const isCameraOrbiting = ref(false); // 相机是否自动旋转

// 节点列表相关状态
const showNodeList = ref(false); // 控制节点列表面板的显示/隐藏
const searchQuery = ref(""); // 搜索关键词

// 所有节点和关系

const allLinks = ref<RelationItem[]>([]); // 所有关系列表
const meshMap = ref<MeshMap>({}); // 节点ID到Mesh的映射
const selLabelList = ref([]);

const highlightLinks = ref(new Set());

const mouseP = ref({ x: 0, y: 0 }); // 鼠标位置

const selLabel = ref("Entity");

// 连线悬停相关状态
const hoveredLink = ref<any>(null); // 当前悬停的连线
const linkSourceNode = ref<NodeItem | null>(null); // 连线的源节点
const linkTargetNode = ref<NodeItem | null>(null); // 连线的目标节点
const showLinkNodes = ref(false); // 是否显示连线的源节点和目标节点信息
const mousePosition = ref({ x: 0, y: 0 }); // 鼠标位置
const hideTimer = ref<number | null>(null); // 延迟消失的定时器
const isHoveringInfo = ref(false); // 是否正在悬停在信息框上

// 切换节点列表的显示/隐藏
const toggleNodeList = () => {
  showNodeList.value = !showNodeList.value;
};


const toggleCameraOrbit = () => {
  useCamera().toggleCameraOrbit();
}


const handleMouseMove = (event: MouseEvent) => {
  mouseP.value = {
    x: event.clientX,
    y: event.clientY,
  };
};

// 选择节点
const selectNode = (node: NodeItem) => {
  let map = toRaw(meshMap.value);
  if (
    selectedNode.value &&
    selectedNode.value[props.nodeKey] != node[props.nodeKey]
  ) {
    let oldSelectedNode = toRaw(selectedNode.value);
    if (map[oldSelectedNode[props.nodeKey]].particlesOuter) {
      map[oldSelectedNode[props.nodeKey]].heightGroup.remove(
        map[oldSelectedNode[props.nodeKey]].particlesOuter,
      );
      map[oldSelectedNode[props.nodeKey]].particlesOuter = null;
    }
    if (map[oldSelectedNode[props.nodeKey]].textLabel) {
      map[oldSelectedNode[props.nodeKey]].textLabel.color = "#ffffff";
      map[oldSelectedNode[props.nodeKey]].textLabel.textHeight = 2; // 增加文字大小
      // 创建文本标签
      map[oldSelectedNode[props.nodeKey]].textLabel.position.set(0, 6, 0);
    }
  }

  selectedNode.value = { ...node };
  if (!useGraph().getGraph()) return;

  const { nodes } = useGraph().getGraph().graphData();
  const nodeIndex = nodes.findIndex(
    (item: NodeItem) => item[props.nodeKey] === node[props.nodeKey],
  );

  let particlesOuter = null;

  if (map[node[props.nodeKey]].textLabel) {
    map[node[props.nodeKey]].textLabel.color = "#FC5531";
    map[node[props.nodeKey]].textLabel.textHeight = 3; // 增加文字大小
    // 创建文本标签
    map[node[props.nodeKey]].textLabel.position.set(0, 8, 0);
  }
  //
  if (!map[node[props.nodeKey]].particlesOuter) {
    particlesOuter = pointCloud(node, props.getColor);
    map[node[props.nodeKey]].heightGroup.add(particlesOuter);
    map[node[props.nodeKey]].particlesOuter = particlesOuter;
  }

  highlightLinks.value.clear();
  allLinks.value.forEach((link) => {
    if (
      link.startNodeElementId === node[props.nodeKey] ||
      link.endNodeElementId === node[props.nodeKey]
    ) {
      highlightLinks.value.add(link);
    }
  });
  useGraph().getGraph().linkColor(useGraph().getGraph().linkColor());
  useGraph().getGraph().linkWidth(useGraph().getGraph().linkWidth());

  if (nodeIndex !== -1) {
    useCamera().forceNode(nodes[nodeIndex] as NodeItem);
    // 选择节点时重置聚焦状态
    isFocused.value = false;
  }
};


// 切换聚焦状态
const toggleFocus = () => {
  if (!useGraph().getGraph() || !selectedNode.value) return;

  const { nodes } = useGraph().getGraph().graphData();
  const nodeIndex = nodes.findIndex(
    (item: NodeItem) =>
      item[props.nodeKey] === selectedNode.value![props.nodeKey],
  );

  if (nodeIndex !== -1) {
    if (isFocused.value) {
      // 取消聚焦
      useCamera().forceNode(nodes[nodeIndex] as NodeItem);
    } else {
      // 聚焦到节点
      useCamera().focusNode(nodes[nodeIndex] as NodeItem);
    }
    isFocused.value = !isFocused.value;
  }
};

// 聚焦到指定节点
const focusOnNode = (node: NodeItem) => {
  if (!useGraph().getGraph()) return;
  // 选择节点
  selectNode(node);
  // 聚焦到节点
  useCamera().focusNode(node as NodeItem);
  isFocused.value = true;
};

// 处理信息框鼠标离开事件
const handleInfoMouseLeave = () => {
  isHoveringInfo.value = false;

  // 清除之前的定时器
  if (hideTimer.value) {
    clearTimeout(hideTimer.value);
  }

  // 设置延迟隐藏
  hideTimer.value = window.setTimeout(() => {
    hoveredLink.value = null;
    linkSourceNode.value = null;
    linkTargetNode.value = null;
    showLinkNodes.value = false;
  }, 300); // 300ms延迟
};

// 根据主题设置文本颜色
const getTextColor = () => {
  return themeStore.currentThemeType === "dark" ? "#ffffff" : "#ffffff"; // 文本在深色和浅色模式下都使用白色
};

// 根据主题设置连接线颜色
const getLinkColor = (link) => {
  let color = "#909399";
  for (let item of highlightLinks.value) {
    if (item.elementId === link.elementId) {
      color = "#FC5531";
      break;
    }
  }
  return color;
};

// 根据主题设置连接线宽度
const getLinkWidth = (link) => {
  let width = 0;
  for (let item of highlightLinks.value) {
    if (item.elementId === link.elementId) {
      width = 0.4;
      break;
    }
  }
  return width;
};

const formatData2 = (data: any) => {
  let nodes = [];
  let links = [];

  data.nodes.forEach((node) => {
    node.region = Math.floor(Math.random()*4);
    
    if (!node[props.nodeKey]) {
      nodes.push({
        [props.nodeKey]: uuidv4(),
        ...node,
      });
    } else if (node.properties) {
      nodes.push({ ...node, ...node.properties });
    } else {
      nodes.push(node);
    }
  });
  let orgLinks = data.links || data.edges || [];
  orgLinks.forEach((edge: any) => {
    if (edge[props.prop.sourceKey]) {
      edge.source = edge[props.prop.sourceKey];
    }
    if (edge[props.prop.targetKey]) {
      edge.target = edge[props.prop.targetKey];
    }
    // links.push(edge);
  });

  return { nodes, links };
};

const handleSettingDropdown = (command: string) => {
  if (command === "showLinkText") {
    showLabelText.value = true;
  } else if (command === "hideLinkText") {
    showLabelText.value = false;
  } else if (command === "showNodeText") {
    showNodeText.value = true;
  } else if (command === "hideNodeText") {
    showNodeText.value = false;
  }
  useGraph().getGraph().linkThreeObject(useGraph().getGraph().linkThreeObject());
  useGraph().getGraph().nodeThreeObject(useGraph().getGraph().nodeThreeObject());
};

const init = async (elem) => {
  // 如果有传入的数据，则直接使用
  let data;

  // 否则从props.dataUrl加载数据
  const res = await axios.get(
    props.dataUrl.indexOf("?") === -1
      ? props.dataUrl + "?label=" + selLabel.value
      : props.dataUrl + "&label=" + selLabel.value,
  );
  data = formatData2(res.data);

  useNodes().setNodes(data.nodes);
  allLinks.value = data.links;


  if (!elem) return;

  // 如果graph实例已经存在，先清除
  if (useGraph().getGraph()) {
    useGraph().getGraph().graphData(data);
    useGraph().getGraph().refresh();
    return;
  }

  const graph = new ForceGraph3D(elem, {
    controlType: "orbit",
    rendererConfig: { webgl: { preferWebGL2: false } },
  })
    .graphData(data) //加载数据
    .nodeId(props.nodeKey) //节点id属性
    .nodeLabel((node) => props?.nodeLabel?.(node) || (node as NodeItem)?.name)
    .nodeRelSize(3) //节点半径
    .nodeColor((node) => {
      return props.getColor(node) || (node as NodeItem)?.fill || "#409eff";
    })
    .nodeResolution(32)
    // .nodeThreeObjectExtend(true)
    .linkDirectionalArrowLength(3)
    .linkDirectionalArrowRelPos(1)
    .linkLabel((link) => {
      return props.linkLabel?.(link) || (link as any).relation || null;
    })
    .linkWidth((link) => getLinkWidth(link))
    .linkCurvature(0) //连线弯曲度
    .nodeThreeObject((node) => {
      //创建不同面数的球体
      const meshs = createLodMesh(node, props.getColor);

      // 创建文本标签显示节点name属性
      if (!meshMap.value[node[props.nodeKey]]) {
        meshMap.value[node[props.nodeKey]] = {};
      }
      const displayText =
        typeof props.nodeText === "function"
          ? props.nodeText(node)
          : node[props.nodeText] || node[props.nodeKey];
      const textLabel = new SpriteText(displayText);
      textLabel.color = "#ffffff"; // 使用根据主题的文本颜色
      textLabel.textHeight = showNodeText.value ? 2 : 0; // 增加文字大小
      // 创建文本标签
      (textLabel as any).position.set(0, 6, 0); // y轴向上偏移
      (textLabel as any).material.depthTest = false;
      (textLabel as any).renderOrder = 999; // 设置渲染顺序最高

      meshMap.value[node[props.nodeKey]].textLabel = textLabel; // 更新文本标签映射
      const lod = new THREE.LOD();
      const heightGroup = new THREE.Group();
      const mediumGroup = new THREE.Group();
      const lowGroup = new THREE.Group();
      heightGroup.add(meshs.high);

      mediumGroup.add(meshs.medium);
      lowGroup.add(meshs.low);
      heightGroup.add(textLabel);

      meshMap.value[node[props.nodeKey]].heightGroup = heightGroup;
      meshMap.value[node[props.nodeKey]].mediumGroup = mediumGroup;
      meshMap.value[node[props.nodeKey]].lowGroup = lowGroup;
      lod.addLevel(heightGroup, 30);
      lod.addLevel(mediumGroup, 800);
      lod.addLevel(lowGroup, 1500);
      return lod;
    })
    .linkThreeObjectExtend(true)

    .linkThreeObject((link) => {
      // extend link with text sprite
      const sprite = new SpriteText(
        typeof props.linkText === "function"
          ? props.linkText(link)
          : link[props.linkText] || link[props.nodeKey],
      );
      sprite.color = "lightgrey";
      sprite.textHeight = 1.5;
      if (!showLabelText.value) {
        return null;
      }
      // return group;
      return sprite;
    })

    .linkOpacity(1)
    .linkColor((link) => getLinkColor(link)) // 使用根据主题的连接线颜色
    .linkPositionUpdate((sprite, { start, end }) => {
      const middlePos = Object.assign(
        ...["x", "y", "z"].map((c) => ({
          [c]: start[c] + (end[c] - start[c]) / 2, // calc middle point
        })),
      );
      if (!sprite) {
        return null;
      }
      // Position sprite
      Object.assign(sprite.position, middlePos);
    })
    .onNodeClick((node) => {
      // 选中节点并显示配置面板
      if (node && props.nodeKey in node) {
        let map = toRaw(meshMap.value);
        if (
          selectedNode.value &&
          selectedNode.value[props.nodeKey] != node[props.nodeKey]
        ) {
          let oldSelectedNode = toRaw(selectedNode.value);
          if (map[oldSelectedNode[props.nodeKey]].particlesOuter) {
            map[oldSelectedNode[props.nodeKey]].heightGroup.remove(
              map[oldSelectedNode[props.nodeKey]].particlesOuter,
            );
            map[oldSelectedNode[props.nodeKey]].particlesOuter = null;
          }
          if (map[oldSelectedNode[props.nodeKey]].textLabel) {
            map[oldSelectedNode[props.nodeKey]].textLabel.color = "#ffffff";
            map[oldSelectedNode[props.nodeKey]].textLabel.textHeight = 2; // 增加文字大小
            // 创建文本标签
            map[oldSelectedNode[props.nodeKey]].textLabel.position.set(0, 6, 0);
          }
        }
        selectedNode.value = { ...(node as NodeItem) };
        activeTab.value = "node";
        let particlesOuter = null;

        if (map[node[props.nodeKey]].textLabel) {
          map[node[props.nodeKey]].textLabel.color = "#FC5531";
          map[node[props.nodeKey]].textLabel.textHeight = 3; // 增加文字大小
          // 创建文本标签
          map[node[props.nodeKey]].textLabel.position.set(0, 8, 0);
        }
        //
        if (!map[node[props.nodeKey]].particlesOuter) {
          particlesOuter = pointCloud(node, props.getColor);
          map[node[props.nodeKey]].heightGroup.add(particlesOuter);
          map[node[props.nodeKey]].particlesOuter = particlesOuter;
        }
        highlightLinks.value.clear();
        allLinks.value.forEach((link) => {
          if (
            link.startNodeElementId === node[props.nodeKey] ||
            link.endNodeElementId === node[props.nodeKey]
          ) {
            highlightLinks.value.add(link);
          }
        });
        useGraph().getGraph().linkColor(useGraph().getGraph().linkColor());
        useGraph().getGraph().linkWidth(useGraph().getGraph().linkWidth());
        // Aim at node from outside it
        useCamera().forceNode(node as NodeItem);
        // 点击节点时重置聚焦状态
        isFocused.value = false;
      }
    })
    .onLinkHover((link, preLink) => {
      if (link) {
        // 清除之前的定时器
        if (hideTimer.value) {
          clearTimeout(hideTimer.value);
          hideTimer.value = null;
        }

        // 获取鼠标位置

        mousePosition.value = {
          x: mouseP.value.x,
          y: mouseP.value.y,
        };

        // 获取源节点和目标节点
        const { nodes } = useGraph().getGraph().graphData();

        // 查找源节点
        const sourceNode = nodes.find((node) => {
          if (typeof link.source === "object" && link.source !== null) {
            return node[props.nodeKey] === link.source[props.nodeKey];
          } else {
            return node[props.nodeKey] === link.source;
          }
        });

        // 查找目标节点
        const targetNode = nodes.find((node) => {
          if (typeof link.target === "object" && link.target !== null) {
            return node[props.nodeKey] === link.target[props.nodeKey];
          } else {
            return node[props.nodeKey] === link.target;
          }
        });
        highlightLinks.value.clear();
        highlightLinks.value.add(link);
        // 更新状态
        hoveredLink.value = link;
        linkSourceNode.value = sourceNode || null;
        linkTargetNode.value = targetNode || null;
        showLinkNodes.value = true;
      } else {
        // 鼠标离开连线时，延迟隐藏信息框
        if (hideTimer.value) {
          clearTimeout(hideTimer.value);
        }

        hideTimer.value = window.setTimeout(() => {
          if (!isHoveringInfo.value) {
            hoveredLink.value = null;
            linkSourceNode.value = null;
            linkTargetNode.value = null;
            showLinkNodes.value = false;
          }
        }, 300); // 300ms延迟
      }
    })
    .d3Force(
      "link",
      d3
        .forceLink()
        .id((d: { id: string | number }) => d.id)
        .distance(50),
    )
    // .d3Force("center", d3.forceCenter(0, 0, 0))
    .d3Force("x", d3.forceX().x(function(d) {  // 给定坐标进行节点聚类 group分组
      return d.region * 300;
    }))
    .d3Force("y", d3.forceY().y(function(d) {  // 给定坐标进行节点聚类 group分组
      return d.region * 300;
    }))
    .d3Force("z", d3.forceZ().z(function(d) {  // 给定坐标进行节点聚类 group分组
      return d.region * 300;
    }))
    .d3Force(
      "charge",
      d3
        .forceManyBody()
        .strength(-15)
        .distanceMax(70),
    )
    .dagLevelDistance(1);

  if (graph) {
    graph.cameraPosition({ x: 0, y: 0, z: 200 });
  }
  useGraph().setGraph(graph);
  const scene = useGraph().getGraph().scene();
  const camera = useCamera().getCamera();
  const renderer = useGraph().getGraph().renderer();
//  const targetElement = document.getElementById('inp')
// const inspector = createInspector(targetElement, {
//   scene,
//   camera,
//   renderer,
// })
  // 创建OrbitControls实例
  controls.value = new OrbitControls(toRaw(camera));
  controls.value.enableDamping = true; // 添加阻尼效果，使控制更平滑
  controls.value.dampingFactor = 0.05;

  // 渲染场景
  var renderScene = new RenderPass(toRaw(scene), toRaw(camera));
  // 渲染 Bloom 效果
  var bloomPass = new UnrealBloomPass(
    new THREE.Vector2(window.innerWidth, window.innerHeight),
    1.5,
    0.4,
    0.85,
  );
  bloomPass.threshold = 0;
  bloomPass.strength = 0.15;
  bloomPass.radius = 0;
  // 合并渲染通道
  composer.value = new EffectComposer(toRaw(renderer));
  composer.value.addPass(renderScene);
  composer.value.addPass(bloomPass);

  useCamera().toggleCameraOrbit();
  animate();
};

const controls = ref(null); // 控制OrbitControls的引用





// 监听用户交互，当用户手动操作时停止自动旋转
const setupInteractionListeners = () => {
  if (!useGraph().getGraph()) return;

  const renderer = useGraph().getGraph().renderer();
  // 监听鼠标按下事件
  renderer.domElement.addEventListener("mousedown", () => { 
      useCamera().stopCameraOrbit();
   
  });

  // 监听鼠标滚轮事件
  renderer.domElement.addEventListener("wheel", () => {
      useCamera().stopCameraOrbit();
  });

  // 监听触摸事件
  renderer.domElement.addEventListener("touchstart", () => {
    useCamera().stopCameraOrbit();
  });
};

// 添加组件销毁时的清理逻辑
const cleanup = () => {
  useCamera().stopCameraOrbit();
  // 重置 graphRef，确保下次组件挂载时重新创建 graph
  useGraph().setGraph(null);
};
const time = ref(new THREE.Clock());
function animate() {
  requestAnimationFrame(animate); // 5【渲染特效】通过调用 render 方法，将场景渲染到屏幕上。

  let id = selectedNode.value?.[props.nodeKey];
  let map = toRaw(meshMap.value);
  if (id && map[id].particlesOuter) {
    //  let outerShift = Math.abs(Math.cos(( (time.value.getElapsedTime()+5) / 10)));
    map[id].particlesOuter.rotation.y += 0.005;
    //  map[id].particlesOuter.material.color.setHSL(0, 1, outerShift);
  }
  const c = toRaw(composer.value);
  c.render();
}

// 监听主题变化，更新图表样式
watch(
  () => themeStore.currentThemeType,
  (newTheme) => {
    if (useGraph().getGraph()) {
      // 更新连接线颜色
      useGraph().getGraph().linkColor(useGraph().getGraph().linkColor());

      // 更新所有节点文本颜色
      Object.values(meshMap.value).forEach((meshInfo) => {
        if (meshInfo.textLabel) {
          meshInfo.textLabel.color = getTextColor();
        }
      });
    }
  },
);

// 监听选中节点变化，重置聚焦状态
watch(selectedNode, () => {
  isFocused.value = false;
});
const getSelLabelList = async () => {
  let res = await axios.get(
    "/neo4j/data/QueryDataForList.json?dataId=Neo4j.selectAllLabels",
  );

  if (res.data) {
    selLabelList.value = res.data.data?.map((item) => {
      return {
        label: item.label[0],
      };
    });
  }
};
onMounted(async () => {
  // 初始化时添加点击空白处关闭配置面板的事件
  const elem = document.getElementById("3d-graph");
  const params = new URLSearchParams(window.location.search);

  await getSelLabelList();
  selLabel.value = params.get("label") || selLabelList.value[0]?.label;
  if (elem) {
    await init(elem);
    // 在初始化完成后设置交互监听器
    setTimeout(() => {
      setupInteractionListeners();
    }, 100); // 延迟设置监听器，确保graph已完全初始化
    elem.addEventListener("click", (event) => {
      if (event.target === elem && selectedNode.value) {
        closePanel();
      }
    });
  }

  // 添加键盘Delete键删除节点的事件监听器
  window.addEventListener("keydown", handleKeyDown);

  // 添加组件卸载时的清理
  window.addEventListener("beforeunload", cleanup);
});

// 使用正确的Vue生命周期钩子进行清理
onBeforeUnmount(() => {
  cleanup();
  window.removeEventListener("beforeunload", cleanup);
  // 移除键盘事件监听器
  window.removeEventListener("keydown", handleKeyDown);
});

// 处理键盘事件
const handleKeyDown = (event: KeyboardEvent) => {
  // 当按下Delete或Backspace键，且有选中节点时删除节点
  if (
    (event.key === "Delete" || event.key === "Backspace") &&
    selectedNode.value &&
    // 确保不在输入框中按下删除键
    !(
      event.target instanceof HTMLInputElement ||
      event.target instanceof HTMLTextAreaElement
    )
  ) {
    handleDeleteNode(selectedNode.value);
  }
};

// 当前选中的标签页 - 'node' 或 'relation'
const activeTab = ref<string>("node");

// 关闭配置面板
const handleClosePanel = () => {
  closePanel();
};

const closePanel = () => {
  selectedNode.value = null;
  // 关闭面板时重置聚焦状态
  isFocused.value = false;
};

// 创建关系
const createRelation = (
  targetNodeId: string | number,
  direction: string,
  relation: { relationShip: string; relationType: string },
) => {
  if (!selectedNode.value || !targetNodeId) {
    ElMessage.warning("请选择有效的目标节点");
    return;
  }
  axios
    .post("/neo4j/json/SaveData.json", {
      dataId: "Neo4j.insert_relation",
      data: {
        label: selLabel.value,
        source: direction === "out" ? selectedNode.value.name : targetNodeId,
        target: direction === "out" ? targetNodeId : selectedNode.value.name,
        relationShip: relation.relationShip,
        relation_type: relation.relationType,
      },
    })
    .then((res) => {
      if (res.data.code == 1) {
        ElMessage.success("关系创建成功");
        let elem = document.getElementById("3d-graph");
        init(elem);
      } else {
        ElMessage.error("关系创建失败");
        return;
      }
    });
};

// 更新节点信息
const updateNode = async (updatedNode: NodeItem) => {
  let res = await axios.post("/neo4j/json/SaveData.json", {
    dataId: "Neo4j.update_name",
    data: {
      label: selLabel.value,
      elementId: updatedNode.elementId,
      name: updatedNode.name,
      description: updatedNode.description,
    },
  });
  if (res.data.code == 1) {
    ElMessage.success("节点更新成功");
    let elem = document.getElementById("3d-graph");
    await init(elem);
    if (selectedNode.value.id) {
      selectNode(selectedNode.value);
    }
  } else {
    ElMessage.error("节点更新失败");
    return;
  }
};

// 处理创建关系事件，确保正确接收和传递关系名称
const handleCreateRelation = (
  targetNodeId: string | number,
  direction: string,
  relation: { relationShip: string; relationType: string },
) => {
  if (selectedNode.value) {
    createRelation(targetNodeId, direction, relation);
  }
};

// 处理删除关系事件
const handleDeleteRelation = (relation: RelationItem) => {
  if (!useGraph().getGraph()) return;

  axios
    .post("/neo4j/json/SaveData.json", {
      dataId: "Neo4j.delete_relation_by_elementId",
      data: {
        elementId: relation.elementId,
      },
    })
    .then((res) => {
      if (res.data.code == 1) {
        ElMessage.success("关系删除成功");
        let elem = document.getElementById("3d-graph");
        init(elem);
      } else {
        ElMessage.error("关系删除失败");
        return;
      }
    });
};

// 处理删除节点事件
const handleDeleteNode = async (node: NodeItem) => {
  // 弹出确认对话框
  try {
    await ElMessageBox.confirm(
      `确定要删除节点「${
        node.name || node[props.nodeKey]
      }」吗？删除节点会同时删除相关的所有关系。`,
      "删除节点确认",
      {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
      },
    );
    let id = node[props.nodeKey];
    axios
      .post("/neo4j/json/SaveData.json", {
        dataId: "Neo4j.delById",
        data: {
          label: selLabel.value,
          elementId: id,
        },
      })
      .then((res) => {
        if (res.data.code === 1) {
          ElMessage.success("节点删除成功");
          let elem = document.getElementById("3d-graph");
          init(elem);
        }
      });
  } catch {
    // 用户取消删除操作
    ElMessage.info("已取消删除操作");
  }
};

// 处理更新关系事件
const handleUpdateRelation = (relation: RelationItem, relationName: string) => {
  if (!useGraph().getGraph() || !relation) return;

  // 获取当前图数据
  axios
    .post("/neo4j/json/SaveData.json", {
      dataId: "Neo4j.update_relation_by_elementId",
      data: {
        elementId: relation.elementId,
        relationShip: relationName,
        relation_type: relationName,
      },
    })
    .then((res) => {
      if (res.data.code == 1) {
        ElMessage.success("关系修改成功");
        let elem = document.getElementById("3d-graph");
        init(elem);
      } else {
        ElMessage.error("关系修改失败");
        return;
      }
    });
};

watch(
  () => props.dataUrl,
  () => {
    axios.get(props.dataUrl).then((res) => {
      const elem = document.getElementById("3d-graph");
      init(elem);
    });
  },
);
// 筛选相关变量
const showFilterDialog = ref(false);
// 节点创建弹窗相关变量
const showNodeCreateDialog = ref(false);
const nodeCreateForm = ref({
  name: "",
  description: "",
  type: "entity", // 默认类型为entity
});
// 节点类型选项
const nodeTypeOptions = [
  { label: "实体", value: "entity" },
  { label: "目录", value: "toc" },
  // { label: "数据库", value: "database" },
  { label: "接口", value: "interface" },
];
// 预设的筛选选项
const filterForm = ref({
  selectedValue: "", // 筛选选择
  count: 1, // 层级数，默认为1级
});

// 处理下拉菜单命令
const handleFilterDropdown = (command: string) => {
  if (command === "filter") {
    // 显示筛选弹窗
    showFilterDialog.value = true;
  } else if (command === "clearFilter") {
    // 取消筛选，重新加载原始数据
    const elem = document.getElementById("3d-graph");
    // 重新初始化图谱，不传筛选数据将使用原始数据
    init(elem);
  }
};

const handleLayoutDropdown = (command) => {
  layoutChange(useGraph().getGraph(), command,allLinks);
  if(selectedNode.value)
  setTimeout(() => {
    selectNode(selectedNode.value);
  }, 0);
};

// 处理上传成功
const handleSuccess = (res, file) => {
  ElMessage.success(`上传成功`);
  if (selLabel.value === "Entity") {
    selLabel.value = "FileDatabase";
  } else {
    let elem = document.getElementById("3d-graph");
    init(elem);
  }
};
// 处理节点创建确认
const handleCreateNodeConfirm = async () => {
  if (!nodeCreateForm.value.name.trim()) {
    ElMessage.warning("请输入节点名称");
    return;
  }

  const newNode = {
    id: uuidv4(),
    name: nodeCreateForm.value.name.trim(),
    description: nodeCreateForm.value.description.trim(),
    type: nodeCreateForm.value.type,
    section_id: 12,
    level: 3,
    label: selLabel.value,
  };
  axios
    .post("/neo4j/json/SaveData.json", {
      dataId: "Neo4j.insert_node",
      data: newNode,
    })
    .then((res) => {
      if (res.data.code === 1) {
        ElMessage.success("节点创建成功");
        let elem = document.getElementById("3d-graph");
        init(elem);
        showNodeCreateDialog.value = false;
      }
    });
};


// 处理筛选确认
const handleFilterConfirm = async () => {
  // 表单验证
  if (!filterForm.value.selectedValue) {
    ElMessage.warning("请选择筛选选项");
    return;
  }

  if (!filterForm.value.count) {
    ElMessage.warning("请选择层级数");
    return;
  }

  try {
    // 构建API请求URL
    const apiUrl = `/neo4j/data/QueryDataForObject.svt?dataId=Neo4j.getDatas_three&name=${encodeURIComponent(
      filterForm.value.selectedValue,
    )}&count=${filterForm.value.count}&label=${selLabel.value}`;

    // 调用API获取数据
    const response = await axios.get(apiUrl);
    const data = response.data;

    // 如果获取到数据，更新图谱
    if (data) {
      // 重新初始化图谱并传入数据
      reloadByData(data);

      // 关闭弹窗
      showFilterDialog.value = false;

      ElMessage.success("筛选成功");
    } else {
      ElMessage.info("未找到符合条件的节点");
    }
  } catch (error) {
    console.error("筛选请求失败:", error);
    ElMessage.error("筛选请求失败，请稍后重试");
  }
};

const reloadByData = (data) => {
  if (useGraph().getGraph()) {
    let graphData = formatData2(data);
    useNodes().setNodes(graphData.nodes);
    allLinks.value = graphData.links;
    useGraph().getGraph().graphData(graphData);
    useGraph().getGraph().refresh();
  }
};

watch(
  () => selLabel.value,
  () => {
    const elem = document.getElementById("3d-graph");
    init(elem);
  },
);
</script>

<style scoped>
.knowledge-graph-container {
  position: relative;
  width: 100%;
  height: 100vh;
  overflow: hidden;
}

/* 连线悬停信息样式 */
.link-hover-info {
  position: fixed;
  z-index: 1000;
  pointer-events: auto;
  transform: translateX(-50%);
}

.link-info-content {
  display: flex;
  align-items: center;
  background-color: rgba(0, 0, 0, 0.8);
  color: white;
  padding: 12px 16px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
  pointer-events: auto;
}

.node-info-item {
  display: flex;
  flex-direction: column;
  margin: 0 16px;
  pointer-events: auto;
  cursor: pointer;
  transition: all 0.2s ease;
}

.node-info-item:hover {
  transform: translateY(-2px);
}

.node-label {
  font-size: 12px;
  opacity: 0.8;
  margin-bottom: 4px;
}

.node-name {
  font-size: 14px;
  font-weight: 500;
  color: #409eff;
}

.link-arrow {
  font-size: 16px;
  color: #909399;
  margin: 0 8px;
}

.source-node .node-name {
  color: #67c23a;
}

.target-node .node-name {
  color: #e6a23c;
}

/* 工具栏样式 */
.toolbar {
  position: absolute;
  top: 20px;
  left: 20px;

  display: flex;
  align-items: center;
  background-color: var(--bg-secondary);
  border-radius: 20px;
  padding: 6px 10px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  z-index: 1000;
  transition: all 0.3s ease;
}

.toolbar-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s ease;
  color: var(--text-primary);
}

.toolbar-icon:hover {
  background-color: var(--bg-tertiary);
}

.toolbar-icon[disabled] {
  opacity: 0.5;
  cursor: not-allowed;
}

.toolbar-divider {
  width: 1px;
  height: 20px;
  background-color: var(--border-color);
  margin: 0 8px;
}

.toolbar-svg {
  width: 20px;
  height: 20px;
  object-fit: contain;
  cursor: pointer;
}

.divDisabled {
  opacity: 0.5; /* 降低透明度 */
  cursor: not-allowed; /* 改变鼠标指针样式 */
}
/* 3D图形容器 */
#3d-graph {
  width: 100%;
  height: 100%;
  position: relative;
}

/* 节点列表动画 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.slide-enter-active,
.slide-leave-active {
  transition: transform 0.3s ease;
}

.slide-enter-from {
  transform: translateX(-100%);
}

.slide-leave-to {
  transform: translateX(-100%);
}

.toolbar-label {
  position: absolute;
  position: absolute;
  top: 20px;
  right: 20px;
  z-index: 999;
}
.upload-icon {
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
