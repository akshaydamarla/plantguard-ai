from fastapi import APIRouter, HTTPException
from schemas.playbook import IncidentRequest
from services.playbook_service import generate_incident_playbook

router = APIRouter()


@router.post("/ai/generate-playbook")
def generate_playbook(request: IncidentRequest):
    try:
        result = generate_incident_playbook(request)
        return result.model_dump()

    except Exception as e:
        print("PLAYBOOK ERROR:", repr(e))
        raise HTTPException(
            status_code=500,
            detail="Incident playbook generation failed"
        )