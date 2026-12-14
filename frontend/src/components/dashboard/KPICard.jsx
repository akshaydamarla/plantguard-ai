import Icon from "../common/Icon.jsx";

export default function KPICard({ label, value, change, note, icon, tone = "neutral" }) {
  return (
    <article className="kpi-card">
      <div className="kpi-top"><span>{label}</span><span className={`kpi-icon kpi-icon-${tone}`}><Icon name={icon} size={16} /></span></div>
      <div className="kpi-value-row"><strong>{value}</strong><span className={`kpi-change ${tone}`}>{change}</span></div>
      <p>{note}</p>
    </article>
  );
}