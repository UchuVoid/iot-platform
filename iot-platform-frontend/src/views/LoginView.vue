<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const form = reactive({ username: 'admin', password: 'admin123' })
const errors = reactive({ username: '', password: '' })
const showPw = ref(false)
const btnState = ref('')
const toast = reactive({ show: false, msg: '', type: 'ok' })

function clearErr(f) { errors[f] = '' }

async function handleSubmit() {
  errors.username = ''; errors.password = ''
  let ok = true
  if (!form.username.trim()) { errors.username = '请输入用户名'; ok = false }
  if (!form.password) { errors.password = '请输入密码'; ok = false }
  if (!ok) return
  btnState.value = 'loading'
  try {
    await userStore.login(form.username, form.password)
    btnState.value = 'success'
    showToast('登录成功，正在跳转…', 'ok')
    setTimeout(() => router.push('/dashboard'), 800)
  } catch (e) {
    btnState.value = ''
    showToast(e.message || '用户名或密码错误', 'err')
  }
}

let toastTimer
function showToast(msg, type) {
  toast.msg = msg; toast.type = type; toast.show = true
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => (toast.show = false), 3000)
}
</script>

<template>
  <div class="login-page">
    <!-- Left: Promo -->
    <div class="panel-left">
      <div class="promo">
        <h1 class="promo-title">登录到物联网管理平台，<br/>继续管理你的设备与服务</h1>
        <p class="promo-sub">登录后继续使用平台功能。</p>

        <div class="tags">
          <span class="tag">产品管理</span>
          <span class="tag">设备管理</span>
          <span class="tag">设备影子</span>
          <span class="tag">MQTT 接入</span>
          <span class="tag">遥测数据</span>
          <span class="tag">命令下发</span>
          <span class="tag">告警规则</span>
        </div>

        <div class="cards">
          <div class="feat-card">
            <span class="feat-label">PRODUCT</span>
            <h3>产品与物模型</h3>
            <p>定义属性、服务、事件，管理设备类型。</p>
          </div>
          <div class="feat-card">
            <span class="feat-label">MQTT</span>
            <h3>设备接入</h3>
            <p>MQTT 连接、遥测上报、命令下发。</p>
          </div>
          <div class="feat-card">
            <span class="feat-label">MONITOR</span>
            <h3>监控与告警</h3>
            <p>设备影子同步、条件告警、实时推送。</p>
          </div>
        </div>
      </div>
    </div>

    <!-- Right: Form -->
    <div class="panel-right">
      <!-- Brand -->
      <div class="brand-top">
        <div class="brand-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
          </svg>
        </div>
        <div class="brand-name">物联网平台</div>
        <div class="brand-desc">面向开发者的 IoT 工作台</div>
      </div>

      <!-- Login Card -->
      <div class="form-card">
        <div class="form-header">
          <h2>欢迎回来</h2>
          <p>登录您的账户以继续</p>
        </div>

        <div class="demo-hint">
          <span>演示账号：<strong>admin</strong></span>
          <span class="sep">|</span>
          <span>密码：<strong>admin123</strong></span>
        </div>

        <form @submit.prevent="handleSubmit" novalidate>
          <div class="form-group">
            <label>用户名</label>
            <div class="input-wrap">
              <svg class="input-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>
              </svg>
              <input
                type="text" v-model="form.username"
                placeholder="请输入用户名" autocomplete="username"
                :class="{ error: errors.username }" @input="clearErr('username')"
              />
            </div>
            <div class="field-err" :class="{ show: errors.username }">{{ errors.username }}</div>
          </div>

          <div class="form-group">
            <label>密码</label>
            <div class="input-wrap">
              <svg class="input-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>
              </svg>
              <input
                :type="showPw ? 'text' : 'password'" v-model="form.password"
                placeholder="请输入密码" autocomplete="current-password"
                :class="{ error: errors.password }" @input="clearErr('password')"
              />
              <button type="button" class="pw-toggle" @click="showPw = !showPw">
                <svg v-if="!showPw" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>
                </svg>
                <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/>
                </svg>
              </button>
            </div>
            <div class="field-err" :class="{ show: errors.password }">{{ errors.password }}</div>
          </div>

          <button type="submit" class="btn-submit" :class="btnState" :disabled="btnState === 'loading' || btnState === 'success'">
            <svg class="btn-user-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>
            </svg>
            <span class="label">登录</span>
            <svg class="btn-arrow" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/>
            </svg>
            <div class="btn-spinner"><div class="spinner"></div></div>
            <div class="btn-check">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
            </div>
          </button>
        </form>
      </div>
    </div>

    <!-- Toast -->
    <Transition name="toast">
      <div v-if="toast.show" class="toast" :class="toast.type">
        <svg v-if="toast.type === 'ok'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/>
        </svg>
        <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/>
        </svg>
        <span>{{ toast.msg }}</span>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.login-page {
  display: flex;
  min-height: 100dvh;
  background: #F5F5F7;
  /* Subtle grid pattern */
  background-image:
    linear-gradient(rgba(0,0,0,0.025) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0,0,0,0.025) 1px, transparent 1px);
  background-size: 24px 24px;
}

