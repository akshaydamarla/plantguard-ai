from config import llm
from schemas.extraction import ShiftSignal
from prompts.extraction_prompts import extraction_prompt
structured_llm = llm.with_structured_output(ShiftSignal)

extraction_chain = extraction_prompt | structured_llm


def extract_shift_signal(line_id, shift, note_text):

    result = extraction_chain.invoke({
        "line_id": line_id,
        "shift": shift,
        "note_text": note_text
    })

    return result