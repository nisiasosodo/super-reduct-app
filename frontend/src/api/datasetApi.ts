import type {
  ApiErrorResponse,
  DatasetUploadResponse,
  ExperimentComparisonResult,
  PartitionRequest,
  PartitionResponse
} from '../types/experiment'

const API_BASE = import.meta.env.PROD
  ? '/api/datasets'
  : 'http://localhost:8080/api/datasets'

async function parseJsonResponse<T>(response: Response, fallbackMessage: string): Promise<T> {
  const data = (await response.json().catch(() => ({}))) as Partial<ApiErrorResponse> & T
  if (!response.ok) {
    throw new Error(data.error || fallbackMessage)
  }
  return data as T
}

export async function uploadDataset(file: File): Promise<DatasetUploadResponse> {
  const formData = new FormData()
  formData.append('file', file)

  const response = await fetch(`${API_BASE}/upload`, {
    method: 'POST',
    body: formData
  })

  return parseJsonResponse<DatasetUploadResponse>(response, 'Błąd podczas wczytywania pliku CSV.')
}

export async function partitionDataset(
  datasetId: string,
  payload: PartitionRequest
): Promise<PartitionResponse> {
  const response = await fetch(`${API_BASE}/${datasetId}/partition`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  })

  return parseJsonResponse<PartitionResponse>(response, 'Błąd podczas podziału horyzontalnego.')
}

export function getSubtableExportUrl(datasetId: string, subtableIndex: number): string {
  return `${API_BASE}/${datasetId}/subtables/${subtableIndex}/export`
}

export async function induceSuperReducts(datasetId: string): Promise<ExperimentComparisonResult> {
  const response = await fetch(`${API_BASE}/${datasetId}/induce`, {
    method: 'POST'
  })

  return parseJsonResponse<ExperimentComparisonResult>(response, 'Błąd podczas indukcji super-reduktów.')
}