<template>
  <div class="classifier-container">
    <!-- 未登录状态 -->
    <div v-if="!isLoggedIn" class="login-section">
      <div class="login-card">
        <h1>🌍 垃圾分类助手</h1>
        <p class="subtitle">AI智能识别，环保从我做起</p>

        <div v-if="!isRegister">
          <input v-model="loginForm.username" placeholder="用户名" class="input" />
          <input v-model="loginForm.password" type="password" placeholder="密码" class="input" />
          <button @click="doLogin" class="btn-login">登 录</button>
          <div class="link-row">
            <p class="switch-link" @click="isRegister = true">还没有账号？立即注册</p>
            <p class="forgot-link" @click="openForgot">忘记密码？</p>
          </div>
        </div>

        <div v-else>
          <input v-model="registerForm.username" placeholder="用户名" class="input" />
          <input v-model="registerForm.password" type="password" placeholder="密码" class="input" />
          <input v-model="registerForm.confirmPassword" type="password" placeholder="确认密码" class="input" />
          <input v-model="registerForm.email" placeholder="邮箱（可选）" class="input" />
          <button @click="doRegister" class="btn-login">注 册</button>
          <p class="switch-link" @click="isRegister = false">已有账号？立即登录</p>
        </div>
      </div>
    </div>

    <!-- 已登录状态 -->
    <div v-else>
      <div class="user-bar">
        <div class="user-info">
          <span>👤 {{ username }}</span>
          <span class="user-role" v-if="userRole === 'ADMIN'">🔧 管理员</span>
          <span class="user-email" v-if="userEmail">📧 {{ userEmail }}</span>
        </div>
        <div class="user-actions">
          <button @click="showBindEmail = true" class="btn-bind-email">📧 绑定邮箱</button>
          <button @click="showChangePassword = true" class="btn-change-pwd">🔑 修改密码</button>
          <button @click="logout" class="btn-logout">退出</button>
        </div>
      </div>

      <div class="header">
        <h1>🌍 垃圾分类助手</h1>
        <p class="subtitle">上传垃圾图片，AI帮你分类</p>
      </div>

      <div class="upload-area" @click="triggerFileUpload">
        <div v-if="!previewImage" class="upload-placeholder">
          <div class="upload-icon">📸</div>
          <p>点击上传图片</p>
          <small>支持 JPG、PNG 格式</small>
        </div>
        <img v-else :src="previewImage" class="preview-image" />
      </div>
      <input type="file" ref="fileInput" @change="handleFileUpload" accept="image/*" style="display:none" />
      
      <button @click="classify" :disabled="!imageFile || loading" class="btn-classify">
        {{ loading ? '识别中...' : '🔍 开始识别' }}
      </button>

      <div v-if="result" class="result-card" :class="result.category">
        <div class="result-title">📋 识别结果</div>
        <div class="result-item"><span class="label">物品名称：</span>{{ result.itemName }}</div>
        <div class="result-item"><span class="label">垃圾分类：</span><span class="category-tag">{{ result.category }}</span></div>
        <div class="result-item"><span class="label">置信度：</span>{{ (result.confidence * 100).toFixed(2) }}%</div>
        <div class="result-tip">💡 {{ getTip(result.category) }}</div>
      </div>

      <div class="history-section" v-if="history.length > 0">
        <div class="history-title">📋 最近识别</div>
        <div v-for="item in history.slice(0, 5)" :key="item.id" class="history-item">
          <span>{{ item.itemName }}</span>
          <span class="history-category" :class="item.category">{{ item.category }}</span>
          <span class="history-time">{{ formatTime(item.createdAt) }}</span>
        </div>
      </div>
    </div>

    <!-- 修改密码弹窗 -->
    <div v-if="showChangePassword" class="modal-overlay" @click.self="showChangePassword = false">
      <div class="modal">
        <h3>🔑 修改密码</h3>
        <p class="modal-subtitle">修改后请重新登录</p>
        <input v-model="changePwd.oldPassword" type="password" placeholder="原密码" class="input" />
        <input v-model="changePwd.newPassword" type="password" placeholder="新密码（至少3位）" class="input" />
        <input v-model="changePwd.confirmPassword" type="password" placeholder="确认新密码" class="input" />
        <div class="modal-actions">
          <button @click="changePassword" class="btn-login">确认修改</button>
          <button @click="showChangePassword = false" class="btn-cancel">取消</button>
        </div>
      </div>
    </div>

    <!-- 绑定邮箱弹窗 -->
    <div v-if="showBindEmail" class="modal-overlay" @click.self="showBindEmail = false">
      <div class="modal">
        <h3>📧 绑定邮箱</h3>
        <p class="modal-subtitle">绑定邮箱后可找回密码</p>
        <input v-model="bindEmail.email" placeholder="请输入邮箱地址" class="input" />
        <div class="modal-actions">
          <button @click="bindEmailSubmit" class="btn-login">确认绑定</button>
          <button @click="showBindEmail = false" class="btn-cancel">取消</button>
        </div>
      </div>
    </div>

    <!-- 忘记密码弹窗 -->
    <div v-if="showForgot" class="modal-overlay" @click.self="showForgot = false">
      <div class="modal">
        <h3>🔑 找回密码</h3>
        <p class="modal-subtitle">通过绑定的邮箱重置密码</p>
        
        <div v-if="!forgotStep2">
          <input v-model="forgotEmail" placeholder="请输入绑定的邮箱" class="input" />
          <p class="forgot-message">{{ forgotMessage }}</p>
          <div class="modal-actions">
            <button @click="sendResetCode" class="btn-login">发送验证码</button>
            <button @click="showForgot = false" class="btn-cancel">取消</button>
          </div>
        </div>
        
        <div v-else>
          <input v-model="forgotToken" placeholder="请输入验证码" class="input" />
          <input v-model="forgotNewPassword" type="password" placeholder="新密码（至少3位）" class="input" />
          <input v-model="forgotConfirmPassword" type="password" placeholder="确认新密码" class="input" />
          <p class="forgot-message">{{ forgotMessage }}</p>
          <div class="modal-actions">
            <button @click="resetPassword" class="btn-login">重置密码</button>
            <button @click="showForgot = false" class="btn-cancel">取消</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import axios from 'axios'

