"""
生成压测用的账号和令牌，输出 perf/tokens.csv。

用法（后端已在 8080 启动）：
    python perf/gen_tokens.py            # 默认 50 个账号
    python perf/gen_tokens.py 100        # 指定账号数量

说明：
1. 账号名 perf01、perf02……密码统一 123456，已存在会跳过注册
2. 令牌有效期 2 小时，过期后重新跑一次本脚本即可
3. 登录接口有限流（10 次/分钟/IP），所以生成令牌前请先关闭限流：
       java -jar xxx.jar --rate-limit.enabled=false
   或者临时把 application.yml 里的 rate-limit.enabled 改成 false
"""

import json
import sys
import urllib.error
import urllib.request
from pathlib import Path

BASE = "http://localhost:8080/api"
PASSWORD = "123456"
COUNT = int(sys.argv[1]) if len(sys.argv) > 1 else 50
OUT = Path(__file__).resolve().parent / "tokens.csv"


def call(method, path, payload=None, token=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req) as resp:
            return json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return json.loads(e.read().decode("utf-8", "replace"))


def main():
    rows = []
    for i in range(1, COUNT + 1):
        username = f"perf{i:02d}"
        r = call("POST", "/user/register", {
            "username": username, "password": PASSWORD, "confirmPassword": PASSWORD,
            "nickname": f"压测用户{i:02d}"
        })
        if r["code"] != 1 and r["msg"] != "账号已存在":
            print(f"  注册 {username} 失败：{r['msg']}")
            continue

        r = call("POST", "/user/login", {"username": username, "password": PASSWORD})
        if r["code"] != 1:
            print(f"  登录 {username} 失败：{r['msg']}")
            print("  提示：如果提示「操作过于频繁」，说明限流没关，用 --rate-limit.enabled=false 重启后端")
            continue

        rows.append((username, r["data"]["token"]))

    OUT.write_text("username,token\n" + "\n".join(f"{u},{t}" for u, t in rows) + "\n",
                   encoding="utf-8")
    print(f"已写入 {OUT}，共 {len(rows)} 个令牌（有效期 2 小时）")


if __name__ == "__main__":
    main()
