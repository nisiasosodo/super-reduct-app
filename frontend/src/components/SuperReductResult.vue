<script setup lang="ts">
import { computed } from 'vue'
import type { ExperimentComparisonResult } from '../types/experiment'

const props = defineProps<{
  inductionResult: ExperimentComparisonResult | null
  loading: boolean
}>()

const emit = defineEmits<{
  (e: 'induce'): void
}>()

const maxCardinality = computed<number>(() => {
  if (!props.inductionResult) return 1
  return Math.max(
    props.inductionResult.sharedReductCardinality,
    props.inductionResult.localReductsUnionCardinality,
    1
  )
})

function barWidth(value: number): string {
  return `${Math.round((value / maxCardinality.value) * 100)}%`
}
</script>

<template>
  <section class="card">
    <h2>3. Indukcja super-reduktów algorytmem G<sub>0</sub> (α = 0)</h2>

    <div class="controls-row">
      <button class="btn accent" :disabled="loading" @click="emit('induce')">
        Wyznacz lokalne i wspólny super-redukt
      </button>
    </div>

    <div v-if="inductionResult" class="section-body">
      <div class="highlight-box">
        <h3>Wspólny super-redukt (shared test) dla D</h3>
        <p class="reduct-list">
          <strong>P = { {{ inductionResult.sharedReduct.attributes.join(', ') }} }</strong>
        </p>
        <p class="meta-info">
          Liczność wspólnego super-reduktu: <strong>|P| = {{ inductionResult.sharedReductCardinality }}</strong>
          • Pary rozróżnialne |Q(D)| = {{ inductionResult.sharedReduct.totalPairsCount }}
          • Czas obliczeń: {{ inductionResult.executionTimeMillis }} ms
        </p>
      </div>

      <h3>Porównanie liczności</h3>
      <div class="comparison-bars">
        <div class="bar-row">
          <span class="bar-label">Wspólny super-redukt |P|</span>
          <div class="bar-track">
            <div class="bar-fill shared" :style="{ width: barWidth(inductionResult.sharedReductCardinality) }"></div>
          </div>
          <strong class="bar-val">{{ inductionResult.sharedReductCardinality }}</strong>
        </div>

        <div class="bar-row">
          <span class="bar-label">Unia lokalnych reduktów |⋃ P<sub>j</sub>|</span>
          <div class="bar-track">
            <div class="bar-fill union" :style="{ width: barWidth(inductionResult.localReductsUnionCardinality) }"></div>
          </div>
          <strong class="bar-val">{{ inductionResult.localReductsUnionCardinality }}</strong>
        </div>
      </div>

      <p class="hypothesis-status" :class="inductionResult.sharedReductCardinality < inductionResult.localReductsUnionCardinality ? 'ok' : 'warn'">
        Wynik porównania:
        <strong>|P| = {{ inductionResult.sharedReductCardinality }}</strong>
        {{ inductionResult.sharedReductCardinality < inductionResult.localReductsUnionCardinality ? '<' : '=' }}
        <strong>|⋃ P<sub>j</sub>| = {{ inductionResult.localReductsUnionCardinality }}</strong>
        — unia atrybutów lokalnych:
        <code>{ {{ inductionResult.localReductsUnion.join(', ') }} }</code>.
      </p>

      <h3>Lokalne super-redukty dla poszczególnych podtablic</h3>
      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>Podtablica</th>
              <th>Liczba wierszy</th>
              <th>Pary |Q(D<sub>j</sub>)|</th>
              <th>Wyznaczony super-redukt P<sub>j</sub> (kolejność zachłanna)</th>
              <th>Liczność |P<sub>j</sub>|</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in inductionResult.localResults" :key="item.subtableIndex">
              <td><strong>{{ item.subtableName }}</strong></td>
              <td>{{ item.rowCount }}</td>
              <td>{{ item.localReduct.totalPairsCount }}</td>
              <td>
                <span v-if="item.localReduct.attributes.length === 0" class="muted">
                  ∅ (tablica zdegenerowana)
                </span>
                <span v-else>
                  { {{ item.localReduct.attributes.join(', ') }} }
                </span>
              </td>
              <td><strong>{{ item.localReduct.attributes.length }}</strong></td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </section>
</template>