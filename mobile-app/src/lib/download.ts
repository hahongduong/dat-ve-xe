import * as FileSystem from 'expo-file-system/legacy';
import * as Sharing from 'expo-sharing';
import { getToken } from './api';
import { getApiUrl } from './config';

/** iOS / Android: tai file (kem token) vao bo nho tam roi mo hop thoai chia se / luu (Zalo, Drive, Files...). */
export async function downloadFile(path: string, fileName: string) {
  const target = (FileSystem.cacheDirectory ?? '') + fileName;
  const res = await FileSystem.downloadAsync(getApiUrl() + path, target, {
    headers: getToken() ? { Authorization: `Bearer ${getToken()}` } : {},
  });
  if (res.status !== 200) throw new Error(`Tải file thất bại (${res.status})`);
  if (await Sharing.isAvailableAsync()) await Sharing.shareAsync(res.uri, { dialogTitle: fileName });
}
