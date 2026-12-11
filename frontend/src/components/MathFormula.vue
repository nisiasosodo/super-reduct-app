<script setup lang="ts">
import { computed } from 'vue'
import katex from 'katex'

const props = defineProps<{
  formula: string
  displayMode?: boolean
}>()

const renderedHtml = computed<string>(() => {
  const normalizedFormula = props.formula.replace(/_([a-zA-Z0-9]+)/g, '_{$1}')

  return katex.renderToString(normalizedFormula, {
    throwOnError: false,
    displayMode: props.displayMode ?? false
  })
})
</script>

<template>
  <span v-html="renderedHtml" />
</template>