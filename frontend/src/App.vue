<script setup lang="ts">
import AppHeader from './components/AppHeader.vue'
import AppFooter from './components/AppFooter.vue'
import ExperimentView from './views/ExperimentView.vue'

</script>

<template>
  <div class="app-shell">
    <AppHeader />

    <main class="app-main">
      <ExperimentView />
    </main>

    <AppFooter />
  </div>
</template>
