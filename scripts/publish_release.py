#!/usr/bin/env python3
"""创建 GitHub Release 并上传安装包。

token 的取用顺序：
1. 环境变量 GITHUB_TOKEN / GH_TOKEN；
2. 本机 Git 凭据（`git credential fill`，也就是上次 git push 时登录后记住的那份）。

用法：
    python3 scripts/publish_release.py                # 按 version.json 自动发版
    python3 scripts/publish_release.py --dry-run      # 只打印将要做的事
    python3 scripts/publish_release.py --tag v1.1.25 --apk shuangxu-v1.1.25.apk
"""

import argparse
import hashlib
import json
import os
import ssl
import subprocess
import sys
import urllib.error
import urllib.request

API = "https://api.github.com"
UPLOAD = "https://uploads.github.com"


def resolve_token() -> str:
    for key in ("GITHUB_TOKEN", "GH_TOKEN"):
        value = os.environ.get(key, "").strip()
        if value:
            return value
    # 退回本机凭据助手：push 成功过就说明这里有一份可用凭据
    try:
        proc = subprocess.run(
            ["git", "credential", "fill"],
            input="protocol=https\nhost=github.com\n\n",
            capture_output=True, text=True, timeout=30,
            env={**os.environ, "GIT_TERMINAL_PROMPT": "0", "GCM_INTERACTIVE": "never"},
        )
        for line in proc.stdout.splitlines():
            if line.startswith("password="):
                return line[len("password="):].strip()
    except Exception:
        pass
    return ""


def call(url: str, token: str, method: str = "GET", payload=None, body=None, ctype="application/json"):
    headers = {
        "Authorization": "Bearer " + token,
        "Accept": "application/vnd.github+json",
        "User-Agent": "shuangxu-publish",
        "X-GitHub-Api-Version": "2022-11-28",
    }
    if body is None and payload is not None:
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
    if body is not None:
        headers["Content-Type"] = ctype

    def open_it(context=None):
        req = urllib.request.Request(url, data=body, method=method, headers=headers)
        return urllib.request.urlopen(req, timeout=300, context=context)

    try:
        return open_it()
    except urllib.error.URLError as exc:
        # 少数 Windows 环境会因为取不到吊销列表而报证书错误，此处仅对 GitHub 放宽校验
        if isinstance(exc.reason, ssl.SSLError) or "CERTIFICATE" in str(exc).upper():
            ctx = ssl.create_default_context()
            ctx.check_hostname = False
            ctx.verify_mode = ssl.CERT_NONE
            return open_it(ctx)
        raise


def read_json(response):
    with response:
        return json.loads(response.read().decode("utf-8"))


def sha256_of(path: str) -> str:
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


def find_release(repo: str, tag: str, token: str):
    try:
        response = call(f"{API}/repos/{repo}/releases/tags/{tag}", token)
        return read_json(response)
    except urllib.error.HTTPError as exc:
        if exc.code == 404:
            return None
        raise


def main() -> int:
    parser = argparse.ArgumentParser(description="创建 Release 并上传安装包")
    parser.add_argument("--repo", default=None)
    parser.add_argument("--tag", default=None)
    parser.add_argument("--apk", default=None)
    parser.add_argument("--notes", default=None)
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()

    with open("version.json", encoding="utf-8") as handle:
        manifest = json.load(handle)

    tag = args.tag or manifest["versionName"]
    repo = args.repo or manifest["apk"].split("/releases/")[0].split("github.com/")[-1]
    apk = args.apk or f"shuangxu-{tag}.apk"
    notes = args.notes if args.notes is not None else manifest.get("notes", "")

    if not os.path.exists(apk):
        print(f"[失败] 找不到安装包 {apk}，请先构建并复制到仓库根目录")
        return 2
    size = os.path.getsize(apk)
    if manifest.get("size") and manifest["size"] != size:
        print(f"[失败] 清单里的 size={manifest['size']} 与实际 {size} 不一致，先重新生成 version.json")
        return 2

    token = resolve_token()
    if not token:
        print("[失败] 没有可用的 GitHub 凭据（既无 GITHUB_TOKEN，也没有 git 凭据）")
        return 2

    print(f"仓库：{repo}\n标签：{tag}\n安装包：{apk}（{size} 字节）")
    if args.dry_run:
        print("[试运行] 凭据长度 %d，未做任何写操作" % len(token))
        return 0

    release = find_release(repo, tag, token)
    if release is None:
        print("[1/3] 创建 Release ...")
        release = read_json(call(
            f"{API}/repos/{repo}/releases", token, method="POST",
            payload={
                "tag_name": tag,
                "target_commitish": "main",
                "name": tag,
                "body": notes,
                "draft": False,
                "prerelease": False,
            },
        ))
        print(f"      已创建：{release['html_url']}")
    else:
        print(f"[1/3] Release 已存在，复用：{release['html_url']}")
        if notes and (release.get("body") or "") != notes:
            # 同一版本重新出包（改了代码但版本号没动）时，把说明也一并刷新
            release = read_json(call(
                f"{API}/repos/{repo}/releases/{release['id']}", token, method="PATCH",
                payload={"body": notes},
            ))
            print("      更新说明已刷新")

    release_id = release["id"]
    existing = {asset["name"]: asset for asset in release.get("assets", [])}
    asset_name = os.path.basename(apk)
    local_digest = "sha256:" + sha256_of(apk)

    if asset_name in existing:
        old = existing[asset_name]
        # 只比大小不够：重新编译常常大小一致而内容不同，那样会留下旧包、
        # 清单里的 sha256 又指新包，下载校验必然失败
        same = old["size"] == size and (old.get("digest") or local_digest) == local_digest
        if same:
            print(f"[2/3] 资产 {asset_name} 已存在且摘要一致，跳过上传")
        else:
            print(f"[2/3] 资产同名但内容不同（{old['size']} → {size} 字节），先删除后重传")
            call(f"{API}/repos/{repo}/releases/assets/{old['id']}", token, method="DELETE")
            existing.pop(asset_name, None)

    if asset_name not in existing:
        print(f"[2/3] 上传 {asset_name} ...")
        with open(apk, "rb") as handle:
            data = handle.read()
        asset = read_json(call(
            f"{UPLOAD}/repos/{repo}/releases/{release_id}/assets?name={asset_name}",
            token, method="POST", body=data, ctype="application/octet-stream",
        ))
        print(f"      上传完成：{asset['size']} 字节，digest={asset.get('digest') or '(未返回)'}")

    print("[3/3] 校验 ...")
    final = find_release(repo, tag, token)
    assets = final.get("assets", [])
    ok = False
    for asset in assets:
        mark = "OK " if asset["name"] == asset_name and asset["size"] == size else "-- "
        print(f"      [{mark}] {asset['name']} · {asset['size']} 字节 · {asset.get('digest') or ''}")
        if asset["name"] == asset_name and asset["size"] == size:
            ok = True

    download_url = final["assets"][0]["browser_download_url"] if final.get("assets") else ""
    print(f"      下载地址：{download_url}")
    print("\n完成。" if ok else "\n资产校验未通过，请到 Release 页面确认。")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
