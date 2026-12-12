#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""生成三套桌面小组件布局。

三份布局的差异只有：内边距、字号、行高、行数。手写容易漏改其中一处，
所以用同一份模板生成，改样式时只动这里，三份永远一致。
"""

import os
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else "app/src/main/res/layout"

SPECS = {
    "small": dict(rows=2, pad=12, title=16, sub=9, count=10, add=26, min_h=28,
                  task=12, time=10, check=17, gap=7, vpad=4, bar_top=6, bar_h=3,
                  bg="@drawable/widget_bg_small", div_top=3),
    "medium": dict(rows=3, pad=12, title=17, sub=10, count=10, add=28, min_h=30,
                   task=13, time=10, check=19, gap=8, vpad=4, bar_top=6, bar_h=4,
                   bg="@drawable/widget_bg", div_top=3),
    "large": dict(rows=7, pad=16, title=20, sub=11, count=11, add=32, min_h=34,
                  task=14, time=11, check=21, gap=9, vpad=5, bar_top=10, bar_h=4,
                  bg="@drawable/widget_bg", div_top=5),
}

HEADER = """<?xml version="1.0" encoding="utf-8"?>
<!-- 由 scripts/make_widget_layouts.py 生成，请改生成脚本而不是直接改这个文件 -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/widget_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="{bg}"
    android:orientation="vertical"
    android:padding="{pad}dp">
"""


def row_block(i, s):
    div = ""
    if i > 1:
        div = """
        <LinearLayout
            android:id="@+id/div{i}"
            android:layout_width="match_parent"
            android:layout_height="1dp"
            android:layout_marginStart="2dp"
            android:layout_marginEnd="2dp"
            android:background="@color/widget_divider"
            android:orientation="horizontal" />
""".format(i=i)
    return """
        <LinearLayout
            android:id="@+id/row{i}"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:gravity="center_vertical"
            android:minHeight="{min_h}dp"
            android:orientation="vertical">{div}
            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:gravity="center_vertical"
                android:orientation="horizontal"
                android:paddingStart="2dp"
                android:paddingTop="{vpad}dp"
                android:paddingEnd="2dp"
                android:paddingBottom="{vpad}dp">

                <ImageView
                    android:id="@+id/check{i}"
                    android:layout_width="{check}dp"
                    android:layout_height="{check}dp"
                    android:contentDescription="完成"
                    android:src="@drawable/ic_widget_checkbox" />

                <TextView
                    android:id="@+id/task{i}"
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="{gap}dp"
                    android:layout_weight="1"
                    android:ellipsize="end"
                    android:includeFontPadding="false"
                    android:maxLines="1"
                    android:textColor="@color/widget_text_primary"
                    android:textSize="{task}sp" />

                <TextView
                    android:id="@+id/time{i}"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="6dp"
                    android:includeFontPadding="false"
                    android:maxLines="1"
                    android:textColor="@color/widget_accent"
                    android:textSize="{time}sp" />
            </LinearLayout>
        </LinearLayout>
""".format(i=i, div=div, min_h=s["min_h"], vpad=s["vpad"], check=s["check"],
           gap=s["gap"], task=s["task"], time=s["time"])


def build(name, s):
    parts = [HEADER.format(bg=s["bg"], pad=s["pad"])]
    parts.append("""
    <!-- 头部：标题 + 日期，右侧是剩余数量与圆形新建按钮 -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal">

        <LinearLayout
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:orientation="vertical">

            <TextView
                android:id="@+id/widget_title"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:includeFontPadding="false"
                android:text="今天"
                android:textColor="@color/widget_text_primary"
                android:textSize="{title}sp"
                android:textStyle="bold" />

            <TextView
                android:id="@+id/widget_sub"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginTop="2dp"
                android:includeFontPadding="false"
                android:maxLines="1"
                android:textColor="@color/widget_text_secondary"
                android:textSize="{sub}sp" />
        </LinearLayout>

        <TextView
            android:id="@+id/widget_count"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginEnd="8dp"
            android:includeFontPadding="false"
            android:maxLines="1"
            android:textColor="@color/widget_text_secondary"
            android:textSize="{count}sp" />

        <ImageView
            android:id="@+id/widget_add"
            android:layout_width="{add}dp"
            android:layout_height="{add}dp"
            android:contentDescription="新建待办"
            android:src="@drawable/ic_widget_add" />
    </LinearLayout>

    <!-- 列表：无卡片底，靠细分割线与留白分段（小米官方小组件的做法） -->
    <FrameLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginTop="{div_top}dp"
        android:layout_weight="1">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_gravity="center_vertical"
            android:orientation="vertical">""".format(
        title=s["title"], sub=s["sub"], count=s["count"], add=s["add"],
        div_top=s["div_top"]))

    for i in range(1, s["rows"] + 1):
        parts.append(row_block(i, s))

    parts.append("""
        </LinearLayout>

        <TextView
            android:id="@+id/widget_empty"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:gravity="center"
            android:paddingTop="10dp"
            android:paddingBottom="10dp"
            android:text="今天还很安静，点右上角 + 加一条"
            android:textColor="@color/widget_text_secondary"
            android:textSize="{empty}sp"
            android:visibility="gone" />
    </FrameLayout>

    <ProgressBar
        android:id="@+id/widget_progress"
        style="@android:style/Widget.Material.ProgressBar.Horizontal"
        android:layout_width="match_parent"
        android:layout_height="{bar_h}dp"
        android:layout_marginTop="{bar_top}dp"
        android:max="100"
        android:progress="0"
        android:progressDrawable="@drawable/widget_progress" />
</LinearLayout>
""".format(empty=10 if name == "small" else 11, bar_h=s["bar_h"], bar_top=s["bar_top"]))
    return "".join(parts)


def main():
    os.makedirs(ROOT, exist_ok=True)
    for name, spec in SPECS.items():
        path = os.path.join(ROOT, "widget_%s.xml" % name)
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(build(name, spec))
        print("wrote", path)


if __name__ == "__main__":
    main()
