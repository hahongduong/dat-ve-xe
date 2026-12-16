import { useCallback, useEffect, useRef, useState } from 'react';
import type { SelectOption } from '../components/Select';
import { api } from './api';
import type { Area, Meta } from './types';

/** Tai du lieu + trang thai loading/loi + reload. */
export function useLoad<T>(fn: () => Promise<T>, deps: unknown[] = []) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const seq = useRef(0);
  const reload = useCallback(async () => {
    const my = ++seq.current;
    setLoading(true);
    try { const d = await fn(); if (my === seq.current) { setData(d); setError(null); } }
    catch (e) { if (my === seq.current) setError((e as Error).message); }
    finally { if (my === seq.current) setLoading(false); }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);
  useEffect(() => { reload(); }, [reload]);
  return { data, error, loading, reload, setData };
}

// Danh muc it doi -> cache trong bo nho cho ca phien
let areasCache: Promise<Area[]> | null = null;
let metaCache: Promise<Meta> | null = null;
export const loadAreas = (fresh = false) => { if (!areasCache || fresh) areasCache = api.areas().catch((e) => { areasCache = null; throw e; }); return areasCache; };
export const loadMeta = () => { if (!metaCache) metaCache = api.meta().catch((e) => { metaCache = null; throw e; }); return metaCache; };

export function useAreas() { return useLoad(() => loadAreas(), []); }
export function useMeta() { return useLoad(() => loadMeta(), []); }

export const provinceOptions = (areas: Area[]): SelectOption<string>[] =>
  [...new Set(areas.map((a) => a.province))].map((p) => ({ value: p, label: p,
    sub: `${areas.filter((a) => a.province === p).length} khu vực đón / trả` }));

export const areaOptions = (areas: Area[], province?: string | null): SelectOption<number>[] =>
  areas.filter((a) => !province || a.province === province)
    .map((a) => ({ value: a.id, label: a.name, sub: a.description ?? undefined, group: a.province }));

/** Tuyen pho bien mien Bac (goi y nhanh tren trang chu). */
export const POPULAR: [string, string][] = [
  ['Hà Nội', 'Ninh Bình'], ['Hà Nội', 'Hải Phòng'], ['Hà Nội', 'Quảng Ninh'], ['Hà Nội', 'Bắc Ninh'],
  ['Ninh Bình', 'Hà Nội'], ['Hải Phòng', 'Hà Nội'], ['Hà Nội', 'Lào Cai'], ['Hà Nội', 'Thái Nguyên'],
];
