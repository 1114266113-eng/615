<script lang="ts" setup>
import { onMounted, onBeforeUnmount, computed } from "vue";
import {
  stats,
  unLoad,
  barChartRef,
  pieChartRef,
  tableData,
  compareData,
  handleResize,
  handleViewDetail,
  loadHomePageData,
  currentSlide,
  visibleCards,
  slideLeft,
  slideRight,
} from "./index";


const cardThemes = [
  { color: '#3B82F6', bg: 'rgba(59,130,246,0.08)', iconBg: 'rgba(59,130,246,0.12)' },
  { color: '#14B8A6', bg: 'rgba(20,184,166,0.08)', iconBg: 'rgba(20,184,166,0.12)' },
  { color: '#6366F1', bg: 'rgba(99,102,241,0.08)', iconBg: 'rgba(99,102,241,0.12)' },
  { color: '#F59E0B', bg: 'rgba(245,158,11,0.08)', iconBg: 'rgba(245,158,11,0.12)' },
];

const canSlideLeft = computed(() => currentSlide.value > 0);
const canSlideRight = computed(
  () => currentSlide.value + 3 < tableData.value.length,
);

/** 卡片间距（占视口宽度的百分比） */
const CARD_GAP = 1;
/** 每次轮播移动的百分比 = 卡片宽度 + 间距（相对轨道宽度 = 视口宽度） */
const slideStep = (100 - CARD_GAP * 2) / 3 + CARD_GAP;

onMounted(() => {
  loadHomePageData();
  window.addEventListener("resize", handleResize);
});

onBeforeUnmount(() => {
  unLoad();
});
</script>

