import { useEffect, useState } from "react";
import { useOutletContext } from "react-router-dom";
import Icon from "../components/common/Icon.jsx";
import { ROLE_OPTIONS } from "../utils/constants.js";
import { bootstrapDemoTopology, getSimulatorStatus, runSimulation } from "../services/simulatorService.js";

function Toggle({ checked, onChange, label }) {
  return (
    <button
      role="switch"
      aria-checked={checked}
      aria-label={label}
      className={`toggle-switch ${checked ? "toggle-on" : ""}`}
      onClick={() => onChange(!checked)}
    >
      <span />
    </button>
  );
}

const defaultPreferences = { email: true, critical: true, digest: false, sound: false, compact: false };

function getSavedSettings() {
  const saved = localStorage.getItem("forge-settings");
  if (!saved) return { preferences: defaultPreferences, threshold: "50" };
  const parsed = JSON.parse(saved);
  return {
    preferences: { ...defaultPreferences, ...parsed.preferences },
    threshold: parsed.threshold || "50",
  };
}

export default function Settings() {
  const [savedSettings] = useState(getSavedSettings);
  const [preferences, setPreferences] = useState(savedSettings.preferences);
  const [threshold, setThreshold] = useState(savedSettings.threshold);
  const [simStatus, setSimStatus] = useState(null);
  const [scenario, setScenario] = useState("ABNORMAL_TELEMETRY");
  const [simBusy, setSimBusy] = useState(false);
  const { setMessage, role, setRole, selectedPlantId, refreshAll } = useOutletContext();

  function setPreference(name, value) {
    setPreferences((current) => ({ ...current, [name]: value }));
  }

  useEffect(() => {
    localStorage.setItem("forge-settings", JSON.stringify({ preferences, threshold, role }));
    window.dispatchEvent(new Event("forge-settings-change"));
  }, [preferences, threshold, role]);

  useEffect(() => {
    getSimulatorStatus()
      .then(setSimStatus)
      .catch(() => setSimStatus(null));
  }, []);

  async function handleBootstrap() {
    setSimBusy(true);
    try {
      const res = await bootstrapDemoTopology();
      setMessage(res.summary);
      await refreshAll();
    } catch (err) {
      setMessage(err.message);
    } finally {
      setSimBusy(false);
    }
  }

  async function handleRunSimulation() {
    setSimBusy(true);
    try {
      const res = await runSimulation({
        plantId: selectedPlantId || null,
        scenario,
      });
      setMessage(res.summary);
      await refreshAll({ silent: true });
    } catch (err) {
      setMessage(err.message);
    } finally {
      setSimBusy(false);
    }
  }

  return (
    <div className="page-content settings-content">
      <div className="settings-intro">
        <span className="settings-mark"><Icon name="settings" size={19} /></span>
        <div>
          <h2>Workspace & role preferences</h2>
          <p>
            Prototype role switching is stored locally in this browser. Backend authentication/authorization is not implemented.
          </p>
        </div>
      </div>

      <section className="panel settings-section">
        <div className="settings-section-head">
          <div>
            <h3>Workspace & prototype role</h3>
            <p>Tailors the overview dashboard at / for your operational persona.</p>
          </div>
          <span className="eyebrow">PROTOTYPE ROLE</span>
        </div>
        <div className="setting-row">
          <div>
            <strong>Active role view</strong>
            <small>Select Plant manager, Production supervisor, or Maintenance team.</small>
          </div>
          <select className="select-control setting-select" value={role} onChange={(event) => setRole(event.target.value)}>
            {ROLE_OPTIONS.map((opt) => <option key={opt} value={opt}>{opt}</option>)}
          </select>
        </div>
        <div className="setting-row">
          <div>
            <strong>Compact data tables</strong>
            <small>Show more rows at a glance in operational views.</small>
          </div>
          <Toggle label="Compact data tables" checked={preferences.compact} onChange={(value) => setPreference("compact", value)} />
        </div>
      </section>

      <section className="panel settings-section">
        <div className="settings-section-head">
          <div>
            <h3>Risk display threshold</h3>
            <p>Minimum risk score shown in Risk & AI Insights.</p>
          </div>
          <span className="eyebrow">RISK ENGINE</span>
        </div>
        <div className="setting-row">
          <div>
            <strong>Minimum risk score filter</strong>
            <small>Filter low-severity noise in the insights view.</small>
          </div>
          <select className="select-control setting-select" value={threshold} onChange={(event) => setThreshold(event.target.value)}>
            <option value="0">0+ (Show all)</option>
            <option value="25">25+ (Medium and above)</option>
            <option value="50">50+ (High and critical)</option>
            <option value="75">75+ (Critical only)</option>
          </select>
        </div>
      </section>

      <section className="panel settings-section">
        <div className="settings-section-head">
          <div>
            <h3>Controlled plant simulator</h3>
            <p>Backend simulator endpoint (/api/v1/simulator) — disabled unless explicitly enabled on Spring Boot.</p>
          </div>
          <span className="eyebrow">{simStatus?.enabled ? "ENABLED" : "DISABLED"}</span>
        </div>
        <div className="setting-row">
          <div>
            <strong>Demo multi-plant topology</strong>
            <small>Seeds sample plants, lines, machines, inventory, orders, and shifts when simulator is enabled.</small>
          </div>
          <button className="button button-secondary" disabled={!simStatus?.enabled || simBusy} onClick={handleBootstrap}>
            Bootstrap demo plants
          </button>
        </div>
        <div className="setting-row">
          <div>
            <strong>Run controlled scenario</strong>
            <small>Generates deterministic telemetry or disruption events on the active plant.</small>
          </div>
          <div className="inline-actions">
            <select className="select-control" value={scenario} onChange={(e) => setScenario(e.target.value)} disabled={!simStatus?.enabled}>
              <option value="NORMAL">NORMAL</option>
              <option value="ABNORMAL_TELEMETRY">ABNORMAL_TELEMETRY</option>
              <option value="MACHINE_DOWNTIME">MACHINE_DOWNTIME</option>
              <option value="QUALITY_DEVIATION">QUALITY_DEVIATION</option>
              <option value="PRODUCTION_SLOWDOWN">PRODUCTION_SLOWDOWN</option>
              <option value="MATERIAL_SHORTAGE">MATERIAL_SHORTAGE</option>
            </select>
            <button className="button button-primary" disabled={!simStatus?.enabled || simBusy} onClick={handleRunSimulation}>
              Run step
            </button>
          </div>
        </div>
      </section>

      <div className="settings-footer">
        <span>Preferences are stored locally in your browser.</span>
        <button className="button button-primary" onClick={() => setMessage("Workspace preferences saved.")}>
          <Icon name="check" size={15} /> Save preferences
        </button>
      </div>
    </div>
  );
}
