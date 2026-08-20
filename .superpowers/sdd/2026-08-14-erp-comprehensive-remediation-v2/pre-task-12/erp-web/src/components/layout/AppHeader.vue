<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Bell, FullScreen, Grid, Menu, Search, User, Lock, SwitchButton } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const auth = useAuthStore()
const keyword = ref('')
const passwordOpen = ref(false)
const passwordSaving = ref(false)
const passwordForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })
const group = computed(() => String(route.meta.group ?? '首页'))
const title = computed(() => String(route.meta.title ?? '工作台'))
watch(() => auth.mustChangePassword, (required) => { if (required) passwordOpen.value = true }, { immediate: true })
const closePasswordDialog = (done: () => void) => { if (!auth.mustChangePassword) done() }

const search = () => {
  if (!keyword.value.trim()) return
  ElMessage.info(`正在全局搜索“${keyword.value.trim()}”`)
  keyword.value = ''
}
const toggleFullscreen = async () => {
  if (!document.fullscreenElement) await document.documentElement.requestFullscreen()
  else await document.exitFullscreen()
}
const handleCommand = (command: string) => {
  if (command === 'logout') { auth.logout(); router.replace('/login') }
  else if (command === 'password') passwordOpen.value = true
  else ElMessage.info(`当前用户：${auth.user?.realName ?? '张管理员'}（${auth.user?.username ?? 'admin'}）`)
}
const savePassword = async () => {
  const form = passwordForm.value
  if (!form.oldPassword || form.newPassword.length < 6) return ElMessage.warning('请填写原密码，新密码至少 6 位')
  if (form.newPassword !== form.confirmPassword) return ElMessage.warning('两次输入的新密码不一致')
  passwordSaving.value = true
  try { await auth.changePassword(form.oldPassword, form.newPassword); ElMessage.success('密码修改成功，请重新登录'); passwordOpen.value = false; auth.logout(); await router.replace('/login') }
  catch (error) { ElMessage.error(error instanceof Error ? error.message : '密码修改失败') }
  finally { passwordSaving.value = false }
}
</script>

<template>
  <header class="app-header">
    <div class="header-left">
      <button class="icon-button nav-toggle" type="button" title="切换菜单" @click="appStore.toggleSidebar"><el-icon><Menu /></el-icon></button>
      <el-breadcrumb separator="/" class="breadcrumb">
        <el-breadcrumb-item>{{ group }}</el-breadcrumb-item>
        <el-breadcrumb-item>{{ title }}</el-breadcrumb-item>
      </el-breadcrumb>
    </div>
    <div class="header-actions">
      <el-input v-model="keyword" class="global-search" placeholder="搜索" clearable @keyup.enter="search">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <button class="icon-button" type="button" title="全屏" @click="toggleFullscreen"><el-icon><FullScreen /></el-icon></button>
      <button class="icon-button" type="button" title="应用" @click="ElMessage.info('暂无更多应用')"><el-icon><Grid /></el-icon></button>
      <el-popover placement="bottom-end" :width="300" trigger="click">
        <template #reference><el-badge :value="12" class="notice-badge"><button class="icon-button" type="button" title="通知"><el-icon><Bell /></el-icon></button></el-badge></template>
        <div class="notice-title">通知中心 <span>12 条未读</span></div>
        <div class="notice-row"><b>销售订单待审核</b><small>SO2024060042 等 12 个订单</small></div>
        <div class="notice-row"><b>库存预警</b><small>5 项商品低于安全库存</small></div>
      </el-popover>
      <el-dropdown trigger="click" @command="handleCommand">
        <button type="button" class="user-trigger">
          <span class="avatar">张</span><span class="user-name">{{ auth.user?.realName ?? '张管理员' }}</span><span class="caret">⌄</span>
        </button>
        <template #dropdown><el-dropdown-menu>
          <el-dropdown-item command="profile" :icon="User">个人资料</el-dropdown-item>
          <el-dropdown-item command="password" :icon="Lock">修改密码</el-dropdown-item>
          <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
        </el-dropdown-menu></template>
      </el-dropdown>
    </div>
  </header>
  <el-dialog v-model="passwordOpen" :title="auth.mustChangePassword ? '首次登录修改密码' : '修改密码'" width="min(420px, 92vw)" :close-on-click-modal="!auth.mustChangePassword" :close-on-press-escape="!auth.mustChangePassword" :show-close="!auth.mustChangePassword" :before-close="closePasswordDialog">
    <el-form label-position="top"><el-form-item label="原密码"><el-input v-model="passwordForm.oldPassword" type="password" show-password /></el-form-item><el-form-item label="新密码"><el-input v-model="passwordForm.newPassword" type="password" show-password /></el-form-item><el-form-item label="确认新密码"><el-input v-model="passwordForm.confirmPassword" type="password" show-password /></el-form-item></el-form>
    <template #footer><el-button v-if="!auth.mustChangePassword" @click="passwordOpen=false">取消</el-button><el-button type="primary" :loading="passwordSaving" @click="savePassword">保存修改</el-button></template>
  </el-dialog>
</template>

<style scoped>
.app-header { position: sticky; top: 0; z-index: 30; height: var(--erp-header-height); display: flex; align-items: center; justify-content: space-between; padding: 0 20px; background: #fff; border-bottom: 1px solid var(--erp-border); }
.header-left, .header-actions { display: flex; align-items: center; }
.header-left { gap: 18px; min-width: 0; }
.header-actions { gap: 8px; }
.icon-button { width: 34px; height: 34px; display: grid; place-items: center; border: 0; color: #344054; background: transparent; border-radius: 5px; cursor: pointer; }
.icon-button:hover { color: var(--erp-primary); background: #f2f6fc; }
.icon-button .el-icon { font-size: 18px; }
.breadcrumb { font-size: 13px; }
.global-search { width: 180px; }
.global-search :deep(.el-input__wrapper) { box-shadow: none !important; background: #f7f9fc; }
.notice-badge :deep(.el-badge__content) { top: 5px; right: 7px; transform: translate(50%, -50%) scale(.8); }
.user-trigger { height: 40px; display: flex; align-items: center; gap: 8px; padding: 0 2px 0 6px; border: 0; background: transparent; color: #344054; cursor: pointer; }
.avatar { width: 30px; height: 30px; display: grid; place-items: center; color: #fff; background: #2f455c; border-radius: 50%; font-size: 12px; }
.user-name { font-size: 13px; white-space: nowrap; }
.caret { color: #98a2b3; }
.notice-title { display: flex; justify-content: space-between; padding-bottom: 10px; border-bottom: 1px solid var(--erp-border); font-weight: 600; }
.notice-title span { color: var(--erp-primary); font-size: 12px; font-weight: 400; }
.notice-row { display: flex; flex-direction: column; gap: 4px; padding: 12px 0; border-bottom: 1px solid #f0f2f5; }
.notice-row small { color: var(--erp-secondary); }
@media (max-width: 900px) {
  .app-header { padding: 0 10px; } .breadcrumb, .global-search, .header-actions > .icon-button:nth-of-type(2) { display: none; } .header-actions { gap: 2px; } .user-name, .caret { display: none; }
}
</style>
