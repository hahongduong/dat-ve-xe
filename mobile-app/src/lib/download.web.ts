import { getToken } from './api';
import { getApiUrl } from './config';

/** Web: tai file kem token roi kich hoat luu file cua trinh duyet. */
export async function downloadFile(path: string, fileName: string) {
  const res = await fetch(getApiUrl() + path, { headers: getToken() ? { Authorization: `Bearer ${getToken()}` } : {} });
  if (!res.ok) {
    let msg = `Tải file thất bại (${res.status})`;
    try { msg = (await res.json()).message ?? msg; } catch { /* khong phai JSON */ }
    throw new Error(msg);
  }
  const url = URL.createObjectURL(await res.blob());
  const a = document.createElement('a');
  a.href = url; a.download = fileName;
  document.body.appendChild(a); a.click(); a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 5000);
}