const API_BASE_URL = 'http://192.168.43.220:8080/api'

export default {
  data() {
    return {
      isLoggedIn: false,
      isRegister: false,
      username: '',
      userRole: '',
      userId: null,
      userEmail: '',
      loginForm: { username: '', password: '' },
      registerForm: { username: '', password: '', confirmPassword: '', email: '' },
      imageFile: null,
      previewImage: null,
      loading: false,
      result: null,
      history: [],
      
      // 修改密码
      showChangePassword: false,
      changePwd: {
        oldPassword: '',
        newPassword: '',
        confirmPassword: ''
      },
      
      // 绑定邮箱
      showBindEmail: false,
      bindEmail: { email: '' },
      
      // 忘记密码
      showForgot: false,
      forgotStep2: false,
      forgotEmail: '',
      forgotToken: '',
      forgotNewPassword: '',
      forgotConfirmPassword: '',
      forgotMessage: ''
    }
  },
  mounted() {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    if (user.userId) {
      this.isLoggedIn = true
      this.username = user.username
      this.userId = user.userId
      this.userRole = user.role || 'USER'
      this.userEmail = user.email || ''
      this.loadHistory()
    }
  },
  methods: {
    // ========== 登录 ==========
    async doLogin() {
      if (!this.loginForm.username || !this.loginForm.password) {
        alert('请填写用户名和密码')
        return
      }
      try {
        const res = await axios.post(`${API_BASE_URL}/auth/login`, this.loginForm)
        if (res.data.code === 200) {
          const data = res.data.data
          this.username = data.username
          this.userId = data.userId
          this.userRole = data.role || 'USER'
          this.userEmail = data.email || ''
          this.isLoggedIn = true
          localStorage.setItem('user', JSON.stringify({ 
            userId: this.userId, 
            username: this.username, 
            role: this.userRole,
            email: this.userEmail
          }))
          this.loginForm = { username: '', password: '' }
          this.loadHistory()
          this.$emit('login', this.userRole)
        } else {
          alert(res.data.message)
        }
      } catch (e) {
        alert('登录失败，请检查后端服务')
      }
    },
    
    // ========== 注册 ==========
    async doRegister() {
      if (!this.registerForm.username || !this.registerForm.password) {
        alert('请填写用户名和密码')
        return
      }
      if (this.registerForm.password !== this.registerForm.confirmPassword) {
        alert('两次密码不一致')
        return
      }
      try {
        const res = await axios.post(`${API_BASE_URL}/auth/register`, {
          username: this.registerForm.username,
          password: this.registerForm.password,
          email: this.registerForm.email || ''
        })
        if (res.data.code === 200) {
          alert('注册成功，请登录')
          this.isRegister = false
          this.loginForm.username = this.registerForm.username
          this.registerForm = { username: '', password: '', confirmPassword: '', email: '' }
        } else {
          alert(res.data.message)
        }
      } catch (e) {
        alert('注册失败')
      }
    },
    
    // ========== 退出 ==========
    logout() {
      localStorage.removeItem('user')
      this.isLoggedIn = false
      this.username = ''
      this.userId = null
      this.userRole = ''
      this.userEmail = ''
      this.history = []
      this.result = null
      this.previewImage = null
      this.imageFile = null
      this.$emit('logout')
    },
    
    // ========== 修改密码 ==========
    async changePassword() {
      if (!this.changePwd.oldPassword || !this.changePwd.newPassword) {
        alert('请填写完整信息')
        return
      }
      if (this.changePwd.newPassword !== this.changePwd.confirmPassword) {
        alert('两次密码不一致')
        return
      }
      if (this.changePwd.newPassword.length < 3) {
        alert('新密码长度不能少于3位')
        return
      }
      try {
        const res = await axios.post(`${API_BASE_URL}/auth/change-password`, {
          username: this.username,
          oldPassword: this.changePwd.oldPassword,
          newPassword: this.changePwd.newPassword
        })
        if (res.data.code === 200) {
          alert('密码修改成功，请重新登录')
          this.showChangePassword = false
          this.changePwd = { oldPassword: '', newPassword: '', confirmPassword: '' }
          this.logout()
        } else {
          alert(res.data.message)
        }
      } catch (e) {
        alert('修改密码失败')
      }
    },
    
    // ========== 绑定邮箱 ==========
    async bindEmailSubmit() {
      if (!this.bindEmail.email) {
        alert('请填写邮箱')
        return
      }
      if (!this.bindEmail.email.includes('@')) {
        alert('请输入有效邮箱')
        return
      }
      try {
        const res = await axios.post(`${API_BASE_URL}/auth/bind-email`, {
          username: this.username,
          email: this.bindEmail.email
        })
        if (res.data.code === 200) {
          alert('邮箱绑定成功')
          this.userEmail = this.bindEmail.email
          this.showBindEmail = false
          const user = JSON.parse(localStorage.getItem('user') || '{}')
          user.email = this.bindEmail.email
          localStorage.setItem('user', JSON.stringify(user))
          this.bindEmail.email = ''
        } else {
          alert(res.data.message)
        }
      } catch (e) {
        alert('绑定邮箱失败')
      }
    },
    
    // ========== 忘记密码 ==========
    openForgot() {
      this.showForgot = true
      this.forgotStep2 = false
      this.forgotEmail = ''
      this.forgotToken = ''
      this.forgotNewPassword = ''
      this.forgotConfirmPassword = ''
      this.forgotMessage = ''
    },
    async sendResetCode() {
      if (!this.forgotEmail || !this.forgotEmail.includes('@')) {
        this.forgotMessage = '请输入有效邮箱'
        return
      }
      try {
        const res = await axios.post(`${API_BASE_URL}/auth/send-reset`, {
          email: this.forgotEmail
        })
        if (res.data.code === 200) {
          this.forgotMessage = res.data.message || '验证码已发送'
          this.forgotStep2 = true
        } else {
          this.forgotMessage = res.data.message
        }
      } catch (e) {
        this.forgotMessage = '网络错误'
      }
    },
    async resetPassword() {
      if (!this.forgotToken) {
        this.forgotMessage = '请输入验证码'
        return
      }
      if (this.forgotNewPassword.length < 3) {
        this.forgotMessage = '新密码至少3位'
        return
      }
      if (this.forgotNewPassword !== this.forgotConfirmPassword) {
        this.forgotMessage = '两次密码不一致'
        return
      }
      try {
        const res = await axios.post(`${API_BASE_URL}/auth/reset-password`, {
          email: this.forgotEmail,
          token: this.forgotToken,
          newPassword: this.forgotNewPassword
        })
        if (res.data.code === 200) {
          this.forgotMessage = '✅ 密码重置成功，请登录'
          setTimeout(() => {
            this.showForgot = false
            this.forgotStep2 = false
            this.forgotEmail = ''
            this.forgotToken = ''
            this.forgotNewPassword = ''
            this.forgotConfirmPassword = ''
            this.forgotMessage = ''
          }, 2000)
        } else {
          this.forgotMessage = res.data.message
        }
      } catch (e) {
        this.forgotMessage = '网络错误'
      }
    },
    
    // ========== 图片识别 ==========
    triggerFileUpload() {
      this.$refs.fileInput.click()
    },
    handleFileUpload(e) {
      const file = e.target.files[0]
      if (!file) return
      this.imageFile = file
      this.previewImage = URL.createObjectURL(file)
      this.result = null
    },
    async classify() {
      if (!this.imageFile) return
      this.loading = true
      const formData = new FormData()
      formData.append('file', this.imageFile)
      formData.append('userId', this.userId)
      try {
        const res = await axios.post(`${API_BASE_URL}/classify`, formData)
        if (res.data.code === 200) {
          this.result = res.data.data
          this.loadHistory()
        } else {
          alert(res.data.message)
        }
      } catch (e) {
        alert('识别失败')
      } finally {
        this.loading = false
      }
    },
    async loadHistory() {
      try {
        const res = await axios.get(`${API_BASE_URL}/history`, { params: { userId: this.userId } })
        if (res.data.code === 200) {
          this.history = res.data.data || []
        }
      } catch (e) {
        console.error('加载历史失败')
      }
    },
    
    // ========== 工具方法 ==========
    getTip(category) {
      const tips = {
        '可回收物': '请投放至蓝色可回收物垃圾桶 ♻️',
        '有害垃圾': '请投放至红色有害垃圾桶 ⚠️',
        '厨余垃圾': '请投放至绿色厨余垃圾桶 🍽️',
        '其他垃圾': '请投放至灰色其他垃圾桶 🗑️'
      }
      return tips[category] || '请按规定投放'
    },
    formatTime(time) {
      if (!time) return ''
      return time.substring(5, 16)
    }
  }
}
</script>

