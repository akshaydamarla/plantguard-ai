import Icon from "./Icon.jsx";

export default function Notification({ message, onClose }) {
  if (!message) return null;
  return (
    <div className="toast" role="status">
      <span className="toast-icon"><Icon name="check" size={15} /></span>
      <span>{message}</span>
      <button className="icon-button" onClick={onClose} aria-label="Dismiss notification"><Icon name="close" size={15} /></button>
    </div>
  );
}