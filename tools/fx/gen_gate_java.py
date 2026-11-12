import gate_model as g
parts=open('gate_parts.txt').read()
decl,init=open('gate_fields.txt').read().split('\n----\n')
tent=[p for p in g.root.walk() if p.name[0]=='t' and p.name[1:2].isdigit()]
n_t=max(int(p.name[1:].split('_')[0]) for p in tent)+1
n_s=max(int(p.name.split('_')[1]) for p in tent)+1
segs='{'+', '.join('{'+', '.join(f't{i}_{j}' for j in range(n_s))+'}' for i in range(n_t))+'}'
t=open('GateModel.java.tpl').read()
t=t.replace('%%DECL%%',decl).replace('%%INIT%%',init).replace('%%SEGS%%',segs).replace('%%PARTS%%',parts).replace('%%TW%%',str(g.TEX_W)).replace('%%TH%%',str(g.TEX_H))
open('D:/Jakob/Programming/NeoForge/LotMCraft/src/main/java/de/jakob/lotm/entity/client/ability_entities/death_pathway/underworld_gate/UnderworldGateModel.java','w',encoding='utf-8').write(t)
print(n_t,n_s)
