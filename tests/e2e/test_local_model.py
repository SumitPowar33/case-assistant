"""A unit whose policy keeps case text on the state's servers drafts with the state's own model: the IO is refused while the
feature uses a cloud provider; the admin chooses "local" on the settings screen; the IO's questions then go to the model
server named by the installation (LOCAL_AI_URL) and the answer reaches the screen, marked as that model's. The model is a
stand-in here: a tiny server on this machine with the OpenAI chat route. Fictional data; keys made up for this run."""
import contextlib
import http.server
import json
import secrets
import sys
import threading

from playwright.sync_api import expect, sync_playwright

from conftest import ROOT, running_core, serving_web, no_tour
from test_ai_gateway import running_gateway
from test_load_data import sign_in

sys.path.insert(0, str(ROOT / "scripts"))
from demo_case import load_demo  # noqa: E402

DB = "caseapp_e2e_local_model"
ANSWER = "Fictional answer of the state's own model: read section 318 of the BNS in the Act."


@contextlib.contextmanager
def model_server():
    """Yields (its address, the requests it got)."""
    asked = []

    class Model(http.server.BaseHTTPRequestHandler):
        def do_POST(self):
            asked.append((self.path, json.loads(self.rfile.read(int(self.headers["Content-Length"])))))
            body = json.dumps({"model": "state-model-e2e", "usage": {"prompt_tokens": 9, "completion_tokens": 5},
                               "choices": [{"message": {"content": ANSWER}, "finish_reason": "stop"}]}).encode()
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def log_message(self, *args):
            pass

    server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Model)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    try:
        yield f"http://127.0.0.1:{server.server_port}/v1", asked
    finally:
        server.shutdown()
        server.server_close()


def test_a_unit_without_cloud_ai_uses_the_states_own_model_chosen_on_the_settings_screen(tmp_path, monkeypatch):
    secret = secrets.token_urlsafe(48)
    with running_core(DB, secret=secret) as (api, admin, password), model_server() as (model_url, asked):
        demo = load_demo(api.base, admin, password, tag="localai")
        root = api.token(admin, password)
        status, body = api.call("POST", "/api/policy-settings", {"level": "state", "stateCode": "MH", "key": "ai_cloud_allowed",
                                                                  "value": 0, "reason": "Fictional order: case text stays on state servers"}, root)
        assert status == 201, body
        io_name = "io.localai"
        io = api.token(io_name, demo["accounts"][io_name])
        monkeypatch.setenv("LOCAL_AI_URL", model_url)
        monkeypatch.setenv("LOCAL_AI_MODEL", "state-model-e2e")
        with running_gateway(api.base, secret, tmp_path / "gateway.sqlite3", "e2e-gateway-local-model.log") as gw:
            ask = {"feature": "case_qa", "prompt": "Fictional FIR text", "prompt_version": "e2e@1", "case_ref": demo["fir_id"]}
            status, body = gw.call("POST", "/v1/generate", ask, io)
            assert status == 403 and "state's servers" in body and asked == []
            with serving_web(api.base, gw.base) as web, sync_playwright() as p:
                browser = p.chromium.launch()
                page = no_tour(browser.new_page())
                page.set_default_timeout(15000)
                page.goto(web)
                sign_in(page, admin, password)
                page.get_by_role("link", name="AI settings").click()
                expect(page.get_by_text("\"local\" is a model on the state's own server")).to_be_visible()
                feature = "Explain an old-to-new law section in plain words"
                page.get_by_label(f"Provider for {feature}").select_option("local")
                page.get_by_role("button", name=f"Save {feature}").click()
                expect(page.get_by_text(f"Saved: {feature} now uses local / state-model-e2e.")).to_be_visible()
                browser.close()

                assert gw.call("PUT", "/v1/settings/case_qa", {"provider": "local"}, root)[0] == 200
                status, body = gw.call("POST", "/v1/generate", ask, io)
                assert status == 200 and (body["provider"], body["model"], body["draft"]) == ("local", "state-model-e2e", ANSWER), body

                browser = p.chromium.launch()
                page = no_tour(browser.new_page())
                page.set_default_timeout(15000)
                page.goto(web)
                sign_in(page, io_name, demo["accounts"][io_name])
                page.goto(web + "/#/laws")
                page.get_by_role("button", name="Explain in plain words").first.click()
                page.get_by_role("button", name="Explain with AI").click()
                expect(page.get_by_text(ANSWER)).to_be_visible()
                expect(page.get_by_text("local · state-model-e2e")).to_be_visible()
                browser.close()
        assert [path for path, _ in asked] == ["/v1/chat/completions"] * 2
        sent = asked[-1][1]
        assert sent["model"] == "state-model-e2e" and [m["role"] for m in sent["messages"]] == ["system", "user"]
        assert "Never judge guilt" in sent["messages"][0]["content"]
        assert "Fictional Informant" not in json.dumps(sent)   # the law finder sends nothing of any case
