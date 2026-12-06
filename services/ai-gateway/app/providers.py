"""AI providers behind one interface. Every provider takes plain text in and returns plain text out.

Claude (Anthropic Messages API) and Gemini (Google Generative Language API) are real network providers.
`local` is a language model on the state's own server (docs/DEPLOY-LOCAL-MODEL.md): no text leaves the installation.
`fake` is an offline provider for tests and for demos without API keys.
"""
from __future__ import annotations

import ipaddress
import os
import socket
import ssl
from dataclasses import dataclass

import httpx


class ProviderError(Exception):
    """Raised when a provider cannot answer (missing key, HTTP error, empty reply)."""


@dataclass
class Completion:
    text: str
    provider: str
    model: str
    input_tokens: int | None = None
    output_tokens: int | None = None


class Provider:
    name = "base"
    # True when the text leaves the state's own servers. A unit's policy "ai_cloud_allowed" = 0 refuses such providers.
    cloud = True

    def complete(self, *, model: str, system: str, prompt: str, max_tokens: int) -> Completion:  # pragma: no cover
        raise NotImplementedError


class ClaudeProvider(Provider):
    name = "claude"
    url = "https://api.anthropic.com/v1/messages"

    def __init__(self, api_key: str | None = None, client: httpx.Client | None = None):
        self.api_key = api_key if api_key is not None else os.environ.get("ANTHROPIC_API_KEY", "")
        self.client = client or httpx.Client(timeout=60)

    def complete(self, *, model, system, prompt, max_tokens):
        if not self.api_key:
            raise ProviderError("ANTHROPIC_API_KEY is not set")
        body = {"model": model, "max_tokens": max_tokens, "messages": [{"role": "user", "content": prompt}]}
        if system:
            body["system"] = system
        r = self.client.post(self.url, json=body, headers={
            "x-api-key": self.api_key, "anthropic-version": "2023-06-01", "content-type": "application/json"})
        if r.status_code != 200:
            raise ProviderError(f"Claude returned HTTP {r.status_code}: {r.text[:300]}")
        data = r.json()
        text = "".join(b.get("text", "") for b in data.get("content", []) if b.get("type") == "text")
        if not text:
            raise ProviderError("Claude returned no text")
        usage = data.get("usage", {})
        return Completion(text, self.name, data.get("model", model), usage.get("input_tokens"), usage.get("output_tokens"))


class GeminiProvider(Provider):
    name = "gemini"
    base = "https://generativelanguage.googleapis.com/v1beta/models"

    def __init__(self, api_key: str | None = None, client: httpx.Client | None = None, thinking_tokens: int | None = None):
        self.api_key = api_key if api_key is not None else os.environ.get("GEMINI_API_KEY", "")
        self.client = client or httpx.Client(timeout=60)
        # Gemini counts its thinking in maxOutputTokens (825 of 1024 in a fact check): the installation sets the room
        self.thinking_tokens = thinking_tokens if thinking_tokens is not None else int(os.environ.get("GEMINI_THINKING_TOKENS") or 0)

    def complete(self, *, model, system, prompt, max_tokens):
        if not self.api_key:
            raise ProviderError("GEMINI_API_KEY is not set")
        body = {"contents": [{"role": "user", "parts": [{"text": prompt}]}],
                "generationConfig": {"maxOutputTokens": max_tokens + self.thinking_tokens}}
        if system:
            body["systemInstruction"] = {"parts": [{"text": system}]}
        r = self.client.post(f"{self.base}/{model}:generateContent", json=body,
                             headers={"x-goog-api-key": self.api_key, "content-type": "application/json"})
        if r.status_code != 200:
            raise ProviderError(f"Gemini returned HTTP {r.status_code}: {r.text[:300]}")
        data = r.json()
        cands = data.get("candidates") or []
        parts = (cands[0].get("content", {}).get("parts", []) if cands else [])
        text = "".join(p.get("text", "") for p in parts)
        if not text:
            raise ProviderError("Gemini returned no text")
        if cands[0].get("finishReason") == "MAX_TOKENS":
            raise ProviderError("Gemini's answer was cut off at the token limit; raise GEMINI_THINKING_TOKENS")
        usage = data.get("usageMetadata", {})
        return Completion(text, self.name, model, usage.get("promptTokenCount"), usage.get("candidatesTokenCount"))


