<script lang="ts" setup>
import { computed } from "vue";
import { Plus, Delete } from "@element-plus/icons-vue";

/**
 * 筛选条件树（分组 + 行首连接词）
 * - 根分组 logic: AND/OR
 * - 节点: { id, type:'group'|'condition', logic?, conditions?, field?, op?, value?, connector? }
 * - 扁平 DFS 渲染，按深度缩进；行首连接词仅在同组非首行显示
 */
interface FieldOpt {
  name: string;
  type: string;
  desc?: string;
}
const props = defineProps<{ modelValue: any; fields: FieldOpt[] }>();
const emit = defineEmits(["update:modelValue"]);

const root = computed({
  get: () => props.modelValue,
  set: (v) => emit("update:modelValue", v),
});

let _seq = 1;
const nid = () => `c${_seq++}_${Date.now().toString(36).slice(-3)}`;

function fieldTypeOf(name: string): string {
  const f = props.fields.find((x) => x.name === name);
  if (f) return f.type;
  const n = String(name || "").toLowerCase();
  if (n.includes("date") || n.includes("time")) return "date";
  if (["amount", "money", "price", "qty", "cnt", "count", "id", "num", "total", "gmv"].some((k) => n.includes(k)))
    return "number";
  return "string";
}
function getOperators(type: string): string[] {
  if (type === "date" || type === "number") return ["=", "!=", ">", "<", ">=", "<=", "BETWEEN"];
  return ["=", "!=", "LIKE", "NOT LIKE", "IN", "NOT IN"];
}

function ensureRoot() {
  if (!root.value || !root.value.conditions) {
    root.value = { id: nid(), logic: "AND", conditions: [] };
  }
}
function findGroup(node: any, id: string): any {
  if (!node || node.type === "condition") return null;
  if (node.id === id) return node;
  for (const c of node.conditions || []) {
    const r = findGroup(c, id);
    if (r) return r;
  }
  return null;
}
function addCondition(parentId?: string) {
  ensureRoot();
  const parent = parentId ? findGroup(root.value, parentId) : root.value;
  const firstField = props.fields.length ? props.fields[0].name : "field1";
  parent.conditions.push({
    id: nid(),
    type: "condition",
    field: firstField,
    op: getOperators(fieldTypeOf(firstField))[0],
    value: "",
    connector: "AND",
  });
  touch();
}
function addSubGroup(logic: string, parentId?: string) {
  ensureRoot();
  const parent = parentId ? findGroup(root.value, parentId) : root.value;
  const firstField = props.fields.length ? props.fields[0].name : "field1";
  parent.conditions.push({
    id: nid(),
    type: "group",
    logic,
    conditions: [
      {
        id: nid(),
        type: "condition",
        field: firstField,
        op: getOperators(fieldTypeOf(firstField))[0],
        value: "",
        connector: "AND",
      },
    ],
  });
  touch();
}
function removeNode(nodeId: string) {
  function recur(arr: any[]): boolean {
    for (let i = 0; i < arr.length; i++) {
      const c = arr[i];
      if (c.id === nodeId) {
        arr.splice(i, 1);
        return true;
      }
      if (c.type === "group" && recur(c.conditions || [])) return true;
    }
    return false;
  }
  if (root.value.id === nodeId) {
    root.value = { id: nid(), logic: root.value.logic, conditions: [] };
  } else {
    recur(root.value.conditions || []);
  }
  touch();
}
function setRootLogic(v: string) {
  ensureRoot();
  root.value.logic = v;
  touch();
}
function setNodeConnector(group: any, condId: string, v: string) {
  const c = group.conditions.find((x: any) => x.id === condId);
  if (c) c.connector = v;
  touch();
}
function setCondField(group: any, condId: string, v: string) {
  const c = group.conditions.find((x: any) => x.id === condId);
  if (c) {
    c.field = v;
    c.op = getOperators(fieldTypeOf(v))[0];
  }
  touch();
}
function setCondOp(group: any, condId: string, v: string) {
  const c = group.conditions.find((x: any) => x.id === condId);
  if (c) c.op = v;
  touch();
}
function setCondVal(group: any, condId: string, v: string) {
  const c = group.conditions.find((x: any) => x.id === condId);
  if (c) c.value = v;
  touch();
}
function touch() {
  root.value = JSON.parse(JSON.stringify(root.value));
}

