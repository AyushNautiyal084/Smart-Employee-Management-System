# Set Claude environment variables
$env:ANTHROPIC_BASE_URL = "http://localhost:20128"
$env:ANTHROPIC_AUTH_TOKEN = "oma_live_your_key"

# Choose a model or profile
# Direct model (requires provider prefix):
# $env:ANTHROPIC_MODEL = "anthropic/claude-opus-5"

# Or use Omniroute profile (recommended):
$profile = "auto/claude-opus"

# Launch Claude via Omniroute
omniroute launch --profile $profile