class LocalProvider(Provider):
    """A model server of the installation that speaks the OpenAI chat route (vLLM, llama.cpp's server and Ollama do). Its
    address comes only from the installation (LOCAL_AI_URL), never from a request or a settings screen. A unit that keeps
    case text on the state's servers may use it, so every call first checks that the address is not a public one."""
    name = "local"
    cloud = False

    def __init__(self, url: str | None = None, client: httpx.Client | None = None, resolve=socket.getaddrinfo):
        self.url = (url if url is not None else os.environ.get("LOCAL_AI_URL", "")).rstrip("/")
        # trust_env=False: never through the machine's outbound proxy. The default SSL context reads the system's certificate
        # store, where a state's own authority is installed. A slow model on a CPU may take minutes.
        self.client = client or httpx.Client(timeout=240, trust_env=False, verify=ssl.create_default_context())
        self.resolve = resolve

    def _check_own_server(self):
        if not self.url:
            raise ProviderError("LOCAL_AI_URL is not set: this installation has no model server of its own")
        url = httpx.URL(self.url)
        if url.scheme not in ("http", "https") or not url.host:
            raise ProviderError("LOCAL_AI_URL must be the http or https address of the model server")
        try:
            found = [ipaddress.ip_address(a[4][0]) for a in self.resolve(url.host, url.port, type=socket.SOCK_STREAM)]
        except OSError:
            raise ProviderError("the model server named in LOCAL_AI_URL cannot be found")
        # an IPv4-mapped address is its IPv4 one; a 6to4 or Teredo address goes out through a relay, so it is never taken (weekly review 5 Dec)
        def public(ip):
            return getattr(ip, "sixtofour", None) is not None or getattr(ip, "teredo", None) is not None or (getattr(ip, "ipv4_mapped", None) or ip).is_global
        if not found or any(public(ip) for ip in found):
            raise ProviderError("LOCAL_AI_URL is not a server of this installation (it has a public address), so no text was sent")

    def complete(self, *, model, system, prompt, max_tokens):
        self._check_own_server()
        messages = [{"role": "system", "content": system}] if system else []
        messages.append({"role": "user", "content": prompt})
        r = self.client.post(f"{self.url}/chat/completions",
                             json={"model": model, "max_tokens": max_tokens, "stream": False, "messages": messages})
        if r.status_code != 200:
            # the status only: a model server's error body may repeat the prompt, and the error is written to the AI log
            raise ProviderError(f"the local model server returned HTTP {r.status_code}")
        data = r.json()
        choice = (data.get("choices") or [{}])[0]
        if choice.get("finish_reason") == "length":
            raise ProviderError("the local model's answer was cut off at the token limit; if it reasons before it answers, "
                                "switch that off on the model server")
        # a reasoning model may put its thinking in the answer: it is not part of the draft
        text = (choice.get("message", {}).get("content") or "").rsplit("</think>", 1)[-1].strip()
        if not text or text.startswith("<think>"):
            raise ProviderError("the local model returned no text")
        usage = data.get("usage") or {}
        return Completion(text, self.name, data.get("model", model), usage.get("prompt_tokens"), usage.get("completion_tokens"))


class FakeProvider(Provider):
    """Deterministic offline provider: echoes a marked draft so tests and keyless demos work."""
    name = "fake"
    cloud = False

    def complete(self, *, model, system, prompt, max_tokens):
        return Completion(f"[demo draft] {prompt[:max_tokens]}", self.name, model, len(prompt.split()), 0)