/* 扁平 DFS：生成渲染行 */
interface Row {
  kind: "group" | "condition";
  node: any;
  group: any; // 所属组
  depth: number;
  isFirstSibling: boolean;
}
const flatRows = computed<Row[]>(() => {
  const out: Row[] = [];
  function walk(group: any, depth: number) {
    (group.conditions || []).forEach((c: any, i: number) => {
      if (c.type === "group") {
        out.push({ kind: "group", node: c, group, depth, isFirstSibling: i === 0 });
        walk(c, depth + 1);
      } else {
        out.push({ kind: "condition", node: c, group, depth, isFirstSibling: i === 0 });
      }
    });
  }
  if (root.value) {
    out.push({ kind: "group", node: root.value, group: root.value, depth: 0, isFirstSibling: true });
    walk(root.value, 1);
  }
  return out;
});

const fieldOptions = computed(() => {
  if (!props.fields.length) return [{ label: "(无字段)", value: "" }];
  return props.fields.map((f) => ({ label: `${f.name} (${f.type})`, value: f.name }));
});
function opsFor(field: string) {
  return getOperators(fieldTypeOf(field)).map((o) => ({ label: o, value: o }));
}

/* 逻辑预览 */
const preview = computed(() => buildPreview(root.value, 0));
function buildPreview(node: any, indent: number): string {
  if (!node) return "（无筛选条件）";
  const sp = "  ".repeat(indent);
  if (node.type === "condition") {
    return `${sp}${node.field} ${node.op} ${node.value || "?"}`;
  }
  const logic = node.logic || "AND";
  let out = `${sp}( ${logic}`;
  ;(node.conditions || []).forEach((c: any, i: number) => {
    const conn = i === 0 ? "" : ` ${(c.connector || logic).toUpperCase()} `;
    out += "\n" + conn + buildPreview(c, indent + 1);
  });
  return out + ")";
}

defineExpose({
  addCondition: () => addCondition(),
  addSubGroup: (l: string) => addSubGroup(l),
  setRootLogic,
  // 暴露给父组件取扁平条件列表（保存时用）
  flatten: () => flattenForSave(root.value),
});

function flattenForSave(rootNode: any) {
  // 新建时未添加任何筛选条件，rootNode 为 null，直接返回空数组，避免读取 null.id 报错
  if (!rootNode) return [];
  const out: any[] = [];
  let seq = 0;
  // 根组本身
  out.push({
    condition_id: rootNode.id,
    parent_id: "0",
    node_kind: "group",
    logic: rootNode.logic,
    connector: "AND",
    condition_seq: seq++,
  });
  function walk(group: any) {
    ;(group.conditions || []).forEach((c: any) => {
      if (c.type === "group") {
        out.push({
          condition_id: c.id,
          parent_id: group.id,
          node_kind: "group",
          logic: c.logic,
          connector: "AND",
          condition_seq: seq++,
        });
        walk(c);
      } else {
        out.push({
          condition_id: c.id,
          parent_id: group.id,
          node_kind: "condition",
          field_name: c.field,
          operator: c.op,
          condition_value: c.value,
          connector: c.connector || "AND",
          condition_seq: seq++,
        });
      }
    });
  }
  walk(rootNode);
  return out;
}
</script>

