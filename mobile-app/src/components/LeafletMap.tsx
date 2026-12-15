import React, { useEffect, useRef } from 'react';
import { View } from 'react-native';
import { WebView as RNWebView, type WebViewMessageEvent } from 'react-native-webview';

// Kieu class component cua react-native-webview chua khop /react 19.3 -> boc lai kieu (runtime khong doi)
const WebView = RNWebView as unknown as React.ComponentType<Record<string, unknown> & { ref?: React.Ref<WebViewHandle> }>;
type WebViewHandle = { injectJavaScript: (js: string) => void };
import { MAP_HTML, type MapData } from './mapHtml';

/** Ban iOS / Android: Leaflet trong WebView, cap nhat bang injectJavaScript (khong tai lai trang -> muot khi xe chay). */
export function LeafletMap({ data, height = 300, onPress }: { data: MapData; height?: number; onPress?: (lat: number, lng: number) => void }) {
  const ref = useRef<WebViewHandle>(null);
  const ready = useRef(false);
  const push = () => ref.current?.injectJavaScript(`window.update && window.update(${JSON.stringify(data)}); true;`);
  useEffect(() => { if (ready.current) push(); }, [data]);
  return (
    <View style={{ height, borderRadius: 12, overflow: 'hidden', marginBottom: 12 }}>
      <WebView ref={ref} originWhitelist={['*']} source={{ html: MAP_HTML }} javaScriptEnabled
        onMessage={(e: WebViewMessageEvent) => {
          const m = JSON.parse(e.nativeEvent.data);
          if (m.type === 'ready') { ready.current = true; push(); }
          if (m.type === 'press') onPress?.(m.lat, m.lng);
        }} />
    </View>
  );
}
