import os
import sys
import re

def main():
    strict = '--strict' in sys.argv
    all_packs = '--all' in sys.argv
    
    base_dir = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    packs = [d for d in os.listdir(base_dir) if os.path.isdir(os.path.join(base_dir, d)) and d not in ('tools', 'diagrams', 'images', '__pycache__') and not d.startswith('.')]
    packs.sort()
    
    docs = ['APPROACH.md', 'COMPARISON.md', 'DESIGN.md', 'FOLLOW-UPS.md', 'PITFALLS.md', 'PROBLEM.md', 'RUBRIC.md', 'STRONG-ANSWER.md']
    columns = ('8 Docs', 'DESIGN', 'Mermaid', 'PITFALLS', 'FOLLOW-UPS')
    
    table = []
    failing_rows = []
    
    for p in packs:
        pack_dir = os.path.join(base_dir, p)
        
        has_8_docs = all(os.path.exists(os.path.join(pack_dir, doc)) for doc in docs)
        
        design_heading = False
        design_path = os.path.join(pack_dir, 'DESIGN.md')
        if os.path.exists(design_path):
            with open(design_path, 'r', encoding='utf-8') as f:
                design_content = f.read()
            if re.search(r'^# .*\bDesign\b', design_content, re.M | re.I):
                design_heading = True
                
        has_mermaid = False
        for doc in docs:
            doc_path = os.path.join(pack_dir, doc)
            if os.path.exists(doc_path):
                with open(doc_path, 'r', encoding='utf-8') as f:
                    if '```mermaid' in f.read():
                        has_mermaid = True
                        break
                        
        pitfalls_ok = False
        pitfalls_path = os.path.join(pack_dir, 'PITFALLS.md')
        if os.path.exists(pitfalls_path):
            with open(pitfalls_path, 'r', encoding='utf-8') as f:
                content = f.read()
            count = len(re.findall(r'^[-*]\s', content, re.M)) + len(re.findall(r'^\d+\.\s', content, re.M))
            if count >= 8:
                pitfalls_ok = True
                
        followups_ok = False
        followups_path = os.path.join(pack_dir, 'FOLLOW-UPS.md')
        if os.path.exists(followups_path):
            with open(followups_path, 'r', encoding='utf-8') as f:
                content = f.read()
            has_mid = bool(re.search(r'^## .*Mid.*', content, re.M | re.I))
            has_senior = bool(re.search(r'^## .*Senior.*', content, re.M | re.I))
            has_staff = bool(re.search(r'^## .*Staff.*', content, re.M | re.I))
            if has_mid and has_senior and has_staff:
                followups_ok = True
                
        row = (p, has_8_docs, design_heading, has_mermaid, pitfalls_ok, followups_ok)
        table.append(row)
        if not all(row[1:]):
            failing_rows.append(row)

    data_rows = table if all_packs else failing_rows
    
    print(f"| {'Pack':<35} | {'8 Docs':<6} | {'DESIGN':<6} | {'Mermaid':<7} | {'PITFALLS':<8} | {'FOLLOW-UPS':<10} |")
    print(f"|{'-'*37}|{'-'*8}|{'-'*8}|{'-'*9}|{'-'*10}|{'-'*12}|")
    for row in data_rows:
        p, d, des, m, pf, fu = row
        print(f"| {p:<35} | {str(d):<6} | {str(des):<6} | {str(m):<7} | {str(pf):<8} | {str(fu):<10} |")

    for row in failing_rows:
        p = row[0]
        for col, ok in zip(columns, row[1:]):
            if not ok:
                print(f"fail: {p}: {col}")

    print(f"packs={len(table)} failing={len(failing_rows)}")

    if strict and failing_rows:
        sys.exit(1)
    sys.exit(0)

if __name__ == '__main__':
    main()
