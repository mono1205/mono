<template>
  <div id="app">
    <el-menu mode="horizontal" :default-active="activeIndex" @select="handleSelect" v-if="isLoggedIn">
      <el-menu-item index="admin" v-if="userRole === 'ADMIN'">🔧 管理后台</el-menu-item>
      <el-menu-item index="classify" v-if="userRole !== 'ADMIN'">🌍 垃圾分类</el-menu-item>
      <el-menu-item index="history" v-if="userRole !== 'ADMIN'">📋 识别历史</el-menu-item>
    </el-menu>

    <div class="content">
      <!-- 管理员直接显示管理后台 -->
      <AdminDashboard v-if="userRole === 'ADMIN'" />
      
      <!-- 普通用户显示垃圾分类 -->
      <GarbageClassifier 
        v-if="userRole !== 'ADMIN' && activeIndex === 'classify'"
        ref="garbageClassifier"
        @login="handleLogin"
        @logout="handleLogout"
      />
      <History v-else-if="userRole !== 'ADMIN' && activeIndex === 'history'" />
    </div>
  </div>
</template>

<script>
import GarbageClassifier from './components/GarbageClassifier.vue'
import History from './components/History.vue'
import AdminDashboard from './components/AdminDashboard.vue'

export default {
  components: {
    GarbageClassifier,
    History,
    AdminDashboard
  },
  data() {
    return {
      activeIndex: 'admin',
      isLoggedIn: false,
      userRole: 'USER'
    }
  },
  mounted() {
    this.checkUser()
    window.addEventListener('storage', this.checkUser)
  },
  methods: {
    checkUser() {
      const user = JSON.parse(localStorage.getItem('user') || '{}')
      if (user.userId) {
        this.isLoggedIn = true
        this.userRole = user.role || 'USER'
        if (this.userRole === 'ADMIN') {
          this.activeIndex = 'admin'
        } else {
          this.activeIndex = 'classify'
        }
      } else {
        this.isLoggedIn = false
        this.userRole = 'USER'
        this.activeIndex = 'classify'
      }
    },
    handleSelect(key) {
      this.activeIndex = key
    },
    handleLogin(role) {
      this.isLoggedIn = true
      this.userRole = role || 'USER'
      if (this.userRole === 'ADMIN') {
        this.activeIndex = 'admin'
      } else {
        this.activeIndex = 'classify'
      }
    },
    handleLogout() {
      this.isLoggedIn = false
      this.userRole = 'USER'
      this.activeIndex = 'classify'
    }
  }
}
</script>

<style>
* { margin: 0; padding: 0; box-sizing: border-box; }
body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif; background: #f5f7fa; }
.el-menu { background: white; box-shadow: 0 2px 8px rgba(0,0,0,0.05); }
.content { min-height: calc(100vh - 60px); padding: 20px; }
</style>
