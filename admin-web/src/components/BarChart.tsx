interface BarItem {
  label: string;
  value: number;
  color: string;
}

export function BarChart({ items }: { items: BarItem[] }) {
  const maxVal = Math.max(1, ...items.map((i) => i.value));
  return (
    <div className="bar-chart" role="list">
      {items.map((item) => {
        const pct = Math.round((item.value / maxVal) * 100);
        return (
          <div key={item.label} className="bar-row" role="listitem">
            <div className="bar-label-line">
              <span>{item.label}</span>
              <strong>{item.value}</strong>
            </div>
            <div className="bar-track" aria-hidden="true">
              <div className="bar-fill" style={{ width: `${pct}%`, backgroundColor: item.color }} />
            </div>
          </div>
        );
      })}
    </div>
  );
}
