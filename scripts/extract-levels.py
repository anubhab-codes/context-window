#!/usr/bin/env python3
"""Regenerate browser lesson data from the Kotlin v1.3 sources; no Android build required."""
import re, json, sys
from pathlib import Path
base=Path(sys.argv[1] if len(sys.argv)>1 else "app/src/main/java/com/eigenbytes/contextwindow")
src=(base/"engine/Levels.kt").read_text()
lesson_src=(base/"engine/LessonCheck.kt").read_text()
blocks_src=(base/"ui/Blocks.kt").read_text()
out=Path(__file__).resolve().parents[1]/"web/levels.js"
STR=r'"(?:[^"\\]|\\.)*"'
def strings(x): return "".join(json.loads(s) for s in re.findall(STR,x))
def split(x):
    parts=[]; begin=0; depth=0; quote=False; escaped=False
    for i,c in enumerate(x):
        if quote:
            if escaped: escaped=False
            elif c=="\\": escaped=True
            elif c=='"': quote=False
        elif c=='"': quote=True
        elif c=="(": depth+=1
        elif c==")": depth-=1
        elif c=="," and depth==0: parts.append(x[begin:i].strip()); begin=i+1
    if x[begin:].strip(): parts.append(x[begin:].strip())
    return parts
def calls(x,name):
    for m in re.finditer(r'\b'+name+r'\(',x):
        begin=m.end(); depth=1; quote=False; escaped=False
        for i,c in enumerate(x[begin:],begin):
            if quote:
                if escaped:escaped=False
                elif c=="\\":escaped=True
                elif c=='"':quote=False
            elif c=='"':quote=True
            elif c=="(":depth+=1
            elif c==")":
                depth-=1
                if depth==0: yield x[begin:i]; break
def val(x):
    x=x.strip()
    if x.startswith('"'): return strings(x)
    if x=="true":return True
    if x=="false":return False
    if x=="null":return None
    if re.fullmatch(r'[\d_]+(?:\.\d+)?',x):return float(x.replace("_","")) if "." in x else int(x.replace("_",""))
    if x.startswith("Failure."):return x.split(".")[1]
    if x.startswith("Config("):return {k.strip():val(v) for k,v in (s.split("=",1) for s in split(x[7:-1]))}
    raise ValueError(x)
intros={}
for i in range(1,11):
    m=re.search(r'private val intro'+str(i)+r' = listOf\(',src)
    end=src.find('\n)',m.end())
    intros[i]=[dict(title=val(a),body=val(b),visual=c.split(".")[-1]) for call in calls(src[m.end():end],"IntroBeat") for a,b,c in [split(call)]]
levels=[]
for body in calls(src[src.index("val levels:") :], "Level"):
    row={"turns":1,"needsReasoning":False,"needsExactFigure":False,"noise":0,"threshold":0.8}
    for pair in split(body):
        k,x=(s.strip() for s in pair.split("=",1))
        if k=="intro": row[k]=intros[int(x[5:])]
        elif k=="docs":
            parts=split(x[7:-1]); n,t=map(val,parts[:2]); ranks=list(map(val,split(parts[2][6:-1]))); prefix=val(parts[3]); low=len(parts)>4 and "true" in parts[4]
            row[k]=[dict(id="d"+str(rank),title=prefix+" "+str(rank),tokens=t,relevance=1-rank*.01,evidence=rank in ranks,salience=.3 if rank in ranks and low else .9) for rank in range(1,n+1)]
        elif k=="allowed":row[k]=["RETRIEVE","CHUNK","COMPACT","EXAMPLES","COT","TOOL","SUB_AGENTS","CACHE"] if "Block.entries" in x else re.findall(r"Block\.([A-Z_]+)",x)
        elif k=="concept": a,b=split(x[8:-1]); row[k]=dict(name=val(a),body=val(b))
        else: row[k]=val(x)
    levels.append(row)
checks={}
for match,body in zip(re.finditer(r'(\d+) to LessonCheck\(',lesson_src),calls(lesson_src[lesson_src.index("val lessonChecks"):],"LessonCheck")):
    a,b,c,d=split(body); checks[int(match.group(1))]=dict(question=val(a),options=[val(t) for t in split(b[7:-1])],correct=val(c),explanation=val(d))
blocks={}
for match,body in zip(re.finditer(r'Block\.([A-Z_]+) to BlockInfo\(',blocks_src),calls(blocks_src[blocks_src.index("val blockInfo"):],"BlockInfo")):
    a,b,c=split(body); blocks[match.group(1)]=dict(title=val(a),cost=val(b),blurb=val(c))
assert len(levels)==10 and all(len(row['intro'])==6 for row in levels) and len(checks)==10 and len(blocks)==8
out.write_text("// Generated from native Kotlin v1.3 lesson data. Do not edit generated content.\n"+ "\n".join("export const "+k+" = "+json.dumps(v,ensure_ascii=False,separators=(",",":"))+";" for k,v in [("levels",levels),("lessonChecks",checks),("blockInfo",blocks)])+"\n")
