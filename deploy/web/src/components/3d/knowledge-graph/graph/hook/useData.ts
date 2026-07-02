import { ref, computed } from 'vue';
import axios from 'axios';
import { v4 as uuidv4 } from 'uuid';
import { cloneDeep } from 'lodash';

// 定义节点和关系的类型
export interface NodeItem {
  id: string | number;
  name: string;
  type: string;
  fill?: string;
  x?: number;
  y?: number;
  z?: number;
  collapsed?: boolean;
  childLinks?: any[];
  [key: string]: any;
}

export interface RelationItem {
  id: string | number;
  source: string | number;
  target: string | number;
  relation?: string;
  name?: string;
  [key: string]: any;
}
type Region = {
  center: any;
  name: string;
}

const regionList = ref<Region[]>([]);
// 节点列表分页加载相关状态
const nodeListDisplay = ref({});
const linksStore = ref({});
const nodesTotal = ref<number>(0);
const nodeListApiPage = ref(0);
const nodeListApiPageSize = ref(10);
const NODE_LIST_API_PAGE_SIZE = 200;

export function useData() {
  // 所有节点和关系
  const allNodes = ref<NodeItem[]>([]);
  const allLinks = ref<RelationItem[]>([]);
  const selLabelList = ref<{label: string}[]>([]);
  const selLabel = ref("");
  const originalData = ref<any>({});
  // 从节点id中提取区域信息
  const extractRegionsFromNodes = (nodes: NodeItem[]): string[] => {
    const regions = new Set<string>();
    
    nodes.forEach(node => {
      // 检查节点是否有properties并且properties中有id
      if (node.properties && node.properties.id) {
        const nodeId = node.properties.id;
        // 解析id格式：标签_区域_节点所在最深层数_所在层级编号
        const parts = nodeId.split('_');
        if (parts.length >= 2) {
          regions.add(parts[1]);
        }
      }
      // 也检查节点本身的id属性
      else if (node.id) {
        const nodeId = String(node.id);
        const parts = nodeId.split('_');
        if (parts.length >= 2) {
          regions.add(parts[1]);
        }
      }
    });
    
    return Array.from(regions);
  };

  // 从节点id中提取层级信息
  const extractLevelFromNode = (node: NodeItem): number => {
    // 检查节点是否有properties并且properties中有id
    if (node.properties && node.properties.id) {
      const nodeId = node.properties.id;
      // 解析id格式：标签_区域_节点所在最深层数_所在层级编号
      const parts = nodeId.split('_');
      if (parts.length >= 4) {
        return parseInt(parts[3]) || 0;
      }
    }
    // 也检查节点本身的id属性
    else if (node.id) {
      const nodeId = String(node.id);
      const parts = nodeId.split('_');
      if (parts.length >= 4) {
        return parseInt(parts[3]) || 0;
      }
    }
    return 0;
  };

  // 从节点id中提取区域信息
  const extractRegionFromNode = (node: NodeItem): string => {
    // 检查节点是否有properties并且properties中有id
    if (node.properties && node.properties.id) {
      const nodeId = node.properties.id;
      // 解析id格式：标签_区域_节点所在最深层数_所在层级编号
      const parts = nodeId.split('_');
      if (parts.length >= 2) {
        return parts[1];
      }
    }
    // 也检查节点本身的id属性
    else if (node.id) {
      const nodeId = String(node.id);
      const parts = nodeId.split('_');
      if (parts.length >= 2) {
        return parts[1];
      }
    }
    return '';
  };

  // 根据区域进行空间聚类，为节点添加region和level属性
  const clusterNodesByRegion = (nodes: NodeItem[]): NodeItem[] => {
    const regions = extractRegionsFromNodes(nodes);
    regionList.value = regions.map(region => ({ center: regionList.value.find((r) => r.name === region.split(":")[0])?.center || {x:0,y:0,z:0}, name: region.split(":")[0] ,maxLevel: 0}));
    const regionMap = new Map<string, number>();
    
    // 为每个区域分配一个唯一的索引
    regions.forEach((region, index) => {
      regionMap.set(region.split(":")[0], index);
    });
    
    // 为每个节点添加region和level属性
    return nodes.map(node => {
      let region = 0; // 默认区域
      const level = extractLevelFromNode(node); // 提取层级
      
      // 检查节点是否有properties并且properties中有id
      if (node.properties && node.properties.id) {
        const nodeId = node.properties.id;
        const parts = nodeId.split('_');
        if (parts.length >= 2) {
          const regionName = parts[1];
          if (regionMap.has(regionName)) {
            region = regionMap.get(regionName) || 0;
          }
        }
      }
      // 也检查节点本身的id属性
      else if (node.id) {
        const nodeId = String(node.id);
        const parts = nodeId.split('_');
        if (parts.length >= 2) {
          const regionName = parts[1];
          if (regionMap.has(regionName)) {
            region = regionMap.get(regionName) || 0;
          }
        }
      }
      
      return {
        ...node,
        region,
        level,
        regionName: extractRegionFromNode(node),
      };
    });
  };

  // 格式化数据
  const formatData2 = (data: any, nodeKey: string, prop: any, maxLevel: number = 2): { nodes: NodeItem[]; links: RelationItem[] } => {
    let nodes = [];
    let links = [];
    data.nodes.forEach((node: any) => {
      if (!node[nodeKey]) {
        nodes.push({
          [nodeKey]: uuidv4(),
          ...node,
        });
      } else if (node.properties) {
        nodes.push({ ...node, ...node.properties });
      } else {
        nodes.push(node);
      }
    });
    
    // 根据区域进行聚类
    nodes = clusterNodesByRegion(nodes);
    
    // 默认只加载前maxLevel个层级的节点
    nodes = nodes.filter(node => node.level < maxLevel);
    
    let orgLinks = data.links || data.edges || [];
    orgLinks.forEach((edge: any) => {
      if (edge[prop.sourceKey]) {
        edge.source = edge[prop.sourceKey];
      }
      if (edge[prop.targetKey]) {
        edge.target = edge[prop.targetKey];
      }
      links.push(edge);
    });

    // 过滤掉与过滤后节点无关的链接
    const nodeIds = new Set(nodes.map(node => node[nodeKey]));
    links = links.filter(link => {
      const sourceId = typeof link.source === 'object' ? link.source[nodeKey] : link.source;
      const targetId = typeof link.target === 'object' ? link.target[nodeKey] : link.target;
      return nodeIds.has(sourceId) && nodeIds.has(targetId);
    });

    return { nodes, links };
  };

  // 获取标签列表
  const getSelLabelList = async (connectId: string) => {
    let res = await axios.get(
      `/sunsheen_system/service/data/GetNeo4jLabelData.json?connectId=${connectId}`,
    );

    if (res.data) {
      selLabelList.value = res.data.data || []
      // 设置默认标签
      if (selLabelList.value.length > 0 && !selLabel.value) {
        selLabel.value = selLabelList.value[0].label;
      }
    }
  };

  // 从prop获取标签列表
  const getLabelListFromProp = (list: any[]) => {
    selLabelList.value = list || []
    // 设置默认标签
    if (selLabelList.value.length > 0 && !selLabel.value) {
      selLabel.value = selLabelList.value[0].label;
    }
  }

  // 从API获取数据
  const fetchData = async (dataUrl: string, connectId: string, rescatalog_id: string, nodeKey: string, prop: any, maxLevel: number = 2) => {
    try {
      const start = nodeListApiPage.value
      const limit = NODE_LIST_API_PAGE_SIZE
      const querys = `label=${selLabel.value}&connectId=${connectId}&rescatalog_id=${rescatalog_id}&count=1&skip=${start}&limit=${limit}`
      const res = await axios.get(
        dataUrl.indexOf("?") === -1
          ? dataUrl + `?${querys}`
          : dataUrl + `&${querys}`)
      const data = res.data?.data?.result?.[0]
      data.links = data.links[0].relationships || []

      nodesTotal.value = data.nodes[0].total || 0;
      data.nodes = data.nodes[0].nodes || []
      originalData.value = cloneDeep(data);
      const formattedData = formatData2(data, nodeKey, prop, maxLevel);
      allNodes.value = formattedData.nodes;
      // 整体替换对象引用，触发 watch（直接赋值新 key 不会触发响应式更新）
      nodeListDisplay.value = { ...nodeListDisplay.value, [start]: formattedData.nodes };
      allLinks.value = formattedData.links;
      linksStore.value = { ...linksStore.value, [start]: formattedData.links };

      return formattedData;
    } catch (error) {
      console.error("获取数据失败:", error);
      return { nodes: [], links: [] };
    }
  };

  // 重新加载数据
  const reloadByData = (data: any, nodeKey: string, prop: any, maxLevel: number = 2) => {
    const formattedData = formatData2(data, nodeKey, prop, maxLevel);
    allNodes.value = formattedData.nodes;
    allLinks.value = formattedData.links;
    return formattedData;
  };

  // 根据区域和层级过滤数据
  const filterDataByRegionAndLevel = (data: any, nodeKey: string, prop: any, targetRegion: string, maxLevel: number = 3) => {
    let nodes = [];
    let links = [];

    data.nodes.forEach((node: any) => {
      if (!node[nodeKey]) {
        nodes.push({
          [nodeKey]: uuidv4(),
          ...node,
        });
      } else if (node.properties) {
        nodes.push({ ...node, ...node.properties });
      } else {
        nodes.push(node);
      }
    });
    
    // 根据区域进行聚类
    nodes = clusterNodesByRegion(nodes);
    
    // 过滤出目标区域的节点，并且只加载前maxLevel个层级
    nodes = nodes.filter(node => {
      const nodeRegion = extractRegionFromNode(node);
      if(targetRegion === 'all'){
        return node.level <= maxLevel;
      }
      return nodeRegion === targetRegion && node.level <= maxLevel;
    });
    
    let orgLinks = data.links || data.edges || [];
    orgLinks.forEach((edge: any) => {
      if (edge[prop.sourceKey]) {
        edge.source = edge[prop.sourceKey];
      }
      if (edge[prop.targetKey]) {
        edge.target = edge[prop.targetKey];
      }
      links.push(edge);
    });

    // 过滤掉与过滤后节点无关的链接
    const nodeIds = new Set(nodes.map(node => node[nodeKey]));
    links = links.filter(link => {
      const sourceId = typeof link.source === 'object' ? link.source[nodeKey] : link.source;
      const targetId = typeof link.target === 'object' ? link.target[nodeKey] : link.target;
      return nodeIds.has(sourceId) && nodeIds.has(targetId);
    });

    return { nodes, links };
  };


  
 

  return {
    allNodes,
    allLinks,
    selLabelList,
    selLabel,
    fetchData,
    reloadByData,
    formatData2,
    filterDataByRegionAndLevel,
    regionList,
    extractRegionFromNode,
    extractLevelFromNode,
    clusterNodesByRegion,
    originalData,
    nodeListDisplay,
    linksStore,
    nodesTotal,
    nodeListApiPage,
    nodeListApiPageSize,
    NODE_LIST_API_PAGE_SIZE,
    getLabelListFromProp,
  };
}
