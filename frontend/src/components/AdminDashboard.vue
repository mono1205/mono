<template>
  <div class="admin-container">
    <div class="admin-header">
      <h1>🔧 管理后台</h1>
      <div class="header-actions">
        <span class="admin-user">👤 {{ username }}</span>
        <button @click="logout" class="btn-logout">退出</button>
      </div>
    </div>

    <!-- 统计 -->
    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-number">{{ stats.userCount }}</div>
        <div class="stat-label">用户总数</div>
      </div>
      <div class="stat-card">
        <div class="stat-number">{{ stats.recordCount }}</div>
        <div class="stat-label">识别记录</div>
      </div>
    </div>

    <!-- Tab切换 -->
    <div class="tabs">
      <button class="tab-btn" :class="{ active: activeTab === 'users' }" @click="activeTab = 'users'">👥 用户管理</button>
      <button class="tab-btn" :class="{ active: activeTab === 'records' }" @click="activeTab = 'records'">📋 识别记录</button>
    </div>

    <!-- 用户列表 -->
    <div v-if="activeTab === 'users'" class="table-container">
      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>用户名</th>
            <th>邮箱</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="user in users" :key="user.id">
            <td>{{ user.id }}</td>
            <td>{{ user.username }}</td>
            <td>{{ user.email || '-' }}</td>
            <td><button @click="deleteUser(user.id)" class="btn-danger">删除</button></td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 识别记录 -->
    <div v-if="activeTab === 'records'" class="table-container">
      <table>
        <thead>
          <tr>
            <th>物品</th>
            <th>分类</th>
            <th>置信度</th>
            <th>用户ID</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="record in records" :key="record.id">
            <td>{{ record.itemName }}</td>
            <td><span class="category-tag" :class="record.category">{{ record.category }}</span></td>
            <td>{{ (record.confidence * 100).toFixed(2) }}%</td>
            <td>{{ record.userId || '-' }}</td>
            <td><button @click="deleteRecord(record.id)" class="btn-danger">删除</button></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script>
import axios from 'axios'

const API_BASE_URL = 'http://192.168.43.220:8080/api'

export default {
  data() {
    return {
      username: '',
      activeTab: 'users',
      users: [],
      records: [],
      stats: { userCount: 0, recordCount: 0 }
    }
  },
  mounted() {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    this.username = user.username || '管理员'
    this.loadStats()
    this.loadUsers()
    this.loadRecords()
  },
  methods: {
    async loadStats() {
      try {
        const res = await axios.get(`${API_BASE_URL}/admin/stats`)
        if (res.data.code === 200) {
          this.stats = res.data.data
        }
      } catch (e) {
        console.error('加载统计失败', e)
      }
    },
    async loadUsers() {
      try {
        const res = await axios.get(`${API_BASE_URL}/admin/users`)
        if (res.data.code === 200) {
          this.users = res.data.data
        }
      } catch (e) {
        console.error('加载用户失败', e)
      }
    },
    async loadRecords() {
      try {
        const res = await axios.get(`${API_BASE_URL}/admin/records`)
        if (res.data.code === 200) {
          this.records = res.data.data
        }
      } catch (e) {
        console.error('加载记录失败', e)
      }
    },
    async deleteUser(id) {
      if (!confirm('确定要删除该用户吗？')) return
      try {
        await axios.delete(`${API_BASE_URL}/admin/users/${id}`)
        alert('删除成功')
        this.loadUsers()
        this.loadStats()
      } catch (e) {
        alert('删除失败')
      }
    },
    async deleteRecord(id) {
      if (!confirm('确定要删除该记录吗？')) return
      try {
        await axios.delete(`${API_BASE_URL}/admin/records/${id}`)
        alert('删除成功')
        this.loadRecords()
        this.loadStats()
      } catch (e) {
        alert('删除失败')
      }
    },
    logout() {
      localStorage.removeItem('user')
      window.location.href = '/'
    }
  }
}
</script>

<style scoped>
.admin-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.admin-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: white;
  padding: 16px 24px;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.08);
  margin-bottom: 24px;
}

.admin-header h1 {
  font-size: 24px;
  color: #333;
  margin: 0;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.admin-user {
  color: #666;
}

.btn-logout {
  padding: 6px 16px;
  background: #f56c6c;
  color: white;
  border: none;
  border-radius: 20px;
  cursor: pointer;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
  margin-bottom: 24px;
}

.stat-card {
  background: white;
  padding: 24px;
  border-radius: 12px;
  text-align: center;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

.stat-number {
  font-size: 36px;
  font-weight: bold;
  color: #409eff;
}

.stat-label {
  color: #666;
  font-size: 14px;
  margin-top: 8px;
}

.tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.tab-btn {
  padding: 10px 24px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  background: #f5f7fa;
  color: #666;
  font-size: 14px;
}

.tab-btn.active {
  background: #409eff;
  color: white;
}

.table-container {
  background: white;
  border-radius: 12px;
  padding: 16px;
  overflow-x: auto;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

table {
  width: 100%;
  border-collapse: collapse;
}

th, td {
  padding: 12px 16px;
  text-align: left;
  border-bottom: 1px solid #f0f0f0;
}

th {
  background: #f8f9fa;
  font-weight: 600;
  color: #333;
}

.category-tag {
  padding: 2px 10px;
  border-radius: 20px;
  font-size: 12px;
  color: white;
}
.category-tag.可回收物 { background: #409eff; }
.category-tag.有害垃圾 { background: #f56c6c; }
.category-tag.厨余垃圾 { background: #67c23a; }
.category-tag.其他垃圾 { background: #909399; }

.btn-danger {
  padding: 4px 12px;
  background: #f56c6c;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}
</style>
