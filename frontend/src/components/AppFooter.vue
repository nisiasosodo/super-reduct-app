<script setup lang="ts">
import { GraduationCap } from '@lucide/vue'
</script>

<template>
  <footer class="app-footer">
    <div class="footer-inner">
      <div class="footer-thesis">
        <GraduationCap :size="16" class="footer-icon" />
        <span>
          Praca inżynierska: <strong>„Projekt i realizacja aplikacji do indukcji super-reduktów”</strong>
        </span>
      </div>

      <div class="footer-info">
        <span>Dominika Jarosz</span>
        <span class="separator">•</span>
        2026
      </div>
    </div>
  </footer>
</template>

<style scoped>
.app-footer {
  margin-top: auto;
  background: #f8fafc;
  border-top: 1px solid #e2e8f0;
  color: #64748b;
  font-size: 0.82rem;
}

.footer-inner {
  max-width: 1120px;
  margin: 0 auto;
  padding: 1rem 1.5rem;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
}

.footer-thesis {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  color: #475569;
}

.footer-thesis strong {
  font-weight: 600;
  color: #1e293b;
}

.footer-icon {
  color: #2563eb;
  flex-shrink: 0;
}

.footer-info {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.separator {
  color: #cbd5e1;
}
</style>