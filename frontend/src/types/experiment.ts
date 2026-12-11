export interface AttributeMappingDto {
  code: string
  originalName: string
}

export interface PreviewRowDto {
  originalIndex: number
  values: string[]
  decision: string
}

export interface DatasetUploadResponse {
  datasetId: string
  datasetName: string
  initialRowCount: number
  finalRowCount: number
  attributeCount: number
  originalDecisionHeader: string
  attributes: AttributeMappingDto[]
  exactDuplicatesRemoved: number
  inconsistentGroupsResolved: number
  inconsistentRowsRemoved: number
  wasConsistentInitially: boolean
  degenerate: boolean
  previewRows: PreviewRowDto[]
}

export interface PartitionRequest {
  subtableCount: number
  rowPercentage: number
  seed: number | null
}

export interface SubtableCharacteristics {
  index: number
  name: string
  rowCount: number
  attributeCount: number
  degenerate: boolean
  discerniblePairsCount: number
  decisionDistribution: Record<string, number>
}

export interface PartitionResponse {
  datasetId: string
  subtableCount: number
  rowPercentage: number
  usedSeed: number
  subtables: SubtableCharacteristics[]
}

export interface InductionStep {
  attributeCode: string
  attributeIndex: number
  newlySeparatedPairs: number
  remainingPairs: number
}

export interface SuperReductResult {
  attributes: string[]
  attributeIndices: number[]
  totalPairsCount: number
  steps: InductionStep[]
}

export interface SubtableReductSummary {
  subtableIndex: number
  subtableName: string
  rowCount: number
  localReduct: SuperReductResult
}

export interface ExperimentComparisonResult {
  subtableCount: number
  localResults: SubtableReductSummary[]
  sharedReduct: SuperReductResult
  sharedReductCardinality: number
  localReductsSumCardinality: number
  localReductsUnion: string[]
  localReductsUnionCardinality: number
  sharedSmallerThanSum: boolean
  sharedSmallerOrEqualUnion: boolean
  executionTimeMillis: number
}

export interface ApiErrorResponse {
  status: number
  error: string
  timestamp: string
}