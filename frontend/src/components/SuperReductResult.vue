<script setup lang="ts">
import { computed } from 'vue'
import MathFormula from './MathFormula.vue'
import type { ExperimentComparisonResult, InductionStep } from '../types/experiment'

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

function formatSetFormula(items: string[], prefix = ''): string {
  const setContent = items.length === 0 ? '\\emptyset' : `\\{ ${items.join(', ')} \\}`
  return prefix ? `${prefix} = ${setContent}` : setContent
}

function formatDuration(ms: number): string {
  if (ms === 0) {
    return '< 1 ms' 
  }
  if (ms < 10) {
    return `${ms.toFixed(2).replace('.', ',')} ms`
  }
  if (ms >= 1000) {
    return `${(ms / 1000).toFixed(2).replace('.', ',')} s`
  }
  return `${Math.round(ms)} ms`
}

function formatPartialReduct(steps: InductionStep[], upToIndex: number): string {
  const attrs = steps
    .slice(0, upToIndex + 1)
    .map((s) => s.attributeCode)
    .join(', ')
  return `\\{${attrs}\\}`
}
</script>

<template>
  <section class="card">
    <h2>3. Indukcja super-reduktów algorytmem <MathFormula formula="G_0 \ (\alpha = 0)" /></h2>

    <div class="controls-row">
      <button class="btn accent" :disabled="loading" @click="emit('induce')">
        Wyznacz redukty lokalne i super-redukt
      </button>
    </div>

    <div v-if="inductionResult" class="section-body">
      <div class="highlight-box">
        <h3>Super-redukt <MathFormula formula="\textit{(shared test)}"/> dla <MathFormula formula="\mathcal{D}" /></h3>
        <p class="reduct-list">
          <strong>
            <MathFormula :formula="formatSetFormula(inductionResult.sharedReduct.attributes, 'P')" />
          </strong>
        </p>
        <p class="meta-info">
          Liczność wspólnego super-reduktu:
          <strong><MathFormula :formula="`|P| = ${inductionResult.sharedReductCardinality}`" /></strong><br>
          Pary rozróżnialne
          <MathFormula :formula="`|Q(\\mathcal{D})| = ${inductionResult.sharedReduct.totalPairsCount}`" /><br>
          Czas obliczeń: {{ formatDuration(inductionResult.executionTimeMillis) }}
        </p>
      </div>

      <h3>Porównanie wyników</h3>
      <div class="comparison-bars">
        <div class="bar-row">
          <span class="bar-label">Wspólny super-redukt <MathFormula formula="|P|" /></span>
          <div class="bar-track">
            <div class="bar-fill shared" :style="{ width: barWidth(inductionResult.sharedReductCardinality) }"></div>
          </div>
          <strong class="bar-val">{{ inductionResult.sharedReductCardinality }}</strong>
        </div>

        <div class="bar-row">
          <span class="bar-label">Unia lokalnych reduktów <MathFormula formula="|\bigcup P_j|" /></span>
          <div class="bar-track">
            <div class="bar-fill union" :style="{ width: barWidth(inductionResult.localReductsUnionCardinality) }"></div>
          </div>
          <strong class="bar-val">{{ inductionResult.localReductsUnionCardinality }}</strong>
        </div>
      </div>

      <p
        class="hypothesis-status"
        :class="inductionResult.sharedReductCardinality < inductionResult.localReductsUnionCardinality ? 'ok' : 'warn'"
      >
        Wynik porównania:
        <strong><MathFormula :formula="`|P|`" /></strong>
        {{ ' ' }}
        <MathFormula
          :formula="inductionResult.sharedReductCardinality < inductionResult.localReductsUnionCardinality ? '<' : '='"
        />
        {{ ' ' }}
        <strong><MathFormula :formula="`|\\bigcup P_j|`" /></strong><br>
         Unia atrybutów lokalnych:
        <MathFormula :formula="formatSetFormula(inductionResult.localReductsUnion)" />
      </p>

      <h3>Lokalne super-redukty dla poszczególnych podtablic</h3>
      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>Podtablica</th>
              <th>Liczba wierszy</th>
              <th><MathFormula formula="|Q(D_j)|" /></th>
              <th>Lokalny redukt <MathFormula formula="P_j" /> (kolejność zachłanna)</th>
              <th><MathFormula formula="|P_j|" /></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in inductionResult.localResults" :key="item.subtableIndex">
              <td><strong><MathFormula :formula="item.subtableName" /></strong></td>
              <td>{{ item.rowCount }}</td>
              <td>{{ item.localReduct.totalPairsCount }}</td>
              <td>
                <span v-if="item.localReduct.attributes.length === 0" class="muted">
                  <MathFormula formula="\emptyset" /> (tablica zdegenerowana)
                </span>
                <span v-else>
                  <MathFormula :formula="formatSetFormula(item.localReduct.attributes)" />
                </span>
              </td>
              <td><strong>{{ item.localReduct.attributes.length }}</strong></td>
            </tr>
          </tbody>
        </table>
      </div>
      <!-- Przebieg iteracji dla super-reduktu P -->
      <details v-if="inductionResult.sharedReduct.steps.length > 0" class="details-block">
        <summary>
          Przebieg iteracji algorytmu <MathFormula formula="G_0" /> dla <MathFormula formula="\mathcal{D}" />
          ({{ inductionResult.sharedReduct.steps.length }} iteracji)
        </summary>
        <div class="table-wrapper">
          <table class="steps-table">
            <thead>
              <tr>
                <th>Iteracja</th>
                <th>Wybrany atrybut</th>
                <th>Nowo rozróżnione pary</th>
                <th>Pozostałe pary</th>
                <th>Aktualny zbiór <MathFormula formula="P^{(k)}" /></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(step, idx) in inductionResult.sharedReduct.steps" :key="step.attributeIndex">
                <td>{{ idx + 1 }}</td>
                <td><strong><MathFormula :formula="step.attributeCode" /></strong></td>
                <td>+{{ step.newlySeparatedPairs }}</td>
                <td :class="{ 'zero-pairs': step.remainingPairs === 0 }">
                  {{ step.remainingPairs }}
                </td>
                <td><MathFormula :formula="formatPartialReduct(inductionResult.sharedReduct.steps, idx)" /></td>
              </tr>
            </tbody>
          </table>
        </div>
      </details>

      <!-- Przebieg iteracji dla lokalnych reduktów P_1, ..., P_n -->
      <details class="details-block">
        <summary>Przebieg iteracji dla podtablic (<MathFormula formula="D_1, \dots, D_n" />)</summary>
        <div class="local-steps-list">
          <div
            v-for="sub in inductionResult.localResults"
            :key="sub.subtableIndex"
            class="local-step-card"
          >
            <h4>
              Podtablica <MathFormula :formula="`D_{${sub.subtableIndex}}`" />
              <span class="muted">
                (Pary początkowe: {{ sub.localReduct.totalPairsCount }})
              </span>
            </h4>

            <p v-if="sub.localReduct.steps.length === 0" class="muted">
              Tablica zdegenerowana (<MathFormula formula="|Q(D_j)| = 0" />) - brak iteracji.
            </p>

            <div v-else class="table-wrapper">
              <table class="steps-table">
                <thead>
                  <tr>
                    <th>Iteracja</th>
                    <th>Wybrany atrybut</th>
                    <th>Nowo rozróżnione pary</th>
                    <th>Pozostałe pary</th>
                    <th>Aktualny zbiór <MathFormula :formula="`P_{${sub.subtableIndex}}^{(k)}`" /></th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="(step, idx) in sub.localReduct.steps" :key="step.attributeIndex">
                    <td>{{ idx + 1 }}</td>
                    <td><strong><MathFormula :formula="step.attributeCode" /></strong></td>
                    <td>+{{ step.newlySeparatedPairs }}</td>
                    <td :class="{ 'zero-pairs': step.remainingPairs === 0 }">
                      {{ step.remainingPairs }}
                    </td>
                    <td><MathFormula :formula="formatPartialReduct(sub.localReduct.steps, idx)" /></td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </details>
    </div>
  </section>
</template>