<template>
  <div class="homepage-container">
    <div class="flex justify-between relative top-[2%] pl-[20px] pr-[20px]">
      <!-- 顶部标题 -->
      <div class="page-title">
        <span>业务系统数据来源概览</span>
      </div>

      <!-- 顶部 4 个统计卡 -->
      <div class="top-section">
        <div class="stat-cards">
          <div
            v-for="(item, idx) in stats"
            :key="idx"
            class="stat-card"
            :style="{
              borderLeft: `4px solid ${cardThemes[idx].color}`,
            }"
          >
            <div
              class="stat-card__icon-wrap"
              :style="{ background: cardThemes[idx].iconBg }"
            >
              <!-- 构件资产总览 -->
              <svg v-if="idx === 0" width="20" height="20" viewBox="0 0 24 24" fill="none" :stroke="cardThemes[idx].color" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M3 7v10a2 2 0 002 2h14a2 2 0 002-2V9a2 2 0 00-2-2h-6l-2-2H5a2 2 0 00-2 2z"/>
              </svg>
              <!-- 标准规范文档 -->
              <svg v-else-if="idx === 1" width="20" height="20" viewBox="0 0 24 24" fill="none" :stroke="cardThemes[idx].color" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
                <polyline points="14 2 14 8 20 8"/>
                <line x1="16" y1="13" x2="8" y2="13"/>
                <line x1="16" y1="17" x2="8" y2="17"/>
                <polyline points="10 9 9 9 8 9"/>
              </svg>
              <!-- 项目台账总数 -->
              <svg v-else-if="idx === 2" width="20" height="20" viewBox="0 0 24 24" fill="none" :stroke="cardThemes[idx].color" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M22 19a2 2 0 01-2 2H4a2 2 0 01-2-2V5a2 2 0 012-2h5l2 3h9a2 2 0 012 2z"/>
              </svg>
              <!-- 需求与设计文档 -->
              <svg v-else width="20" height="20" viewBox="0 0 24 24" fill="none" :stroke="cardThemes[idx].color" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
                <polyline points="14 2 14 8 20 8"/>
              </svg>
            </div>
            <div class="stat-card__info">
              <div class="stat-card__value">
                <span class="stat-card__num">{{ item.value }}</span>
                <span class="stat-card__unit" v-if="item.unit">{{ item.unit }}</span>
              </div>
              <div class="stat-card__label">{{ item.label }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>
    <div class="w-full flex-1 content-box">
      <!-- 中间 3 个卡片轮播 -->
      <div class="middle-section">
        <div class="carousel-wrapper">
          <button
            class="carousel-btn carousel-btn--left"
            :class="{ disabled: !canSlideLeft }"
            :disabled="!canSlideLeft"
            @click="slideLeft"
          >
            <svg
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
            >
              <polyline points="15 18 9 12 15 6" />
            </svg>
          </button>

          <div class="carousel-viewport">
            <div
              class="carousel-track"
              :style="{
                transform: `translateX(-${currentSlide * slideStep}%)`,
              }"
            >
              <div
                v-for="(row, idx) in tableData"
                :key="idx"
                class="data-card"
              >
                <!-- 顶部彩色条纹 -->
                <div
                  class="data-card__accent"
                  :style="{ background: cardThemes[idx % cardThemes.length].color }"
                ></div>

                <!-- 卡片内容 -->
                <div class="data-card__body">
                  <!-- 头部：系统名称 + 图标 -->
                  <div class="data-card__header">
                    <div class="data-card__system">
                      <div class="data-card__dot" :style="{ background: cardThemes[idx % cardThemes.length].color }"></div>
                      <span class="data-card__name">{{ row.businessSystemName }}</span>
                    </div>
                    <div class="data-card__icon-wrap" :style="{ background: cardThemes[idx % cardThemes.length].iconBg }">
                      <svg width="20" height="20" viewBox="0 0 24 24" fill="none" :stroke="cardThemes[idx % cardThemes.length].color" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                        <ellipse cx="12" cy="5" rx="9" ry="3"/>
                        <path d="M21 12c0 1.66-4 3-9 3s-9-1.34-9-3"/>
                        <path d="M3 5v14c0 1.66 4 3 9 3s9-1.34 9-3V5"/>
                      </svg>
                    </div>
                  </div>

                  <!-- 主数值 -->
                  <div class="data-card__main-value">
                    <span class="data-card__num">{{ row.dataCount }}</span>
                    <span class="data-card__num-label">条数据</span>
                  </div>

                  <!-- 分割线 -->
                  <div class="data-card__divider"></div>

                  <!-- 详情行 -->
                  <div class="data-card__details">
                    <div class="data-card__detail-row">
                      <div class="data-card__detail-icon">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                          <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
                          <polyline points="14 2 14 8 20 8"/>
                        </svg>
                      </div>
                      <span class="data-card__detail-label">文件数量</span>
                      <span class="data-card__detail-value">{{ row.fileCount }} 个</span>
                    </div>
                    <div class="data-card__detail-row">
                      <div class="data-card__detail-icon">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                          <path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4"/>
                          <polyline points="7 10 12 15 17 10"/>
                          <line x1="12" y1="15" x2="12" y2="3"/>
                        </svg>
                      </div>
                      <span class="data-card__detail-label">文件大小</span>
                      <span class="data-card__detail-value">{{ row.fileSize }} GB</span>
                    </div>
                    <div class="data-card__detail-row">
                      <div class="data-card__detail-icon">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                          <circle cx="12" cy="12" r="10"/>
                          <polyline points="12 6 12 12 16 14"/>
                        </svg>
                      </div>
                      <span class="data-card__detail-label">最近采集</span>
                      <span class="data-card__detail-value">{{ row.lastCollectTime }}</span>
                    </div>
                  </div>

                  <!-- 底部 -->
                  <div class="data-card__footer">
                    <!-- <span class="data-card__operator">
                      <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                        <path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2"/>
                        <circle cx="12" cy="7" r="4"/>
                      </svg>
                      {{ row.operator }}
                    </span> -->
                    <button class="detail-btn" @click="handleViewDetail(row)">
                      查看详情
                      <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                        <polyline points="9 18 15 12 9 6"/>
                      </svg>
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <button
            class="carousel-btn carousel-btn--right"
            :class="{ disabled: !canSlideRight }"
            :disabled="!canSlideRight"
            @click="slideRight"
          >
            <svg
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
            >
              <polyline points="9 18 15 12 9 6" />
            </svg>
          </button>
        </div>
      </div>

      <!-- 底部图表区 -->
      <div class="bottom-section">
        <div class="charts-row">
          <!-- 柱状图卡片 -->
          <div class="chart-card">
            <div class="chart-card__header">
              <div class="chart-card__title">
                <div class="chart-card__dot" style="background: #3B82F6"></div>
                <span>业务系统数据来源对比</span>
              </div>
            </div>
            <div class="chart-card__body">
              <div ref="barChartRef" class="chart-container"></div>
            </div>
          </div>
          <!-- 圆环图卡片 -->
          <div class="chart-card chart-card--pie">
            <div class="chart-card__header">
              <div class="chart-card__title">
                <div class="chart-card__dot" style="background: #14B8A6"></div>
                <span>数据来源分布</span>
              </div>
            </div>
            <div class="chart-card__body">
              <div ref="pieChartRef" class="chart-container"></div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.homepage-container {
  position: relative;
  width: 100%;
  height: calc(100vh - 119px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  color: var(--screen-text-primary);
  font-family: "Microsoft YaHei", sans-serif;
  background-color: var(--screen-bg);
}
.content-box {
  background-size: 100% 117%;
  background-position: center;
  background-repeat: no-repeat;
  background-image: var(--screen-content-bg); /* 浅色渐变兜底 */
  padding: 0px 20px;
  box-sizing: border-box;
  border-radius: 8px;
  color: #00d4ff;
  display: flex;
  flex-direction: column;
}
/* ===== 页面标题 ===== */
.page-title {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 1;
  min-width: 0;
  margin-right: 24px;
  .title-icon {
    width: 28px;
    height: 28px;
    flex-shrink: 0;
  }
  span {
    font-size: 30px;
    font-weight: 700;
    color: var(--screen-text-primary);
    letter-spacing: 2px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}
/* ===== 顶部统计卡区域 ===== */
.top-section {
  background-size: 100% 100%;
  background-repeat: no-repeat;
  flex-shrink: 0;
  flex: 1;
  min-width: 0;
  padding-right: 2%;
}
.stat-cards {
  display: flex;
  gap: 16px;
  width: 100%;
}
.stat-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 14px;
  border-radius: 12px;
  background: var(--screen-card-bg);
  border: 1px solid var(--screen-card-border);
  border-left: none;
  backdrop-filter: blur(4px);
  min-height: 80px;
  flex: 1;
  min-width: 0;
  transition: box-shadow 0.3s;
  &:hover {
    box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  }
  &__icon-wrap {
    width: 44px;
    height: 44px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }
  &__info {
    display: flex;
    flex-direction: column;
    gap: 4px;
    min-width: 0;
  }
  &__value {
    display: flex;
    align-items: baseline;
    gap: 4px;
    white-space: nowrap;
  }
  &__num {
    font-size: 28px;
    font-weight: 700;
    color: var(--screen-text-primary);
    line-height: 1.2;
  }
  &__unit {
    font-size: 13px;
    color: var(--screen-text-secondary);
  }
  &__label {
    font-size: 12px;
    color: var(--screen-text-secondary);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}
/* ===== 中间卡片轮播区域 ===== */
.middle-section {
  background-size: 100% 100%;
  background-repeat: no-repeat;
  padding: 0.99% 1.9% 0.99% 1.1%;
  flex: 1;
  min-height: 0;
}
.carousel-wrapper {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 100%;
  position: relative;
  .carousel-btn {
    position: absolute;
    top: 50%;
    transform: translateY(-50%);
    z-index: 10;
    width: 40px;
    height: 40px;
    border-radius: 50%;
    border: 1px solid var(--screen-carousel-btn-border);
    background: var(--screen-carousel-btn-bg);
    color: var(--screen-accent);
    cursor: pointer;
    display: flex;
    align-items: center;
    justify-content: center;
    opacity: 0;
    transition: opacity 0.3s;
    svg { width: 20px; height: 20px; }
    &:hover:not(.disabled) {
      background: var(--screen-accent-light);
      border-color: var(--screen-accent);
    }
    &.disabled {
      opacity: 0.3;
      cursor: not-allowed;
    }
    &--left { left: -20px; }
    &--right { right: -20px; }
  }
  &:hover .carousel-btn { opacity: 1; }
}
.carousel-viewport {
  flex: 1;
  overflow: hidden;
  height: 100%;
  margin-top: 2%;
}
.carousel-track {
  display: flex;
  align-items: center;
  transition: transform 0.5s ease;
  height: 100%;
  width: 100%;
  gap: 1%;
}
.data-card {
  width: calc((100% - 2%) / 3);
  flex: 0 0 calc((100% - 2%) / 3);
  height: 92%;
  display: flex;
  flex-direction: column;
  border-radius: 12px;
  background: var(--screen-card-bg);
  border: 1px solid var(--screen-card-border);
  border-top: 0;
  overflow: hidden;
  transition: transform 0.3s, box-shadow 0.3s;
  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
  }
  &__accent {
    height: 3px;
    width: 100%;
    flex-shrink: 0;
  }
  &__body {
    flex: 1;
    display: flex;
    flex-direction: column;
    padding: 16px 20px;
    min-height: 0;
  }
  &__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;
  }
  &__system {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }
  &__dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    flex-shrink: 0;
  }
  &__name {
    font-size: 15px;
    font-weight: 600;
    color: var(--screen-text-primary);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  &__icon-wrap {
    width: 36px;
    height: 36px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }
  &__main-value {
    display: flex;
    align-items: baseline;
    gap: 6px;
    margin-bottom: 14px;
  }
  &__num {
    font-size: 32px;
    font-weight: 700;
    color: var(--screen-text-primary);
    line-height: 1.2;
  }
  &__num-label {
    font-size: 13px;
    color: var(--screen-text-secondary);
  }
  &__divider {
    height: 1px;
    background: var(--screen-card-border);
    margin-bottom: 14px;
    flex-shrink: 0;
  }
  &__details {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 10px;
    min-height: 0;
  }
  &__detail-row {
    display: flex;
    align-items: center;
    gap: 8px;
  }
  &__detail-icon {
    width: 24px;
    height: 24px;
    border-radius: 6px;
    background: rgba(0, 212, 255, 0.14);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    color: var(--screen-text-secondary);
  }
  &__detail-label {
    font-size: 13px;
    color: var(--screen-text-secondary);
    flex-shrink: 0;
  }
  &__detail-value {
    font-size: 13px;
    font-weight: 500;
    color: var(--screen-text-primary);
    margin-left: auto;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  &__footer {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    margin-top: 14px;
    padding-top: 12px;
    border-top: 1px solid var(--screen-card-border);
    flex-shrink: 0;
  }
  &__operator {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: var(--screen-text-secondary);
  }
}
.detail-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 5px 14px;
  border: 1px solid var(--screen-accent);
  border-radius: 6px;
  background: transparent;
  color: var(--screen-accent);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s;
  &:hover {
    background: var(--screen-accent);
    color: #fff;
  }
}
/* ===== 底部图表区域 ===== */
.bottom-section {
  flex-shrink: 0;
  height: 40%;
  display: flex;
  align-items: center;
  padding: 0 20px;
}
.charts-row {
  display: flex;
  gap: 16px;
  height: 100%;
  width: 100%;
}
/* ===== 图表卡片 ===== */
.chart-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  border-radius: 12px;
  background: var(--screen-card-bg);
  border: 1px solid var(--screen-card-border);
  overflow: hidden;
  transition: box-shadow 0.3s;
  &:hover {
    box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  }
  &--pie {
    width: 38%;
    flex: none;
  }
  &__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 14px 20px 0;
    flex-shrink: 0;
  }
  &__title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 14px;
    font-weight: 600;
    color: var(--screen-text-primary);
  }
  &__dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    flex-shrink: 0;
  }
  &__body {
    flex: 1;
    min-height: 0;
    padding: 8px 12px 12px;
  }
}
.chart-container {
  width: 100%;
  height: 100%;
}
</style>

