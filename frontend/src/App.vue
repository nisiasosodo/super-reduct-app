<script setup lang="ts">
import { ref } from 'vue'
import AppHeader from './components/AppHeader.vue'
import AppFooter from './components/AppFooter.vue'
import ExperimentView from './views/ExperimentView.vue'

const resetKey = ref(0)
</script>

<template>
  <div class="app-shell">
    <AppHeader @reset="resetKey++" />

    <main class="app-main">
      <ExperimentView :key="resetKey" />
    </main>

    <AppFooter />
  </div>
</template>
