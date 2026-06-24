/**
 * 位置监听工具类
 * 监听位置坐标变化，停止移动后触发回调
 */
class PositionMonitor {
  /**
   * 构造函数
   * @param {Object} position - 初始位置坐标对象 {x, y, z}
   * @param {Object} [options] - 配置项
   * @param {number} [options.moveThreshold=0.001] - 位置变化阈值（忽略浮点误差）
   * @param {number} [options.idleThreshold=30] - 判定停止的连续静止帧数（60帧/秒下，30帧=0.5秒）
   * @param {Function} [options.onStop] - 停止后的回调函数
   */
  constructor(position, options = {}) {
    // 校验位置坐标
    if (!(position instanceof Object) || typeof position.x !== 'number' || typeof position.y !== 'number' || typeof position.z !== 'number') {
      throw new Error('position must be an object with x, y, z number properties');
    }

    // 核心配置（默认值 + 用户配置）
    this.config = {
      moveThreshold: 0.001,
      idleThreshold: 30,
      onStop: null, // 移除默认回调，使用用户提供的回调
      ...options
    };
    this.node = position
    // 状态变量
    this.lastPosition = { x: position.x, y: position.y, z: position.z }; // 上一帧位置
    this.idleFrames = 0; // 连续静止帧数
    this.isStopped = true; // 是否已停止
  }

  /**
   * 重置监听状态（如开始移动时调用）
   * @param {Object} position - 新的初始位置坐标 {x, y, z}
   */
  reset(position) {
    // 更新位置
    this.lastPosition = { x: position.x, y: position.y, z: position.z };
    this.idleFrames = 0;
    this.isStopped = false;
  }

  /**
   * 帧更新检测（需在requestAnimationFrame中调用）
   * @param {Object} currentPosition - 当前位置坐标 {x, y, z}
   */
  update(currentPosition ) {
    if(!currentPosition) 
      currentPosition = this.node
    if (!currentPosition|| typeof currentPosition.x !== 'number' || typeof currentPosition.y !== 'number' || typeof currentPosition.z !== 'number') {
      console.warn('Invalid position provided to update method');
      return;
    }

    // 计算位置变化距离
    const distance = this._calculateDistance(this.lastPosition, currentPosition);

    if (distance < this.config.moveThreshold) {
      // 位置无明显变化，累计静止帧
      this.idleFrames++;
      if (this.idleFrames >= this.config.idleThreshold && !this.isStopped) {
        this.isStopped = true;
        // 只在有回调函数时触发
        if (typeof this.config.onStop === 'function') {
          this.config.onStop(currentPosition);
        }
      }
    } else {
      // 位置变化，重置静止帧
      this.idleFrames = 0;
      this.isStopped = false;
    }

    // 更新上一帧位置
    this.lastPosition = { x: currentPosition.x, y: currentPosition.y, z: currentPosition.z };
  }

  /**
   * 销毁监听（避免内存泄漏）
   */
  destroy() {
    // 重置引用
    this.lastPosition = null;
    this.config = null;
  }

  /**
   * 计算两点之间的欧几里得距离
   * @param {Object} pos1 - 第一个位置 {x, y, z}
   * @param {Object} pos2 - 第二个位置 {x, y, z}
   * @returns {number} 距离值
   */
  _calculateDistance(pos1, pos2) {
    const dx = pos1.x - pos2.x;
    const dy = pos1.y - pos2.y;
    const dz = pos1.z - pos2.z;
    return Math.sqrt(dx * dx + dy * dy + dz * dz);
  }
}

export default PositionMonitor;