/* ═══════════════════════════════════════════
   LEFT PANEL — Promo
   ═══════════════════════════════════════════ */
.panel-left {
  width: 50%;
  display: flex;
  align-items: center;
  padding: 60px 56px;
}

.promo { max-width: 520px; }

.promo-title {
  font-size: 30px;
  font-weight: 700;
  line-height: 1.4;
  letter-spacing: -0.02em;
  color: var(--text);
  margin-bottom: 12px;
}

.promo-sub {
  font-size: 15px;
  color: var(--text2);
  margin-bottom: 24px;
}

/* Tags */
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 36px;
}
.tag {
  padding: 6px 14px;
  border-radius: 20px;
  background: var(--card);
  border: 1px solid rgba(0,0,0,0.06);
  font-size: 13px;
  font-weight: 500;
  color: var(--text);
}

/* Feature Cards */
.cards {
  display: flex;
  gap: 12px;
}
.feat-card {
  flex: 1;
  background: var(--card);
  border-radius: 12px;
  padding: 18px 16px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.04), 0 4px 16px rgba(0,0,0,0.04);
  transition: transform 0.2s, box-shadow 0.2s;
}
.feat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.06), 0 12px 32px rgba(0,0,0,0.06);
}

.feat-label {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--accent);
  text-transform: uppercase;
}
.feat-card h3 {
  font-size: 15px;
  font-weight: 600;
  margin: 6px 0 4px;
  color: var(--text);
}
.feat-card p {
  font-size: 13px;
  color: var(--text2);
  line-height: 1.5;
}

/* ═══════════════════════════════════════════
   RIGHT PANEL — Form
   ═══════════════════════════════════════════ */
.panel-right {
  width: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px;
}

/* Brand top */
.brand-top {
  text-align: center;
  margin-bottom: 28px;
}
.brand-icon {
  width: 44px; height: 44px;
  border-radius: 10px;
  background: var(--text);
  display: grid; place-items: center;
  margin: 0 auto 10px;
}
.brand-icon svg { width: 22px; height: 22px; color: #fff; }
.brand-name { font-size: 18px; font-weight: 700; color: var(--text); }
.brand-desc { font-size: 13px; color: var(--text2); margin-top: 2px; }

/* Form Card */
.form-card {
  width: 100%;
  max-width: 380px;
  background: var(--card);
  border-radius: 16px;
  padding: 32px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.04), 0 8px 32px rgba(0,0,0,0.06);
}

.form-header { margin-bottom: 16px; }
.form-header h2 { font-size: 20px; font-weight: 700; color: var(--text); margin-bottom: 4px; }
.form-header p { font-size: 14px; color: var(--text2); }

.demo-hint {
  display: flex; align-items: center; gap: 8px;
  padding: 10px 14px; margin-bottom: 20px;
  background: rgba(0,122,255,0.04); border-radius: 8px;
  font-size: 13px; color: var(--text2);
}
.demo-hint strong { color: var(--accent); font-weight: 600; }
.demo-hint .sep { color: rgba(0,0,0,0.12); }

