import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'

import App from './App.vue'
import router from './router'
// 设计基线必须放在 Element Plus 样式之后，才能覆盖它的 CSS 变量
import './styles/theme.css'
import './style.css'

const app = createApp(App)

app.use(createPinia())
app.use(router)
// 全量引入 Element Plus，顺便把组件内置文案（分页、日期选择器）换成中文
app.use(ElementPlus, { locale: zhCn })

app.mount('#app')