<template>
  <div class="cond-tree">
    <div class="toolbar">
      <span class="lbl">根分组逻辑：</span>
      <el-radio-group :model-value="root?.logic || 'AND'" @update:model-value="setRootLogic" size="small">
        <el-radio-button value="AND">AND (且)</el-radio-button>
        <el-radio-button value="OR">OR (或)</el-radio-button>
      </el-radio-group>
      <span class="spacer" />
      <el-button size="small" @click="addCondition()">
        <el-icon><Plus /></el-icon>&nbsp;添加条件
      </el-button>
      <el-button size="small" @click="addSubGroup('AND')">+ 子分组 (AND)</el-button>
      <el-button size="small" @click="addSubGroup('OR')">+ 子分组 (OR)</el-button>
    </div>

    <div v-if="!flatRows.length" class="empty">暂无条件，点击上方按钮添加</div>

    <div v-for="(row, i) in flatRows" :key="row.node.id" class="tree-row" :style="{ marginLeft: row.depth * 18 + 'px' }">
      <!-- 分组头 -->
      <template v-if="row.kind === 'group'">
        <div class="group-head" :class="row.node.logic === 'OR' ? 'logic-or' : 'logic-and'">
          <span class="group-logic">{{ row.node.logic }}</span>
          <span class="group-tag">{{ row.depth === 0 ? '根分组' : '分组' }}</span>
          <el-button size="small" text @click="addCondition(row.node.id)">+ 条件</el-button>
          <el-button size="small" text @click="addSubGroup('AND', row.node.id)">+ 子组(AND)</el-button>
          <el-button size="small" text @click="addSubGroup('OR', row.node.id)">+ 子组(OR)</el-button>
          <el-button v-if="row.depth > 0" size="small" text class="del-btn" @click="removeNode(row.node.id)">
            <el-icon><Delete /></el-icon> 删除分组
          </el-button>
        </div>
      </template>
      <!-- 条件行 -->
      <template v-else>
        <div class="cond-row">
          <el-select
            v-if="!row.isFirstSibling"
            :model-value="row.node.connector || 'AND'"
            @update:model-value="(v) => setNodeConnector(row.group, row.node.id, v as string)"
            size="small"
            class="conn"
            :class="(row.node.connector || 'AND') === 'OR' ? 'conn-or' : 'conn-and'"
          >
            <el-option label="AND" value="AND" />
            <el-option label="OR" value="OR" />
          </el-select>
          <span v-else class="conn placeholder" />
          <el-select
            :model-value="row.node.field"
            @update:model-value="(v) => setCondField(row.group, row.node.id, v as string)"
            size="small"
            class="field-sel"
            placeholder="字段"
          >
            <el-option v-for="o in fieldOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <el-select
            :model-value="row.node.op"
            @update:model-value="(v) => setCondOp(row.group, row.node.id, v as string)"
            size="small"
            class="op-sel"
          >
            <el-option v-for="o in opsFor(row.node.field)" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <el-input
            :model-value="row.node.value"
            @update:model-value="(v) => setCondVal(row.group, row.node.id, v)"
            size="small"
            class="val-input"
            :placeholder="row.node.op === 'BETWEEN' ? '如 2026-01-01 ~ 2026-06-30' : row.node.op === 'IN' ? '多个值逗号分隔' : '值'"
          />
          <el-icon class="row-del" @click="removeNode(row.node.id)"><Delete /></el-icon>
        </div>
      </template>
    </div>

    <div class="preview-label">逻辑预览（随上方配置实时变化）</div>
    <pre class="preview-box">{{ preview }}</pre>
  </div>
</template>

<style scoped>
.cond-tree .toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
  flex-wrap: wrap;
}
.toolbar .lbl {
  color: #64748b;
  font-size: 13px;
}
.toolbar .spacer {
  flex: 1;
}
.empty {
  padding: 14px;
  text-align: center;
  color: #94a3b8;
  font-size: 13px;
  background: #f8fafc;
  border-radius: 6px;
}
.tree-row {
  margin-bottom: 4px;
}
.group-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border-radius: 6px;
  background: #f1f5f9;
  border-left: 3px solid var(--primary, #2563eb);
  font-size: 12px;
  color: #64748b;
}
.group-head.logic-or {
  border-left-color: var(--warning, #f59e0b);
}
.group-logic {
  font-weight: 700;
  font-size: 13px;
  padding: 2px 8px;
  border-radius: 4px;
  background: #fff;
  border: 1px solid currentColor;
  color: var(--primary, #2563eb);
}
.group-head.logic-or .group-logic {
  color: var(--warning, #f59e0b);
}
.group-tag {
  margin-right: auto;
}
.del-btn {
  color: var(--danger, #ef4444) !important;
}
.cond-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}
.conn {
  width: 80px;
}
.conn-and :deep(.el-select__wrapper) {
  box-shadow: 0 0 0 1px var(--primary, #2563eb) inset;
  color: var(--primary, #2563eb);
}
.conn-or :deep(.el-select__wrapper) {
  box-shadow: 0 0 0 1px var(--warning, #f59e0b) inset;
  color: var(--warning, #f59e0b);
}
.conn.placeholder {
  width: 80px;
  display: inline-block;
}
.field-sel {
  width: 180px;
}
.op-sel {
  width: 110px;
}
.val-input {
  flex: 1;
}
.row-del {
  color: var(--danger, #ef4444);
  cursor: pointer;
  font-size: 16px;
  padding: 0 4px;
}
.preview-label {
  font-size: 12px;
  color: #64748b;
  margin: 12px 0 6px;
}
.preview-box {
  background: #1e293b;
  color: #a5f3fc;
  padding: 10px 12px;
  border-radius: 6px;
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 12px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-all;
  margin: 0;
  max-height: 160px;
  overflow: auto;
}
</style>
