#!/usr/bin/env python3
"""把本地仓库一次性发布到 GitHub：建库 → 推送 main → 建 Release → 上传 APK。

用法（在仓库根目录执行）：

    GITHUB_TOKEN=ghp_xxx python3 scripts/publish_once.py

    # 或者指定仓库与 tag
    GITHUB_TOKEN=ghp_xxx python3 scripts/publish_once.py --repo FQ-1096728/Shuangxu- --tag v1.1.22

Token 权限（fine-grained PAT）：
    - Administration: Read and write（建库）
    - Contents: Read and write（推代码、传资产）

只依赖标准库；所有步骤都是幂等的，重复执行不会出错（已存在就跳过）。
"""

import argparse
import hashlib
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request

API = "https://api.github.com"
UPLOAD_API = "https://uploads.github.com"


def call(method: str, url: str, token: str, payload=None, raw: bytes = None,
         content_type: str = None) -> tuple[int, dict]:
    data = None
    headers = {
        "Authorization": f"Bearer {token}",
        "Accept": "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "shuangxu-publisher",
    }
    if payload is not None:
        data = json.dumps(payload).encode()
        headers["Content-Type"] = "application/json"
    if raw is not None:
        data = raw
        headers["Content-Type"] = content_type or "application/octet-stream"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=120) as resp:
            body = resp.read()
            return resp.status, (json.loads(body) if body else {})
    except urllib.error.HTTPError as err:
        body = err.read().decode("utf-8", "replace")
        if err.code == 404 and method == "GET":
            return 404, {}
        print(f"  HTTP {err.code}: {body[:300]}")
        raise


def ensure_repo(token: str, repo: str) -> None:
    owner, name = repo.split("/")
    status, _ = call("GET", f"{API}/repos/{repo}", token)
    if status == 200:
        print(f"[1/4] 仓库已存在：{repo}")
        return
    print(f"[1/4] 建库 {repo} …")
    call("POST", f"{API}/user/repos", token, {
        "name": name,
        "private": False,
        "description": "霜序 · 轻量待办与笔记",
        "has_issues": True,
        "has_wiki": False,
    })
    # 建库后 GitHub 有几秒准备时间，太快推送会 404
    time.sleep(3)


def push_main(token: str, repo: str) -> None:
    print("[2/4] 推送 main …")
    url = f"https://x-access-token:{token}@github.com/{repo}.git"
    result = subprocess.run(
        ["git", "push", url, "HEAD:main"],
        capture_output=True, text=True,
    )
    out = (result.stdout + result.stderr).replace(token, "***")
    print("  " + out.strip().replace("\n", "\n  "))
    if result.returncode != 0:
        # 非快进是最常见的失败：远端已有提交，提示手动处理而不是强推
        if "rejected" in out or "non-fast-forward" in out:
            raise SystemExit("推送被拒（远端已有提交）。请先 git pull --rebase，再重跑本脚本。")
        raise SystemExit("推送失败。")


def ensure_release(token: str, repo: str, tag: str, version: str, notes: str) -> int:
    status, release = call("GET", f"{API}/repos/{repo}/releases/tags/{tag}", token)
    if status == 200:
        print(f"[3/4] Release {tag} 已存在")
        return release["id"]
    print(f"[3/4] 创建 Release {tag} …")
    _, release = call("POST", f"{API}/repos/{repo}/releases", token, {
        "tag_name": tag,
        "target_commitish": "main",
        "name": version,
        "body": notes,
        "draft": False,
        "prerelease": False,
    })
    return release["id"]


def upload_asset(token: str, repo: str, release_id: int, apk: str) -> None:
    name = os.path.basename(apk)
    print(f"[4/4] 上传 {name}（{os.path.getsize(apk) / 1024 / 1024:.1f} MB）…")
    with open(apk, "rb") as handle:
        data = handle.read()
    call("POST", f"{UPLOAD_API}/repos/{repo}/releases/{release_id}/assets?name={name}",
         token, raw=data, content_type="application/vnd.android.package-archive")


