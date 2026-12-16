<script setup lang="ts">
import { ref } from 'vue'
import {
  UploadCloud,
  FileSpreadsheet,
  X,
  Info,
  AlertCircle
} from '@lucide/vue'
import MathFormula from './MathFormula.vue'
import type { DatasetUploadResponse } from '../types/experiment'

defineProps<{
  dataset: DatasetUploadResponse | null
  loading: boolean
}>()

const emit = defineEmits<{
  (e: 'upload', file: File): void
}>()

const fileInputRef = ref<HTMLInputElement | null>(null)
const isDragging = ref(false)
const validationError = ref<string | null>(null)
const selectedFile = ref<File | null>(null)
const hoveredCol = ref<string | null>(null)

function triggerFileDialog(): void {
  fileInputRef.value?.click()
}

function validateAndSetFile(file: File | undefined): void {
  validationError.value = null
  if (!file) return

  if (!file.name.toLowerCase().endsWith('.csv')) {
    validationError.value = 'Nieprawidłowy format pliku. Wybierz plik z rozszerzeniem .csv.'
    selectedFile.value = null
    return
  }

  selectedFile.value = file
}

function onFileChange(event: Event): void {
  const target = event.target as HTMLInputElement
  const files = target.files
  selectedFile.value = files && files.length > 0 ? files[0] : null
}

function onFileDrop(event: DragEvent): void {
  isDragging.value = false
  validateAndSetFile(event.dataTransfer?.files?.[0])
}

function clearSelectedFile(): void {
  selectedFile.value = null
  validationError.value = null
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}

function formatFileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}

function submitUpload(): void {
  if (selectedFile.value) {
    emit('upload', selectedFile.value)
  }
}
</script>

