"""The questions "Ask the case file" refuses are refused alike in the browser and in the AI gateway (weekly review 14 Nov
2026): the three patterns of apps/web/src/askFile.ts are the gateway's REFUSED_QUESTIONS, character for character."""
import ast
import json
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


def web_patterns():
    src = (ROOT / "apps/web/src/askFile.ts").read_text(encoding="utf-8")
    return {why: re.search(rf"^const {name} = /(.*)/i$", src, re.M).group(1)
            for why, name in (("guilt", "GUILT"), ("truth", "TRUTH"), ("predict", "PREDICT"))}


def gateway_patterns():
    src = (ROOT / "services/ai-gateway/app/main.py").read_text(encoding="utf-8")
    block = src[src.index("REFUSED_QUESTIONS = {"):]
    block = block[:block.index("\n}\n")]
    out = {}
    for why, body in re.findall(r'"(\w+)": re\.compile\((.*?), re\.I\)', block, re.S):
        out[why] = "".join(re.findall(r'r"((?:[^"\\]|\\.)*)"', body))
    return out


def test_the_browser_and_the_gateway_refuse_the_same_questions():
    web, gateway = web_patterns(), gateway_patterns()
    assert set(web) == set(gateway) == {"guilt", "truth", "predict"}
    for why in web:
        assert web[why] == gateway[why], why


def test_both_remove_the_same_invisible_characters_and_read_the_same_lookalike_letters():
    # the browser names Unicode's property; the gateway lists its characters, so the list is compared with what node says
    web = (ROOT / "apps/web/src/askFile.ts").read_text(encoding="utf-8")
    gateway = (ROOT / "services/ai-gateway/app/main.py").read_text(encoding="utf-8")
    prop = re.search(r"^const INVISIBLE = /(.*)/gu$", web, re.M).group(1)
    listed = gateway[gateway.index("INVISIBLE = re.compile("):]
    listed = "".join(re.findall(r'"([^"]*)"', listed[:listed.index(")\n")]))
    chars = re.compile(ast.literal_eval(f'"{listed}"'))
    ignorable = subprocess.run(
        ["node", "-e", f"const r=/{prop}/u,o=[];for(let c=0;c<=0x10ffff;c++)if(r.test(String.fromCodePoint(c)))o.push(c);console.log(JSON.stringify(o))"],
        capture_output=True, text=True, check=True).stdout
    assert [c for c in range(0x110000) if chars.fullmatch(chr(c))] == json.loads(ignorable)
    pair = re.search(r'LOOKALIKE = str\.maketrans\("([^"]*)", "([^"]*)"\)', gateway).groups()
    assert pair == tuple(re.search(rf"^const {n} = '(.*)'$", web, re.M).group(1) for n in ("LOOKALIKE_FROM", "LOOKALIKE_TO"))
