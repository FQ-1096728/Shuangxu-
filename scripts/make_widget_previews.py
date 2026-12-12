#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""生成桌面小组件的启动器预览图（drawable-nodpi/widget_preview_*.png）。

预览图只是「选组件时的缩略图」，系统拿不到真实数据，所以这里按真实布局的
尺寸、字号、间距画一版静态样张：卡片底、头部、分割线、勾选圈、胶囊进度条
都与 widget_*.xml 一一对应。

依赖本机 Edge/Chrome 的无头模式截图（Windows 默认路径，可用 EDGE_BIN 覆盖）。
"""

import os
import struct
import subprocess
import sys
import tempfile
from string import Template

# 与 make_widget_layouts.py 的 SPECS 保持一致（单位：dp）
SPECS = {
    "small": dict(width=155, height=155, pad=12, radius=22, title=16, sub=9, count=10,
                  add=26, task=12, time=10, check=17, gap=7, row_h=28, bar_h=3,
                  bar_top=6, rows=2, div_top=3),
    "medium": dict(width=330, height=160, pad=12, radius=24, title=17, sub=10, count=10,
                   add=28, task=13, time=10, check=19, gap=8, row_h=30, bar_h=4,
                   bar_top=6, rows=3, div_top=3),
    "large": dict(width=330, height=330, pad=16, radius=24, title=20, sub=11, count=11,
                  add=32, task=14, time=11, check=21, gap=9, row_h=34, bar_h=4,
                  bar_top=10, rows=7, div_top=5),
}

# 每个尺寸画 3 倍宽的位图：启动器缩略图在高分屏上也不糊
TARGET_WIDTH = {"small": 420, "medium": 760, "large": 760}

TASKS = [
    "晨间阅读 30 分钟", "整理周报并发给组长", "买咖啡豆", "背 20 个单词",
    "去健身房", "给妈妈打电话", "整理相册",
]
TIMES = ["08:00", "14:30", "已完成", "第3/21天", "19:00", "明天", "12/15"]

CHECK_SVG = """<svg viewBox="0 0 24 24" width="100%" height="100%">
<path d="M12,2.2A9.8,9.8 0 1,1 12,21.8A9.8,9.8 0 1,1 12,2.2Z" fill="{accent}"/>
<path d="M6.8,12.3L10.3,15.7L17.2,8.4" fill="none" stroke="#fff" stroke-width="2.2"
 stroke-linecap="round" stroke-linejoin="round"/></svg>"""


def find_browser():
    env = os.environ.get("EDGE_BIN")
    if env and os.path.exists(env):
        return env
    for p in (
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
    ):
        if os.path.exists(p):
            return p
    raise SystemExit("找不到 Edge/Chrome，可用 EDGE_BIN 指定路径")


def render_html(name, s, k):
    def px(v):
        return "%.2fpx" % (v * k)

    rows = []
    for i in range(s["rows"]):
        done = i == 2
        late = i == 1
        check = CHECK_SVG.format(accent="#7566E8") if done else ""
        border = "" if i == 0 else "border-top:1px solid rgba(117,102,232,0.15);"
        rows.append(
            '<div class="row" style="min-height:{rh};{border}">'
            '<div class="chk" style="width:{ck};height:{ck};{chkstyle}">{check}</div>'
            '<div class="task" style="font-size:{tf};margin-left:{gap};{taskstyle}">{title}</div>'
            '<div class="time" style="font-size:{tmf};{timestyle}">{time}</div>'
            "</div>".format(
                rh=px(s["row_h"]), border=border, ck=px(s["check"]),
                chkstyle="" if done else ("border:%s solid rgba(117,102,232,0.48);" % px(1.9)),
                check=check, tf=px(s["task"]), gap=px(s["gap"]),
                taskstyle="color:#706C87;text-decoration:line-through;" if done else "",
                title=TASKS[i % len(TASKS)], tmf=px(s["time"]),
                timestyle=("color:#706C87;" if done else ("color:#E46170;" if late else "color:#7566E8;")),
                time=TIMES[i % len(TIMES)],
            )
        )

    count = "3 项" if name == "small" else "还剩 3 项"
    sub = "12月12日" if name == "small" else "12月12日 星期六"

    return Template("""<!DOCTYPE html><html><head><meta charset="utf-8"><style>
