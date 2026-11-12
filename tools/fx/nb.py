"""Editable NBT: Tag(t, v) with decoded python values."""
import gzip, io, struct
END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTE_ARRAY, STRING, LIST, COMPOUND, INT_ARRAY, LONG_ARRAY = range(13)
class Tag:
    __slots__=("t","v")
    def __init__(s,t,v): s.t,s.v=t,v
    def __getitem__(s,k):
        if s.t==COMPOUND: return s.v[k]
        if s.t==LIST: return s.v[1][k]
        raise TypeError
    def __setitem__(s,k,val):
        if s.t==COMPOUND: s.v[k]=val
        else: s.v[1][k]=val
    def __contains__(s,k): return k in s.v
    def get(s,k,d=None): return s.v.get(k,d)
    def items(s): return s.v[1] if s.t==LIST else s.v.items()
    def __repr__(s): return f"Tag({s.t},{s.v!r})"
def _mutf8(b):
    try: return b.decode('utf-8')
    except: return b.decode('latin1')
def _r(f,t):
    if t==BYTE: return struct.unpack(">b",f.read(1))[0]
    if t==SHORT: return struct.unpack(">h",f.read(2))[0]
    if t==INT: return struct.unpack(">i",f.read(4))[0]
    if t==LONG: return struct.unpack(">q",f.read(8))[0]
    if t==FLOAT: return struct.unpack(">f",f.read(4))[0]
    if t==DOUBLE: return struct.unpack(">d",f.read(8))[0]
    if t==BYTE_ARRAY: n=struct.unpack(">i",f.read(4))[0]; return list(struct.unpack(f">{n}b",f.read(n)))
    if t==STRING: n=struct.unpack(">H",f.read(2))[0]; return _mutf8(f.read(n))
    if t==LIST:
        et=f.read(1)[0]; n=struct.unpack(">i",f.read(4))[0]
        return (et,[Tag(et,_r(f,et)) for _ in range(n)])
    if t==COMPOUND:
        d={}
        while True:
            tt=f.read(1)[0]
            if tt==END: return d
            name=_r(f,STRING); d[name]=Tag(tt,_r(f,tt))
    if t==INT_ARRAY: n=struct.unpack(">i",f.read(4))[0]; return list(struct.unpack(f">{n}i",f.read(4*n)))
    if t==LONG_ARRAY: n=struct.unpack(">i",f.read(4))[0]; return list(struct.unpack(f">{n}q",f.read(8*n)))
    raise ValueError(t)
def _w(f,t,v):
    if t==BYTE: f.write(struct.pack(">b",v))
    elif t==SHORT: f.write(struct.pack(">h",v))
    elif t==INT: f.write(struct.pack(">i",int(v)))
    elif t==LONG: f.write(struct.pack(">q",v))
    elif t==FLOAT: f.write(struct.pack(">f",v))
    elif t==DOUBLE: f.write(struct.pack(">d",v))
    elif t==BYTE_ARRAY: f.write(struct.pack(">i",len(v))); f.write(struct.pack(f">{len(v)}b",*v))
    elif t==STRING: b=v.encode('utf-8'); f.write(struct.pack(">H",len(b))); f.write(b)
    elif t==LIST:
        et,items=v; 
        if items: et=items[0].t
        f.write(bytes([et])); f.write(struct.pack(">i",len(items)))
        for it in items: _w(f,et,it.v)
    elif t==COMPOUND:
        for k,tag in v.items(): f.write(bytes([tag.t])); _w(f,STRING,k); _w(f,tag.t,tag.v)
        f.write(bytes([END]))
    elif t==INT_ARRAY: f.write(struct.pack(">i",len(v))); f.write(struct.pack(f">{len(v)}i",*v))
    elif t==LONG_ARRAY: f.write(struct.pack(">i",len(v))); f.write(struct.pack(f">{len(v)}q",*v))
def loads(data):
    if data[:2]==b'\x1f\x8b': data=gzip.decompress(data)
    f=io.BytesIO(data); t=f.read(1)[0]; name=_r(f,STRING); return name,Tag(t,_r(f,t))
def load(p): return loads(open(p,'rb').read())
def dumps(name,root,gz=True):
    f=io.BytesIO(); f.write(bytes([root.t])); _w(f,STRING,name); _w(f,root.t,root.v)
    d=f.getvalue(); return gzip.compress(d) if gz else d
def save(p,name,root,gz=True): open(p,'wb').write(dumps(name,root,gz))
def pp(tag,ind=0,maxlist=6,out=None):
    out = out if out is not None else []
    sp='  '*ind
    if tag.t==COMPOUND:
        for k,v in tag.v.items():
            if v.t in (COMPOUND,LIST): out.append(f"{sp}{k}:"); pp(v,ind+1,maxlist,out)
            else: out.append(f"{sp}{k} = {v.v!r}"[:200])
    elif tag.t==LIST:
        for i,v in enumerate(tag.v[1][:maxlist]):
            if v.t in (COMPOUND,LIST): out.append(f"{sp}[{i}]"); pp(v,ind+1,maxlist,out)
            else: out.append(f"{sp}[{i}] {v.v!r}"[:200])
        if len(tag.v[1])>maxlist: out.append(f"{sp}... {len(tag.v[1])} items")
    return out
import copy
def clone(t): return copy.deepcopy(t)
