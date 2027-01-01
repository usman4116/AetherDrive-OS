import sys,hashlib
import osmium,collections,math
ways=[]
class Region(osmium.SimpleHandler):
 def way(self,w):
  t=w.tags
  kind=t.get('highway')
  if kind not in 'motorway trunk primary secondary tertiary unclassified residential living_street motorway_link trunk_link primary_link secondary_link tertiary_link'.split():return
  if any(t.get(k) in ('private','no','destination') for k in ['access','motor_vehicle','vehicle','motorcar']):return
  direction=t.get('oneway','yes' if t.get('junction')=='roundabout' or kind=='motorway' else 'no')
  name=' '.join(t.get('name:en',t.get('name',t.get('ref','Road'))).split())[:80] or 'Road'
  part=[]
  for n in w.nodes:
   if n.location.valid() and 31.32<n.lat<31.67 and 74.13<n.lon<74.52:
    part.append((n.ref,round(n.lat,6),round(n.lon,6)))
   else:
    if len(part)>1:ways.append((kind,name,direction,part))
    part=[]
  if len(part)>1:ways.append((kind,name,direction,part))
Region().apply_file(sys.argv[1],locations=True,idx='sparse_mem_array')
for level in [2]:
 use=[(a,name,d,p) for a,name,d,p in ways if a not in ('residential','living_street','unclassified') or (level>=1 and (abs(p[0][1]-31.451)<.04 and abs(p[0][2]-74.294)<.04)) or (level>=2 and name!='Road') or level==3]
 counts=collections.Counter(n[0] for a,name,d,p in use for n in p)
 pos={}
 edges=[]
 for a,name,d,p in use:
  prev=None
  for j,(ref,x,y) in enumerate(p):
   if prev!=None and j+1<len(p) and counts[ref]==1:
    xx,yy=p[j+1][1:]
    dx,dy=xx-ax,yy-ay
    dist=math.hypot(dx,dy)
    if dist<.004 and abs((x-ax)*dy-(y-ay)*dx)<dist*.000055:continue
   i=pos.setdefault((ref,x,y),len(pos))
   if prev!=None and i!=prev:
    u,v=(i,prev) if d=='-1' else (prev,i)
    edges.append(f'{u} {v} {int(d in ("no","0","false"))} {name}')
   prev=i;ax=x;ay=y
 print(level,len(pos),len(edges))
 data=('\n'.join([str(len(pos))]+[f'{a} {b}' for _,a,b in pos]+edges)+'\n').encode()
 open(sys.argv[2],'wb').write(hashlib.sha256(data).hexdigest().encode()+b'\n'+data)
