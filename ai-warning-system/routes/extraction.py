from fastapi import APIRouter, HTTPException
from pydantic import BaseModel

from services.extraction_service import extract_shift_signal
router = APIRouter()


class ShiftNoteRequest(BaseModel):
    line_id: int
    shift: str
    note_text: str


@router.post("/ai/extract-notes")
def extract_notes(request: ShiftNoteRequest):

    try:
        result = extract_shift_signal(
            request.line_id,
            request.shift,
            request.note_text
        )

        return result.model_dump()

    except Exception as e:
        print("EXTRACTION ERROR:", repr(e))
        raise HTTPException(
            status_code=500,
            detail=str(e)
        )