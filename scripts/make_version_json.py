#!/usr/bin/env python3
"""生成 version.json —— 应用内的更新检测读的就是这个文件。

用法（在仓库根目录执行）：
    python3 scripts/make_version_json.py \
        --apk dist/shuangxu-v1.1.20.apk \
        --version-name v1.1.20 \
        --version-code 20 \
        --repo FQ-1096728/Shuangxu- \
        --tag v1.1.20 \
        --notes "本次更新内容"

字段说明：
    versionCode   与 build.gradle.kts 里的 versionCode 一致，应用按它比较新旧
    apk           Release 资产的规范地址；加速源会在前面拼代理前缀
    size / sha256 下载后校验用，size 也用来显示「多大」
    minVersionCode 低于它的版本会被标记为「建议立即更新」
"""

import argparse
import hashlib
import json
import os
import sys


def sha256_of(path: str) -> str:
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(64 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    parser = argparse.ArgumentParser(description="生成霜序的 version.json")
    parser.add_argument("--apk", required=True, help="构建出的 APK 路径")
    parser.add_argument("--version-name", required=True, help="如 v1.1.20")
    parser.add_argument("--version-code", required=True, type=int)
    parser.add_argument("--repo", required=True, help="owner/repo")
    parser.add_argument("--tag", required=True, help="GitHub Release 的 tag")
    parser.add_argument("--notes", default="", help="更新说明，可多行")
    parser.add_argument("--notes-file", default="", help="从文件读取更新说明")
    parser.add_argument("--min-version-code", type=int, default=0)
    parser.add_argument("--published-at", default="")
    parser.add_argument("--out", default="version.json")
    args = parser.parse_args()

    if not os.path.isfile(args.apk):
        print(f"APK 不存在：{args.apk}", file=sys.stderr)
        return 1

    notes = args.notes
    if args.notes_file and os.path.isfile(args.notes_file):
        with open(args.notes_file, encoding="utf-8") as handle:
            notes = handle.read().strip()
    if not notes:
        notes = "稳定性与细节优化。"

    asset = f"shuangxu-{args.version_name}.apk"
    data = {
        "versionCode": args.version_code,
        "versionName": args.version_name,
        "notes": notes,
        "apk": f"https://github.com/{args.repo}/releases/download/{args.tag}/{asset}",
        "size": os.path.getsize(args.apk),
        "sha256": sha256_of(args.apk),
        "publishedAt": args.published_at or "",
        "minVersionCode": args.min_version_code,
    }

    with open(args.out, "w", encoding="utf-8") as handle:
        json.dump(data, handle, ensure_ascii=False, indent=2)
        handle.write("\n")

    print(json.dumps(data, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
