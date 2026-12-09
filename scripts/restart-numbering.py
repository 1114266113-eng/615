#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""让每个功能的操作步骤编号各自从 1 开始。"""

import re
import shutil
import sys

from lxml import etree

W = '{http://schemas.openxmlformats.org/wordprocessingml/2006/main}'
BASE = '/Users/wangwei/IdeaProjects/HKBDST2026/scripts/_edit/unpacked/word'
DOC = f'{BASE}/document.xml'
NUM = f'{BASE}/numbering.xml'

# ---------- 1. 解析 document.xml，找出编号段落分块 ----------
tree = etree.parse(DOC)
body = tree.getroot().find(W + 'body')
paras = body.findall(W + 'p')
numbered_idx = [
    i for i, p in enumerate(paras)
    if p.find(W + 'pPr/' + W + 'numPr') is not None
]

blocks, cur, prev = [], [], None
for i in numbered_idx:
    if prev is not None and i == prev + 1:
        cur.append(i)
    else:
        if cur:
            blocks.append(cur)
        cur = [i]
    prev = i
if cur:
    blocks.append(cur)

total = sum(len(b) for b in blocks)
print(f'编号段落 {total} 个，分块 {len(blocks)} 个')

# ---------- 2. 为每个块分配独立 numId（从 2 开始），并改写 document.xml ----------
raw = open(DOC, encoding='utf-8').read()
pattern = re.compile(r'<w:numId w:val="1"\s*/>')
matches = list(pattern.finditer(raw))
if len(matches) != total:
    sys.exit(f'numId 出现次数({len(matches)})与编号段落数({total})不一致，终止')

assignments = []
num_id = 2
for b in blocks:
    assignments.extend([num_id] * len(b))
    num_id += 1

pieces, last = [], 0
for m, nid in zip(matches, assignments):
    pieces.append(raw[last:m.start()])
    pieces.append(f'<w:numId w:val="{nid}"/>')
    last = m.end()
pieces.append(raw[last:])
open(DOC, 'w', encoding='utf-8').write(''.join(pieces))

# ---------- 3. 向 numbering.xml 追加 num 定义（共用同一 abstractNum，起始值覆盖为 1） ----------
num_xml = open(NUM, encoding='utf-8').read()
extra = ''.join(
    f'  <w:num w:numId="{i}">\n'
    f'    <w:abstractNumId w:val="0"/>\n'
    f'    <w:lvlOverride w:ilvl="0">\n'
    f'      <w:startOverride w:val="1"/>\n'
    f'    </w:lvlOverride>\n'
    f'  </w:num>\n'
    for i in range(2, num_id)
)
num_xml = num_xml.replace('</w:numbering>', extra + '</w:numbering>')
open(NUM, 'w', encoding='utf-8').write(num_xml)

print(f'已生成 numId 2 ~ {num_id - 1}，每个操作步骤块从 1 开始')
