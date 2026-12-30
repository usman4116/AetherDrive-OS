"""python scripts/map.py input.osm.pbf output.admap lat lon radius_degrees"""
import osmium,sys,hashlib
src,out=sys.argv[1:3]
lat,lon,r=map(float,sys.argv[3:])
nodes={}
edges=[]
class Extract(osmium.SimpleHandler):
 def way(self,w):
  t=w.tags
  if t.get('highway') not in 'motorway trunk primary secondary tertiary unclassified residential living_street motorway_link trunk_link primary_link secondary_link tertiary_link'.split():return
  if any(t.get(k) in ('private','no','destination') for k in ['access','motor_vehicle','vehicle','motorcar']):return
  direction=t.get('oneway','yes' if t.get('junction')=='roundabout' or t['highway']=='motorway' else 'no')
  name=' '.join(t.get('name:en',t.get('name',t.get('ref','Road'))).split())[:80] or 'Road'
  p=None
  for n in w.nodes:
   if not n.location.valid() or abs(n.lat-lat)>r or abs(n.lon-lon)>r:p=None;continue
   q=(round(n.lat,6),round(n.lon,6))
   i=nodes.setdefault((n.ref,q),len(nodes))
   if p is not None and i!=p:
    a,b=(i,p) if direction=='-1' else (p,i)
    edges.append(f'{a} {b} {int(direction in ("no","0","false"))} {name}')
   p=i
Extract().apply_file(src,locations=True,idx='sparse_mem_array')
assert 1<len(nodes)<=35000 and 1<=len(edges)<=55000,(len(nodes),len(edges))
data=('\n'.join([str(len(nodes))]+[f'{a} {b}' for _,(a,b) in nodes]+edges)+'\n').encode()
open(out,'wb').write(hashlib.sha256(data).hexdigest().encode()+b'\n'+data)
print(len(nodes),len(edges),len(data))
