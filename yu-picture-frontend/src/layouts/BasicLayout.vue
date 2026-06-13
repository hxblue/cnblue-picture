<template>
  <div id="basicLayout">
    <a-layout class="layout-shell">
      <a-layout-header class="header">
        <GlobalHeader />
      </a-layout-header>
      <a-layout class="main-layout">
        <GlobalSider v-if="showSider" class="sider" />
        <a-layout-content class="content" :class="{ 'home-content': !showSider }">
          <router-view />
        </a-layout-content>
      </a-layout>
      <a-layout-footer class="footer">
        <a href="https://www.chblue.cc/" target="_blank">
          Chenblue 个人主页
        </a>
      </a-layout-footer>
    </a-layout>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import GlobalHeader from '@/components/GlobalHeader.vue'
import GlobalSider from "@/components/GlobalSider.vue";

const route = useRoute()
const showSider = computed(() => route.path !== '/')
</script>

<style scoped>
#basicLayout {
  min-height: 100vh;
  color: #1f2422;
  background:
    linear-gradient(180deg, rgba(31, 111, 120, 0.06), transparent 280px),
    #f6f7f5;
}

#basicLayout :global(html),
#basicLayout :global(body) {
  overflow-x: hidden;
}

#basicLayout :deep(.ant-layout) {
  background: transparent;
}

#basicLayout .layout-shell {
  min-height: 100vh;
}

#basicLayout .main-layout {
  width: 100%;
}

#basicLayout .header {
  position: sticky;
  top: 0;
  z-index: 20;
  height: 68px;
  padding-inline: clamp(18px, 3vw, 44px);
  background: rgba(255, 255, 255, 0.86);
  border-bottom: 1px solid rgba(31, 35, 33, 0.1);
  backdrop-filter: blur(18px);
  color: unset;
  line-height: 68px;
}

#basicLayout .sider {
  padding-top: 22px;
  background: transparent;
  border-right: 1px solid rgba(31, 35, 33, 0.08);
}

#basicLayout :deep(.ant-menu-root) {
  border-bottom: none !important;
  border-inline-end: none !important;
}

#basicLayout .content {
  width: 100%;
  max-width: 1540px;
  min-height: calc(100vh - 132px);
  padding: 24px clamp(18px, 3vw, 48px) 58px;
  margin: 0 auto;
  background: transparent;
}

#basicLayout .home-content {
  max-width: none;
  padding: 34px clamp(32px, 5vw, 72px) 68px;
}

#basicLayout .footer {
  padding: 18px;
  color: #757d79;
  background: rgba(255, 255, 255, 0.7);
  border-top: 1px solid rgba(31, 35, 33, 0.08);
  text-align: center;
}

#basicLayout .footer a {
  color: #1f6f78;
  font-weight: 650;
}

@media (max-width: 768px) {
  #basicLayout .header {
    height: auto;
    min-height: 68px;
    line-height: normal;
  }

  #basicLayout .content {
    padding: 18px 16px 44px;
  }
}

@media (max-width: 520px) {
  #basicLayout .header {
    padding-inline: 8px;
  }
}
</style>
