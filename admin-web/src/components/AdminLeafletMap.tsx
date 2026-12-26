import { useEffect, useRef, useState } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { resolveMediaUrl, type Place } from '../api/client';
import type { Lang } from '../i18n/translations';

const CHETAIBI_CENTER: [number, number] = [37.06504, 7.37998];

function pinColor(categoryId: string, verified: boolean): string {
  if (!verified) return '#b54708';
  switch (categoryId) {
    case 'cat-beaches': return '#0c5e6e';
    case 'cat-nature': return '#2d6a4f';
    case 'cat-heritage': return '#c85a32';
    case 'cat-harbor': return '#1b8c9c';
    case 'cat-food': return '#b42318';
    default: return '#4a6066';
  }
}

function makeMarkerIcon(color: string, active = false): L.DivIcon {
  const size = active ? 28 : 22;
  return L.divIcon({
    className: 'chetaibi-map-pin',
    html: `<span style="
      display:block;width:${size}px;height:${size}px;border-radius:50% 50% 50% 0;
      background:${color};transform:rotate(-45deg);border:2.5px solid #fff;
      box-shadow:0 3px 10px rgba(0,0,0,0.35);
    "></span>`,
    iconSize: [size, size],
    iconAnchor: [size / 2, size],
    popupAnchor: [0, -size],
  });
}

interface MapPickerProps {
  latitude: number | null;
  longitude: number | null;
  onChange: (lat: number, lng: number) => void;
  lang: Lang;
}

export function PlaceLocationPicker({ latitude, longitude, onChange, lang }: MapPickerProps) {
  const containerRef = useRef<HTMLDivElement>(null);
  const mapRef = useRef<L.Map | null>(null);
  const markerRef = useRef<L.Marker | null>(null);
  const tileRef = useRef<L.TileLayer | null>(null);
  const [layer, setLayer] = useState<'street' | 'satellite'>('satellite');

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;
    const initLat = latitude ?? CHETAIBI_CENTER[0];
    const initLng = longitude ?? CHETAIBI_CENTER[1];
    const map = L.map(containerRef.current, {
      center: [initLat, initLng],
      zoom: 14,
      scrollWheelZoom: true,
    });
    const tiles = L.tileLayer(
      'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
      { maxZoom: 19, attribution: 'Tiles © Esri' }
    ).addTo(map);
    const marker = L.marker([initLat, initLng], {
      draggable: true,
      icon: makeMarkerIcon('#c85a32', true),
    }).addTo(map);

    marker.on('dragend', () => {
      const pos = marker.getLatLng();
      onChange(Number(pos.lat.toFixed(5)), Number(pos.lng.toFixed(5)));
    });
    map.on('click', (e: L.LeafletMouseEvent) => {
      marker.setLatLng(e.latlng);
      onChange(Number(e.latlng.lat.toFixed(5)), Number(e.latlng.lng.toFixed(5)));
    });

    mapRef.current = map;
    markerRef.current = marker;
    tileRef.current = tiles;

    window.setTimeout(() => map.invalidateSize(), 200);
    return () => {
      map.remove();
      mapRef.current = null;
      markerRef.current = null;
      tileRef.current = null;
    };
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    const map = mapRef.current;
    const marker = markerRef.current;
    if (!map || !marker || latitude == null || longitude == null) return;
    const cur = marker.getLatLng();
    if (Math.abs(cur.lat - latitude) > 0.00001 || Math.abs(cur.lng - longitude) > 0.00001) {
      marker.setLatLng([latitude, longitude]);
      map.panTo([latitude, longitude], { animate: true });
    }
  }, [latitude, longitude]);

  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;
    if (tileRef.current) map.removeLayer(tileRef.current);
    const url = layer === 'satellite'
      ? 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}'
      : 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png';
    const attribution = layer === 'satellite' ? 'Tiles © Esri' : '© OpenStreetMap contributors';
    tileRef.current = L.tileLayer(url, { maxZoom: 19, attribution }).addTo(map);
  }, [layer]);

  return (
    <div className="map-picker-wrap">
      <div className="map-layer-bar">
        <span className="map-hint-text">
          {lang === 'ar'
            ? 'اضغط على الخريطة أو اسحب الدبوس لتحديد الموقع الدقيق'
            : 'Cliquez ou déplacez le marqueur pour définir la position exacte'}
        </span>
        <div className="layer-toggle">
          <button type="button" className={`btn btn-sm ${layer === 'satellite' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setLayer('satellite')}>
            {lang === 'ar' ? 'قمر صناعي' : 'Satellite'}
          </button>
          <button type="button" className={`btn btn-sm ${layer === 'street' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setLayer('street')}>
            {lang === 'ar' ? 'خريطة طرق' : 'Plan OSM'}
          </button>
        </div>
      </div>
      <div ref={containerRef} className="leaflet-picker-box" />
    </div>
  );
}

