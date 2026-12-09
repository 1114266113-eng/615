#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""重建目录：只保留正文实际存在的标题，支持写入真实页码，并保留点击跳转。"""

import json
import os
import re
import sys

from lxml import etree

W = '{http://schemas.openxmlformats.org/wordprocessingml/2006/main}'
XML_SPACE = '{http://www.w3.org/XML/1998/namespace}space'
BASE = '/Users/wangwei/IdeaProjects/HKBDST2026/scripts/_edit/unpacked/word'
DOC = f'{BASE}/document.xml'

HEADING_STYLE_LEVEL = {'2': 1, '3': 2, '4': 3}   # H1 / H2 / H3
TOC_STYLE = {1: '14', 2: '18', 3: '11'}          # toc 1 / toc 2 / toc 3

page_map = {}
if len(sys.argv) > 1 and os.path.exists(sys.argv[1]):
    page_map = json.load(open(sys.argv[1], encoding='utf-8'))

norm = lambda s: re.sub(r'\s+', '', s)

tree = etree.parse(DOC)
body = tree.getroot().find(W + 'body')


def para_style(p):
    ppr = p.find(W + 'pPr')
    st = ppr.find(W + 'pStyle') if ppr is not None else None
    return st.get(W + 'val') if st is not None else ''


def para_text(p):
    return ''.join(n.text or '' for n in p.iter(W + 't'))


# ---------- 1. 收集正文标题及其书签 ----------
headings = []
for p in body.findall(W + 'p'):
    lvl = HEADING_STYLE_LEVEL.get(para_style(p))
    if not lvl:
        continue
    text = para_text(p).strip()
    if not text:
        continue
    anchor = ''
    for b in p.iter(W + 'bookmarkStart'):
        name = b.get(W + 'name') or ''
        if name.startswith('_Toc'):
            anchor = name
            break
    headings.append({'level': lvl, 'text': text, 'anchor': anchor, 'p': p})

missing = [h for h in headings if not h['anchor']]
if missing:
    print(f'{len(missing)} 个标题缺少 _Toc 书签，自动补充：')
    for k, h in enumerate(missing, start=1):
        name = f'_TocAuto{k}'
        bid = str(90000 + k)
        p = h['p']
        bs = etree.Element(W + 'bookmarkStart')
        bs.set(W + 'id', bid)
        bs.set(W + 'name', name)
        be = etree.Element(W + 'bookmarkEnd')
        be.set(W + 'id', bid)
        insert_at = 1 if p.find(W + 'pPr') is not None else 0
        p.insert(insert_at, bs)
        p.append(be)
        h['anchor'] = name
        print('  -', h['text'])
print(f'正文标题 {len(headings)} 个')

# ---------- 2. 找到旧目录段落并删除 ----------
children = list(body)
toc_idx = [i for i, el in enumerate(children)
           if el.tag == W + 'p' and para_style(el) in ('11', '14', '18')]
if not toc_idx:
    sys.exit('未找到旧目录段落，终止')
first_toc = toc_idx[0]
print(f'旧目录段落 {len(toc_idx)} 个，起始位置 {first_toc}')

for i in reversed(toc_idx):
    body.remove(children[i])

# ---------- 3. 生成新目录段落 ----------
def make_toc_para(level, title, anchor, page):
    p = etree.Element(W + 'p')
    ppr = etree.SubElement(p, W + 'pPr')
    st = etree.SubElement(ppr, W + 'pStyle')
    st.set(W + 'val', TOC_STYLE[level])

    run_host = p
    if anchor:
        hl = etree.SubElement(p, W + 'hyperlink')
        hl.set(W + 'anchor', anchor)
        hl.set(W + 'history', '1')
        run_host = hl

    r = etree.SubElement(run_host, W + 'r')
    t = etree.SubElement(r, W + 't')
    t.text = title
    t.set(XML_SPACE, 'preserve')

    r_tab = etree.SubElement(p, W + 'r')
    etree.SubElement(r_tab, W + 'tab')

    r_num = etree.SubElement(p, W + 'r')
    t_num = etree.SubElement(r_num, W + 't')
    t_num.text = str(page) if page else ''
    return p


pos = first_toc
for h in headings:
    page = page_map.get(norm(h['text']), '')
    body.insert(pos, make_toc_para(h['level'], h['text'], h['anchor'], page))
    pos += 1

tree.write(DOC, xml_declaration=True, encoding='utf-8', standalone=True)
print(f'已重建目录，共 {len(headings)} 条，写入页码 {sum(1 for h in headings if page_map.get(norm(h["text"]))) } 条')
