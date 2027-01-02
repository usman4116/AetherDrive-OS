import numpy as np, scipy.sparse as sp, scipy.sparse.csgraph as graph
from scipy.spatial import cKDTree
import sys,hashlib
f=open(sys.argv[1]);next(f);n=int(next(f))
rows=[next(f) for i in range(n)]
points=np.array([list(map(float,r.split())) for r in rows])
edges=[line.strip().split(' ',3) for line in f]
pairs=[(int(a),int(b)) for a,b,d,r in edges]+[(int(b),int(a)) for a,b,d,r in edges if d=='1']
i,j=zip(*pairs)
g=sp.csr_matrix((np.ones(len(i)),(i,j)),shape=(n,n))
_,labels=graph.connected_components(g,directed=True,connection='strong')
core=np.flatnonzero(labels==np.bincount(labels).argmax())
print('core',len(core))
tree=cKDTree(points[core]*[111195,94920])
places={}
for line in open(sys.argv[2]):
 if len(line.strip().split(" ",2))!=3:continue
 x,y,name=line.strip().split(' ',2)
 dist,k=tree.query([float(x)*111195,float(y)*94920])
 if dist<=150 and len(name)>2:places.setdefault(name,core[k])
with open(sys.argv[3],'w') as f:
 for name,i in sorted(places.items()):print(i,name,file=f)
print(len(places))
