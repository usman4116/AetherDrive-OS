"""Generate schematic layout studies. No measurements or runtime screenshots."""
from pathlib import Path
out=['<svg xmlns="http://www.w3.org/2000/svg" width="1660" height="1400" font-family="sans-serif"><rect width="100%" height="100%" fill="#303942"/>']
for i,(mode,info) in enumerate([('Estimated parked','Search streets'),('Moving','Next turn'),('Temporary stop','Route active'),('Estimated reverse','Direction estimate'),('Minimal Light','Current trip'),('Midnight Dark','Current trip'),('Performance Sport','Current trip'),('Navigation','Street search'),('Android Auto','Open receiver'),('CarPlay','Adapter required'),('Vehicle','Paint    /    Wheels'),('Settings','Theme    /    Units')]):
 bg,fg,ac=('#eef3f8','#182b40','#285ec0') if i==4 else ('#0b1019','#edf3fc','#ff6972' if i==6 else '#7ac5ff')
 out.append(f'''<g transform="translate({20+550*(i%3)} {20+345*(i//3)})" fill="{fg}">
 <rect width="520" height="320" rx="14" fill="{bg}"/>
 <text x="20" y="33" font-size="11" letter-spacing="3" fill="{ac}">AETHER   /   DRIVE</text><text x="500" y="33" text-anchor="end" font-size="11">STUDY  {i+1:02}</text>
 <text x="20" y="84" font-size="17">{mode}</text><rect x="241" y="54" width="260" height="205" rx="10" fill="{fg}" opacity=".08"/>
 <text x="258" y="90" font-size="15" fill="{ac}">{info}</text>
 <path d="M30 198L36 169L57 166L83 139H140L170 166L205 175L211 198Z" fill="{ac}"/>
 <path d="M71 165L88 144H137L158 165Z" fill="{bg}"/>
 <circle cx="67" cy="198" r="17" stroke="{bg}" stroke-width="7"/><circle cx="174" cy="198" r="17" stroke="{bg}" stroke-width="7"/>
 <path d="M260 128H469M260 169H429M260 210H446" stroke="{fg}" opacity=".23" stroke-width="6"/>
 <text x="24" y="295" font-size="12">Home　　 Map　　 Auto　　 CarPlay　　 Music　　 Garage　　 Apps　　 Settings</text></g>''')
Path('docs/design-references/studies.svg').write_text(''.join(out)+'</svg>')