*{box-sizing:border-box;margin:0;padding:0}
html,body{width:$w;height:$h;background:transparent;overflow:hidden;
 font-family:"Microsoft YaHei UI","PingFang SC",sans-serif;
 -webkit-font-smoothing:antialiased}
.card{width:$w;height:$h;background:rgba(255,255,255,0.97);
 border:1px solid rgba(0,0,0,0.07);border-radius:$radius;
 padding:$pad;display:flex;flex-direction:column;color:#211E33}
.head{display:flex;align-items:center}
.col{flex:1;min-width:0}
.title{font-weight:700;font-size:$title;line-height:1.06}
.sub{color:#706C87;font-size:$subf;margin-top:$subt;line-height:1.06}
.count{color:#706C87;font-size:$cf;margin-right:$cm;white-space:nowrap}
.add{width:$add;height:$add;border-radius:50%;background:#7566E8;position:relative;flex:none}
.add::before,.add::after{content:"";position:absolute;background:#fff;border-radius:$addr;
 left:50%;top:50%;transform:translate(-50%,-50%)}
.add::before{width:52%;height:$plusw}
.add::after{width:$plusw;height:52%}
.list{flex:1;display:flex;flex-direction:column;justify-content:center;overflow:hidden;margin-top:$dt}
.row{display:flex;align-items:center}
.chk{border-radius:50%;flex:none;position:relative}
.task{flex:1;min-width:0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.time{white-space:nowrap;margin-left:$tm}
.bar{height:$bh;border-radius:$br;background:rgba(117,102,232,0.08);margin-top:$bt;overflow:hidden}
.bar>i{display:block;height:100%;width:45%;background:#7566E8;border-radius:$br}
</style></head><body>
<div class="card">
  <div class="head">
    <div class="col">
      <div class="title">待办</div>
      <div class="sub">$sub</div>
    </div>
    <div class="count">$count</div>
    <div class="add"></div>
  </div>
  <div class="list">$rows</div>
  <div class="bar"><i></i></div>
</div>
</body></html>""").substitute(
        w=px(s["width"]), h=px(s["height"]), radius=px(s["radius"]), pad=px(s["pad"]),
        title=px(s["title"]), subf=px(s["sub"]), subt=px(2), cf=px(s["count"]),
        cm=px(8), add=px(s["add"]), addr=px(2), plusw=px(2.1), dt=px(s["div_top"]),
        tm=px(6), bh=px(s["bar_h"]), br=px(s["bar_h"] * 1.5), bt=px(s["bar_top"]),
        sub=sub, count=count, rows="".join(rows),
    )


def png_size(path):
    raw = open(path, "rb").read(33)
    return struct.unpack(">II", raw[16:24])


def main():
    res_dir = sys.argv[1] if len(sys.argv) > 1 else "app/src/main/res/drawable-nodpi"
    out_dir = os.path.join(res_dir)
    browser = find_browser()
    tmp = tempfile.mkdtemp(prefix="widgetprev-")

    for name, s in SPECS.items():
        target_w = TARGET_WIDTH[name]
        k = target_w / s["width"]
        w = int(round(s["width"] * k))
        h = int(round(s["height"] * k))
        html = os.path.join(tmp, "widget_%s.html" % name)
        png = os.path.join(tmp, "widget_%s.png" % name)
        with open(html, "w", encoding="utf-8", newline="\n") as f:
            f.write(render_html(name, s, k))

        subprocess.run([
            browser, "--headless=new", "--disable-gpu", "--hide-scrollbars",
            "--force-device-scale-factor=1", "--default-background-color=00000000",
            "--window-size=%d,%d" % (w, h),
            "--screenshot=" + png,
            "file:///" + html.replace("\\", "/"),
        ], check=False, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

        if not os.path.exists(png):
            raise SystemExit("截图失败：%s" % html)
        target = os.path.join(out_dir, "widget_preview_%s.png" % name)
        os.replace(png, target)
        print("%-14s %dx%d -> %s" % (name, *png_size(target), target))


if __name__ == "__main__":
    main()
