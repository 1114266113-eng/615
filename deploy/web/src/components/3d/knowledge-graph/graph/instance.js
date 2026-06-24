import * as THREE from 'three';

const meterailList= {}

export const createLodMesh = (node, getColor) => {

    let color = getColor(node) || node.fill
    if(!meterailList[color]){
        meterailList[color] = new THREE.MeshLambertMaterial({
            color: color,
            emissive: color,
            
        });
    }
    const geometryHigh = new THREE.SphereGeometry(3, 32, 16);
    const materialHigh = meterailList[color];
    const meshHigh = new THREE.Mesh(geometryHigh, materialHigh);
    const geometryMedium = new THREE.SphereGeometry(3, 16, 8);
    const materialMedium = meterailList[color];
    const meshMedium = new THREE.Mesh(geometryMedium, materialMedium);
  
    const geometryLow = new THREE.SphereGeometry(3, 4, 2);
    const materialLow = meterailList[color];
    const meshLow = new THREE.Mesh(geometryLow, materialLow);
 
    return {
        high: meshHigh,
        medium: meshMedium,
        low: meshLow,
    }
}

export const pointCloud = (node, getColor) => {
    let outerSize = 4;
    let outerColor = getColor(node) || 0xffffff;
    let geometry = new THREE.BufferGeometry();
    let vArr = []
    for (let i = 0; i < 15000; i++) {
        var x = -1 + Math.random() * 2;
        var y = -1 + Math.random() * 2;
        var z = -1 + Math.random() * 2;
        var d =
            1 / Math.sqrt(Math.pow(x, 2) + Math.pow(y, 2) + Math.pow(z, 2));
        x *= d;
        y *= d;
        z *= d;
        vArr.push(x * outerSize, y * outerSize, z * outerSize);
    }

    geometry.setAttribute('position', new THREE.Float32BufferAttribute(vArr, 3));
    let particlesOuter = new THREE.Points(
        geometry,
        new THREE.PointsMaterial({
            size: 0.2, // 增大粒子大小
            color: outerColor,
            transparent: true,
            depthTest: false, // 确保粒子不被遮挡
            sizeAttenuation: true, // 随距离调整大小
            blending: THREE.AdditiveBlending // 添加发光效果
        })
    );
    return particlesOuter;
}