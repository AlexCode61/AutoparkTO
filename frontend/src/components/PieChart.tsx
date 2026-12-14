export interface PieSlice {
  label: string;
  value: number;
  color: string;
}

/** Круговая диаграмма на SVG без зависимостей. */
export function PieChart({ data, size = 150 }: { data: PieSlice[]; size?: number }) {
  const total = data.reduce((s, d) => s + d.value, 0);
  const r = size / 2;
  let angle = -Math.PI / 2;

  const paths = data
    .filter((d) => d.value > 0)
    .map((d) => {
      const share = d.value / total;
      if (share >= 0.9999) return <circle key={d.label} cx={r} cy={r} r={r} fill={d.color} />;
      const start = angle;
      const end = angle + share * Math.PI * 2;
      angle = end;
      const [x1, y1] = [r + r * Math.cos(start), r + r * Math.sin(start)];
      const [x2, y2] = [r + r * Math.cos(end), r + r * Math.sin(end)];
      const large = end - start > Math.PI ? 1 : 0;
      return (
        <path key={d.label} d={`M${r},${r} L${x1},${y1} A${r},${r} 0 ${large} 1 ${x2},${y2} Z`} fill={d.color}>
          <title>{`${d.label}: ${d.value}`}</title>
        </path>
      );
    });

  return (
    <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} className="pie">
      {total === 0 ? <circle cx={r} cy={r} r={r - 1} fill="none" stroke="#888" strokeWidth="2" strokeDasharray="6 6" /> : paths}
    </svg>
  );
}

export function plural(n: number, one: string, few: string, many: string): string {
  const m10 = n % 10;
  const m100 = n % 100;
  if (m10 === 1 && m100 !== 11) return one;
  if (m10 >= 2 && m10 <= 4 && (m100 < 12 || m100 > 14)) return few;
  return many;
}
