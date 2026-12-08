import zipfile,struct,sys,collections,zlib
z=zipfile.ZipFile(sys.argv[1]); d=z.read('classes.dex')
def u32(o): return struct.unpack_from('<I',d,o)[0]
sid_size,sid_off=u32(56),u32(60); tid_size,tid_off=u32(64),u32(68); cd_size,cd_off=u32(96),u32(100)
def uleb(o):
    r=0;s=0
    while True:
        b=d[o];o+=1;r|=(b&0x7f)<<s;s+=7
        if b<0x80: return r,o
def string(i):
    o=u32(sid_off+4*i); n,o=uleb(o); e=d.index(b'\0',o); return d[o:e].decode('utf8','replace')
cnt=collections.Counter(); sizes=collections.Counter()
names=[]
for c in range(cd_size):
    t=u32(cd_off+32*c); name=string(u32(tid_off+4*t)); names.append(name)
    parts=name[1:].split('/')
    cnt['/'.join(parts[:3])]+=1
print('classes',cd_size)
for k,v in cnt.most_common(30): print(v,k)
p=z.read('assets/dexopt/baseline.prof')
print('prof header',p[:8], len(p))
try:
    body=zlib.decompress(p[8+1+4+4:])  # v010: magic(4)+ver(4)+numDex(1)+uncompSize(4)+compSize(4)
    print('prof decompressed',len(body),'app refs', body.count(b'nz/eloque'))
except Exception as e: print('decomp fail',e)
