"""Archive only the explicitly distributable source directories and build inputs."""
from pathlib import Path
import sys,zipfile
with zipfile.ZipFile(sys.argv[1],"w",zipfile.ZIP_DEFLATED) as z:
 for directory in ('app/src','receiver','scripts','gradle/wrapper','compliance','tests','vehicles','.github'):
  for p in sorted(Path(directory).rglob('*')):
   if p.is_file() and not p.is_symlink() and '__pycache__' not in p.parts:
    if p.suffix in {'.jks','.keystore','.pem','.p12','.key'} or p.name=='privkey':raise ValueError(p)
    z.write(p)
 for p in [*sorted(Path('.').glob('*.md')),Path('docs/PRODUCT_SPEC.md'),*map(Path,['LICENSE','gradlew','gradlew.bat','build.gradle','settings.gradle','.gitignore'])]:z.write(p)
