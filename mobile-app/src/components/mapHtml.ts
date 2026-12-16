/** Ban do Leaflet + OpenStreetMap (khong can API key) dung chung cho iOS, Android (WebView) va Web (iframe). */
export type MapMarker = { id: string; lat: number; lng: number; color: string; label?: string; kind?: 'bus' | 'dot' | 'pin' };
export type MapLine = { points: [number, number][]; color: string; dashed?: boolean };
export type MapData = { markers: MapMarker[]; lines: MapLine[]; fitKey?: string; center?: [number, number]; zoom?: number };

export const MAP_HTML = `<!doctype html><html><head>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>html,body,#m{margin:0;height:100%;background:#e5e7eb}
.lbl{background:#fff;border-radius:6px;padding:1px 5px;font:600 11px system-ui;border:1px solid #94a3b8;white-space:nowrap}
.bus{font-size:22px;line-height:22px;text-align:center;filter:drop-shadow(0 1px 2px #0006)}</style>
</head><body><div id="m"></div><script>
var map=L.map('m',{zoomControl:true,attributionControl:true}).setView([21.03,105.85],10);
L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'&copy; OpenStreetMap'}).addTo(map);
var layer=L.layerGroup().addTo(map), lastFit=null;
function send(o){var s=JSON.stringify(o);
  if(window.ReactNativeWebView)window.ReactNativeWebView.postMessage(s);else if(window.parent!==window)window.parent.postMessage(s,'*');}
map.on('click',function(e){send({type:'press',lat:e.latlng.lat,lng:e.latlng.lng});});
window.update=function(d){
  layer.clearLayers(); var pts=[];
  (d.lines||[]).forEach(function(l){L.polyline(l.points,{color:l.color,weight:5,opacity:.8,dashArray:l.dashed?'8 8':null}).addTo(layer);
    l.points.forEach(function(p){pts.push(p)});});
  (d.markers||[]).forEach(function(m){var mk;
    if(m.kind==='bus'){mk=L.marker([m.lat,m.lng],{icon:L.divIcon({className:'bus',html:'\\u{1F68C}',iconSize:[24,24]}),zIndexOffset:1000});}
    else{mk=L.circleMarker([m.lat,m.lng],{radius:m.kind==='pin'?9:6,color:'#fff',weight:2,fillColor:m.color,fillOpacity:1});}
    if(m.label)mk.bindTooltip(m.label,{permanent:true,direction:'top',className:'lbl',offset:[0,-6]});
    mk.addTo(layer); pts.push([m.lat,m.lng]);});
  if(d.fitKey!==undefined&&d.fitKey!==lastFit&&pts.length){lastFit=d.fitKey;
    if(pts.length===1)map.setView(pts[0],d.zoom||14);else map.fitBounds(pts,{padding:[30,30]});}
  else if(d.center&&lastFit===null){map.setView(d.center,d.zoom||12);lastFit='center';}
};
window.addEventListener('message',function(e){try{var d=typeof e.data==='string'?JSON.parse(e.data):e.data;if(d&&d.markers)window.update(d);}catch(x){}});
send({type:'ready'});
</script></body></html>`;