interface ManagerMapProps {
  places: Place[];
  lang: Lang;
  canEdit: boolean;
  onAddAtLocation: (lat: number, lng: number) => void;
  onSaveMovedPin: (placeId: string, lat: number, lng: number) => void;
  onSelectEdit: (place: Place) => void;
}

export function AdminMapManager({
  places,
  lang,
  canEdit,
  onAddAtLocation,
  onSaveMovedPin,
  onSelectEdit,
}: ManagerMapProps) {
  const containerRef = useRef<HTMLDivElement>(null);
  const mapRef = useRef<L.Map | null>(null);
  const tileRef = useRef<L.TileLayer | null>(null);
  const markersLayerRef = useRef<L.LayerGroup | null>(null);
  const [layer, setLayer] = useState<'satellite' | 'street'>('satellite');
  const [addMode, setAddMode] = useState(false);
  const [selectedPlace, setSelectedPlace] = useState<Place | null>(null);
  const [pendingMove, setPendingMove] = useState<{ place: Place; lat: number; lng: number } | null>(null);

  const addModeRef = useRef(addMode);
  addModeRef.current = addMode;

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;
    const map = L.map(containerRef.current, {
      center: CHETAIBI_CENTER,
      zoom: 12,
      scrollWheelZoom: true,
    });
    tileRef.current = L.tileLayer(
      'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
      { maxZoom: 19, attribution: 'Tiles © Esri' }
    ).addTo(map);
    markersLayerRef.current = L.layerGroup().addTo(map);

    map.on('click', (e: L.LeafletMouseEvent) => {
      if (addModeRef.current && canEdit) {
        onAddAtLocation(Number(e.latlng.lat.toFixed(5)), Number(e.latlng.lng.toFixed(5)));
        setAddMode(false);
      }
    });

    mapRef.current = map;
    window.setTimeout(() => map.invalidateSize(), 200);
    return () => {
      map.remove();
      mapRef.current = null;
    };
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;
    if (tileRef.current) map.removeLayer(tileRef.current);
    const url = layer === 'satellite'
      ? 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}'
      : 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png';
    const attribution = layer === 'satellite' ? 'Tiles © Esri' : '© OpenStreetMap contributors';
    tileRef.current = L.tileLayer(url, { maxZoom: 19, attribution }).addTo(map);
  }, [layer]);

  useEffect(() => {
    const group = markersLayerRef.current;
    if (!group) return;
    group.clearLayers();
    for (const p of places) {
      if (p.latitude == null || p.longitude == null) continue;
      const m = L.marker([p.latitude, p.longitude], {
        draggable: canEdit,
        icon: makeMarkerIcon(pinColor(p.category_id, p.coordinates_verified), selectedPlace?.id === p.id),
      });
      const tooltipEl = document.createElement('span');
      tooltipEl.textContent = lang === 'ar' ? p.name_ar : p.name_fr;
      m.bindTooltip(tooltipEl, { direction: 'top', offset: [0, -24] });
      m.on('click', () => {
        setSelectedPlace(p);
      });
      m.on('dragend', () => {
        const pos = m.getLatLng();
        setSelectedPlace(p);
        setPendingMove({ place: p, lat: Number(pos.lat.toFixed(5)), lng: Number(pos.lng.toFixed(5)) });
      });
      m.addTo(group);
    }
  }, [places, lang, canEdit, selectedPlace]);

  return (
    <div className="map-manager-grid">
      <div className="card map-manager-main">
        <div className="map-layer-bar">
          <div className="layer-toggle">
            <button type="button" className={`btn btn-sm ${layer === 'satellite' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setLayer('satellite')}>
              {lang === 'ar' ? 'قمر صناعي (Esri)' : 'Satellite (Esri)'}
            </button>
            <button type="button" className={`btn btn-sm ${layer === 'street' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setLayer('street')}>
              {lang === 'ar' ? 'خريطة OSM' : 'Carte OSM'}
            </button>
          </div>
          {canEdit && (
            <button
              type="button"
              className={`btn btn-sm ${addMode ? 'btn-danger' : 'btn-primary'}`}
              onClick={() => setAddMode(!addMode)}
            >
              {addMode
                ? (lang === 'ar' ? 'إلغاء — انقر الآن على موقع الشاطئ/المعلم' : 'Annuler — cliquez sur la carte')
                : (lang === 'ar' ? '+ تحديد معلم/شاطئ جديد على الخريطة' : '+ Placer un nouveau lieu sur la carte')}
            </button>
          )}
        </div>

        {pendingMove && (
          <div className="toast ok map-move-banner">
            <span>
              {lang === 'ar'
                ? `تم نقل «${pendingMove.place.name_ar}» إلى (${pendingMove.lat}, ${pendingMove.lng})`
                : `« ${pendingMove.place.name_fr} » déplacé vers (${pendingMove.lat}, ${pendingMove.lng})`}
            </span>
            <div className="row-actions">
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={() => {
                  onSaveMovedPin(pendingMove.place.id, pendingMove.lat, pendingMove.lng);
                  setPendingMove(null);
                }}
              >
                {lang === 'ar' ? 'حفظ الموقع وتأكيده' : 'Enregistrer la position'}
              </button>
              <button type="button" className="btn btn-outline btn-sm" onClick={() => setPendingMove(null)}>
                {lang === 'ar' ? 'تراجع' : 'Annuler'}
              </button>
            </div>
          </div>
        )}

        <div ref={containerRef} className={`leaflet-manager-box ${addMode ? 'add-cursor' : ''}`} />
      </div>

      <aside className="card map-manager-side">
        <h3>{lang === 'ar' ? 'المعالم والشواطئ المحددة' : 'Lieux géolocalisés'} ({places.length})</h3>
        {selectedPlace && (
          <div className="map-selected-card">
            <img src={resolveMediaUrl(selectedPlace.image_url, selectedPlace.image_key)} alt="" />
            <div>
              <strong>{lang === 'ar' ? selectedPlace.name_ar : selectedPlace.name_fr}</strong>
              <div className="ltr" style={{ fontSize: '0.8rem', color: 'var(--ink-muted)' }}>
                {selectedPlace.latitude?.toFixed(5)}, {selectedPlace.longitude?.toFixed(5)}
              </div>
              {canEdit && (
                <button type="button" className="btn btn-primary btn-sm" style={{ marginBlockStart: '0.4rem' }} onClick={() => onSelectEdit(selectedPlace)}>
                  {lang === 'ar' ? 'تعديل ورفع الصور' : 'Modifier & photos'}
                </button>
              )}
            </div>
          </div>
        )}
        <div className="map-side-list">
          {places.map((p) => (
            <button
              key={p.id}
              type="button"
              className={`map-side-item ${selectedPlace?.id === p.id ? 'active' : ''}`}
              onClick={() => {
                setSelectedPlace(p);
                if (p.latitude != null && p.longitude != null && mapRef.current) {
                  mapRef.current.flyTo([p.latitude, p.longitude], 15, { duration: 0.7 });
                }
              }}
            >
              <span className="map-dot" style={{ background: pinColor(p.category_id, p.coordinates_verified) }} />
              <span className="map-side-text">
                <strong>{lang === 'ar' ? p.name_ar : p.name_fr}</strong>
                <small>{p.coordinates_verified ? (lang === 'ar' ? 'موقع مؤكد' : 'Vérifié') : (lang === 'ar' ? 'قيد التأكيد' : 'À vérifier')}</small>
              </span>
            </button>
          ))}
        </div>
      </aside>
    </div>
  );
}
