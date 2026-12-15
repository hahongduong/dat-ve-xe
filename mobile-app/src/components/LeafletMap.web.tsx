import React, { useEffect, useRef } from 'react';
import { View } from 'react-native';
import { MAP_HTML, type MapData } from './mapHtml';

/** Ban Web: cung trang Leaflet nhung trong iframe, giao tiep qua postMessage. */
export function LeafletMap({ data, height = 300, onPress }: { data: MapData; height?: number; onPress?: (lat: number, lng: number) => void }) {
  const frame = useRef<HTMLIFrameElement>(null);
  const ready = useRef(false);
  const dataRef = useRef(data);
  dataRef.current = data;
  const pressRef = useRef(onPress);
  pressRef.current = onPress;
  const push = () => frame.current?.contentWindow?.postMessage(JSON.stringify(dataRef.current), '*');

  useEffect(() => {
    const h = (e: MessageEvent) => {
      if (e.source !== frame.current?.contentWindow || typeof e.data !== 'string') return;
      try {
        const m = JSON.parse(e.data);
        if (m.type === 'ready') { ready.current = true; push(); }
        if (m.type === 'press') pressRef.current?.(m.lat, m.lng);
      } catch { /* khong phai tin nhan cua ban do */ }
    };
    window.addEventListener('message', h);
    return () => window.removeEventListener('message', h);
  }, []);
  useEffect(() => { if (ready.current) push(); }, [data]);

  return (
    <View style={{ height, borderRadius: 12, overflow: 'hidden', marginBottom: 12 }}>
      <iframe ref={frame} srcDoc={MAP_HTML} style={{ border: 0, width: '100%', height: '100%' }} title="map" />
    </View>
  );
}
