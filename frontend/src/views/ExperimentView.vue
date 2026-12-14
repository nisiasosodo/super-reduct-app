<script setup lang="ts">
import { ref } from 'vue'
import { uploadDataset, partitionDataset, induceSuperReducts } from '../api/datasetApi'
import DatasetUpload from '../components/DatasetUpload.vue'
import HorizontalPartition from '../components/HorizontalPartition.vue'
import SuperReductResult from '../components/SuperReductResult.vue'
import type {
  DatasetUploadResponse,
  ExperimentComparisonResult,
  PartitionRequest,
  PartitionResponse
} from '../types/experiment'

const loading = ref<boolean>(false)
const errorMessage = ref<string>('')

const dataset = ref<DatasetUploadResponse | null>(null)
const partitionResult = ref<PartitionResponse | null>(null)
const inductionResult = ref<ExperimentComparisonResult | null>(null)


async function handleUpload(file: File): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  dataset.value = null
  partitionResult.value = null
  inductionResult.value = null

  try {
    dataset.value = await uploadDataset(file)
  } catch (err: unknown) {
    errorMessage.value = err instanceof Error ? err.message : 'Błąd podczas wczytywania pliku.'
  } finally {
    loading.value = false
  }
}

async function handlePartition(params: PartitionRequest): Promise<void> {
  if (!dataset.value) return

  loading.value = true
  errorMessage.value = ''
  partitionResult.value = null
  inductionResult.value = null

  try {
    partitionResult.value = await partitionDataset(dataset.value.datasetId, params)
  } catch (err: unknown) {
    errorMessage.value = err instanceof Error ? err.message : 'Błąd podczas podziału horyzontalnego.'
  } finally {
    loading.value = false
  }
}

async function handleInduce(): Promise<void> {
  if (!dataset.value || !partitionResult.value) return

  loading.value = true
  errorMessage.value = ''
  inductionResult.value = null

  try {
    inductionResult.value = await induceSuperReducts(dataset.value.datasetId)
  } catch (err: unknown) {
    errorMessage.value = err instanceof Error ? err.message : 'Błąd podczas indukcji super-reduktów.'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div>
    <div v-if="errorMessage" class="alert alert-error">
      <strong>Błąd:</strong> {{ errorMessage }}
    </div>

    <DatasetUpload
      :dataset="dataset"
      :loading="loading"
      @upload="handleUpload"
    />

    <HorizontalPartition
      v-if="dataset && !dataset.degenerate"
      :dataset-id="dataset.datasetId"
      :partition-result="partitionResult"
      :loading="loading"
      @partition="handlePartition"
    />

    <SuperReductResult
      v-if="partitionResult"
      :induction-result="inductionResult"
      :loading="loading"
      @induce="handleInduce"
    />
  </div>
</template>