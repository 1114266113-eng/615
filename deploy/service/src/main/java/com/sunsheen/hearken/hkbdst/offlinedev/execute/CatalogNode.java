package com.sunsheen.hearken.hkbdst.offlinedev.execute;

import java.util.Map;

import com.sunsheen.hearken.hkbdst.offlinedev.DevValues;

/**
 * 执行器视角的目录节点：{@code bdst_dev_catalog} 一行的只读视图（节点ID / 名称 / 画布坐标 / 别名）。
 *
 * <p>执行前一次性装图（{@code selectFlowNodesWithTask}）后就不再回查目录表，运行期间用户在画布上
 * 改名 / 删除都不影响本轮执行（设计 §5.8 B6）；节点名同时冗余进 {@code bdst_dev_node_run}，
 * 节点被删后历史仍可读。
 */
public final class CatalogNode {

    private final String catalogId;
    private final String nodeName;
    private final Integer nodeOrder;
    private final Integer posX;
    private final Integer posY;
    private final String nodeAlias;

    public CatalogNode(String catalogId, String nodeName, Integer nodeOrder, Integer posX, Integer posY) {
        this(catalogId, nodeName, nodeOrder, posX, posY, null);
    }

    public CatalogNode(String catalogId, String nodeName, Integer nodeOrder, Integer posX, Integer posY, String nodeAlias) {
        this.catalogId = catalogId;
        this.nodeName = nodeName;
        this.nodeOrder = nodeOrder;
        this.posX = posX;
        this.posY = posY;
        this.nodeAlias = nodeAlias;
    }

    /** 由装图查询的一行构造 */
    public static CatalogNode of(Map<String, Object> row) {
        return new CatalogNode(
                DevValues.str(row.get("catalog_id")),
                DevValues.str(row.get("node_name")),
                DevValues.intOrNull(row.get("node_order")),
                DevValues.intOrNull(row.get("pos_x")),
                DevValues.intOrNull(row.get("pos_y")),
                DevValues.str(row.get("node_alias")));
    }

    public String getCatalogId() {
        return catalogId;
    }

    public String getNodeName() {
        return nodeName;
    }

    public Integer getNodeOrder() {
        return nodeOrder;
    }

    public Integer getPosX() {
        return posX;
    }

    public Integer getPosY() {
        return posY;
    }

    public String getNodeAlias() {
        return nodeAlias;
    }
}
