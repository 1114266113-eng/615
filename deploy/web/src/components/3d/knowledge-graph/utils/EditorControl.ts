import * as d3 from "d3-force-3d";
import GrowingPacker from './growpacker.js'
export const layoutChange = (graph, command, links = [], showByRegion:string | boolean = 'all', regionList) => {
    console.log(graph)

    graph
        // .d3Force("center", d3.forceCenter(0, 0, 0))
        .d3Force(
            "x",
            d3.forceX().x(function (d) {
                // 给定坐标进行节点聚类 group分组
                if (showByRegion) {
                    // 使用极坐标系统，将不同区域分布在一个圆周上
                    const angle = (d.region * Math.PI * 2) / 8; // 8个区域为一个周期
                    const radius = 550; // 圆周半径
                    const x = Math.cos(angle) * radius;
                    const region = regionList.find((r) => r.name === d.regionName);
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
                if (showByRegion) {
                    // 使用极坐标系统，将不同区域分布在一个圆周上
                    const region = regionList.find((r) => r.name === d.regionName);
                    if (region) {
                        region.center.y = 0;
                    }
                    return 0;
                } else {
                    // 不按区域展示，所有节点都分布在中心
                    return 0;
                }
            }),
        ).d3Force(
            "z",
            d3.forceZ().z(function (d) {
                // 给定坐标进行节点聚类 group分组
                if (showByRegion) {
                    const angle = (d.region * Math.PI * 2) / 8; // 8个区域为一个周期
                    const radius = 550; // 圆周半径
                    const z = Math.sin(angle) * radius;
                    const region = regionList.find((r) => r.name === d.regionName);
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

    if (command === "d3-force") {
        graph.numDimensions(2)
        graph.d3Force(
            "link",
            d3
                .forceLink()
                .id((d: { id: string | number }) => d.id)
                .distance(50),
        )

            .d3Force(
                "charge",
                d3
                    .forceManyBody()
                    .strength(-15)
                    // .distanceMin(20)
                    .distanceMax(70),
            ).d3Force('radial', null)
        return
    }
    if (command === "d3-force-3d") {
        graph.numDimensions(3)
        // 3维力导向布局
        const graphData = graph.graphData()
        graph.graphData({ nodes: [], links: [] })
        graph.d3Force(
            "link",
            d3
                .forceLink()
                .id((d: { id: string | number }) => d.id)
                .distance(50),
        )

            .d3Force(
                "charge",
                d3
                    .forceManyBody()
                    .strength(-15)
                    // .distanceMin(20)
                    .distanceMax(70),
            ).d3Force('radial', null)
        graph.graphData(graphData)
    } else if (command === "ball") {
        graph.numDimensions(3)
        const graphData = graph.graphData()
        graph.graphData({ nodes: [], links: [] })
        graph.d3Force('center', null) // 关闭中心力
        graph.d3Force(
            "link",
            d3
                .forceLink()
                .id((d: { id: string | number }) => d.id)
                .distance(50),
        )
            .d3Force('radial', d3.forceRadial(d => {
                 console.log(d3.forceRadial)
                let distance = getDistance(d, links)
                return distance
            }).strength(5))
        graph.graphData(graphData)

    } else if (command === "ring") {
        graph.numDimensions(2)
        const graphData = graph.graphData()
        graph.graphData({ nodes: [], links: [] })
        graph.d3Force('center', null) // 关闭中心力
        graph.d3Force(
            "link",
            d3
                .forceLink()
                .id((d: { id: string | number }) => d.id)
                .distance(50),
        )
            .d3Force('radial', d3.forceRadial(d => {
                let distance = getDistance(d, links)
                return distance
            }).strength(5))
        graph.graphData(graphData)
    } else if (command === "rectangle") {
        const graphData = graph.graphData()
        const nodes = graphData.nodes
        //     // 按类型分组节点
        const nodesByType = nodes.reduce((acc, node) => {
            const type = node.type || 'default'
            if (!acc[type]) {
                acc[type] = []
            }
            acc[type].push(node)
            return acc
        }, {})

        // 获取所有类型
        const types = Object.keys(nodesByType)
        const typeCount = types.length

        const blocks = new Array(typeCount).fill({})
        blocks.forEach((item, index) => {
            let nodes = nodesByType[types[index]]
            if (nodes.length < 4) {
                blocks[index] = {
                    type: types[index],
                    nodes: nodes,
                    w: nodes.length * 20 + 20,
                    cols: nodes.length,
                    rows: 1,
                    h: 20
                }
            } else {
                //节点个数开方，取整数
                const sqrtCount = Math.sqrt(nodes.length)
                let rows = Math.ceil(sqrtCount)
                //行数加减一个随机数
                const randomNum = Math.floor(Math.random() * 3) - 1
                rows = Math.max(rows + randomNum, 1)
                const cols = Math.ceil(nodes.length / rows)
                blocks[index] = {
                    type: types[index],
                    nodes: nodes,
                    cols: cols,
                    rows: rows,
                    w: cols * 20 + 20,
                    h: rows * 20 + 20
                }
            }
        })
        let packer = new GrowingPacker()
        blocks.sort((a, b) => b.h - a.h)
        packer.fit(blocks);
        //把中心移动到0点
        let x = 0
        let y = 0
        blocks.forEach((item, index) => {
            let fit = item.fit
            x = Math.max(x, fit.x + fit.w)
            y = Math.max(y, fit.y + fit.h)
        })
        // 计算中心偏移量
        const centerX = x / 2
        const centerY = y / 2
        let newNodes = []
        blocks.forEach((item, index) => {
            let fit = item.fit
            let nodes = item.nodes
            //初始化nodes内点的位置
            nodes.forEach((node, index) => {
                let x = index % item.cols * 20 + 10
                node.x = fit.x + x - centerX
                node.y = fit.y + Math.floor(index / item.cols) * 20 + 10 - centerY
                node.z = 0
                newNodes.push(node)
            })
        })
        graph.d3Force('link', null)
        graph.d3Force('charge', null)
        graph.d3Force('center', null)
        graph.d3Force('radial', null)
        graph.graphData({ nodes: newNodes, links: graphData.links })
    } else if (command === "brain") {
        graph.numDimensions(3)
        const graphData = graph.graphData()
        const nodes = graphData.nodes

        // 按类型分组节点
        const nodesByType = nodes.reduce((acc, node) => {
            const type = node.type || 'default'
            if (!acc[type]) {
                acc[type] = []
            }
            acc[type].push(node)
            return acc
        }, {})

        // 获取所有类型
        const types = Object.keys(nodesByType)
        const typeCount = types.length

        // 定义大脑轮廓的参数
        const brainWidth = 400
        const brainHeight = 500
        const brainDepth = 200

        // 动态计算区域中心和大小
        const regions = []

        const baseSize = 0.3 // 基础区域大小
        const maxSize = 0.4 // 最大区域大小

        // 为每个类型计算区域位置
        types.forEach((type, index) => {
            const nodeCount = nodesByType[type].length

            // 根据节点数量计算区域大小
            const size = Math.min(maxSize, baseSize + (nodeCount - 1) * 0.05)

            // 计算区域中心位置，确保在z=0平面
            let centerX, centerY

            if (typeCount <= 4) {
                // 四象限布局
                const quadrantAngle = (index % 4) * Math.PI / 2
                const distance = 100 // 距离中心的距离
                centerX = Math.cos(quadrantAngle) * distance
                centerY = Math.sin(quadrantAngle) * distance
            } else if (typeCount <= 6) {
                // 六边形布局
                const hexAngle = (index % 6) * Math.PI / 3
                const distance = 120 // 距离中心的距离
                centerX = Math.cos(hexAngle) * distance
                centerY = Math.sin(hexAngle) * distance
            } else {
                // 环形布局
                const ringAngle = (index / typeCount) * Math.PI * 2
                const distance = 150 // 距离中心的距离
                centerX = Math.cos(ringAngle) * distance
                centerY = Math.sin(ringAngle) * distance
            }

            regions.push({
                type,
                nodes: nodesByType[type],
                center: { x: centerX, y: centerY, z: 0 }, // 确保z=0
                size: size
            })
        })

        // 生成大脑轮廓的点（在z=0平面）
        const brainPoints = []
        const angleSteps = 36

        // 生成大脑轮廓（在z=0平面）
        for (let i = 0; i <= angleSteps; i++) {
            const angle = (i / angleSteps) * Math.PI * 2
            const radiusX = brainWidth / 2 * (0.8 + 0.2 * Math.sin(angle * 3))
            const radiusY = brainHeight / 2 * (0.9 + 0.1 * Math.cos(angle * 2))

            brainPoints.push({
                x: Math.cos(angle) * radiusX,
                y: Math.sin(angle) * radiusY,
                z: 0 // 确保在z=0平面
            })
        }

        // 为每个区域布局节点
        const newNodes = []
        regions.forEach(region => {
            const { type, nodes, center, size } = region
            const nodeCount = nodes.length

            if (nodeCount === 0) return

            // 计算区域大小
            const regionWidth = brainWidth * size
            const regionHeight = brainHeight * size
            const regionDepth = brainDepth * size

            // 生成不规则区域边界
            const boundaryPoints = []
            const boundarySteps = 24

            for (let i = 0; i <= boundarySteps; i++) {
                const angle = (i / boundarySteps) * Math.PI * 2
                const radiusX = regionWidth / 2 * (0.8 + 0.2 * Math.sin(angle * 2 + type.length))
                const radiusY = regionHeight / 2 * (0.9 + 0.1 * Math.cos(angle * 3 + type.length))

                boundaryPoints.push({
                    x: center.x + Math.cos(angle) * radiusX,
                    y: center.y + Math.sin(angle) * radiusY,
                    z: 0 // 确保在z=0平面
                })
            }

            // 为节点分配位置
            nodes.forEach((node, index) => {
                // 使用随机点在区域内生成位置
                const randomAngle = Math.random() * Math.PI * 2
                const randomRadius = Math.random() * 0.8 // 0.8 确保点在区域内部

                // 计算点在区域内的位置，确保z=0
                const radiusX = regionWidth / 2 * randomRadius
                const radiusY = regionHeight / 2 * randomRadius

                node.x = center.x + Math.cos(randomAngle) * radiusX
                node.y = center.y + Math.sin(randomAngle) * radiusY
                node.z = 0 // 确保在z=0平面

                // // 禁用力导向布局，直接设置位置
                // node.fx = node.x
                // node.fy = node.y
                // node.fz = node.z

                newNodes.push(node)
            })
        })

        // 确保整个布局的中心在(0,0,0)
        if (newNodes.length > 0) {
            const xSum = newNodes.reduce((sum, node) => sum + (node.x || 0), 0)
            const ySum = newNodes.reduce((sum, node) => sum + (node.y || 0), 0)
            const zSum = newNodes.reduce((sum, node) => sum + (node.z || 0), 0)

            const centerX = xSum / newNodes.length
            const centerY = ySum / newNodes.length
            const centerZ = zSum / newNodes.length

            // 计算偏移量
            const offsetX = -centerX
            const offsetY = -centerY
            const offsetZ = -centerZ

            // 调整所有节点位置，使整个布局中心在(0,0,0)
            newNodes.forEach(node => {
                node.x += offsetX
                node.y += offsetY
                node.z += offsetZ

                // 更新固定位置
                // node.fx = node.x
                // node.fy = node.y
                // node.fz = node.z
            })
        }

        // 应用新的布局
        graph.graphData({ nodes: newNodes, links: graphData.links })
        // 关闭所有力导向布局
        graph.d3Force('link', null)
        graph.d3Force('charge', null)
        graph.d3Force('center', null)
        graph.d3Force('radial', null)
    }
}

const getDistance = (d: any, links: any[]) => {
    const elementId = d.elementId
    const type = d.type
    const startIindex = links.findIndex((item: any) => item.start === elementId)
    const endIindex = links.findIndex((item: any) => item.end === elementId)
    //生成一个5 到5之间的随机数
    const randomNum = Math.floor(Math.random() * 10) - 5
    if (type == 'scenario') {
        if (startIindex == -1 && endIindex == -1) {
            return 80 + randomNum
        } else {
            return 120 + randomNum
        }
    }
    if (type == 'database') {
        if (endIindex == -1 && startIindex != -1) {
            return 200 + randomNum
        } else if ((endIindex == -1 && startIindex == -1) || (endIindex > -1 && startIindex > -1)) {
            return 220 + randomNum
        } else {
            return 240 + randomNum
        }
    }
    if (endIindex == -1 && startIindex != -1) {
        return 300 + randomNum
    } else if ((endIindex == -1 && startIindex == -1) || (endIindex > -1 && startIindex > -1)) {
        return 320 + randomNum
    } else {
        return 340 + randomNum
    }
}