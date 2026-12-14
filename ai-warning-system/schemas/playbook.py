from pydantic import BaseModel, Field
from typing import List


class IncidentRequest(BaseModel):
    incident_id: int
    asset: str
    severity: str
    symptom: str
    production_impact: str
    maintenance_history: str


class IncidentPlaybook(BaseModel):
    incident_summary: str = Field(
        description="A brief summary of the incident"
    )

    root_cause_hypotheses: List[str] = Field(
        description="Possible reasons behind the incident"
    )

    what_if_scenarios: List[str] = Field(
        description="Possible consequences if the incident worsens"
    )

    mitigation_actions: List[str] = Field(
        description="Recommended actions to reduce the operational impact"
    )

    expected_impact: str = Field(
        description="Expected result of following the mitigation actions"
    )