<template>
  <!-- <div id="inp"></div> -->
  <div class="knowledge-graph-container" @mousemove="handleMouseMove">
    <!-- 新增的横向工具栏 - 改为纯图标样式 -->
    <div class="toolbar">
      <el-tooltip content="布局" placement="bottom">
        <div class="toolbar-icon">
          <el-dropdown trigger="click" @command="handleLayoutDropdown">
            <div class="toolbar-icon">
              <el-icon>
                <Menu />
              </el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="d3-force">二维维力导向布局</el-dropdown-item>
                <el-dropdown-item command="d3-force-3d">三维力导向布局</el-dropdown-item>
                <el-dropdown-item command="ball">三维球面布局</el-dropdown-item>
                <el-dropdown-item command="ring">环形</el-dropdown-item>
                <el-dropdown-item command="rectangle">矩形分块</el-dropdown-item>

                <el-dropdown-item command="brain">脑分块</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip content="节点列表" placement="bottom">
        <div class="toolbar-icon" @click="toggleNodeList">
          <el-icon>
            <List />
          </el-icon>
        </div>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip :content="isFocused ? '取消聚焦' : '聚焦节点'" placement="bottom">
        <div class="toolbar-icon" :class="{
          divDisabled: !selectedNode || !selectedNode[props.nodeKey],
        }">
          <img src="../img/focus.svg" @click="toggleFocus" class="toolbar-svg" />
        </div>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip :content="useCamera().getIsCameraOrbiting() ? '停止旋转' : '自动旋转'" placement="bottom">
        <div class="toolbar-icon" @click="useCamera().toggleCameraOrbit(null)">
          <img style="width: 16px; height: 16px" src="../img/rotation.svg" />
        </div>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip content="筛选节点" placement="bottom">
        <el-dropdown trigger="click" @command="handleFilterDropdown">
          <div class="toolbar-icon">
            <el-icon>
              <Filter />
            </el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="filter">筛选</el-dropdown-item>
              <el-dropdown-item command="clearFilter">取消筛选</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip content="设置" placement="bottom">
        <el-dropdown trigger="click" @command="handleSettingDropdown">
          <div class="toolbar-icon">
            <el-icon>
              <Setting />
            </el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-if="!showLabelText" command="showLinkText">显示连线标签</el-dropdown-item>
              <el-dropdown-item v-else command="hideLinkText">隐藏连线标签</el-dropdown-item>
              <el-dropdown-item v-if="!showNodeText" command="showNodeText">显示节点标签</el-dropdown-item>
              <el-dropdown-item v-else command="hideNodeText">隐藏节点标签</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-tooltip>
      <div class="toolbar-divider"></div>
      <el-tooltip content="截图/录像" placement="bottom">
        <ScreenshotTool :graph="graph" :composer="composer" />
      </el-tooltip>
    </div>
    <div class="toolbar-label">
      <el-select v-model="selectedLabelItem" style="width: 150px; color: #333;" v-if="selLabelList.length > 0"
        placeholder="请选择标签" value-key="label">
        <el-option v-for="item in selLabelList" :key="item.label" :label="item.label" :value="item" />
      </el-select>
      <div v-else class="select-loading">加载中...</div>
    </div>
    <!-- 节点列表组件 -->
    <NodeList :nodes="nodeListDisplay"  :visible="showNodeList" :search-query="searchQuery" :apiSize="NODE_LIST_API_PAGE_SIZE"
      :selected-node-id="selectedNode?.elementId" :loading="nodeListLoading" @update:searchQuery="searchQuery = $event"
      @selectNode="selectNode" @close="showNodeList = false" :nodes-total="nodesTotal"
      @loadMore="handleNodeListLoadMore"  @reRender="handleNodeListReRender" />

    <div id="3d-graph"></div>

    <!-- 连线悬停时显示的节点信息 -->
    <div class="link-hover-info" v-if="showLinkNodes && linkSourceNode && linkTargetNode" :style="{
      left: mousePosition.x + 'px',
      top: mousePosition.y - 65 + 'px',
    }" @mouseenter="isHoveringInfo = true" @mouseleave="handleInfoMouseLeave">
      <div class="link-info-content">
        <div class="node-info-item source-node" @click="focusOnNode(linkSourceNode)">
          <span class="node-label">源节点:</span>
          <span class="node-name">{{ linkSourceNode.name }}</span>
        </div>
        <div class="link-arrow">→</div>
        <div class="node-info-item target-node" @click="focusOnNode(linkTargetNode)">
          <span class="node-label">目标节点:</span>
          <span class="node-name">{{ linkTargetNode.name }}</span>
        </div>
      </div>
    </div>
  </div>

  <!-- 筛选弹窗 -->
  <el-dialog v-model="showFilterDialog" title="筛选节点" width="400px" center>
    <el-form label-position="top" :model="filterForm" label-width="80px">
      <el-form-item label="节点" required>
        <el-select v-model="filterForm.selectedValue" placeholder="请选择节点" clearable style="width: 100%" filterable>
          <el-option v-for="option in allNodes" :key="option.name" :label="option.name" :value="option.name" />
        </el-select>
      </el-form-item>
      <el-form-item label="层级数" required>
        <el-input-number v-model="filterForm.count" :min="1" :max="10" style="width: 100%" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showFilterDialog = false">取消</el-button>
      <el-button type="primary" @click="handleFilterConfirm">确认</el-button>
    </template>
  </el-dialog>

  <div style="
      font-size: 12px;
      position: absolute;
      bottom: 10px;
      right: 10px;
      color: #fff;
    ">
    鼠标滚轮缩放，shift+鼠标拖动平移
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch, toRaw, onBeforeUnmount } from "vue";
import { useSettingStore } from "@/store/modules/setting";
import * as THREE from "three";
import ForceGraph3D from "3d-force-graph";
import {
  ElMessage,
  ElTooltip,
  ElDialog,
  ElForm,
  ElFormItem,
  ElInputNumber,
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

import NodeList from "../components/NodeList.vue";

import ScreenshotTool from "../components/ScreenshotTool.vue"; // 导入截图工具组件
import { EffectComposer } from "three/examples/jsm/postprocessing/EffectComposer.js";
import { RenderPass } from "three/examples/jsm/postprocessing/RenderPass.js";
import { UnrealBloomPass } from "three/examples/jsm/postprocessing/UnrealBloomPass.js";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";
import { cloneDeep } from "lodash";
import { createLodMesh, pointCloud } from "./instance.js";
import { layoutChange } from "../utils/EditorControl";
import { useData } from "./hook/useData";
import type { NodeItem, RelationItem } from "./hook/useData";
import useGraph from "./hook/useGraph";
import useCamera from "./hook/useCamera";
const props = defineProps({
  rescatalog_id: {
    type: String,
    default: ''
  },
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
  target_connect_id: {
    type: String,
    default: '',
  },
  labelList: {
    type: Array,
    default: () => []
  },
});

// 使用useData composable
const {
  allNodes,
  allLinks,
  selLabelList,
  selLabel,
  regionList,
  getLabelListFromProp,
  fetchData,
  reloadByData,
  filterDataByRegionAndLevel,
  extractRegionFromNode,
  originalData,
  nodesTotal,
  nodeListApiPage,
  nodeListApiPageSize,
  NODE_LIST_API_PAGE_SIZE,
  nodeListDisplay,
  linksStore,
} = useData();

// 用于el-select绑定的对象
const selectedLabelItem = ref<{ label: string } | null>(null);

// 监听selectedLabelItem变化，同步更新selLabel
watch(selectedLabelItem, (newVal) => {
  if (newVal) {
    selLabel.value = newVal.label;
  }
});

// ForceGraph3D类型定义
type ForceGraph3DInstance = any;

// MeshMap类型定义
type MeshMap = Record<string | number, any>;

// 获取主题store
const settingStore = useSettingStore();

// 页面加载时执行的逻辑
const graph = ref<ForceGraph3DInstance | null>(null);

const composer = ref(null);
const selectedNode = ref<NodeItem | null>(null); // 当前选中的节点
const isFocused = ref(false); // 是否处于聚焦状态
const isCameraOrbiting = ref(false); // 相机是否自动旋转

// 节点列表相关状态
const showNodeList = ref(false); // 控制节点列表面板的显示/隐藏
const searchQuery = ref(""); // 搜索关键词
const currentSkip = ref(0)
const nodeListLoading = ref(false);

const meshMap = ref<MeshMap>({}); // 节点ID到Mesh的映射

const highlightLinks = ref(new Set());

const mouseP = ref({ x: 0, y: 0 }); // 鼠标位置

const showLabelText = ref(true);
const showNodeText = ref(true);
const showByRegion = ref(true); // 是否按区域展示
const selectedRegion = ref("all"); // 当前选中的区域，'all'表示全局
const selectedLevel = ref(2); // 当前选中的层级，空字符串表示所有层级
// 连线悬停相关状态
const hoveredLink = ref<any>(null); // 当前悬停的连线
const linkSourceNode = ref<NodeItem | null>(null); // 连线的源节点
const linkTargetNode = ref<NodeItem | null>(null); // 连线的目标节点
const showLinkNodes = ref(false); // 是否显示连线的源节点和目标节点信息
const mousePosition = ref({ x: 0, y: 0 }); // 鼠标位置
const hideTimer = ref<number | null>(null); // 延迟消失的定时器
const isHoveringInfo = ref(false); // 是否正在悬停在信息框上
const region = ref("");
const controls = ref(null); // 控制OrbitControls的引用

// 资源释放相关
const rafId = ref<number | null>(null); // requestAnimationFrame ID
const disposed = ref(false); // 组件是否已销毁，避免动画循环与销毁逻辑并发
const rendererDomElement = ref<HTMLElement | null>(null); // 缓存渲染器 DOM 元素，便于移除事件监听



// 切换节点列表的显示/隐藏
const toggleNodeList = () => {
  showNodeList.value = !showNodeList.value;
};

const handleMouseMove = (event: MouseEvent) => {
  mouseP.value = {
    x: event.clientX,
    y: event.clientY,
  };
};

// 视觉高亮节点
const highlightNodeVisually = (node: NodeItem) => {
  let map = toRaw(meshMap.value);
  const nodeId = node[props.nodeKey];
  if (!map[nodeId]) return;

  if (map[nodeId].textLabel) {
    map[nodeId].textLabel.color = "#FC5531";
    map[nodeId].textLabel.textHeight = 3;
    map[nodeId].textLabel.position.set(0, 8, 0);
  }
  if (!map[nodeId].particlesOuter) {
    const particlesOuter = pointCloud(node, props.getColor);
    map[nodeId].heightGroup.add(particlesOuter);
    map[nodeId].particlesOuter = particlesOuter;
  }
};

// 取消视觉高亮
const unhighlightNodeVisually = (node: NodeItem) => {
  let map = toRaw(meshMap.value);
  const nodeId = node[props.nodeKey];
  if (!map[nodeId]) return;

  if (map[nodeId].particlesOuter) {
    map[nodeId].heightGroup.remove(map[nodeId].particlesOuter);
    map[nodeId].particlesOuter = null;
  }

  if (map[nodeId].textLabel) {
    map[nodeId].textLabel.color = "#ffffff";
    map[nodeId].textLabel.textHeight = 2;
    map[nodeId].textLabel.position.set(0, 6, 0);
  }
};

// 选择节点
const selectNode = async (node: NodeItem, reload: boolean = true) => {
  ;
  const nodeRegion = extractRegionFromNode(node);
  // 如果节点有区域信息，过滤数据只保留该区域的前三个层级
  let needReload = region.value !== nodeRegion;
  region.value = nodeRegion;
  if (nodeRegion && needReload && reload && showByRegion.value) {
    selectedNode.value = { ...node };
    // 获取原始数据
    selectedRegion.value = nodeRegion;
    // 过滤数据，只保留该区域的前三个层级
    const filteredData = filterDataByRegionAndLevel(
      cloneDeep(originalData.value),
      props.nodeKey,
      props.prop,
      nodeRegion,
      3,
    );

    // 更新数据
    allNodes.value = filteredData.nodes;
    allLinks.value = filteredData.links;

    // 更新图谱数据
    useGraph().getGraph().graphData(filteredData);
    // useGraph().getGraph().refresh();

    // 重新获取节点索引
    const { nodes } = useGraph().getGraph().graphData();
    const nodeIndex = nodes.findIndex(
      (item: NodeItem) => item[props.nodeKey] === node[props.nodeKey],
    );

    if (nodeIndex !== -1) {
      // 聚焦到节点
      useCamera().focusNode(nodes[nodeIndex]);
      isFocused.value = true;
    }
  } else {
    // 如果节点没有区域信息，使用原来的逻辑

    let map = toRaw(meshMap.value);
    if (
      selectedNode.value &&
      selectedNode.value[props.nodeKey] != node[props.nodeKey]
    ) {
      unhighlightNodeVisually(toRaw(selectedNode.value));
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

    // 获取节点所在的区域

    let particlesOuter = null;

    if (map[node[props.nodeKey]].textLabel) {
      map[node[props.nodeKey]].textLabel.color = "#FC5531";
      map[node[props.nodeKey]].textLabel.textHeight = 3; // 增加文字大小
      // 创建文本标签
      map[node[props.nodeKey]].textLabel.position.set(0, 8, 0);
    }
    // 如果节点没有外层粒子特效，则创建一个新的粒子特效
    if (!map[node[props.nodeKey]].particlesOuter) {
      particlesOuter = pointCloud(node, props.getColor);
      map[node[props.nodeKey]].heightGroup.add(particlesOuter);
      map[node[props.nodeKey]].particlesOuter = particlesOuter;
    }
    highlightNodeVisually(node);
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
    const { nodes } = useGraph().getGraph().graphData();
    const nodeIndex = nodes.findIndex(
      (item: NodeItem) => item[props.nodeKey] === node[props.nodeKey],
    );

    if (nodeIndex !== -1) {
      useCamera().forceNode(nodes[nodeIndex]);
      // 选择节点时重置聚焦状态
      isFocused.value = false;
    }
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
      useCamera().forceNode(nodes[nodeIndex]);
    } else {
      // 聚焦到节点
      useCamera().focusNode(nodes[nodeIndex]);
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
  useCamera().focusNode(node);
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
  return settingStore.systemThemeType === "dark" ? "#ffffff" : "#ffffff"; // 文本在深色和浅色模式下都使用白色
};

// 根据主题设置连接线颜色
const getLinkColor = (link) => {
  // 最短路径高亮优先
  for (let item of shortestPathLinks.value) {
    if (item.elementId === link.elementId) {
      return "rgb(255, 120, 135)"; // 高亮
    }
  }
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
  // 最短路径高亮优先
  for (let item of shortestPathLinks.value) {
    if (item.elementId === link.elementId) {
      return 0.6;
    }
  }
  let width = 0;
  for (let item of highlightLinks.value) {
    if (item.elementId === link.elementId) {
      width = 0.4;
      break;
    }
  }
  return width;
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
  if (graph.value) {
    graph.value.linkThreeObject(graph.value.linkThreeObject());
    graph.value.nodeThreeObject(graph.value.nodeThreeObject());
  }
};

const init = async (elem, skip?: number) => {
  // 如果有传入的数据，则直接使用
  let data;
  if (skip && nodeListDisplay.value[skip]) {
    data = {
      nodes: nodeListDisplay.value[skip],
      links: linksStore.value[skip],
    }
  } else {
    // 否则从props.dataUrl加载数据
    data = await fetchData(props.dataUrl, props.target_connect_id, props.rescatalog_id, props.nodeKey, props.prop);
  }

  if (!elem) return;

  // 如果graph实例已经存在，先清除
  if (useGraph().getGraph()) {
    useGraph().getGraph().graphData(data);
    useGraph().getGraph().refresh();
    return;
  }

  const graph = new ForceGraph3D(elem, {
    controlType: "orbit",
  })
    .graphData(data) //加载数据
    .nodeId(props.nodeKey) //节点id属性
    .nodeLabel((node) => props?.nodeLabel?.(node) || (node as NodeItem)?.name)
    .nodeRelSize(3) //节点半径
    .nodeColor((node) => {
      // 最短路径上的节点高亮
      if (shortestPathNodes.value.size > 0 && shortestPathNodes.value.has(node[props.nodeKey])) {
        return "rgb(255, 120, 135)"; // 高亮
      }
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
      if (
        selectedNode.value &&
        selectedNode.value[props.nodeKey] === node[props.nodeKey]
      ) {
        selectNode(node as NodeItem, false);
      }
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
      const middlePos = {
        x: start.x + (end.x - start.x) / 2,
        y: start.y + (end.y - start.y) / 2,
        z: start.z + (end.z - start.z) / 2,
      };
      if (!sprite) {
        return null;
      }
      // Position sprite
      Object.assign(sprite.position, middlePos);
    })
    .onNodeClick(async (node) => {
      // 选中节点并显示配置面板
      if (node && props.nodeKey in node) {
        activeTab.value = "node";
        // 调用异步的selectNode函数
        try {
          await selectNode(node as NodeItem);
        } catch (error) {
          console.error("选择节点失败:", error);
          ElMessage.error("选择节点失败，请稍后重试");
        }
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
    .d3Force(
      "x",
      d3.forceX().x(function (d) {
        // 给定坐标进行节点聚类 group分组
        if (showByRegion.value) {
          // 使用极坐标系统，将不同区域分布在一个圆周上
          const angle = (d.region * Math.PI * 2) / 8; // 8个区域为一个周期
          const radius = 550; // 圆周半径
          const x = Math.cos(angle) * radius;
          const region = regionList.value.find((r) => r.name === d.regionName);
          if (region) {
            region.center.x = x;
          }
          return x;
        } else {
          // 不按区域展示，所有节点都分布在中心
          return 0;
        }
      }),
    )
    .d3Force(
      "y",
      d3.forceY().y(function (d) {
        // 给定坐标进行节点聚类 group分组
        if (showByRegion.value) {
          // 使用极坐标系统，将不同区域分布在一个圆周上
          const region = regionList.value.find((r) => r.name === d.regionName);
          if (region) {
            region.center.y = 0;
          }
          return 0;
        } else {
          // 不按区域展示，所有节点都分布在中心
          return 0;
        }
      }),
    )
    .d3Force(
      "z",
      d3.forceZ().z(function (d) {
        // 给定坐标进行节点聚类 group分组
        if (showByRegion.value) {
          const angle = (d.region * Math.PI * 2) / 8; // 8个区域为一个周期
          const radius = 550; // 圆周半径
          const z = Math.sin(angle) * radius;
          const region = regionList.value.find((r) => r.name === d.regionName);
          if (region) {
            region.center.z = z;
          }
          return z;
        } else {
          // 不按区域展示，所有节点都分布在中心
          return 0;
        }
      }),
    )
    .d3Force("charge", d3.forceManyBody().strength(-15).distanceMax(70))
    .dagLevelDistance(1);

  useGraph().setGraph(graph);
  if (useGraph().getGraph()) {
    useGraph().getGraph().cameraPosition({ x: 0, y: 0, z: 600 });
  }
  const scene = useGraph().getGraph().scene();
  const camera = useGraph().getGraph().camera();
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
  // renderScene.clear = true;
  // renderScene.clearColor = new THREE.Color(0x000000);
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

  useCamera().toggleCameraOrbit(3000);
  animate();
};
const handleNodeListLoadMore = (params: {page: number, pageSize: number}) => {
  nodeListApiPage.value = Number(((params.page*params.pageSize)/Number(NODE_LIST_API_PAGE_SIZE)).toFixed(0));
  nodeListApiPageSize.value = params.pageSize;
  const elem = document.getElementById("3d-graph");
  if (!elem) return
  init(elem)
}

const handleNodeListReRender = (skip: number) => {
  if (skip && currentSkip.value !== skip) {
    currentSkip.value = skip;
  } else {
    return
  }
  const elem = document.getElementById("3d-graph");
  if (!elem) return
  init(elem, skip)
}

// 监听用户交互，当用户手动操作时停止自动旋转
const setupInteractionListeners = () => {
  if (!useGraph().getGraph()) return;

  const renderer = useGraph().getGraph().renderer();
  const el = renderer.domElement;
  if (!el) return;
  rendererDomElement.value = el;

  // 先移除旧的监听器，避免重复绑定导致内存泄漏与回调叠加
  el.removeEventListener("mousedown", stopCameraOrbitHandler);
  el.removeEventListener("wheel", stopCameraOrbitHandler);
  el.removeEventListener("touchstart", stopCameraOrbitHandler);

  // 监听鼠标按下事件
  el.addEventListener("mousedown", stopCameraOrbitHandler);

  // 监听鼠标滚轮事件
  el.addEventListener("wheel", stopCameraOrbitHandler);

  // 监听触摸事件
  el.addEventListener("touchstart", stopCameraOrbitHandler);
};

const stopCameraOrbitHandler = () => {
  useCamera().stopCameraOrbit();
};

// 添加组件销毁时的清理逻辑
const cleanup = () => {
  nodeListDisplay.value = {};
  // 标记已销毁，阻止后续动画循环继续调度
  disposed.value = true;

  // 1) 取消 requestAnimationFrame 循环
  if (rafId.value !== null) {
    cancelAnimationFrame(rafId.value);
    rafId.value = null;
  }

  // 2) 清理 hideTimer
  if (hideTimer.value) {
    clearTimeout(hideTimer.value);
    hideTimer.value = null;
  }

  // 3) 重置分页与相机
  nodeListApiPage.value = 1;
  nodeListApiPageSize.value = 10;
  useCamera().stopCameraOrbit();

  // 4) 移除渲染器 DOM 事件监听
  if (rendererDomElement.value) {
    rendererDomElement.value.removeEventListener("mousedown", stopCameraOrbitHandler);
    rendererDomElement.value.removeEventListener("wheel", stopCameraOrbitHandler);
    rendererDomElement.value.removeEventListener("touchstart", stopCameraOrbitHandler);
    rendererDomElement.value = null;
  }

  // 5) 释放 EffectComposer
  if (composer.value) {
    try {
      composer.value.dispose?.();
    } catch (e) {
      /* noop */
    }
    composer.value = null;
  }

  // 6) 释放 OrbitControls
  if (controls.value) {
    try {
      controls.value.dispose?.();
    } catch (e) {
      /* noop */
    }
    controls.value = null;
  }

  // 7) 释放 meshMap 中所有 Three.js 对象
  try {
    Object.values(meshMap.value).forEach((meshInfo: any) => {
      meshInfo?.heightGroup?.traverse?.((obj: any) => {
        if (obj?.geometry?.dispose) obj.geometry.dispose();
        const mat = obj?.material;
        if (mat) {
          if (Array.isArray(mat)) mat.forEach((m: any) => m?.dispose?.());
          else mat?.dispose?.();
        }
      });
    });
  } catch (e) {
    /* noop */
  }
  meshMap.value = {};

  // 8) 销毁 ForceGraph 实例（释放其内部 WebGL 资源、Three.js 对象、事件总线等）
  const g = useGraph().getGraph();
  if (g) {
    try {
      if (typeof g._destructor === "function") {
        g._destructor();
      }
    } catch (e) {
      console.warn("[KnowledgeGraph] ForceGraph _destructor error:", e);
    }
    try {
      const renderer = g.renderer?.();
      // 主动释放 WebGL 上下文，防止浏览器限制（同一域最多 16 个）
      if (renderer) {
        renderer.dispose?.();
        renderer.forceContextLoss?.();
        // 从 DOM 移除画布，避免残留
        if (renderer.domElement && renderer.domElement.parentNode) {
          renderer.domElement.parentNode.removeChild(renderer.domElement);
        }
      }
    } catch (e) {
      console.warn("[KnowledgeGraph] renderer dispose error:", e);
    }
  }

  // 9) 解除单例引用，确保下次挂载时重新创建
  useGraph().setGraph(null);
};
const time = ref(new THREE.Clock());
function animate() {
  // 组件已销毁时，停止继续调度后续帧，避免泄漏
  if (disposed.value) {
    return;
  }
  rafId.value = requestAnimationFrame(animate); // 5【渲染特效】通过调用 render 方法，将场景渲染到屏幕上。

  let id = selectedNode.value?.[props.nodeKey];
  let map = toRaw(meshMap.value);
  if (id && map[id]?.particlesOuter) {
    //  let outerShift = Math.abs(Math.cos(( (time.value.getElapsedTime()+5) / 10)));
    map[id].particlesOuter.rotation.y += 0.005;
    //  map[id].particlesOuter.material.color.setHSL(0, 1, outerShift);
  }
  const c = toRaw(composer.value);
  if (c?.render) {
    c.render();
  }
}

// 监听主题变化，更新图表样式
watch(
  () => settingStore.systemThemeType,
  (newTheme) => {
    const graph = useGraph().getGraph();
    if (graph) {
      // 更新连接线颜色
      graph?.linkColor?.(graph?.linkColor());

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

onMounted(async () => {
  // 初始化时添加点击空白处关闭配置面板的事件
  const elem = document.getElementById("3d-graph");
  const params = new URLSearchParams(window.location.search);
  getLabelListFromProp(props.labelList);
  const paramLabel = params.get("label");
  const validLabels = selLabelList.value.map(item => item.label);
  // 确保选中的值在选项列表中存在
  if (paramLabel && validLabels.includes(paramLabel)) {
    selLabel.value = paramLabel;
    selectedLabelItem.value = selLabelList.value.find(item => item.label === paramLabel) || null;
  } else {
    selLabel.value = selLabelList.value[0]?.label || "";
    selectedLabelItem.value = selLabelList.value[0] || null;
  }
  if (elem) {
    await init(elem);
    // 在初始化完成后设置交互监听器
    setTimeout(() => {
      setupInteractionListeners();
    }, 100); // 延迟设置监听器，确保graph已完全初始化
  }


  // 添加组件卸载时的清理
  window.addEventListener("beforeunload", cleanup);
});

// 使用正确的Vue生命周期钩子进行清理
onBeforeUnmount(() => {
  cleanup();
  window.removeEventListener("beforeunload", cleanup);
});


// 当前选中的标签页 - 'node' 或 'relation'
const activeTab = ref<string>("node");


// watch(
//   () => props.dataUrl,
//   () => {
//     axios.get(props.dataUrl).then((res) => {
//       const elem = document.getElementById("3d-graph");
//       init(elem);
//     });
//   },
// );
// 筛选相关变量
const showFilterDialog = ref(false);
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
  layoutChange(
    useGraph().getGraph(),
    command,
    allLinks.value,
    showByRegion.value,
    regionList.value,
  );
  if (selectedNode.value)
    setTimeout(() => {
      selectNode(selectedNode.value);
    }, 0);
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
    const apiUrl = `/sunsheen_system/service/data/GetNeo4jData.json?name=${encodeURIComponent(
      filterForm.value.selectedValue,
    )}&count=${filterForm.value.count}&label=${selLabel.value}&connectId=${props.target_connect_id}`;

    // 调用API获取数据
    const response = await axios.get(apiUrl);
    const data = response.data?.data?.[0] || { nodes: [], links: [] }

    // 如果获取到数据，更新图谱
    if (data) {
      // 重新初始化图谱并传入数据
      localReloadByData(data);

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

const localReloadByData = (data) => {
  if (useGraph().getGraph()) {
    let graphData = reloadByData(data, props.nodeKey, props.prop);
    useGraph().getGraph().graphData(graphData);
    useGraph().getGraph().refresh();
  }
};

watch(
  () => selLabel.value,
  (newVal,oldVal) => {
    if (oldVal !== newVal && !!oldVal) {
      nodeListApiPage.value = 0;
      nodeListApiPageSize.value = 10;
      const elem = document.getElementById("3d-graph");
      init(elem);
    }
  },
);

// 最短路径相关变量
const pathStartNode = ref<NodeItem | null>(null); // 最短路径起点节点
const oldPathStartNode = ref<NodeItem | null>(null); // 记录上一次的路径起点节点
const oldPathEndNode = ref<NodeItem | null>(null); // 最短路径终点节点
const shortestPathLinks = ref<Set<any>>(new Set()); // 最短路径上的连线
const shortestPathNodes = ref<Set<string | number>>(new Set()); // 最短路径上的节点ID
// BFS求无权图最短路径
const findShortestPath = (startId: string | number, endId: string | number): { pathNodes: (string | number)[], pathLinks: any[] } | null => {
  if (!useGraph().getGraph()) return null;
  const { nodes, links } = useGraph().getGraph().graphData();

  // 构建邻接表（无向图）
  const adjacency = new Map<string | number, { neighborId: string | number; link: any }[]>();
  nodes.forEach((node: any) => {
    adjacency.set(node[props.nodeKey], []);
  });

  links.forEach((link: any) => {
    const sourceId = typeof link.source === "object" && link.source !== null
      ? link.source[props.nodeKey] : link.source;
    const targetId = typeof link.target === "object" && link.target !== null
      ? link.target[props.nodeKey] : link.target;
    if (adjacency.has(sourceId)) {
      adjacency.get(sourceId)!.push({ neighborId: targetId, link });
    }
    if (adjacency.has(targetId)) {
      adjacency.get(targetId)!.push({ neighborId: sourceId, link });
    }
  });

  // BFS
  const visited = new Set<string | number>();
  const parent = new Map<string | number, { parentId: string | number; link: any }>();
  const queue: (string | number)[] = [startId];
  visited.add(startId);

  while (queue.length > 0) {
    const current = queue.shift()!;
    if (current === endId) {
      // 回溯路径
      const pathNodes: (string | number)[] = [endId];
      const pathLinks: any[] = [];
      let cur = endId;
      while (cur !== startId) {
        const p = parent.get(cur)!;
        pathNodes.unshift(p.parentId);
        pathLinks.unshift(p.link);
        cur = p.parentId;
      }
      return { pathNodes, pathLinks };
    }
    const neighbors = adjacency.get(current) || [];
    for (const { neighborId, link } of neighbors) {
      if (!visited.has(neighborId)) {
        visited.add(neighborId);
        parent.set(neighborId, { parentId: current, link });
        queue.push(neighborId);
      }
    }
  }
  return null; // 不可达
};

// 处理最短路径选择
const handlePathSelection = (node: NodeItem) => {
  if (!pathStartNode.value) {
    // 选择起点 - 给起点节点添加高亮效果（与选中节点一样的视觉效果，但不聚焦）
    pathStartNode.value = { ...node };
    highlightNodeVisually(node);
    ElMessage.success(`已选择路径起点: ${node.name || node[props.nodeKey]}`);
  } else {
    // 选择终点，计算最短路径
    const startId = pathStartNode.value[props.nodeKey];
    const endId = node[props.nodeKey];
    if (startId === endId) {
      ElMessage.warning("起点和终点不能是同一个节点");
      return;
    }
    const result = findShortestPath(startId, endId);
    if (result) {
      shortestPathLinks.value.clear();
      shortestPathNodes.value.clear();
      result.pathNodes.forEach((id) => shortestPathNodes.value.add(id));
      result.pathLinks.forEach((link) => shortestPathLinks.value.add(link));
      // 给终点节点也添加高亮效果
      highlightNodeVisually(node);
      // 记录终点节点以便后续清除高亮
      oldPathEndNode.value = node;
      // 刷新样式以显示高亮
      useGraph().getGraph().nodeColor(useGraph().getGraph().nodeColor());
      useGraph().getGraph().linkColor(useGraph().getGraph().linkColor());
      useGraph().getGraph().linkWidth(useGraph().getGraph().linkWidth());
      ElMessage.success(`找到最短路径，经过 ${result.pathLinks.length} 条边`);
    } else {
      // 不可达时取消起点高亮，和现有标记连线
      ElMessage.warning("两节点间不可达");
      shortestPathNodes.value.clear();
      shortestPathLinks.value.clear();
      // 不可达时取消起点高亮
      unhighlightNodeVisually(pathStartNode.value);
    }
    oldPathStartNode.value = pathStartNode.value; // 更新上一次的起点节点
    pathStartNode.value = null;
  }
};

</script>

<style scoped>
.knowledge-graph-container {
  position: relative;
  width: 100%;
  height: 100%;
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
  opacity: 0.5;
  /* 降低透明度 */
  cursor: not-allowed;
  /* 改变鼠标指针样式 */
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
  top: 20px;
  right: 20px;
  z-index: 999;
}

.upload-icon {
  display: flex;
  align-items: center;
  justify-content: center;
}

.node-context-menu {
  position: fixed;
  z-index: 2000;
  background: rgba(34, 34, 34, 0.95);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 8px;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.35);
  min-width: 150px;
  font-size: 13px;
}

.node-context-menu .menu-item {
  padding: 8px 12px;
  cursor: pointer;
}

.node-context-menu .menu-item:hover {
  background: rgba(255, 255, 255, 0.1);
}
</style>
