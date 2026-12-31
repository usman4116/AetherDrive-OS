import urllib.request,concurrent.futures,os,zipfile,io
os.makedirs(".kit/robo",exist_ok=True)
os.chdir(".kit/robo")
jobs=[]
def dep(g,a,v,fmt='jar'):
 jobs.append((('https://dl.google.com/dl/android/maven2/' if g.startswith('androidx') else 'https://repo.maven.apache.org/maven2/')+g.replace('.','/')+'/'+a+'/'+v+'/'+a+'-'+v+'.'+fmt,a+'-'+v+'.jar'))
for a in 'robolectric annotations junit pluginapi resources sandbox utils utils-reflector plugins-maven-dependency-resolver shadows-framework shadowapi nativeruntime'.split():dep('org.robolectric',a,'4.14.1')
for line in """javax.inject javax.inject 1
javax.annotation javax.annotation-api 1.3.2
org.bouncycastle bcprov-jdk18on 1.78.1
androidx.test monitor 1.7.2 aar
androidx.test.espresso espresso-idling-resource 3.6.1 aar
org.conscrypt conscrypt-openjdk-uber 2.5.2
org.yaml snakeyaml 2.3
com.google.guava guava 33.3.1-jre
com.google.guava failureaccess 1.0.2
com.google.auto.value auto-value-annotations 1.11.0
org.ow2.asm asm 9.7.1
org.ow2.asm asm-tree 9.7.1
org.ow2.asm asm-util 9.7.1
org.ow2.asm asm-commons 9.7.1
org.ow2.asm asm-analysis 9.7.1
com.google.protobuf protobuf-java 3.25.8
org.robolectric android-all-instrumented 8.1.0-robolectric-4611349-i7
org.robolectric android-all-instrumented 15-robolectric-12650502-i7
com.almworks.sqlite4java sqlite4java 1.0.392
com.google.errorprone error_prone_annotations 2.34.0
com.ibm.icu icu4j 75.1""".splitlines():dep(*line.split())
def get(job):
 u,f=job
 if os.path.exists(f):return
 with urllib.request.urlopen(u,timeout=150) as response:
  data=response.read()
 if u.endswith('aar'):data=zipfile.ZipFile(io.BytesIO(data)).read('classes.jar')
 with open(f+'.part','wb') as out:out.write(data)
 os.replace(f+'.part',f)
with concurrent.futures.ThreadPoolExecutor(8) as ex:list(ex.map(get,jobs))
