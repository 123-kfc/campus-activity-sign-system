<template>
  <el-dialog
    v-model="visible"
    :title="isEdit ? '编辑活动' : '发布活动'"
    width="640px"
    :close-on-click-modal="false"
  >
    <el-form v-loading="loading" ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="活动标题" prop="title">
        <el-input v-model.trim="form.title" maxlength="100" show-word-limit placeholder="例如：校园歌手大赛" />
      </el-form-item>
      <el-form-item label="活动描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="4"
          maxlength="1000"
          show-word-limit
          placeholder="活动详情、地点、注意事项等"
        />
      </el-form-item>
      <el-form-item label="活动名额" prop="totalQuota">
        <el-input-number v-model="form.totalQuota" :min="1" :max="99999" :step="10" />
        <span v-if="isEdit" class="form-tip">
          当前已报名 {{ signedCount }} 人，名额不能小于这个数
        </span>
      </el-form-item>
      <el-form-item label="报名开始" prop="signStartTime">
        <el-date-picker
          v-model="form.signStartTime"
          type="datetime"
          placeholder="选择开始时间"
          value-format="YYYY-MM-DD HH:mm:ss"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="报名截止" prop="signEndTime">
        <el-date-picker
          v-model="form.signEndTime"
          type="datetime"
          placeholder="选择截止时间"
          value-format="YYYY-MM-DD HH:mm:ss"
          style="width: 100%"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" :disabled="loading" @click="submit">
        {{ isEdit ? '保存修改' : '发布活动' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getActivity, publishActivity, updateActivity } from '@/api/activity'

const props = defineProps({
  /** 控制弹窗显示 */
  modelValue: { type: Boolean, default: false },
  /** 传 id 表示编辑，不传表示新增 */
  activityId: { type: Number, default: null },
  /** 编辑时该活动的已报名人数，父组件已知就直接传，省一次请求 */
  signedCountHint: { type: Number, default: null }
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const isEdit = computed(() => !!form.id)
const loading = ref(false)
const submitting = ref(false)
const formRef = ref()
const signedCount = ref(0)

const emptyForm = () => ({
  id: null,
  title: '',
  description: '',
  totalQuota: 50,
  signStartTime: '',
  signEndTime: ''
})

const form = reactive(emptyForm())

function validateQuota(rule, value, callback) {
  if (value === null || value === undefined) {
    callback(new Error('请输入活动名额'))
  } else if (value < 1) {
    callback(new Error('活动名额必须大于 0'))
  } else if (form.id && value < signedCount.value) {
    callback(new Error(`修改后的名额不能小于已报名人数（当前 ${signedCount.value} 人）`))
  } else {
    callback()
  }
}

function validateEndTime(rule, value, callback) {
  if (!value) {
    callback(new Error('请选择报名截止时间'))
  } else if (form.signStartTime && value <= form.signStartTime) {
    callback(new Error('报名结束时间必须晚于开始时间'))
  } else {
    callback()
  }
}

const rules = {
  title: [
    { required: true, message: '请输入活动标题', trigger: 'blur' },
    { max: 100, message: '活动标题不能超过 100 个字符', trigger: 'blur' }
  ],
  totalQuota: [{ validator: validateQuota, trigger: 'blur' }],
  signStartTime: [{ required: true, message: '请选择报名开始时间', trigger: 'change' }],
  signEndTime: [{ validator: validateEndTime, trigger: 'change' }]
}

/**
 * 编辑必须重新拉一次详情：列表 VO 里没有 description，而修改接口是全字段覆盖，
 * 直接拿列表数据填表单会把描述清空。
 */
async function init() {
  formRef.value?.clearValidate()
  if (!props.activityId) {
    Object.assign(form, emptyForm())
    signedCount.value = 0
    return
  }

  loading.value = true
  try {
    const { data } = await getActivity(props.activityId)
    Object.assign(form, {
      id: data.id,
      title: data.title,
      description: data.description || '',
      totalQuota: data.totalQuota,
      signStartTime: data.signStartTime,
      signEndTime: data.signEndTime
    })
    signedCount.value = props.signedCountHint ?? data.signedCount ?? 0
  } catch {
    // 拿不到详情就关掉弹窗，提示由拦截器处理
    visible.value = false
  } finally {
    loading.value = false
  }
}

watch(
  () => props.modelValue,
  (val) => {
    if (val) init()
  }
)

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const payload = {
    title: form.title,
    description: form.description,
    totalQuota: form.totalQuota,
    signStartTime: form.signStartTime,
    signEndTime: form.signEndTime
  }

  submitting.value = true
  try {
    if (form.id) {
      await updateActivity({ ...payload, id: form.id })
      ElMessage.success('修改成功')
    } else {
      await publishActivity(payload)
      // 新活动是草稿，别人看不到，提醒下一步要上架
      ElMessage.success('发布成功，活动当前是草稿，上架后才会出现在活动列表里')
    }
    visible.value = false
    emit('success')
  } catch {
    // 失败提示由拦截器统一处理
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.form-tip {
  margin-left: 12px;
  font-size: 12px;
  color: #909399;
}
</style>
