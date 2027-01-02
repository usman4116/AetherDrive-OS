"""Select a make on a fresh install, then record the brief startup screen."""
import re, subprocess as sp, time, xml.etree.ElementTree as ET
from pathlib import Path
base=Path("build/evidence")
root=ET.parse(base/'brands.xml')
node=next(n for n in root.iter() if n.get('text')=='Toyota')
l,t,r,b=map(int,re.findall(r'\d+',node.get('bounds')))
sp.check_call(['adb','shell','input','tap',str((l+r)//2),str((t+b)//2)])
time.sleep(.65)
(base/'welcome.png').write_bytes(sp.check_output(['adb','exec-out','screencap','-p']))
time.sleep(3)
