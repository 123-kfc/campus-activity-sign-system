<template>
  <div class="auth-page">
    <!-- 左侧品牌区：窄屏隐藏，不占手机端空间 -->
    <aside class="auth-brand">
      <div class="brand-top">
        <span class="brand-mark">活</span>
        <span class="brand-name">活动报名系统</span>
      </div>

      <div class="brand-copy">
        <h1 class="brand-title">{{ brandTitle }}</h1>
        <p class="brand-desc">{{ brandDesc }}</p>
        <ul class="brand-points">
          <li v-for="point in points" :key="point">{{ point }}</li>
        </ul>

        <!-- 界面预览浮层：纯装饰，展示系统的卡片形态，不含真实数据 -->
        <div class="brand-preview" aria-hidden="true">
          <div class="preview-card preview-card-main">
            <div class="preview-head">
              <span class="preview-title">校园歌手大赛</span>
              <span class="preview-badge is-open">报名中</span>
            </div>
            <div class="preview-bar"><div class="preview-bar-inner" style="width: 63%"></div></div>
            <p class="preview-meta">已报名 63 / 100</p>
          </div>
          <div class="preview-card preview-card-sub">
            <div class="preview-head">
              <span class="preview-title">迎新晚会</span>
              <span class="preview-badge is-soon">即将开始</span>
            </div>
          </div>
        </div>
      </div>

      <div class="brand-bottom">
        <!-- 统计条：接公开接口取真实上架活动数，接口失败时整条隐藏 -->
        <p v-if="activeCount !== null" class="brand-stats">
          当前 {{ activeCount }} 场活动报名中
        </p>
        <p class="brand-foot">校园活动发布与在线报名平台</p>
      </div>
    </aside>

    <!-- 右侧表单区：浅灰底 + 白卡片 -->
    <main class="auth-main">
      <div class="auth-card">
        <!-- 窄屏隐藏品牌区后，这里是唯一的品牌元素 -->
        <div class="card-brand">
          <span class="card-mark">活</span>
          <span class="card-name">活动报名系统</span>
        </div>
        <h2 class="auth-title">{{ title }}</h2>
        <p class="auth-subtitle">{{ subtitle }}</p>
        <slot />
        <div class="auth-footer">
          <slot name="footer" />
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { pageActivity } from '@/api/activity'

defineProps({
  /** 左侧大标题 */
  brandTitle: { type: String, default: '发现校园里的每一场活动' },
  /** 左侧说明 */
  brandDesc: { type: String, default: '发布、报名、名单管理，一个系统完成。' },
  /** 左侧要点，最多三条 */
  points: {
    type: Array,
    default: () => ['活动发布与上下架', '一键报名与名额实时更新', '报名名单随时导出核对']
  },
  /** 右侧表单标题 */
  title: { type: String, required: true },
  /** 右侧表单说明 */
  subtitle: { type: String, default: '' }
})

/**
 * 品牌区统计条：用游客可见的活动分页接口取上架活动总数。
 * 登录 / 注册页本来就是公开页面，调用这个接口没有权限问题；
 * 接口失败或后端未启动时静默隐藏统计条，不影响表单功能。
 */
const activeCount = ref(null)

onMounted(async () => {
  try {
    const { data } = await pageActivity({ pageNum: 1, pageSize: 1, activityStatus: 1 })
    activeCount.value = data.total
  } catch {
    // 拿不到就不显示，绝不展示编造的数字
  }
})
</script>

<style scoped>
.auth-page {
  display: flex;
  min-height: 100vh;
  background-color: #f5f7fa;
}

.auth-brand {
  position: relative;
  display: flex;
  flex: 1 1 52%;
  flex-direction: column;
  justify-content: space-between;
  padding: 56px 64px;
  overflow: hidden;
  color: #fff;
  background: linear-gradient(160deg, #3370ff 0%, #5f8bff 58%, #7aa5ff 100%);
}

/* 两个低透明度圆环装饰，纯 CSS 实现 */
.auth-brand::before {
  position: absolute;
  top: -84px;
  right: -84px;
  width: 220px;
  height: 220px;
  content: '';
  border: 26px solid rgba(255, 255, 255, 0.12);
  border-radius: 50%;
}

.auth-brand::after {
  position: absolute;
  bottom: 30px;
  left: -64px;
  width: 150px;
  height: 150px;
  content: '';
  background-color: rgba(255, 255, 255, 0.08);
  border-radius: 50%;
}

.brand-top {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  font-size: 16px;
  font-weight: 600;
  color: #3370ff;
  background-color: #fff;
  border-radius: 9px;
}

.brand-name {
  font-size: 16px;
  font-weight: 500;
  letter-spacing: 0.5px;
}

.brand-copy {
  position: relative;
  max-width: 430px;
}

.brand-title {
  margin: 0 0 16px;
  font-size: clamp(32px, 2.4vw, 42px);
  font-weight: 600;
  line-height: 1.35;
}

.brand-desc {
  margin: 0 0 30px;
  font-size: 15px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.82);
}

