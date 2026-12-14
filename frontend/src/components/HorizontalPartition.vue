<script setup lang="ts">
import { ref } from 'vue'
import { getSubtableExportUrl } from '../api/datasetApi'
import MathFormula from './MathFormula.vue'
import type { PartitionRequest, PartitionResponse } from '../types/experiment'
import { Copy, Check } from '@lucide/vue'

defineProps<{
  datasetId: string
  partitionResult: PartitionResponse | null
  loading: boolean
}>()

const emit = defineEmits<{
  (e: 'partition', payload: PartitionRequest): void
}>()

const allowedSubtableCounts = [2, 3, 4, 5, 6, 7, 8, 9, 10] as const
const allowedPercentages = [30, 40, 50, 60] as const

const subtableCount = ref<number>(4)
const rowPercentage = ref<number>(30)
const seedInput = ref<string>('')

const copied = ref<boolean>(false)

function submitPartition(): void {
  emit('partition', {
    subtableCount: Number(subtableCount.value),
    rowPercentage: Number(rowPercentage.value),
    seed: seedInput.value !== '' ? Number(seedInput.value) : null
  })
}

async function copySeed(seed: number | string | null | undefined): Promise<void> {
  if (seed === null || seed === undefined) return
  await navigator.clipboard.writeText(String(seed))
  copied.value = true
  setTimeout(() => {
    copied.value = false
  }, 1500)
}

</script>

<template>
  <section class="card">
    <h2>2. Podział horyzontalny na tablicę rozproszoną <MathFormula formula="\mathcal{D} = (D_1, \dots, D_n)" /></h2>

    <div class="controls-row">
      <label class="field">
        <span>Liczba podtablic (<MathFormula formula="n" />):</span>
        <select v-model="subtableCount">
          <option v-for="n in allowedSubtableCounts" :key="n" :value="n">{{ n }}</option>
        </select>
      </label>

      <label class="field">
        <span>Rozmiar podtablicy (% wierszy):</span>
        <select v-model="rowPercentage">
          <option v-for="p in allowedPercentages" :key="p" :value="p">{{ p }}%</option>
        </select>
      </label>

      <label class="field">
        <span>Seed losowania (opcjonalnie):</span>
        <input v-model="seedInput" type="number" placeholder="losowy" />
      </label>

      <button class="btn primary" :disabled="loading" @click="submitPartition">
        Generuj podtablice
      </button>
    </div>

    <div v-if="partitionResult" class="section-body">
      <p class="meta-info">
        Wygenerowano <strong>{{ partitionResult.subtableCount }}</strong> podtablic po
        <strong>{{ partitionResult.rowPercentage }}%</strong> wierszy
        (użyty seed: <code>{{ partitionResult.usedSeed }}</code>)
        <button
          type="button"
          class="copy-btn"
          :class="{ 'is-copied': copied }"
          :title="copied ? 'Skopiowano!' : 'Kopiuj seed do schowka'"
          @click="copySeed(partitionResult.usedSeed)"
        >
          <Copy v-if="!copied" :size="15" />
          <Check v-else :size="15" />
          <span v-if="copied">Skopiowano</span>
        </button>
      </p>

      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>Podtablica</th>
              <th>Liczba wierszy <MathFormula formula="|U_j|" /></th>
              <th>Pary rozróżnialne <MathFormula formula="|Q(D_j)|" /></th>
              <th>Rozkład klas decyzyjnych</th>
              <th>Status</th>
              <th>Eksport</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="sub in partitionResult.subtables" :key="sub.index">
              <td><strong><MathFormula :formula="sub.name" /></strong></td>
              <td>{{ sub.rowCount }}</td>
              <td>{{ sub.discerniblePairsCount }}</td>
              <td>
                <span v-for="(count, cls) in sub.decisionDistribution" :key="cls" class="badge">
                  {{ cls }}: {{ count }}
                </span>
              </td>
              <td>
                <span :class="sub.degenerate ? 'warn' : 'ok'">
                  {{ sub.degenerate ? 'Zdegenerowana' : 'Niezdegenerowana' }}
                </span>
              </td>
              <td>
                <a
                  class="btn small"
                  :href="getSubtableExportUrl(datasetId, sub.index)"
                  :download="`${sub.name}.csv`"
                >
                  Pobierz CSV
                </a>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </section>
</template>