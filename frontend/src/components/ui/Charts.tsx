import { useId, useState } from 'react';

export function SparklineChart({
  data,
  color = '#8b5cf6',
  height = 36,
}: {
  data: number[];
  color?: string;
  height?: number;
}) {
  const gradId = useId();
  if (data.length < 2) return null;

  const width = 120;
  const min = Math.min(...data);
  const max = Math.max(...data);
  const span = max - min || 1;

  const pts = data.map((val, idx) => {
    const x = (idx / (data.length - 1)) * width;
    const y = height - 4 - ((val - min) / span) * (height - 8);
    return { x, y };
  });

  const lineD = pts.map((p, idx) => `${idx === 0 ? 'M' : 'L'} ${p.x.toFixed(1)} ${p.y.toFixed(1)}`).join(' ');
  const areaD = `${lineD} L ${width} ${height} L 0 ${height} Z`;

  return (
    <svg
      viewBox={`0 0 ${width} ${height}`}
      className="w-full h-9 overflow-visible"
      aria-hidden="true"
    >
      <defs>
        <linearGradient id={gradId} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor={color} stopOpacity="0.35" />
          <stop offset="100%" stopColor={color} stopOpacity="0" />
        </linearGradient>
      </defs>
      <path d={areaD} fill={`url(#${gradId})`} />
      <path
        d={lineD}
        fill="none"
        stroke={color}
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export interface AreaPoint {
  label: string;
  value: number;
  secondaryValue?: number;
}

export function GradientAreaChart({
  points,
  unitSuffix = '',
  valueFormatter = (v: number) => v.toLocaleString('en-IN'),
}: {
  points: AreaPoint[];
  unitSuffix?: string;
  valueFormatter?: (v: number) => string;
}) {
  const gradId = useId();
  const [hoveredIdx, setHoveredIdx] = useState<number | null>(null);

  const width = 640;
  const height = 210;
  const padLeft = 44;
  const padRight = 18;
  const padTop = 18;
  const padBottom = 28;
  const plotW = width - padLeft - padRight;
  const plotH = height - padTop - padBottom;

  const maxVal = Math.max(...points.map((p) => p.value), 1);
  const niceMax = Math.ceil(maxVal / 25000) * 25000 || maxVal;
  const gridSteps = [0, 0.25, 0.5, 0.75, 1];

  const coords = points.map((pt, idx) => {
    const x = padLeft + (idx / Math.max(points.length - 1, 1)) * plotW;
    const y = padTop + plotH - (pt.value / niceMax) * plotH;
    return { ...pt, x, y };
  });

  // Smooth cubic bezier path
  const smoothPath = coords.reduce((acc, pt, idx, arr) => {
    if (idx === 0) return `M ${pt.x} ${pt.y}`;
    const prev = arr[idx - 1];
    const cx = (prev.x + pt.x) / 2;
    return `${acc} C ${cx} ${prev.y}, ${cx} ${pt.y}, ${pt.x} ${pt.y}`;
  }, '');

  const areaPath =
    coords.length > 0
      ? `${smoothPath} L ${coords[coords.length - 1].x} ${padTop + plotH} L ${coords[0].x} ${padTop + plotH} Z`
      : '';

  return (
    <div className="relative w-full">
      <svg
        viewBox={`0 0 ${width} ${height}`}
        className="w-full h-56 select-none overflow-visible"
        role="img"
        aria-label="Trend area chart"
      >
        <defs>
          <linearGradient id={gradId} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#8b5cf6" stopOpacity="0.48" />
            <stop offset="65%" stopColor="#6366f1" stopOpacity="0.18" />
            <stop offset="100%" stopColor="#6366f1" stopOpacity="0.01" />
          </linearGradient>
        </defs>

        {gridSteps.map((ratio) => {
          const y = padTop + plotH - ratio * plotH;
          const labelVal = Math.round(niceMax * ratio);
          const formatted =
            labelVal >= 1000 ? `${Math.round(labelVal / 1000)}K` : String(labelVal);
          return (
            <g key={ratio}>
              <line
                x1={padLeft}
                y1={y}
                x2={width - padRight}
                y2={y}
                stroke="#23283d"
                strokeDasharray="3 4"
                strokeWidth="1"
              />
              <text
                x={padLeft - 8}
                y={y + 4}
                textAnchor="end"
                className="fill-[#7b84a3] text-[11px]"
              >
                {formatted}
              </text>
            </g>
          );
        })}

        <path d={areaPath} fill={`url(#${gradId})`} />
        <path
          d={smoothPath}
          fill="none"
          stroke="#a78bfa"
          strokeWidth="2.5"
          strokeLinecap="round"
        />

        {coords.map((pt, idx) => {
          const isActive = hoveredIdx === idx;
          return (
            <g
              key={pt.label}
              onMouseEnter={() => setHoveredIdx(idx)}
              onMouseLeave={() => setHoveredIdx(null)}
              className="cursor-pointer"
            >
              {isActive && (
                <line
                  x1={pt.x}
                  y1={padTop}
                  x2={pt.x}
                  y2={padTop + plotH}
                  stroke="#7c3aed"
                  strokeDasharray="3 3"
                  strokeWidth="1.2"
                />
              )}
              <circle
                cx={pt.x}
                cy={pt.y}
                r={isActive ? 7 : 4.5}
                fill="#c4b5fd"
                stroke="#7c3aed"
                strokeWidth={isActive ? 3 : 2}
              />
              <circle cx={pt.x} cy={pt.y} r={14} fill="transparent" />
              <text
                x={pt.x}
                y={height - 6}
                textAnchor="middle"
                className={`text-[11px] ${isActive ? 'fill-white font-semibold' : 'fill-[#7b84a3]'}`}
              >
                {pt.label}
              </text>
            </g>
          );
        })}
      </svg>

      {hoveredIdx !== null && coords[hoveredIdx] && (
        <div
          className="pointer-events-none absolute top-2 right-3 rounded-lg border border-[var(--border-strong)] bg-[#0f1320]/95 px-3 py-2 text-xs shadow-lg"
          role="status"
        >
          <p className="text-[var(--text-muted)]">{coords[hoveredIdx].label}</p>
          <p className="text-sm font-semibold text-white tabular-nums">
            {valueFormatter(coords[hoveredIdx].value)}
            {unitSuffix}
          </p>
        </div>
      )}
    </div>
  );
}

export interface DonutSegment {
  label: string;
  value: number;
  pct: number;
  color: string;
}

export function DonutChart({
  segments,
  centerValue,
  centerLabel,
}: {
  segments: DonutSegment[];
  centerValue: string;
  centerLabel?: string;
}) {
  const radius = 52;
  const stroke = 20;
  const circumference = 2 * Math.PI * radius;
  const total = segments.reduce((acc, s) => acc + s.value, 0) || 1;
  let offset = 0;

  return (
    <div className="relative inline-flex items-center justify-center shrink-0">
      <svg viewBox="0 0 140 140" className="w-36 h-36 -rotate-90" role="img" aria-label={centerLabel || 'Summary donut chart'}>
        <circle
          cx="70"
          cy="70"
          r={radius}
          fill="none"
          stroke="#1d2235"
          strokeWidth={stroke}
        />
        {segments.map((seg) => {
          const segLen = (seg.value / total) * circumference;
          const dashArray = `${Math.max(segLen - 2, 1)} ${circumference}`;
          const dashOffset = -offset;
          offset += segLen;
          return (
            <circle
              key={seg.label}
              cx="70"
              cy="70"
              r={radius}
              fill="none"
              stroke={seg.color}
              strokeWidth={stroke}
              strokeDasharray={dashArray}
              strokeDashoffset={dashOffset}
              strokeLinecap="butt"
            />
          );
        })}
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center text-center pointer-events-none">
        <span className="text-xl font-bold text-white tabular-nums">{centerValue}</span>
        {centerLabel && (
          <span className="text-[11px] text-[var(--text-secondary)]">{centerLabel}</span>
        )}
      </div>
    </div>
  );
}

export function LocationWorldMap({
  pins,
}: {
  pins: Array<{ name: string; units: number; x: number; y: number }>;
}) {
  // Stylized continent dot-matrix clusters matching the screenshot aesthetic
  const continentDots: Array<[number, number]> = [
    [16, 26], [20, 24], [24, 25], [22, 30], [26, 33], [19, 34], [28, 37],
    [29, 52], [32, 57], [34, 64], [31, 68], [33, 74],
    [47, 25], [51, 24], [55, 25], [49, 30], [53, 30],
    [51, 44], [55, 45], [52, 52], [56, 56], [54, 64],
    [60, 32], [65, 30], [70, 28], [76, 27], [82, 29],
    [64, 38], [68, 41], [72, 43], [77, 39], [81, 42],
    [66, 48], [68, 53], [73, 52], [79, 56], [84, 66], [87, 70],
  ];

  return (
    <div className="relative w-full h-52 rounded-xl bg-[#0d101b] border border-[var(--border-subtle)] overflow-hidden">
      <svg viewBox="0 0 100 84" className="w-full h-full" role="img" aria-label="Store and warehouse stock map">
        <defs>
          <radialGradient id="pinGlow" cx="50%" cy="50%" r="50%">
            <stop offset="0%" stopColor="#a78bfa" stopOpacity="0.85" />
            <stop offset="100%" stopColor="#7c3aed" stopOpacity="0" />
          </radialGradient>
        </defs>

        {/* Subtle world silhouette dot cluster */}
        {continentDots.map(([cx, cy], idx) => (
          <circle key={idx} cx={cx} cy={cy} r="1.4" fill="#252c44" opacity="0.85" />
        ))}

        {/* Regional India / Global Hub landmass polygons */}
        <path
          d="M12,20 L30,18 L34,34 L25,42 L15,35 Z M27,48 L37,52 L35,76 L29,72 Z M45,20 L86,20 L88,45 L75,58 L64,58 L55,66 L48,50 L46,35 Z M79,62 L90,64 L88,75 L79,73 Z"
          fill="#1b2136"
          opacity="0.55"
        />

        {pins.map((pin) => (
          <g key={pin.name}>
            <circle cx={pin.x} cy={pin.y} r="6.5" fill="url(#pinGlow)" />
            <circle cx={pin.x} cy={pin.y} r="2.2" fill="#c4b5fd" stroke="#7c3aed" strokeWidth="1" />
            <title>{`${pin.name}: ${pin.units.toLocaleString('en-IN')} units`}</title>
          </g>
        ))}
      </svg>
    </div>
  );
}