.brand-points {
  margin: 0;
  padding: 0;
  list-style: none;
}

.brand-points li {
  position: relative;
  margin-bottom: 16px;
  padding-left: 26px;
  font-size: 15px;
  color: rgba(255, 255, 255, 0.92);
}

.brand-points li::before {
  position: absolute;
  top: 0;
  left: 0;
  font-weight: 600;
  content: '✓';
  color: rgba(255, 255, 255, 0.75);
}

/* 界面预览浮层：两张半透明卡片错位摆放，缓慢漂浮 */
.brand-preview {
  max-width: 390px;
  margin-top: 36px;
}

.preview-card {
  padding: 14px 16px;
  background-color: rgba(255, 255, 255, 0.94);
  border-radius: 10px;
  box-shadow: 0 8px 24px rgba(23, 58, 128, 0.18);
}

.preview-card-main {
  width: 82%;
  animation: float-y 6s ease-in-out infinite;
}

.preview-card-sub {
  width: 68%;
  margin: -6px 0 0 34px;
  background-color: rgba(255, 255, 255, 0.86);
  animation: float-y 7s ease-in-out 0.9s infinite;
}

.preview-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.preview-title {
  overflow: hidden;
  font-size: 14px;
  font-weight: 500;
  color: #1f2329;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.preview-badge {
  flex: none;
  padding: 2px 9px;
  font-size: 12px;
  border-radius: 4px;
}

.preview-badge.is-open {
  color: #0f6e56;
  background-color: #e8f6f0;
}

.preview-badge.is-soon {
  color: #b26a00;
  background-color: #fff4e0;
}

.preview-bar {
  height: 5px;
  margin-top: 8px;
  overflow: hidden;
  background-color: #eef1f5;
  border-radius: 3px;
}

.preview-bar-inner {
  height: 100%;
  background-color: #3370ff;
  border-radius: 3px;
}

.preview-meta {
  margin: 7px 0 0;
  font-size: 12px;
  color: #86909c;
}

@keyframes float-y {
  0%,
  100% {
    transform: translateY(0);
  }

  50% {
    transform: translateY(-8px);
  }
}

.brand-bottom {
  position: relative;
}

.brand-stats {
  display: inline-block;
  margin: 0 0 12px;
  padding: 8px 14px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.88);
  background-color: rgba(255, 255, 255, 0.16);
  border-radius: 8px;
}

.brand-foot {
  margin: 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
}

.auth-main {
  display: flex;
  flex: 1 1 48%;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
}

.auth-card {
  width: 100%;
  max-width: 460px;
  padding: clamp(36px, 4vw, 56px);
  background-color: #fff;
  border: 1px solid #eef0f3;
  border-radius: 16px;
  box-shadow: 0 10px 40px rgba(31, 35, 41, 0.06);
  animation: card-in 0.4s ease-out both;
}

.card-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 24px;
}

.card-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  font-size: 13px;
  font-weight: 500;
  color: #fff;
  background-color: var(--el-color-primary);
  border-radius: 8px;
}

.card-name {
  font-size: 14px;
  color: #4e5969;
}

.auth-title {
  margin: 0 0 8px;
  font-size: 26px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.auth-subtitle {
  margin: 0 0 30px;
  font-size: 14px;
  color: var(--app-text-tertiary);
}

.auth-footer {
  margin-top: 20px;
  font-size: 14px;
  color: var(--app-text-tertiary);
}

@keyframes card-in {
  from {
    opacity: 0;
    transform: translateY(14px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 窄屏：隐藏品牌区，表单卡片全宽铺满 */
@media (max-width: 860px) {
  .auth-brand {
    display: none;
  }

  .auth-main {
    padding: 32px 16px;
  }

  .auth-card {
    padding: 28px 22px 24px;
    box-shadow: none;
  }
}
</style>
