export default function Loader({ label = "Loading plant data..." }) {
  return (
    <div className="panel empty-state" role="status" aria-live="polite">
      <span>{label}</span>
    </div>
  );
}