<template>
  <section class="card">
    <div class="upload-header">
      <h2>1. Wczytanie i weryfikacja tablicy wejściowej (.csv)</h2>
      <span class="format-badge">
        <Info :size="14" />
        <span>Ostatnia kolumna jest traktowana jako decyzja <MathFormula formula="d" /></span>
      </span>
    </div>

    <input
      ref="fileInputRef"
      type="file"
      accept=".csv,text/csv"
      class="sr-only"
      @change="onFileChange"
    />

    <!--drag&drop-->
    <div
      v-if="!selectedFile"
      class="dropzone"
      :class="{ 'dropzone--active': isDragging, 'dropzone--disabled': loading }"
      role="button"
      tabindex="0"
      @click="triggerFileDialog"
      @keydown.enter.space.prevent="triggerFileDialog"
      @dragover.prevent="isDragging = true"
      @dragleave.prevent="isDragging = false"
      @drop.prevent="onFileDrop"
    >
      <div class="dropzone-icon">
        <UploadCloud :size="26" />
      </div>
      <p class="dropzone-title">
        Przeciągnij plik <strong>.csv</strong> tutaj lub <span class="dropzone-link">wybierz z dysku</span>
      </p>
      <p class="dropzone-hint">
        Atrybuty warunkowe zostaną zakodowane jako <MathFormula formula="f_1, \dots, f_m" />, a duplikaty i niespójności usunięte.
      </p>
    </div>

    <!-- karta pliku .csv -->
    <div v-else class="selected-file-card">
      <div class="file-info">
        <div class="file-icon">
          <FileSpreadsheet :size="22" />
        </div>
        <div class="file-meta">
          <span class="file-name">{{ selectedFile.name }}</span>
          <span class="file-size">{{ formatFileSize(selectedFile.size) }}</span>
        </div>
      </div>

      <button
        type="button"
        class="btn-icon-remove"
        title="Usuń wybrany plik"
        :disabled="loading"
        @click="clearSelectedFile"
      >
        <X :size="18" />
      </button>
    </div>

    <p v-if="validationError" class="validation-error">
      <AlertCircle :size="16" />
      {{ validationError }}
    </p>

    <div class="upload-actions">
      <button
        type="button"
        class="btn primary"
        :disabled="loading || !selectedFile"
        @click="submitUpload"
      >
        {{ loading ? 'Przetwarzanie...' : 'Wczytaj i zweryfikuj' }}
      </button>
    </div>


    <div v-if="dataset" class="section-body">
      <div class="stats-grid">
        <div class="stat-box">
          <span class="stat-label">Wiersze (przed / po)</span>
          <span class="stat-value">{{ dataset.initialRowCount }} / {{ dataset.finalRowCount }}</span>
        </div>
        <div class="stat-box">
          <span class="stat-label">Atrybuty warunkowe (<MathFormula formula="m" />)</span>
          <span class="stat-value">{{ dataset.attributeCount }}</span>
        </div>
        <div class="stat-box">
          <span class="stat-label">Spójność wejściowa</span>
          <span class="stat-value" :class="dataset.wasConsistentInitially ? 'ok' : 'warn'">
            {{ dataset.wasConsistentInitially ? 'Tak (spójna)' : 'Nie (oczyszczono)' }}
          </span>
        </div>
        <div class="stat-box">
          <span class="stat-label">Usunięte duplikaty / niespójności</span>
          <span class="stat-value">
            {{ dataset.exactDuplicatesRemoved }} / {{ dataset.inconsistentRowsRemoved }}
            <small v-if="dataset.inconsistentGroupsResolved > 0">
              ({{ dataset.inconsistentGroupsResolved }} gr.)
            </small>
          </span>
        </div>
      </div>

      <div v-if="dataset.degenerate" class="alert alert-error">
        Tablica po oczyszczeniu jest zdegenerowana (wszystkie wiersze mają tę samą decyzję). Wybierz inny plik.
      </div>

      <details class="details-block">
        <summary>
          Kodowanie atrybutów (<MathFormula :formula="`f_1, \\dots, f_{${dataset.attributeCount}}, d`" />)
        </summary>
        <div class="mapping-chips">
          <span v-for="attr in dataset.attributes" :key="attr.code" class="chip">
            <strong><MathFormula :formula="attr.code" /></strong>: {{ attr.originalName }}
          </span>
          <span class="chip decision-chip">
            <strong><MathFormula formula="d" /></strong>: {{ dataset.originalDecisionHeader }}
          </span>
        </div>
      </details>

      <details class="details-block">
        <summary>Podgląd oczyszczonej tablicy (pierwsze {{ dataset.previewRows.length }} wierszy)</summary>
        <div class="table-wrapper">
          <table class="preview-table" @mouseleave="hoveredCol = null">
            <thead>
              <tr>
                <th><MathFormula formula="U \setminus A" /></th>
                <th
                  v-for="attr in dataset.attributes"
                  :key="attr.code"
                  :title="attr.originalName"
                  :class="{ 'col-hover': hoveredCol === attr.code }"
                  @mouseenter="hoveredCol = attr.code"
                >
                  <MathFormula :formula="attr.code" />
                </th>
                <th
                  :title="dataset.originalDecisionHeader"
                  :class="{ 'col-hover': hoveredCol === 'd' }"
                  @mouseenter="hoveredCol = 'd'"
                >
                  <MathFormula formula="d" />
                </th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in dataset.previewRows" :key="row.originalIndex">
                <td class="object-cell" @mouseenter="hoveredCol = null">
                  <strong><MathFormula :formula="`x_{${row.originalIndex + 1}}`" /></strong>
                </td>
                <td
                  v-for="(val, idx) in row.values"
                  :key="idx"
                  :class="{ 'col-hover': hoveredCol === dataset.attributes[idx]?.code }"
                  @mouseenter="hoveredCol = dataset.attributes[idx]?.code ?? null"
                >
                  {{ val }}
                </td>
                <td
                  :class="{ 'col-hover': hoveredCol === 'd' }"
                  @mouseenter="hoveredCol = 'd'"
                >
                  <strong>{{ row.decision }}</strong>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </details>
    </div>
  </section>
</template>