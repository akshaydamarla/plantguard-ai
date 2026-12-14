from fastapi import FastAPI
from routes.extraction import router as extraction_router
from routes.playbook import router as playbook_router

app = FastAPI(
    title="Production Disruption AI Service",
    version="1.0.0"
)

app.include_router(extraction_router)
app.include_router(playbook_router)

@app.get("/")
def home():
    return {"message": "Production AI Service Running"}


@app.get("/health")
def health():
    return {"status": "healthy"}