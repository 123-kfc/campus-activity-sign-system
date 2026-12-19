<template>
  <div class="not-found">
    <el-result icon="warning" title="404" sub-title="页面不存在，可能是地址输错了">
      <template #extra>
        <el-button type="primary" @click="router.replace('/activity')">返回活动列表</el-button>
      </template>
    </el-result>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<style scoped>
.not-found {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
}
</style>
