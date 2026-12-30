"""Produce an integrity-checked generic body preset, no model geometry or external references."""
import sys,hashlib,re
_,name,l,h,c,out=sys.argv
assert re.fullmatch(r'[a-zA-Z0-9 -]{1,32}',name)
assert 3<=float(l)<=5.5 and 1.3<=float(h)<=2 and .45<=float(c)<=.85
body=(','.join([name,l,h,c])+'\n').encode('ascii')
open(out,'wb').write(hashlib.sha256(body).hexdigest().encode()+b'\n'+body)
