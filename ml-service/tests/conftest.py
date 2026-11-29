import os
import tempfile

# Os testes nunca usam o volume real: cada execucao treina em uma pasta temporaria.
os.environ["MODEL_DIR"] = tempfile.mkdtemp(prefix="ml-service-testes-")