<style scoped>
.classifier-container { max-width: 800px; margin: 0 auto; padding: 20px; }

/* 登录 */
.login-section { min-height: 80vh; display: flex; justify-content: center; align-items: center; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); border-radius: 16px; padding: 40px; }
.login-card { background: white; border-radius: 24px; padding: 40px; width: 100%; max-width: 400px; }
.login-card h1 { text-align: center; color: #333; }
.subtitle { text-align: center; color: #666; margin-bottom: 24px; }
.input { width: 100%; padding: 12px; border: 1px solid #ddd; border-radius: 8px; margin-bottom: 12px; font-size: 14px; box-sizing: border-box; }
.btn-login { width: 100%; padding: 12px; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; border: none; border-radius: 8px; font-size: 16px; cursor: pointer; }
.switch-link { text-align: center; color: #667eea; cursor: pointer; margin-top: 12px; }
.forgot-link { text-align: center; color: #f56c6c; cursor: pointer; font-size: 13px; margin-top: 8px; }
.link-row { display: flex; flex-direction: column; align-items: center; margin-top: 8px; }

/* 用户栏 */
.user-bar { display: flex; justify-content: space-between; align-items: center; background: white; padding: 12px 20px; border-radius: 12px; margin-bottom: 16px; flex-wrap: wrap; gap: 10px; }
.user-info { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.user-role { background: #409eff; color: white; padding: 2px 12px; border-radius: 12px; font-size: 12px; }
.user-email { background: #67c23a; color: white; padding: 2px 12px; border-radius: 12px; font-size: 12px; }
.user-actions { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.btn-bind-email { padding: 6px 16px; background: #67c23a; color: white; border: none; border-radius: 20px; cursor: pointer; font-size: 13px; }
.btn-change-pwd { padding: 6px 16px; background: #409eff; color: white; border: none; border-radius: 20px; cursor: pointer; font-size: 13px; }
.btn-logout { padding: 6px 16px; background: #f56c6c; color: white; border: none; border-radius: 20px; cursor: pointer; }

.header { text-align: center; margin-bottom: 24px; }
.header h1 { color: #333; }
.upload-area { background: white; border: 2px dashed #ddd; border-radius: 16px; padding: 40px; text-align: center; cursor: pointer; margin-bottom: 16px; }
.upload-icon { font-size: 48px; }
.preview-image { max-width: 100%; max-height: 300px; border-radius: 12px; }
.btn-classify { width: 100%; padding: 14px; background: #409eff; color: white; border: none; border-radius: 50px; font-size: 16px; cursor: pointer; margin-bottom: 16px; }

.result-card { background: white; border-radius: 16px; padding: 20px; margin-bottom: 16px; border-left: 6px solid #909399; }
.result-card.可回收物 { border-left-color: #409eff; background: #ecf5ff; }
.result-card.有害垃圾 { border-left-color: #f56c6c; background: #fef0f0; }
.result-card.厨余垃圾 { border-left-color: #67c23a; background: #f0f9eb; }
.result-title { font-size: 18px; font-weight: bold; margin-bottom: 12px; }
.result-item { margin-bottom: 8px; }
.label { font-weight: bold; margin-right: 8px; }
.category-tag { display: inline-block; padding: 4px 12px; border-radius: 20px; color: white; background: #409eff; }
.result-tip { margin-top: 12px; padding-top: 12px; border-top: 1px solid #eee; color: #666; }

.history-section { background: white; border-radius: 16px; padding: 16px; }
.history-title { font-weight: bold; margin-bottom: 12px; padding-bottom: 8px; border-bottom: 1px solid #f0f0f0; }
.history-item { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; border-bottom: 1px solid #f5f5f5; }
.history-category { padding: 2px 10px; border-radius: 20px; font-size: 12px; color: white; }
.history-category.可回收物 { background: #409eff; }
.history-category.有害垃圾 { background: #f56c6c; }
.history-category.厨余垃圾 { background: #67c23a; }
.history-category.其他垃圾 { background: #909399; }
.history-time { font-size: 12px; color: #999; }

/* 弹窗 */
.modal-overlay {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 999;
}
.modal {
  background: white;
  padding: 40px;
  border-radius: 16px;
  width: 90%;
  max-width: 400px;
}
.modal h3 {
  margin-bottom: 8px;
  text-align: center;
}
.modal-subtitle {
  text-align: center;
  color: #999;
  font-size: 14px;
  margin-bottom: 20px;
}
.modal-actions {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}
.modal-actions .btn-login { flex: 1; }
.btn-cancel {
  flex: 1;
  padding: 12px;
  background: #909399;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
}
.forgot-message {
  text-align: center;
  color: #67c23a;
  font-size: 13px;
  margin: 8px 0;
}
</style>
