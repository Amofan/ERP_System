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
const searchOpen = ref(false)
const profileOpen = ref(false)
const passwordOpen = ref(false)
const passwordSaving = ref(false)
const passwordForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })
const group = computed(() => String(route.meta.group ?? '首页'))
const title = computed(() => String(route.meta.title ?? '工作台'))
const searchablePages = computed(() => router.getRoutes()
  .filter((page) => page.path !== '/login' && page.meta.title && (!page.meta.permission || auth.hasPermission(String(page.meta.permission))))
  .map((page) => ({ path: page.path, title: String(page.meta.title), group: String(page.meta.group ?? '首页') })))
const searchResults = computed(() => {
  const term = keyword.value.trim().toLocaleLowerCase()
  if (!term) return []
  return searchablePages.value.filter((page) => `${page.title} ${page.group} ${page.path}`.toLocaleLowerCase().includes(term))
})
watch(() => auth.mustChangePassword, (required) => { if (required) passwordOpen.value = true }, { immediate: true })
const closePasswordDialog = (done: () => void) => { if (!auth.mustChangePassword) done() }

const openSearch = () => { searchOpen.value = true }
const chooseSearchResult = async (path: string) => {
  searchOpen.value = false
  keyword.value = ''
  await router.push(path)
}
const toggleFullscreen = async () => {
  if (!document.fullscreenElement) await document.documentElement.requestFullscreen()
  else await document.exitFullscreen()
}
const handleCommand = (command: string) => {
  if (command === 'logout') { auth.logout(); router.replace('/login') }
  else if (command === 'password') passwordOpen.value = true
  else if (command === 'profile') profileOpen.value = true
}
const savePassword = async () => {
  if (passwordSaving.value) return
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
      <button class="icon-button nav-toggle" type="button" aria-label="切换侧栏" title="切换侧栏" @click="appStore.toggleSidebar"><el-icon><Menu /></el-icon></button>
      <el-breadcrumb separator="/" class="breadcrumb">
        <el-breadcrumb-item>{{ group }}</el-breadcrumb-item>
        <el-breadcrumb-item><span class="current-page-title">{{ title }}</span></el-breadcrumb-item>
      </el-breadcrumb>
      <span class="mobile-page-title current-page-title">{{ title }}</span>
    </div>
    <div class="header-actions">
      <div class="search-wrap">
      <el-input v-model="keyword" class="global-search" :class="{ 'is-open': searchOpen }" aria-label="全局页面搜索" placeholder="搜索页面" clearable role="combobox" :aria-expanded="searchOpen" aria-controls="global-search-results" @focus="openSearch" @input="openSearch" @keyup.enter="openSearch" @keyup.esc="searchOpen=false">
        <template #prefix><button class="input-icon-button" type="button" aria-label="搜索页面" title="搜索页面" @click="openSearch"><el-icon><Search /></el-icon></button></template>
      </el-input>
      <div v-if="searchOpen" id="global-search-results" class="search-results" role="listbox" aria-label="页面搜索结果">
        <button v-for="page in searchResults" :key="page.path" type="button" role="option" class="search-result" :data-route="page.path" @click="chooseSearchResult(page.path)"><span><strong>{{ page.title }}</strong><small>{{ page.group }}</small></span><code>{{ page.path }}</code></button>
        <el-empty v-if="!searchResults.length" :image-size="44" description="暂无匹配页面" />
      </div>
      </div>
      <button class="icon-button" type="button" aria-label="切换全屏" title="切换全屏" @click="toggleFullscreen"><el-icon><FullScreen /></el-icon></button>
      <button class="icon-button" type="button" aria-label="打开应用菜单" title="打开应用菜单" @click="ElMessage.info('暂无更多应用')"><el-icon><Grid /></el-icon></button>
      <el-popover placement="bottom-end" :width="300" trigger="click">
        <template #reference><button class="icon-button" type="button" aria-label="查看通知" title="查看通知"><el-icon><Bell /></el-icon></button></template>
        <div class="notice-title">通知中心</div>
        <el-empty :image-size="54" description="暂无通知" />
      </el-popover>
      <el-dropdown trigger="click" @command="handleCommand">
        <button type="button" class="user-trigger" aria-label="打开用户菜单" title="打开用户菜单">
          <span class="avatar">张</span><span class="user-name">{{ auth.user?.realName ?? '张管理员' }}</span><span class="caret">⌄</span>
        </button>
        <template #dropdown><el-dropdown-menu>
          <el-dropdown-item command="profile" :icon="User">个人信息摘要</el-dropdown-item>
          <el-dropdown-item command="password" :icon="Lock">修改密码</el-dropdown-item>
          <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
        </el-dropdown-menu></template>
      </el-dropdown>
    </div>
  </header>
  <el-dialog v-model="passwordOpen" :title="auth.mustChangePassword ? '首次登录修改密码' : '修改密码'" width="min(420px, 92vw)" :close-on-click-modal="!auth.mustChangePassword" :close-on-press-escape="!auth.mustChangePassword" :show-close="!auth.mustChangePassword" :before-close="closePasswordDialog">
    <el-form label-position="top"><el-form-item label="原密码"><el-input v-model="passwordForm.oldPassword" type="password" show-password /></el-form-item><el-form-item label="新密码"><el-input v-model="passwordForm.newPassword" type="password" show-password /></el-form-item><el-form-item label="确认新密码"><el-input v-model="passwordForm.confirmPassword" type="password" show-password /></el-form-item></el-form>
    <template #footer><el-button v-if="!auth.mustChangePassword" :disabled="passwordSaving" @click="passwordOpen=false">取消</el-button><el-button type="primary" :loading="passwordSaving" :disabled="passwordSaving" @click="savePassword">保存修改</el-button></template>
  </el-dialog>
  <el-dialog v-model="profileOpen" title="个人信息摘要" width="min(420px, 92vw)">
    <dl class="profile-summary"><div><dt>姓名</dt><dd>{{ auth.user?.realName ?? '-' }}</dd></div><div><dt>用户名</dt><dd>{{ auth.user?.username ?? '-' }}</dd></div><div><dt>角色</dt><dd>{{ auth.user?.roles.join('、') || '-' }}</dd></div></dl>
    <template #footer><el-button type="primary" @click="profileOpen=false">关闭</el-button></template>
  </el-dialog>
</template>

<style scoped>
.app-header { position: sticky; top: 0; z-index: 30; height: var(--erp-header-height); display: flex; align-items: center; justify-content: space-between; padding: 0 20px; background: #fff; border-bottom: 1px solid var(--erp-border); }
.header-left, .header-actions { display: flex; align-items: center; }
.mobile-page-title { display: none; color: #344054; font-size: 14px; font-weight: 600; }
.header-left { gap: 18px; min-width: 0; }
.header-actions { gap: 8px; }
.icon-button { width: 34px; height: 34px; display: grid; place-items: center; border: 0; color: #344054; background: transparent; border-radius: 5px; cursor: pointer; }
.icon-button:hover { color: var(--erp-primary); background: #f2f6fc; }
.icon-button .el-icon { font-size: 18px; }
.breadcrumb { font-size: 13px; }
.global-search { width: 42px; }
.global-search :deep(.el-input__wrapper) { padding: 0 8px; box-shadow: none !important; background: transparent; }
.global-search :deep(.el-input__inner) { width: 0; padding: 0; color: transparent; }
.global-search :deep(.el-input__prefix) { margin: 0; }
.global-search :deep(.el-input__suffix) { display: none; }
.global-search.is-open { width: 180px; }
.global-search.is-open :deep(.el-input__wrapper) { background: #f7f9fc; }
.global-search.is-open :deep(.el-input__inner) { width: auto; padding: 0; color: #344054; }
.search-wrap { position: relative; }
.input-icon-button { width: 24px; height: 24px; display: grid; place-items: center; padding: 0; border: 0; color: #667085; background: transparent; cursor: pointer; }
.search-results { position: absolute; top: calc(100% + 10px); right: 0; z-index: 50; width: 300px; max-height: 360px; padding: 6px; overflow-y: auto; background: #fff; border: 1px solid var(--erp-border); border-radius: 6px; box-shadow: 0 12px 28px rgb(16 24 40 / 14%); }
.search-result { width: 100%; min-height: 52px; display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 8px 10px; border: 0; color: #344054; background: transparent; border-radius: 4px; text-align: left; cursor: pointer; }
.search-result:hover, .search-result:focus-visible { background: #f2f6fc; outline: 2px solid var(--erp-primary); outline-offset: -2px; }
.search-result span { min-width: 0; display: flex; flex-direction: column; gap: 3px; } .search-result strong { font-size: 13px; } .search-result small { color: var(--erp-secondary); } .search-result code { color: var(--erp-primary); font-size: 11px; white-space: nowrap; }
.user-trigger { height: 40px; display: flex; align-items: center; gap: 8px; padding: 0 2px 0 6px; border: 0; background: transparent; color: #344054; cursor: pointer; }
.avatar { width: 30px; height: 30px; display: grid; place-items: center; color: #fff; background: #2f455c; border-radius: 50%; font-size: 12px; }
.user-name { font-size: 13px; white-space: nowrap; }
.caret { color: #98a2b3; }
.notice-title { padding-bottom: 10px; border-bottom: 1px solid var(--erp-border); font-weight: 600; }
.profile-summary { margin: 0; } .profile-summary div { display: grid; grid-template-columns: 84px minmax(0, 1fr); gap: 12px; padding: 12px 0; border-bottom: 1px solid var(--erp-border); } .profile-summary dt { color: var(--erp-secondary); } .profile-summary dd { margin: 0; color: #101828; overflow-wrap: anywhere; }
@media (max-width: 900px) {
  .app-header { padding: 0 10px; } .breadcrumb, .search-wrap, .header-actions > .icon-button:nth-of-type(2) { display: none; } .mobile-page-title { display: inline; } .header-actions { gap: 2px; } .user-name, .caret { display: none; }
}
@media (min-width: 901px) {
  .app-header { padding: 0 5vw 0 1.125vw; }
  .header-left { gap: 1.375vw; }
  .header-actions { gap: .625vw; }
  .icon-button { width: 2.625vw; height: 2.625vw; }
  .icon-button .el-icon { font-size: 20px; }
  .breadcrumb { font-size: var(--erp-header-breadcrumb-font-size, 15px); }
  .avatar { width: 2.25vw; height: 2.25vw; font-size: 14px; }
  .user-name { font-size: 14px; }
}
@media (min-width: 1800px) {
  .icon-button .el-icon { font-size: 23px; }
  .breadcrumb { font-size: 18px; }
  .avatar { font-size: 16px; }
  .user-name { font-size: 17px; }
}
</style>
