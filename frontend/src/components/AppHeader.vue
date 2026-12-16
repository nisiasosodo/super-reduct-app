<script setup lang="ts">
const emit = defineEmits<{
  (e: 'reset'): void
}>()

</script>

<template>
  <header class="app-header">
    <div class="header-inner">
      <div class="brand"
           role="button"
           tabindex="0"
           title="Wróć do ekranu startowego"
           @click="emit('reset')"
           @keydown.enter.space.prevent="emit('reset')">
        <div class="brand-logo" aria-hidden="true">
        <svg width="22" height="22" viewBox="0 0 24 24" fill="none">
            <rect x="3" y="5" width="18" height="3" rx="1.5" fill="white" fill-opacity="0.5" />
            <rect x="6.5" y="10.5" width="11" height="3" rx="1.5" fill="white" fill-opacity="0.8" />
            <rect x="9.5" y="16" width="5" height="3" rx="1.5" fill="white" />
        </svg>
        </div>

        <div class="brand-text">
          <span class="brand-title">
            Super<span class="brand-title-accent">Reduct</span>
          </span>
          <p class="brand-subtitle">
            Indukcja super-reduktów z rozproszonych tablic decyzyjnych
          </p>
        </div>
      </div>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 40;
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid #e2e8f0;
}

.header-inner {
  max-width: 1120px;
  margin: 0 auto;
  padding: 0.85rem 1.5rem;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
}

.brand {
  display: flex;
  align-items: center;
  gap: 0.9rem;
  user-select: none;
}

.brand:hover .brand-logo {
  transform: translateY(-1px) scale(1.03);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.3),
    0 8px 20px -3px rgba(37, 99, 235, 0.4),
    0 3px 8px -1px rgba(79, 70, 229, 0.25);
}

.brand:focus-visible {
  outline: 2px solid #2563eb;
  outline-offset: 4px;
  border-radius: 12px;
}

.brand-logo {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: linear-gradient(135deg, #2563eb 0%, #4f46e5 60%, #312e81 100%);
  color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.25),
    0 6px 16px -3px rgba(37, 99, 235, 0.3),
    0 2px 6px -1px rgba(79, 70, 229, 0.2);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}
.brand-text {
  display: flex;
  flex-direction: column;
}

.brand-title {
  font-size: 1.24rem;
  font-weight: 800;
  letter-spacing: -0.03em;
  line-height: 1.15;
  color: #0f172a;
}

.brand-title-accent {
  background: linear-gradient(135deg, #2563eb 0%, #4f46e5 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.brand-subtitle {
  margin: 0.15rem 0 0;
  font-size: 0.81rem;
  color: #64748b;
}
</style>