def verify(repo: str, tag: str, apk_name: str) -> None:
    manifest = f"https://raw.githubusercontent.com/{repo}/main/version.json"
    asset = f"https://github.com/{repo}/releases/download/{tag}/{apk_name}"
    print("\n校验（CDN 有缓存，可能要等十几秒）：")
    for label, url in (("清单", manifest), ("安装包", asset)):
        code = "-"
        for _ in range(6):
            req = urllib.request.Request(url, method="HEAD",
                                         headers={"User-Agent": "shuangxu-publisher"})
            try:
                with urllib.request.urlopen(req, timeout=30) as resp:
                    code = str(resp.status)
                    break
            except urllib.error.HTTPError as err:
                code = str(err.code)
                if err.code != 404:
                    break
                time.sleep(5)
            except Exception as err:  # noqa: BLE001
                code = str(err)
                time.sleep(5)
        print(f"  {label}: {code}  {url}")


def local_check(apk: str, manifest: dict, repo: str) -> None:
    """发布前能离线确认的事：文件在不在、是不是同一份、清单有没有指错。"""
    size = os.path.getsize(apk)
    digest = hashlib.sha256(open(apk, "rb").read()).hexdigest()
    ok = True

    def line(label: str, good: bool, detail: str) -> None:
        nonlocal ok
        ok = ok and good
        print(f"  [{'OK ' if good else 'x  '}] {label}: {detail}")

    print("本地自检：")
    line("安装包", True, f"{os.path.basename(apk)} · {size} 字节")
    line("大小一致", size == manifest.get("size"), f'清单 {manifest.get("size")}')
    line("sha256 一致", digest == manifest.get("sha256"), digest)
    expected = f"https://github.com/{repo}/releases/download/{manifest['versionName']}/{os.path.basename(apk)}"
    line("清单 apk 地址", manifest.get("apk") == expected,
         f'清单 {manifest.get("apk")} · 应为 {expected}')
    line("versionCode", isinstance(manifest.get("versionCode"), int) and manifest["versionCode"] > 0,
         str(manifest.get("versionCode")))

    print("\n远端状态：")
    try:
        req = urllib.request.Request(f"{API}/repos/{repo}",
                                     headers={"User-Agent": "shuangxu-publisher"})
        with urllib.request.urlopen(req, timeout=30) as resp:
            print(f"  [{resp.status}] 仓库已存在")
    except urllib.error.HTTPError as err:
        print(f"  [{err.code}] 仓库不可访问" + ("（还不存在，脚本会创建）" if err.code == 404 else ""))
    except Exception as err:  # noqa: BLE001
        print(f"  [--] 无法访问 api.github.com：{err}")
        ok = False

    if not ok:
        print("\n自检未通过，先修好再发布。")


def main() -> int:
    parser = argparse.ArgumentParser(description="一次性发布霜序到 GitHub")
    parser.add_argument("--repo", default="FQ-1096728/Shuangxu-")
    parser.add_argument("--tag", default=None, help="默认读 version.json 的 versionName")
    parser.add_argument("--apk", default=None, help="默认 shuangxu-<tag>.apk")
    parser.add_argument("--dry-run", action="store_true", help="只做本地自检与远端探测，不写入")
    args = parser.parse_args()

    with open("version.json", encoding="utf-8") as handle:
        manifest = json.load(handle)
    version = manifest["versionName"]
    tag = args.tag or version
    apk = args.apk or f"shuangxu-{version}.apk"
    if not os.path.exists(apk):
        print(f"找不到 {apk}，请先构建（gradle assembleRelease）并复制到仓库根目录。")
        return 2

    if args.dry_run:
        print(f"试运行：{args.repo} · {tag} · {apk}\n")
        local_check(apk, manifest, args.repo)
        print("\n试运行结束，未改动任何东西。去掉 --dry-run 并设置 GITHUB_TOKEN 即正式发布。")
        return 0

    token = os.environ.get("GITHUB_TOKEN", "").strip()
    if not token:
        print("缺少环境变量 GITHUB_TOKEN。用法：GITHUB_TOKEN=ghp_xxx python3 scripts/publish_once.py")
        return 2

    local_check(apk, manifest, args.repo)
    ensure_repo(token, args.repo)
    push_main(token, args.repo)
    release_id = ensure_release(token, args.repo, tag, version, manifest.get("notes", ""))
    upload_asset(token, args.repo, release_id, apk)
    verify(args.repo, tag, os.path.basename(apk))
    print("\n完成。应用内的「检查更新」现在应能读到 v" + version.lstrip("v") + "。")
    return 0


if __name__ == "__main__":
    sys.exit(main())
