"""Compile the signed-in-APK graph for low-memory devices. External imports remain bounded text."""
import hashlib,math,struct,sys
from pathlib import Path
raw=Path(sys.argv[1]).read_bytes()
digest,payload=raw.split(b'\n',1)
assert hashlib.sha256(payload).hexdigest().encode()==digest
rows=iter(payload.decode().splitlines())
nodes=[tuple(map(float,next(rows).split())) for _ in range(int(next(rows)))]
names={}
roads=[]
for line in rows:
 a,b,both,name=line.split(' ',3)
 a,b=int(a),int(b)
 x,y=map(math.radians,nodes[a])
 u,v=map(math.radians,nodes[b])
 dist=12742000*math.asin(math.sqrt(math.sin((x-u)/2)**2+math.cos(x)*math.cos(u)*math.sin((y-v)/2)**2))
 roads.append((a,b,int(both),names.setdefault(name,len(names)),dist))
with open(sys.argv[2],'wb') as out:
 out.write(struct.pack('>III',len(nodes),len(roads),len(names)))
 for x,y in nodes:out.write(struct.pack('>dd',x,y))
 for name in names:
  n=name.encode()
  out.write(struct.pack('>H',len(n))+n)
 for e in roads:out.write(struct.pack('>HHBHf',*e))
