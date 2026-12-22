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
      <el-form-item label="活动封面">
        <div class="cover-editor">
          <el-upload
            class="cover-upload"
            :show-file-list="false"
            accept="image/jpeg,image/png,image/webp"
            :before-upload="beforeCoverUpload"
            :http-request="handleCoverUpload"
          >
            <div v-if="form.coverUrl" class="cover-preview">
              <img :src="form.coverUrl" alt="封面预览" />
              <span class="cover-mask">点击更换</span>
            </div>
            <div v-else v-loading="uploading" class="cover-add">
              <span class="cover-plus">+</span>
              <span>上传封面</span>
            </div>
          </el-upload>
          <div class="cover-side">
            <el-button v-if="form.coverUrl" link type="danger" @click="form.coverUrl = ''">移除封面</el-button>
            <p class="cover-tip">支持 jpg / png / webp，不超过 5MB；不上传则使用默认渐变封面</p>
          </div>
        </div>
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
import { getActivity, publishActivity, updateActivity, uploadCover } from '@/api/activity'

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
const uploading = ref(false)
const formRef = ref()
const signedCount = ref(0)

const emptyForm = () => ({
  id: null,
  title: '',
  coverUrl: '',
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
      coverUrl: data.coverUrl || '',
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

/** 上传前先在本地拦一道，后端 Service 层还会再校验一次 */
function beforeCoverUpload(file) {
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    ElMessage.error('仅支持 jpg、png、webp 格式的图片')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return false
  }
  return true
}

/** 选图即上传，拿到地址存进表单，随活动信息一起提交 */
async function handleCoverUpload({ file, onSuccess, onError }) {
  uploading.value = true
  try {
    const { data } = await uploadCover(file)
    form.coverUrl = data
    ElMessage.success('封面上传成功')
    onSuccess?.(data)
  } catch (e) {
    onError?.(e)
  } finally {
    uploading.value = false
  }
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const payload = {
    title: form.title,
    coverUrl: form.coverUrl || null,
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

.cover-editor {
  display: flex;
  align-items: center;
  gap: 14px;
}

.cover-upload :deep(.el-upload) {
  display: block;
}

.cover-add,
.cover-preview {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 160px;
  height: 90px;
  border: 1px dashed #d0d5dd;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s;
}

.cover-add:hover,
.cover-preview:hover {
  border-color: var(--el-color-primary);
}

.cover-add {
  flex-direction: column;
  gap: 4px;
  font-size: 12px;
  color: #909399;
  background-color: #fafbfc;
}

.cover-plus {
  font-size: 26px;
  line-height: 1;
  font-weight: 300;
}

.cover-preview {
  position: relative;
  overflow: hidden;
  border-style: solid;
}

.cover-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #fff;
  background-color: rgba(0, 0, 0, 0.45);
  opacity: 0;
  transition: opacity 0.2s;
}

.cover-preview:hover .cover-mask {
  opacity: 1;
}

.cover-side {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
}

.cover-tip {
  margin: 0;
  font-size: 12px;
  line-height: 1.6;
  color: #909399;
}
</style>
