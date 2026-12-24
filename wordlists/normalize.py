#!/usr/bin/env python3
"""词表规范化脚本：任意格式 -> 统一 UTF-8 Tab 分隔（单词\t释义）。

用法:
    python3 normalize.py raw.txt -o out.txt
    python3 normalize.py a.txt b.txt -o merged.txt

规则与 App 内 WordListParser 保持一致：
  1. 忽略 # 注释行与空行
  2. 剥除行首序号（1. ① 一 二 三 等）
  3. 三种分隔：Tab > 2+空格 > 中英粘连
  4. 非英文开头的行忽略；释义最长 200 字符
  5. 去重（保留第一个），按单词字母序输出
"""

import argparse
import re
import sys

WORD_RE = re.compile(r"^[A-Za-z][A-Za-z\u2019\-.\s]*(?:\s+[A-Za-z][A-Za-z\u2019\-.]*)?$")
NOISE_RE = re.compile(r"[0-9\u2460-\u2469\u3220-\u3229\u4e00-\u5341]+[.、)）\s]*$")


def clean_word(raw):
    t = raw.strip().rstrip(".,，、;；:：")
    if not t or not WORD_RE.match(t):
        return None
    return t


def parse_line(line):
    raw = line.strip()
    if not raw or raw.startswith("#"):
        return None
    if not re.search(r"[A-Za-z]", raw):
        return None
    cleaned = re.sub(NOISE_RE, "", raw).strip()
    parts = [p.strip() for p in re.split(r"\t|\s{2,}", cleaned) if p.strip()]
    if len(parts) >= 2:
        word = clean_word(parts[0])
        if not word:
            return None
        return word, " ".join(parts[1:])[:200]
    m = re.match(r"([A-Za-z][A-Za-z\u2019\-.]*)\s*([\u4e00-\u9fff].*)", cleaned)
    if m:
        word = clean_word(m.group(1))
        if word:
            return word, m.group(2).strip()[:200]
    return None


def normalize(paths):
    seen = {}
    for path in paths:
        with open(path, "r", encoding="utf-8-sig", errors="replace") as f:
            for line in f:
                item = parse_line(line)
                if item:
                    word, meaning = item
                    if word not in seen:
                        seen[word] = meaning
    return sorted(seen.items())


def main():
    ap = argparse.ArgumentParser(description="词表规范化：剥序号、解析分隔、去重、排序")
    ap.add_argument("files", nargs="+", help="输入词表文件")
    ap.add_argument("-o", "--out", default="out.txt", help="输出文件")
    args = ap.parse_args()

    items = normalize(args.files)
    with open(args.out, "w", encoding="utf-8") as f:
        for word, meaning in items:
            f.write(word + "\t" + meaning + "\n")
    print("normalized %d entries -> %s" % (len(items), args.out))


if __name__ == "__main__":
    sys.exit(main())
