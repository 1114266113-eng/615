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

const bgImg = new URL("@/assets/images/homePage/bg.png", import.meta.url).href;
const systemImg = new URL(
  "@/assets/images/homePage/system.png",
  import.meta.url,
).href;
const box2Img = new URL(
  "@/assets/images/homePage/border_2.png",
  import.meta.url,
).href;

const iconImgs = [
  new URL("@/assets/images/homePage/origin_system.png", import.meta.url).href,
  null,
  new URL("@/assets/images/homePage/file_size.png", import.meta.url).href,
  new URL("@/assets/images/homePage/file_count.png", import.meta.url).href,
];

const canSlideLeft = computed(() => currentSlide.value > 0);
const canSlideRight = computed(
  () => currentSlide.value + 3 < tableData.value.length,
);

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
            :class="`stat-card${idx}`"
          >
            <div class="stat-card__content">
              <div class="stat-card__label">{{ item.label }}</div>
              <div class="stat-card__value">
                <span class="stat-card__num">{{ item.value }}</span>
                <span class="stat-card__unit" v-if="item.unit">{{
                  item.unit
                }}</span>
              </div>
            </div>
            <img
              :src="`${iconImgs[idx]}`"
              class="stat-card__icon"
              alt=""
              v-if="idx !== 1"
            />
          </div>
        </div>
      </div>
      </div>
    <div class="w-full flex-1 content-box" :style="{ backgroundImage: `url(${bgImg})` }">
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
                transform: `translateX(-${currentSlide * (100 / 3)}%)`,
              }"
            >
              <div
                v-for="(row, idx) in tableData"
                :key="idx"
                class="data-card"
                :style="{
                  backgroundImage: `url(${box2Img})`,
                  backgroundSize: '105% 95%',
                  backgroundPosition: 'center top',
                  backgroundRepeat: 'no-repeat',
                }"
              >
                <div class="data-card__header">
                  <div class="data-card__system">
                    <span class="data-card__code">{{
                      row.businessSystemName
                    }}</span>
                    <div class="data-card__main-value">
                      {{ row.dataCount }}
                    </div>
                  </div>
                  <img :src="systemImg" class="data-card__icon" alt="" />
                </div>

                <div
                  class="flex justify-between border-t-[2px] border-[var(--screen-divider)] pt-[3%] mt-[3%]"
                >
                  <div class="data-card__details">
                    <div class="data-card__detail-row">
                      <span>数据条数：{{ row.fileCount }}个</span>
                    </div>
                    <div class="data-card__detail-row">
                      <span>文件数量：{{ row.fileCount }}个<span class="ml-[20px]">{{ row.fileSize }}</span></span>
                    </div>
                    <div class="data-card__detail-row">
                      <span>最近采集时间：{{ row.lastCollectTime }}</span>
                    </div>
                  </div>
                  <div class="flex flex-col justify-around">
                    <span>{{ row.operator }}</span>
                  </div>
                </div>

                <div class="data-card__footer">
                  <button class="detail-btn" @click="handleViewDetail(row)">
                    查看详情
                  </button>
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
          <div class="bar-chart-area">
            <div ref="barChartRef" class="chart-container"></div>
          </div>
          <div class="pie-chart-area">
            <div ref="pieChartRef" class="chart-container"></div>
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
  flex-shrink: 0;
  width: calc(30% - 40px);
  .title-icon {
    width: 28px;
    height: 28px;
  }
  span {
    font-size: 30px;
    font-weight: 700;
    color: var(--screen-text-primary);
    letter-spacing: 2px;
  }
}
/* ===== 顶部统计卡区域 ===== */
.top-section {
  background-size: 100% 100%;
  background-repeat: no-repeat;
  flex-shrink: 0;
  flex: 1;
  padding-right: 5%;
}
.stat-cards {
  display: flex;
  gap: 16px;
  width: 100%;
}
.stat-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 18px;
  border: 2px solid var(--screen-card-border);
  border-radius: 10px;
  background: var(--screen-card-bg);
  backdrop-filter: blur(4px);
  min-height: 72px;
  box-shadow: inset 0 0 10px var(--screen-card-glow);
  &0 { flex: 3; }
  &1 { flex: 2; }
  &2 { flex: 2; }
  &3 { flex: 3; }
  &__content { flex: 1; }
  &__label {
    font-size: 13px;
    color: var(--screen-text-secondary);
    margin-bottom: 6px;
    white-space: nowrap;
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
    background: var(--screen-num-gradient);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    white-space: nowrap;
  }
  &__unit {
    font-size: 14px;
    color: var(--screen-text-secondary);
  }
  &__icon {
    width: 50px;
    height: 50px;
    margin-left: 12px;
    flex-shrink: 0;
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
  margin-top: 5%;
}
.carousel-track {
  display: flex;
  align-items: center;
  justify-content: space-between;
  transition: transform 0.5s ease;
  height: 100%;
}
.data-card {
  width: 30%;
  padding: 2% 30px;
  box-sizing: border-box;
  height: 90%;
  display: flex;
  flex-direction: column;
  // background: var(--screen-card-bg);
  // border: 1px solid var(--screen-card-border);
  border-radius: 10px;
  &__inner {
    border: 1px solid var(--screen-card-border);
    border-radius: 8px;
    background: var(--screen-accent-light);
    backdrop-filter: blur(4px);
    padding: 16px 18px;
    height: 100%;
    display: flex;
    flex-direction: column;
  }
  &__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }
  &__system {
    display: flex;
    flex-direction: column;
    gap: 2px;
  }
  &__code {
    font-size: 16px;
    font-weight: 700;
    color: var(--screen-text-primary);
  }
  &__name {
    font-size: 13px;
    color: var(--screen-text-secondary);
  }
  &__icon {
    width: 100px;
    height: 100px;
    flex-shrink: 0;
  }
  &__main-value {
    font-size: 28px;
    font-weight: 700;
    background: var(--screen-num-gradient);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
    line-height: 1.2;
  }
  &__details {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }
  &__detail-row {
    display: flex;
    justify-content: space-between;
    font-size: 12px;
    color: var(--screen-text-primary);
  }
  &__footer {
    margin-top: 7%;
    // padding-bottom: 4%;
    text-align: right;
  }
}
.detail-btn {
  padding: 6px 20px;
  border: 1px solid var(--screen-accent);
  border-radius: 4px;
  // background: var(--screen-btn-bg);
  color: var(--screen-accent);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.3s;
  &:hover {
    background: var(--screen-btn-hover);
  }
}
/* ===== 底部图表区域 ===== */
.bottom-section {
  background-size: 100% 100%;
  background-repeat: no-repeat;
  padding: 0 20px;
  padding-top: 0;
  flex-shrink: 0;
  height: 40%;
  display: flex;
  align-items: center;
  // margin-top: 2.5%;
}
.charts-row {
  display: flex;
  gap: 16px;
  height: 80%;
  width: 100%;
}
.bar-chart-area { flex: 1; height: 100%; }
.pie-chart-area { width: 35%; height: 100%; }
.chart-container {
  width: 100%;
  height: 100%;
}
</style>

