from pydantic import BaseModel, Field
from typing import Literal

class ShiftSignal(BaseModel):

    asset: str = Field(
        description="Name or identifier of the affected machine or asset"
    )

    symptom: str = Field(
        description="Operational issue described by the operator"
    )

    severity: Literal[
        "LOW", "MEDIUM", "HIGH", "CRITICAL", "UNKNOWN"
    ] = Field(
        description="Severity of the reported operational issue"
    )