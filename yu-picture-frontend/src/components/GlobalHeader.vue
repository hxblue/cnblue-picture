<template>
  <div id="globalHeader">
    <a-row :wrap="false" align="middle">
      <a-col flex="0 1 240px">
        <router-link to="/">
          <div class="title-bar">
            <img class="logo" src="../assets/logo.png" alt="logo" />
            <div class="title">Chenblue云图库</div>
          </div>
        </router-link>
      </a-col>
      <a-col flex="auto">
        <a-menu
          v-model:selectedKeys="current"
          mode="horizontal"
          :items="items"
          @click="doMenuClick"
        />
      </a-col>
      <!-- 用户信息展示栏 -->
      <a-col flex="0 0 96px">
        <div class="user-login-status">
          <div v-if="loginUserStore.loginUser.id">
            <a-dropdown>
              <a-space>
                <a-avatar :src="loginUserStore.loginUser.userAvatar" />
                {{ loginUserStore.loginUser.userName ?? '无名' }}
              </a-space>
              <template #overlay>
                <a-menu>
                  <a-menu-item>
                    <router-link to="/my_space">
                      <UserOutlined />
                      我的空间
                    </router-link>
                  </a-menu-item>
                  <a-menu-item @click="doLogout">
                    <LogoutOutlined />
                    退出登录
                  </a-menu-item>
                </a-menu>
              </template>
            </a-dropdown>
          </div>
          <div v-else>
            <a-button type="primary" href="/user/login">登录</a-button>
          </div>
        </div>
      </a-col>
    </a-row>
  </div>
</template>
<script lang="ts" setup>
import { computed, h, ref } from 'vue'
import { HomeOutlined, LogoutOutlined, UserOutlined } from '@ant-design/icons-vue'
import { message } from 'ant-design-vue'
import type { MenuProps } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import { useLoginUserStore } from '@/stores/useLoginUserStore.ts'
import { userLogoutUsingPost } from '@/api/userController.ts'

const loginUserStore = useLoginUserStore()
const PERSONAL_WEBSITE_URL = 'https://www.chblue.cc/'

// 未经过滤的菜单项
const originItems = [
  {
    key: '/',
    icon: () => h(HomeOutlined),
    label: '主页',
    title: '主页',
  },
  {
    key: '/add_picture',
    label: '创建图片',
    title: '创建图片',
  },
  {
    key: '/admin/userManage',
    label: '用户管理',
    title: '用户管理',
  },
  {
    key: '/admin/pictureManage',
    label: '图片管理',
    title: '图片管理',
  },
  {
    key: '/admin/spaceManage',
    label: '空间管理',
    title: '空间管理',
  },
  {
    key: '/admin/tagManage',
    label: '标签管理',
    title: '标签管理',
  },
  {
    key: '/admin/categoryManage',
    label: '分类管理',
    title: '分类管理',
  },
  {
    key: PERSONAL_WEBSITE_URL,
    label: '个人主页',
    title: '个人主页',
  },
]

// 根据权限过滤菜单项
const filterMenus = (menus = [] as MenuProps['items']) => {
  return menus?.filter((menu) => {
    const key = String(menu?.key ?? '')
    // 管理员才能看到 /admin 开头的菜单
    if (key.startsWith('/admin')) {
      const loginUser = loginUserStore.loginUser
      if (!loginUser || loginUser.userRole !== 'admin') {
        return false
      }
    }
    return true
  })
}

// 展示在菜单的路由数组
const items = computed(() => filterMenus(originItems))

const router = useRouter()
// 当前要高亮的菜单项
const current = ref<string[]>([])
// 监听路由变化，更新高亮菜单项
router.afterEach((to, from, next) => {
  current.value = [to.path]
})

// 路由跳转事件
const doMenuClick: MenuProps['onClick'] = ({ key }) => {
  const menuKey = String(key)
  if (menuKey.startsWith('http')) {
    window.open(menuKey, '_blank', 'noopener,noreferrer')
    return
  }
  router.push({
    path: menuKey,
  })
}

// 用户注销
const doLogout = async () => {
  const res = await userLogoutUsingPost()
  if (res.data.code === 0) {
    loginUserStore.setLoginUser({
      userName: '未登录',
    })
    message.success('退出登录成功')
    await router.push('/user/login')
  } else {
    message.error('退出登录失败，' + res.data.message)
  }
}
</script>

<style scoped>
#globalHeader {
  max-width: 1500px;
  margin: 0 auto;
}

#globalHeader .title-bar {
  display: flex;
  align-items: center;
  min-width: 0;
}

.title {
  overflow: hidden;
  color: #1d201f;
  font-size: 18px;
  font-weight: 800;
  letter-spacing: 0;
  margin-left: 16px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.logo {
  width: 42px;
  height: 42px;
  border-radius: 8px;
  box-shadow: 0 8px 20px rgba(31, 35, 33, 0.12);
  object-fit: cover;
}

.user-login-status {
  display: flex;
  justify-content: flex-end;
}

#globalHeader :deep(.ant-menu-horizontal) {
  justify-content: center;
  background: transparent;
  border-bottom: none;
  line-height: 46px;
}

#globalHeader :deep(.ant-menu-item) {
  height: 46px;
  margin-inline: 3px;
  padding-inline: 15px;
  color: #4f5753;
  border-radius: 8px;
}

#globalHeader :deep(.ant-menu-item:hover),
#globalHeader :deep(.ant-menu-item-selected) {
  color: #1f6f78;
  background: rgba(31, 111, 120, 0.08);
}

#globalHeader :deep(.ant-menu-item::after) {
  display: none;
}

#globalHeader :deep(.ant-btn-primary) {
  background: #1f6f78;
  border-color: #1f6f78;
  box-shadow: none;
}

@media (max-width: 860px) {
  #globalHeader :deep(.ant-row) {
    gap: 12px;
    padding: 10px 0;
  }

  #globalHeader :deep(.ant-col:nth-child(2)) {
    min-width: 0;
  }

  .title {
    font-size: 16px;
  }
}

@media (max-width: 520px) {
  #globalHeader :deep(.ant-row) {
    gap: 6px;
  }

  #globalHeader :deep(.ant-col:first-child) {
    flex-basis: 166px !important;
  }

  #globalHeader :deep(.ant-col:last-child) {
    flex-basis: 64px !important;
  }

  #globalHeader :deep(.ant-menu-horizontal) {
    min-width: 48px;
  }

  .logo {
    width: 40px;
    height: 40px;
  }

  .title {
    margin-left: 12px;
  }
}
</style>
