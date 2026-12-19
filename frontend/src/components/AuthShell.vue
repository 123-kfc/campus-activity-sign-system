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
      </div>

      <p class="brand-foot">校园活动发布与在线报名平台</p>
    </aside>

    <!-- 右侧表单区 -->
    <main class="auth-main">
      <div class="auth-card">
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
</script>

<style scoped>
.auth-page {
  display: flex;
  min-height: 100vh;
  background-color: #fff;
}

.auth-brand {
  display: flex;
  flex: 1 1 52%;
  flex-direction: column;
  justify-content: space-between;
  padding: 48px 56px;
  color: #fff;
  background-color: var(--el-color-primary);
}

.brand-top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  font-size: 15px;
  font-weight: 600;
  color: var(--el-color-primary);
  background-color: #fff;
  border-radius: 9px;
}

.brand-name {
  font-size: 15px;
  font-weight: 500;
  letter-spacing: 0.5px;
}

.brand-copy {
  max-width: 420px;
}

.brand-title {
  margin: 0 0 14px;
  font-size: 32px;
  font-weight: 600;
  line-height: 1.35;
}

.brand-desc {
  margin: 0 0 28px;
  font-size: 14px;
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
  margin-bottom: 14px;
  padding-left: 22px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.92);
}

.brand-points li::before {
  position: absolute;
  top: 6px;
  left: 0;
  width: 8px;
  height: 8px;
  content: '';
  background-color: rgba(255, 255, 255, 0.6);
  border-radius: 50%;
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
  max-width: 360px;
}

.auth-title {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 600;
  color: var(--app-text-primary);
}

.auth-subtitle {
  margin: 0 0 28px;
  font-size: 13px;
  color: var(--app-text-tertiary);
}

.auth-footer {
  margin-top: 18px;
  font-size: 13px;
  color: var(--app-text-tertiary);
}

/* 窄屏：隐藏品牌区，表单居中铺满 */
@media (max-width: 860px) {
  .auth-brand {
    display: none;
  }

  .auth-main {
    padding: 32px 20px;
  }
}
</style>
