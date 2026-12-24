import axios, { type AxiosError } from 'axios';
import { store } from '../app/store';

export interface ApiProblemError {
  type: string;
  title: string;
  status: number;
  detail: string;
  errorCode: string;
  correlationId?: string;
  timestamp: string;
  fieldErrors?: Array<{ field: string; message: string }>;
}

const baseURL = import.meta.env.VITE_API_BASE_URL ?? '/api/v1';

export const apiClient = axios.create({
  baseURL,
  timeout: 15000,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const { accessToken, activeStoreId } = store.getState().auth;
  config.headers.set('X-Correlation-ID', crypto.randomUUID());
  if (accessToken) {
    config.headers.set('Authorization', `Bearer ${accessToken}`);
  }
  if (activeStoreId) {
    config.headers.set('X-Store-Id', activeStoreId);
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiProblemError>) => Promise.reject(error)
);