/* Form */
.form-group { margin-bottom: 18px; }
.form-group label {
  display: block; font-size: 13px; font-weight: 600;
  color: var(--text); margin-bottom: 6px;
}
.input-wrap { position: relative; }
.input-icon {
  position: absolute; left: 12px; top: 50%; transform: translateY(-50%);
  width: 16px; height: 16px; color: var(--text3); pointer-events: none;
  transition: color 0.15s;
}
.form-group input {
  width: 100%; height: 44px; padding: 0 12px 0 38px;
  border: 1.5px solid rgba(0,0,0,0.08); border-radius: 10px;
  background: var(--bg); font: inherit; font-size: 15px; color: var(--text);
  outline: none; transition: border-color 0.15s, box-shadow 0.15s;
}
.form-group input::placeholder { color: var(--text3); }
.form-group input:hover { border-color: rgba(0,0,0,0.18); }
.form-group input:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(0,122,255,0.1); }
.form-group input:focus ~ .input-icon { color: var(--accent); }
.form-group input.error { border-color: var(--danger); box-shadow: 0 0 0 3px rgba(255,59,48,0.08); }

.pw-toggle {
  position: absolute; right: 8px; top: 50%; transform: translateY(-50%);
  width: 28px; height: 28px; display: grid; place-items: center;
  border: none; background: transparent; color: var(--text3); cursor: pointer;
  border-radius: 6px; transition: color 0.15s, background 0.15s;
}
.pw-toggle:hover { color: var(--text2); background: rgba(0,0,0,0.04); }
.pw-toggle svg { width: 16px; height: 16px; }

.field-err {
  font-size: 12px; color: var(--danger);
  opacity: 0; height: 0; overflow: hidden;
  transition: opacity 0.15s, height 0.15s, margin 0.15s;
}
.field-err.show { opacity: 1; height: 16px; margin-top: 6px; }

/* Button */
.btn-submit {
  width: 100%; height: 46px; border: none; border-radius: 10px;
  background: var(--accent); color: #fff; font: inherit;
  font-size: 15px; font-weight: 600; cursor: pointer;
  position: relative; overflow: hidden; margin-top: 8px;
  display: flex; align-items: center; justify-content: center; gap: 8px;
  transition: background 0.15s, transform 0.1s;
}
.btn-submit:hover { background: var(--accent-h); }
.btn-submit:active { transform: scale(0.98); }
.btn-submit:disabled { opacity: 0.7; cursor: not-allowed; transform: none; }

.btn-user-icon { width: 16px; height: 16px; }
.btn-arrow { width: 16px; height: 16px; }
.btn-submit .label { transition: opacity 0.15s; }
.btn-submit.loading .label,
.btn-submit.loading .btn-user-icon,
.btn-submit.loading .btn-arrow,
.btn-submit.success .label,
.btn-submit.success .btn-user-icon,
.btn-submit.success .btn-arrow { opacity: 0; }
.btn-submit.success { background: var(--success); }

.btn-spinner, .btn-check {
  position: absolute; inset: 0; display: grid; place-items: center;
  opacity: 0; transition: opacity 0.15s;
}
.btn-submit.loading .btn-spinner { opacity: 1; }
.btn-submit.success .btn-check { opacity: 1; }
.spinner {
  width: 20px; height: 20px;
  border: 2.5px solid rgba(255,255,255,0.3);
  border-top-color: #fff; border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

/* Toast */
.toast {
  position: fixed; top: 24px; left: 50%; transform: translateX(-50%);
  padding: 10px 20px; background: var(--card); border-radius: 10px;
  box-shadow: var(--shadow-lg); font-size: 14px;
  display: flex; align-items: center; gap: 8px; z-index: 100;
}
.toast svg { width: 16px; height: 16px; flex-shrink: 0; }
.toast.ok svg { color: var(--success); }
.toast.err svg { color: var(--danger); }
.toast-enter-active { transition: transform 0.3s cubic-bezier(0.34,1.56,0.64,1), opacity 0.3s; }
.toast-leave-active { transition: transform 0.2s ease-in, opacity 0.2s; }
.toast-enter-from { transform: translateX(-50%) translateY(-20px); opacity: 0; }
.toast-leave-to   { transform: translateX(-50%) translateY(-20px); opacity: 0; }

/* Responsive */
@media (max-width: 900px) {
  .login-page { flex-direction: column; }
  .panel-left { width: 100%; padding: 40px 24px 20px; }
  .promo-title { font-size: 22px; }
  .cards { flex-direction: column; }
  .panel-right { width: 100%; padding: 24px; }
}

@keyframes spin { to { transform: rotate(360deg); } }
</style>
