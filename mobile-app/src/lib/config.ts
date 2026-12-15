import AsyncStorage from '@react-native-async-storage/async-storage';
import { Platform } from 'react-native';

/**
 * Dia chi API Gateway.
 * - Web / iOS simulator: http://localhost:8000
 * - Android emulator: http://10.0.2.2:8000 (localhost cua may tinh)
 * - Dien thoai that (Expo Go): IP LAN cua may chay backend, vd http://192.168.1.28:8000
 * Doi duoc ngay trong app (tab Tai khoan) - luu vao AsyncStorage.
 */
const DEFAULT_URL =
  process.env.EXPO_PUBLIC_API_URL ??
  (Platform.OS === 'android' ? 'http://10.0.2.2:8000' : 'http://localhost:8000');

let apiUrl = DEFAULT_URL;
const KEY = 'datvexe.apiUrl';

export async function loadApiUrl() {
  const saved = await AsyncStorage.getItem(KEY);
  if (saved) apiUrl = saved;
  return apiUrl;
}

export async function setApiUrl(url: string) {
  apiUrl = url.trim().replace(/\/+$/, '');
  await AsyncStorage.setItem(KEY, apiUrl);
}

export const getApiUrl = () => apiUrl;
export const getWsUrl = () => apiUrl.replace(/^http/, 'ws') + '/ws';
