"""Drive a disposable Android phone emulator with its location providers turned off."""
import subprocess as sp, re, time, xml.etree.ElementTree as ET
from pathlib import Path
base=Path('build/evidence')
def adb(*args):
 return sp.check_output(['adb',*args],timeout=30)
def capture(name,match):
 for attempt in range(3):
  adb('shell','rm','-f','/sdcard/fresh.xml')
  adb('shell','uiautomator','dump','/sdcard/fresh.xml')
  data=adb('exec-out','cat','/sdcard/fresh.xml')
  if not data.startswith(b'<?xml'):continue
  base.joinpath(name+'.xml').write_bytes(data)
  base.joinpath(name+'.png').write_bytes(adb('exec-out','screencap','-p'))
  root=ET.fromstring(data)
  if any(match in n.get('text','') for n in root.iter()):return root
  time.sleep(1)
 raise RuntimeError(name+' missing '+match)
def tap(root,label):
 for n in root.iter():
  if n.get('text')==label:
   l,t,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
   adb('shell','input','tap',str((l+r)//2),str((t+b)//2))
   time.sleep(.45)
   return
 raise RuntimeError('Control missing: '+label)
root=ET.parse(base/'dashboard.xml').getroot()
assert not any(n.get('text')=='CarPlay' for n in root.iter())
for button,target in [('Music','Open audio playlist'),('OBD','OBD connection'),('Phone','Open dialer'),
                      ('Auto','Choose music for Android Auto'),('Garage','Driver & vehicle'),
                      ('Settings','Theme'),('GPS','Location & GPS'),('Map','Center'),('Apps','Applications')]:
 tap(root,button)
 root=capture(button,target)
 if button=='Music':
  tap(root,'Open audio playlist')
  picker=capture('picker','')
  assert any('documentsui' in n.get('package','') for n in picker.iter()), 'No document picker'
  adb('shell','input','keyevent','BACK')
  root=capture('music-back','Open audio playlist')
 print('PASS location disabled',button,flush=True)
adb('shell','input','keyevent','BACK')
root=capture('map-back','Center')
tap(root,'Home')
root=capture('home-return','AETHER')
tap(root,'AETHER')
root=capture('styles','Dashboard style')
tap(root,'Performance Sport')
root=capture('sport','SEARCH STREETS')
adb('shell','settings','put','system','accelerometer_rotation','0')
adb('shell','settings','put','system','user_rotation','1')
time.sleep(1)
root=capture('landscape','SEARCH STREETS')
adb('shell','settings','put','system','user_rotation','0')
adb('shell','cmd','location','set-location-enabled','true')
time.sleep(2)
for i in range(4):
 adb('emu','geo','fix','74.294','31.451','0','10','0')
 time.sleep(.8)
(base/'providers.txt').write_bytes(adb('shell','dumpsys','location'))
# Keep supplying live samples while UI Automator waits for idle.
import threading
fix=("74.294","31.451","0","10","0")
def send_fixes():
 for _ in range(100):
  adb("emu","geo","fix",*fix)
  time.sleep(.8)
threading.Thread(target=send_fixes,daemon=True).start()
root=capture('location','GPS ±')
print('PASS simulated GPS fix displayed',flush=True)
tap(root,'Map')
root=capture('search-map','SEARCH STREETS')
tap(root,next(n.get('text') for n in root.iter() if 'SEARCH STREETS' in n.get('text','')))
root=capture('search-options','Find street or place')
tap(root,'Find street or place')
root=capture('search-input','Street or place name')
edit=next(n for n in root.iter() if n.get('class')=='android.widget.EditText')
l,t,r,b=map(int,re.findall(r'\d+',edit.get('bounds')))
adb('shell','input','tap',str((l+r)//2),str((t+b)//2))
adb('shell','input','text','Emporium%sMall')
root=capture('typed','Emporium Mall')
tap(root,next(n.get('text') for n in root.iter() if n.get('text','').lower()=='continue'))
root=capture('matches','Emporium Mall')
tap(root,'Emporium Mall')
root=capture('overview','m left')
assert any('Emporium Mall' in n.get('text','') for n in root.iter())
fix=('74.29410','31.45104','0','10','16')
time.sleep(3)
root=capture('driving','m left')
assert any('GPS ±' in n.get('text','') for n in root.iter())
print('PASS destination preview and moving guidance',flush=True)
