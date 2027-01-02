import osmium,sys
class Places(osmium.SimpleHandler):
 def node(self,n):
  if not (31.32<n.location.lat<31.67 and 74.13<n.location.lon<74.52):return
  t=n.tags
  name=t.get('name:en',t.get('name',''))
  if name and ('place' in t or 'amenity' in t or 'tourism' in t or 'shop' in t or 'railway' in t or 'leisure' in t):
   print(n.location.lat,n.location.lon,' '.join(name.split())[:72])
 def way(self,w):
  t=w.tags
  name=t.get('name:en',t.get('name',''))
  if not name or not ('amenity' in t or 'tourism' in t or 'shop' in t or 'leisure' in t or 'aeroway' in t):return
  for n in w.nodes:
   if n.location.valid() and 31.32<n.lat<31.67 and 74.13<n.lon<74.52:
    print(n.lat,n.lon,' '.join(name.split())[:72])
    return
Places().apply_file(sys.argv[1],locations=True,idx='sparse_mem_array')
