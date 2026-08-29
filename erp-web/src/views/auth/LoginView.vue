<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Lock, User } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: 'admin', password: '123456' })
const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}
const submit = async () => {
  if (!await formRef.value?.validate()) return
  loading.value = true
  try { await auth.login(form.username, form.password); ElMessage.success('登录成功'); await router.replace('/dashboard') }
  catch (error) { ElMessage.error(error instanceof Error ? error.message : '登录失败') }
  finally { loading.value = false }
}
</script>

<template>
  <main class="login-page">
    <section class="login-panel">
      <div class="login-brand"><span><el-icon><Lock /></el-icon></span><div><h1>ERP管理系统</h1><p>制造企业经营与生产管理平台</p></div></div>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
        <el-form-item label="用户名" prop="username"><el-input v-model="form.username" size="large" placeholder="请输入用户名" :prefix-icon="User" /></el-form-item>
        <el-form-item label="密码" prop="password"><el-input v-model="form.password" size="large" type="password" show-password placeholder="请输入密码" :prefix-icon="Lock" /></el-form-item>
        <el-button type="primary" size="large" class="login-button" :loading="loading" @click="submit">登录</el-button>
      </el-form>
      <p class="login-hint">默认开发账号：admin / 123456</p>
    </section>
  </main>
</template>

<style scoped>
.login-page { min-height: 100vh; display: grid; place-items: center; padding: 24px; background: #f5f7fa; }
.login-panel { width: min(420px, 100%); padding: 36px; background: #fff; border: 1px solid var(--erp-border); border-radius: 8px; box-shadow: 0 18px 48px rgb(16 24 40 / 10%); }
.login-brand { display: flex; align-items: center; gap: 14px; margin-bottom: 28px; }
.login-brand > span { width: 44px; height: 44px; display: grid; place-items: center; color: #fff; background: var(--erp-primary); border-radius: 7px; font-size: 23px; }
h1 { margin: 0 0 4px; font-size: 22px; } p { margin: 0; color: var(--erp-secondary); }
.login-button { width: 100%; margin-top: 8px; }
.login-hint { margin-top: 20px; text-align: center; font-size: 12px; color: var(--erp-muted); }
</style>
