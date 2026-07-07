from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
import ollama
import json

app = FastAPI()

# Allow Spring Boot to call this API
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

class SymptomRequest(BaseModel):
    symptoms: str

VALID_SPECIALIZATIONS = [
    "Dermatologist", "Cardiologist", "Orthopedic", "Neurologist", "General Physician"
]

# Fallback keyword map (used only if Llama fails/unavailable)
SYMPTOM_MAP = {
    "skin": "Dermatologist", "rash": "Dermatologist", "acne": "Dermatologist", "itching": "Dermatologist",
    "heart": "Cardiologist", "chest pain": "Cardiologist", "breathing": "Cardiologist",
    "bone": "Orthopedic", "joint": "Orthopedic", "fracture": "Orthopedic", "back pain": "Orthopedic",
    "headache": "Neurologist", "migraine": "Neurologist", "seizure": "Neurologist",
    "fever": "General Physician", "cold": "General Physician", "cough": "General Physician",
}

# Quick local check so obvious small talk never hits the symptom prompt at all.
GREETING_WORDS = {
    "hi", "hello", "hey", "hii", "hiii", "yo", "sup",
    "good morning", "good afternoon", "good evening",
    "thanks", "thank you", "bye", "goodbye", "ok", "okay",
    "who are you", "what can you do", "help"
}

GREETING_REPLY = (
    "Hi there! I'm the Hospital Assistant 👋 "
    "Tell me what symptoms you're experiencing (e.g. \"I have a skin rash\" or "
    "\"I've had a headache for two days\") and I'll suggest the right doctor for you."
)


def is_greeting(text: str) -> bool:
    lower = text.lower().strip().strip("!.?")
    return lower in GREETING_WORDS or len(lower) <= 3


@app.post("/suggest-doctor")
async def suggest_doctor(request: SymptomRequest):
    symptoms = request.symptoms.strip()

    if not symptoms:
        return {"success": True, "type": "general", "message": GREETING_REPLY}

    # Step 1: obvious greetings/small talk never go to the LLM
    if is_greeting(symptoms):
        return {"success": True, "type": "general", "message": GREETING_REPLY}

    prompt = f"""You are a hospital triage assistant. The patient may either be describing a medical symptom, or just making small talk / greeting you.

First decide: is this an actual medical symptom description? (true/false)
If it IS a medical symptom, choose ONE specialization from this exact list:
Dermatologist, Cardiologist, Orthopedic, Neurologist, General Physician

Patient message: "{symptoms}"

Reply with ONLY valid JSON, nothing else, no markdown, no explanation outside JSON, in this exact shape:
{{"is_symptom": true_or_false, "specialization": "<one of the list above, or empty string if not a symptom>", "reason": "<short one-line reason, or a short friendly reply if not a symptom>"}}
"""

    try:
        response = ollama.chat(
            model="llama3.2",
            messages=[{"role": "user", "content": prompt}]
        )

        content = response["message"]["content"].strip()

        # Clean if model wraps in ```json ... ```
        if "```" in content:
            content = content.split("```")[1]
            content = content.replace("json", "", 1).strip()

        result = json.loads(content)
        is_symptom = result.get("is_symptom", True)
        reason = (result.get("reason") or "").strip()

        if not is_symptom:
            return {
                "success": True,
                "type": "general",
                "message": reason or GREETING_REPLY,
                "source": "llama3.2"
            }

        specialization = result.get("specialization", "General Physician")

        # Safety check - make sure it's a valid specialization
        if specialization not in VALID_SPECIALIZATIONS:
            specialization = fallback_match(symptoms)

        return {
            "success": True,
            "type": "symptom",
            "specialization": specialization,
            "reason": reason or "Based on your symptoms",
            "source": "llama3.2"
        }

    except Exception as e:
        # Ollama not running / parsing failed -> fallback to keyword match
        specialization = fallback_match(symptoms)
        return {
            "success": True,
            "type": "symptom",
            "specialization": specialization,
            "reason": "Matched using fallback (AI unavailable)",
            "source": "fallback",
            "error": str(e)
        }


def fallback_match(symptoms: str) -> str:
    lower = symptoms.lower()
    for keyword, spec in SYMPTOM_MAP.items():
        if keyword in lower:
            return spec
    return "General Physician"


@app.get("/health")
def health():
    return {"status": "Python AI running", "model": "llama3.2"}
