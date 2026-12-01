# A language model on the state's own server: deployment step (provider `local`)

Where a unit's policy keeps case text on the state's servers (`ai_cloud_allowed` = 0), Claude and Gemini are refused. The
gateway's provider `local` answers instead, from a model server of the installation, so those units can use the AI drafts
and "Ask the case file". The code is built and tested with a stand-in model server; **no real model has been run** (the
build container cannot download model weights), and no model has been chosen or judged for Indian languages.

## What the gateway does
- Sends the chat request that vLLM, llama.cpp's server and Ollama all accept: `POST {LOCAL_AI_URL}/chat/completions`
  with the model name, the safety rules as the system message and the officer's text.
- Takes the address only from the installation's `LOCAL_AI_URL`, never from a request or a settings screen.
- Before every call, checks that the address is not a public one (every address the name resolves to must be loopback,
  private or otherwise not routed on the internet) and sends nothing if it is. It does not use the machine's HTTP proxy and
  follows no redirect. A model server on a **public** address of a state data centre is therefore refused: give the gateway
  its private address.
  For an `https` address the certificate is checked against the system's certificate store (install the state's own
  authority there). No API key is sent: keep the model server on the machine or a network only the gateway can reach.
- Refuses an answer cut off at the token limit, and drops a reasoning model's `<think>` part from the answer.
- Keeps only the HTTP status of an error in the AI log (a model server's error text may repeat the prompt).
- Everything else is as for any provider: the case check, the refusals on protected cases and of guilt, truth and
  prediction questions, the limit of 20 drafts per officer in 10 minutes, and the audit log.

## Steps for an installation
1. Choose an open model whose licence allows the use, that follows instructions in the languages the state needs, and that
   fits the server (a GPU is needed for answers in seconds; the gateway waits at most 4 minutes).
2. Run a model server on the gateway's machine or the state's private network, on a port other than the gateway's 8000 and
   the core's 8080, serving the model under a **plain name** (letters, digits, `.`, `_`, `-`; no `/` or `:`), for example:
   - vLLM: `vllm serve /opt/models/<folder> --served-model-name case-model --host 127.0.0.1 --port 8001`
   - llama.cpp: `llama-server -m /opt/models/<file>.gguf --alias case-model --host 127.0.0.1 --port 8001`
   - Ollama: `ollama cp <model> case-model`, then the address is `http://127.0.0.1:11434/v1`
3. **Set the context window to at least 32,000 tokens.** The draft of the final report and "Documents disagree" send much of
   a case file. A server that cuts a long prompt without saying so (Ollama's default does; set `OLLAMA_CONTEXT_LENGTH=32768`)
   may drop pieces of the file, or the safety rules, and still answer. Prefer a server that refuses a prompt too long for it,
   and check with a long fictional prompt whose first line asks for a word the answer must hold.
4. Switch off long reasoning before answering, if the model has it: the drafts ask for answers of 600 to 4,000 tokens,
   and a cut-off answer is refused.
5. In the gateway's environment set `LOCAL_AI_URL` (for example `http://127.0.0.1:8001/v1`) and `LOCAL_AI_MODEL`
   (`case-model`), and restart the gateway.
6. On the AI settings screen the state admin chooses `local` for each feature that should use it. Nothing changes until
   then.
7. **Score the model before it is switched on**: the evaluation set of Ask the case file, below; then walk the demo case
   (`docs/DEMO.md`, fictional data) through every AI button in the state's languages. The screens drop what they cannot
   ground (a fact, section or sentence without a real quote), so a weak model shows as many empty drafts.

## Scoring a model on the evaluation set (also the monthly check)
From `apps/web`, against a test installation with the demo case, as an officer on that case's team:

    ASK_EVAL_URL=https://case.example.gov.in/ai ASK_EVAL_TOKEN=<that officer's sign-in token> \
    ASK_EVAL_CASE=<the demo FIR's id> npx vitest run src/askFile.eval.test.ts -t "real model"

It sends the set's own fictional case file (not the demo case's text; the id only says whose request it is) through
`case_qa` with the provider chosen on the settings screen, waits when the draft limit is reached (about 20 minutes in all),
and prints the share of questions answered from an expected piece, the share of absent questions answered "not in the
file", the failing questions and the model's name. The pieces are found with the offline stand-in embedder, so the score is
the answering model's, not the search's. The requests stay in the AI log with no officer's decision.
