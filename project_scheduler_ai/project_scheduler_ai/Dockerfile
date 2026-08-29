FROM python:3.10-slim

WORKDIR /workspace

# Copy the app and models directories
COPY app/ /workspace/app/
COPY models/ /workspace/models/

# Install required dependencies
RUN pip install --no-cache-dir fastapi uvicorn scikit-learn pandas joblib pydantic

# Change working directory to app so uvicorn can find main:app
WORKDIR /workspace/app

# Expose the API port
EXPOSE 8000

# Start the FastAPI server
CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000"]
