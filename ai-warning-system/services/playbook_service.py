from config import llm
from schemas.playbook import IncidentPlaybook
from prompts.playbook_prompts import playbook_prompt

structured_llm = llm.with_structured_output(IncidentPlaybook)

playbook_chain = playbook_prompt | structured_llm


def generate_incident_playbook(incident):
    result = playbook_chain.invoke({
        "incident_id": incident.incident_id,
        "asset": incident.asset,
        "severity": incident.severity,
        "symptom": incident.symptom,
        "production_impact": incident.production_impact,
        "maintenance_history": incident.maintenance_history
    })

    return result